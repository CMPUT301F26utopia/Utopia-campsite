package com.example.utopia_campsite.user

import com.example.utopia_campsite.owner.MultipleLotteryDates
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

/** Returns true for an overlapping or malformed existing reservation (inclusive dates). */
internal fun conflictsWithReservation(start: String, end: String, entry: Any?): Boolean {
    val item = entry as? Map<*, *> ?: return true
    val otherStart = item["startReservedDate"] as? String ?: return true
    val otherEnd = item["endReservedDate"] as? String ?: return true
    return MultipleLotteryDates.overlaps(start, end, otherStart, otherEnd) != false
}

/**
 * Accepts a single-campsite offer in a Firestore transaction.
 * Rechecks the signed-in user's winner status, dates and capacity before saving the
 * user's current reservation and the campsite's booked-user reference together.
 * Returns null after the transaction commits, or a message when it fails.
 * Existing bookings found in combinedReservations and booked users' current reservations
 * are treated as exclusive date ranges, matching the existing combined-lottery flow.
 * Once saved, the user is sent a "Reservation confirmed" notification (US 01.05.01).
 *
 * @param appPolicyRead: whether the user confirmed the campsite rules and app policy (US 02.11.01);
 * the reservation is refused if false
 */
suspend fun acceptSingleLotteryOffer(campsiteId: String, start: String, end: String, guests: Int, appPolicyRead: Boolean): String? {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return "Please sign in again."
    if (!appPolicyRead) {
        return "Please confirm that you have read the campsite rules and app policy."
    }
    if (campsiteId.isBlank() || guests <= 0 || !MultipleLotteryDates.isValidPeriod(start, end)) {
        return "Please enter valid dates and a positive guest count."
    }
    val db = FirebaseFirestore.getInstance()
    val campsiteRef = db.collection("campsites").document(campsiteId)
    val userRef = db.collection("users").document(uid)
    val reservationId = UUID.randomUUID().toString()
    return try {
        db.runTransaction { tx ->
            val campsite = tx.get(campsiteRef)
            val user = tx.get(userRef)
            require(campsite.exists() && user.exists()) { "Campsite or user not found." }
            require(campsite.getBoolean("isCombinedLottery") != true) { "This offer is for a combined lottery." }
            require(campsite.getBoolean("lotteryDrawn") == true) { "The lottery has not been drawn yet." }
            val winners = (campsite.get("lotteryWinnerList") as? List<*>)?.filterIsInstance<DocumentReference>() ?: emptyList()
            require(userRef in winners) { "You no longer have an active winning offer." }
            val error = validateMultipleLotteryChoice(start, end, campsite.getString("bookingDate") ?: "", guests, campsite.getLong("maxOccupancy") ?: 0)
            require(error == null) { error ?: "Invalid reservation." }

            val rawCombined = campsite.get("combinedReservations")
            require(rawCombined == null || rawCombined is List<*>) { "Could not check existing bookings." }
            val combined = rawCombined as? List<*> ?: emptyList<Any>()
            require(combined.none { conflictsWithReservation(start, end, it) }) { "These dates are already reserved." }

            // Existing booked users can include Firestore references or legacy string IDs.
            val rawBooked = campsite.get("usersBooked")
            require(rawBooked == null || rawBooked is List<*>) { "Could not check existing bookings." }
            val booked = rawBooked as? List<*> ?: emptyList<Any>()
            val bookedRefs = booked.map { entry ->
                when (entry) {
                    is DocumentReference -> entry
                    is String -> db.collection("users").document(entry.substringAfterLast('/'))
                    else -> throw IllegalStateException("Could not check existing bookings.")
                }
            }.distinct()
            for (bookedRef in bookedRefs) {
                val bookedUser = if (bookedRef == userRef) user else tx.get(bookedRef)
                require(bookedUser.exists()) { "Could not check existing bookings." }
                val rawReservations = bookedUser.get("currentReservations")
                require(rawReservations == null || rawReservations is List<*>) { "Could not check existing bookings." }
                val reservations = rawReservations as? List<*> ?: emptyList<Any>()
                for (entry in reservations) {
                    val record = entry as? Map<*, *> ?: throw IllegalStateException("Could not check existing bookings.")
                    val bookedCampsiteId = record["campsiteId"] as? String
                        ?: throw IllegalStateException("Could not check existing bookings.")
                    if (bookedCampsiteId == campsiteId) {
                        require(!conflictsWithReservation(start, end, record)) { "These dates are already reserved." }
                    }
                }
            }

            val reservation = mapOf("reservationId" to reservationId, "campsiteId" to campsiteId,
                "startReservedDate" to start, "endReservedDate" to end,
                "numOfGuests" to guests, "appPolicyRead" to appPolicyRead)
            tx.update(userRef, "currentReservations", FieldValue.arrayUnion(reservation))
            tx.update(campsiteRef, "usersBooked", FieldValue.arrayUnion(userRef),
                "lotteryWinnerList", FieldValue.arrayRemove(userRef))
            null
        }.await()
        UserRepository().sendReservationConfirmation(uid, campsiteId, start, end)
        null
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (e: Exception) {
        e.message ?: "Unable to save reservation. Please try again."
    }
}
