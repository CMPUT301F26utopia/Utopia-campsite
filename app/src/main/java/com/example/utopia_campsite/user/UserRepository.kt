package com.example.utopia_campsite.user

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Updater
import com.example.utopia_campsite.owner.NotificationRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.runtime.toMutableStateList
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

class UserRepository {
    private val db = FirebaseFirestore.getInstance()

    @RequiresApi(Build.VERSION_CODES.O)
    private val reservationDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")


    /**
     * fetches all users from firebase
     *
     * @param onSuccess: a callback function that is called when the users are retrieved
     * @param onFailure: a callback function that is called when there is an error retrieving the users
     */
    fun getUsers(
        onSuccess: (MutableList<User>) -> Unit,
        onFailure: (Exception) -> Unit
    ){
        db.collection("users")
            .get().addOnSuccessListener { result ->
                var users = result.documents.mapNotNull { document ->
                    document.toObject(User::class.java)?.copy(deviceID = document.id)
                }.toMutableList()
                onSuccess(users)
            }.addOnFailureListener { exception ->
                onFailure(exception)
            }//end onFailureListener
    }//end getUsers


    /**
     * fetches one user from firebase
     * @param userId: the firebase document ID of the user (their deviceID)
     * @param onSuccess: a callback function that is called when the user is retrieved
     * @param onFailure: a callback function that is called when there is an error retrieving the user
     */
    fun getUser(
        userId: String,
        onSuccess: (User) -> Unit,
        onFailure: (Exception) -> Unit
    ){

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                val user = document.toObject(User::class.java)?.copy(deviceID = document.id)
                if (user != null) {
                    onSuccess(user)
                } else {
                    onFailure(Exception("User $userId does not exist"))
                }
            }.addOnFailureListener { exception ->
                onFailure(exception)
            }//end onFailureListener
    }//end getUser


    /**
     * Adds a reservation to a user's currentReservations in the firebase
     * and sends the user a confirmation notification once it is saved
     * @param userId: the firebase document ID of the user (their deviceID)
     * @param reservation: the reservation to add
     * @param user: the user to notify, no notification is sent if null
     */
    fun addCurrentReservation(userId: String, reservation: Reservation, user: User? = null){
        db.collection("users")
            .document(userId)
            .update("currentReservations", FieldValue.arrayUnion(reservation))
            .addOnSuccessListener {
                if (user != null) {
                    NotificationRepository().send(
                        ownerId = "", // the app sends the confirmation, not an owner
                        campsiteId = reservation.campsiteId,
                        title = "Reservation confirmed",
                        body = "Your reservation from ${reservation.startReservedDate} to ${reservation.endReservedDate} is confirmed.",
                        recipients = listOf(user)
                    )
                }
            }

    }//end add current reservation


    /**
     * Cancels a user's current reservation in the firebase (US 01.07.01)
     * Moves it to their cancelledReservations, and frees the campsite in the same transaction:
     * removes the reservation's dates from the campsite's combinedReservations, and removes
     * the user from usersBooked unless they have another current reservation there
     * @param userId: the firebase document ID of the user (their deviceID)
     * @param reservationId: the reservation id of the reservation
     * @param onSuccess: callback function that is called if the reservation is successfully cancelled
     * @param onFailure:  callback function that is called if the reservation is not cancelled successfully
     */
    fun deleteCurrentReservation(
        userId: String,
        reservationId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userDoc = db.collection("users").document(userId)

        db.runTransaction { transaction ->
            // every read has to happen before the first write in a transaction
            val snapshot = transaction.get(userDoc)
            val array = snapshot.get("currentReservations") as? List<*> //get the array field
                ?: throw IllegalStateException("reservations field missing or wrong type")
            val reservations = array.filterIsInstance<Map<*, *>>()

            //Find the map whose "reservationId" matches
            val target = reservations.firstOrNull { it["reservationId"] == reservationId }
                ?: throw NoSuchElementException("Reservation $reservationId not found")

            val campsiteId = (target["campsiteId"] as? String).orEmpty()
            val campsiteRef = if (campsiteId.isNotBlank()) db.collection("campsites").document(campsiteId) else null
            val campsite = campsiteRef?.let { transaction.get(it) }

            //remove the reservation and keep a record of it in cancelledReservations
            transaction.update(
                userDoc,
                "currentReservations", FieldValue.arrayRemove(target),
                "cancelledReservations", FieldValue.arrayUnion(target)
            )

            //free the campsite so the owner no longer sees the user as booked and the dates can be reserved again
            if (campsiteRef != null && campsite != null && campsite.exists()) {
                val updates = mutableMapOf<String, Any>()

                val bookedDates = (campsite.get("combinedReservations") as? List<*>).orEmpty()
                    .filter { (it as? Map<*, *>)?.get("reservationId") == reservationId }
                    .filterNotNull()
                if (bookedDates.isNotEmpty()) {
                    updates["combinedReservations"] = FieldValue.arrayRemove(*bookedDates.toTypedArray())
                }

                // usersBooked holds user references (older campsites may hold plain IDs)
                val stillBookedHere = reservations.any { it !== target && it["campsiteId"] == campsiteId }
                if (!stillBookedHere) {
                    updates["usersBooked"] = FieldValue.arrayRemove(userDoc, userId)
                }

                if (updates.isNotEmpty()) {
                    transaction.update(campsiteRef, updates)
                }
            } //end if
            null
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    } //end deleteCurrentReservation


    /**
     * Sends a user a "Reservation confirmed" notification (US 01.05.01)
     * Loads the user first, since NotificationRepository skips anyone who turned notifications off
     * @param userId: the firebase document ID of the user (their deviceID)
     * @param campsiteId: the campsite that was reserved
     * @param start: the first reserved day, DD/MM/YYYY
     * @param end: the last reserved day, DD/MM/YYYY
     */
    fun sendReservationConfirmation(userId: String, campsiteId: String, start: String, end: String) {
        getUser(
            userId = userId,
            onSuccess = { user ->
                NotificationRepository().send(
                    ownerId = "", // the app sends the confirmation, not an owner
                    campsiteId = campsiteId,
                    title = "Reservation confirmed",
                    body = "Your reservation from $start to $end is confirmed.",
                    recipients = listOf(user)
                )
            },
            onFailure = {} // the reservation is saved either way
        )
    } //end sendReservationConfirmation


    /**
     * Deletes a user's  past reservation in the firebase
     * @param userId: the firebase document ID of the user (their deviceID)
     * @param reservationId: the reservation id of the reservation
     * @param onSuccess: callback function that is called if the reservation is successfully deleted
     * @param onFailure:  callback function that is called if the reservation is not deleted successfully
     */

    fun deletePastReservation(
        userId: String,
        reservationId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userDoc = db.collection("users").document(userId)

        userDoc.get()
            .addOnSuccessListener { snapshot ->

                val array = snapshot.get("pastReservations") as?  List<Map<String, Any?>>  //get the array field

                if (array == null) {
                    onFailure(IllegalStateException("reservations field missing or wrong type"))
                    return@addOnSuccessListener
                }

                val target = array.firstOrNull { it["reservationId"] == reservationId } //Find the map whose "reservationId" matches

                if (target == null) {
                    onFailure(NoSuchElementException("Reservation $reservationId not found"))
                    return@addOnSuccessListener
                }
                //remove the map which is the reservation in firebase
                userDoc.update("pastReservations", FieldValue.arrayRemove(target))
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onFailure(it) }
            }
            .addOnFailureListener { onFailure(it) }
    } //end deleteCurrentReservation


    /**
     * find the start and end date of the reservation the user booked and return it
     * as a string
     * @param user: the user object
     * @param campsiteId: the unique identifier of the campsite the user reserved
     */

    fun getReservationDate(user: User, campsiteId: String) : String {
        for (reservation in user.currentReservations ) {
            if (reservation.campsiteId == campsiteId) {
                return "Reserved Date: ${reservation.startReservedDate} to ${reservation.endReservedDate}"
            }
        }

        for (reservation in user.pastReservations ) { //if it's not in the current reservations, then it may be in the past reservation
            if (reservation.campsiteId == campsiteId) {
                return "Reserved Date: ${reservation.startReservedDate} to ${reservation.endReservedDate}"
            }
        }
        return "No reservation found"
    }


    /**
     * helper function for parsing reservation dates
     * Returns true if the reservation date is strictly before today's date.
     * Malformed or unparseable dates return false (treated as not ended)
     * @param reservationDate: end date of the reservation
     * @param today: the current date
     */
    @RequiresApi(Build.VERSION_CODES.O)
    private fun hasReservationEnded(
        reservationDate: String,
        today: LocalDate
    ): Boolean {
        return try {
            val date = LocalDate.parse(reservationDate.trim(), reservationDateFormatter)
            date.isBefore(today)
        } catch (e: DateTimeParseException) {
            false
        }
    } //end hasReservation ended


    /**
     * Moves  reservations that ended from current Reservations to past Reservations
     * in firebase and returns the updated past Reservations list.
     * @param userId: unique identifier of the user
     */
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun filterReservations(userId: String): MutableList<Reservation> {
        val userDocRef = db.collection("users").document(userId)
        val today = LocalDate.now()

        return db.runTransaction { transaction ->
            val snapshot = transaction.get(userDocRef)

            val user = snapshot.toObject(User::class.java)
                ?: return@runTransaction mutableListOf<Reservation>()

            val currentList = user.currentReservations
            val pastReservations = mutableListOf<Reservation>()
            val currentReservations = mutableListOf<Reservation>()

            for (r in currentList) {
                val isEnded = runCatching {
                    hasReservationEnded(r.endReservedDate, today)
                }.getOrDefault(false)

                //moves reservations that ended to past reservations list
                if (isEnded) pastReservations += r else currentReservations += r
            }

            //merge it to the reservations already in the past reservations
            val updatedPastReservations = user.pastReservations + pastReservations

            if (pastReservations.isNotEmpty()) {
                transaction.update(
                    userDocRef,
                    "currentReservations", currentReservations,
                    "pastReservations", updatedPastReservations
                )
            }

            updatedPastReservations
        }.await() as MutableList<Reservation> //end runTransaction
    } //end filterReservations


    /**
     * Updates a user's editable profile fields in firebase
     * @param user: the updated user (user.deviceID is the firebase document ID)
     * @param onSuccess: called when the update has been saved
     * @param onFailure: called when there is an error saving the update
     */
    fun updateUser(
        user: User,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val updates = mapOf(
            "firstName" to user.firstName,
            "lastName" to user.lastName,
            "email" to user.email,
            "phone" to user.phone,
            "photoUrl" to user.photoUrl,
            "notificationsEnabled" to user.notificationsEnabled
        )

        db.collection("users")
            .document(user.deviceID)
            .update(updates)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    } //end updateUser

    /**
     * Deletes a user's profile and everything tied to it in the firebase
     * Removes the user from every campsite's lottery waitlist and booked users,
     * then deletes the user document (which also deletes their current and past reservations)
     * Everything happens in one batch, so either all of it is deleted or none of it is
     *
     * @param userId: the firebase document ID of the user (their deviceID)
     * @param onSuccess: called once the user and everything tied to them is deleted
     * @param onFailure: called if anything fails, nothing is deleted in that case
     */
    fun deleteUser(
        userId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userRef = db.collection("users").document(userId)

        // campsites store users as document references, so search for the reference
        val waitlisted = db.collection("campsites").whereArrayContains("lotteryWaitlist", userRef).get()
        val booked = db.collection("campsites").whereArrayContains("usersBooked", userRef).get()

        Tasks.whenAllSuccess<QuerySnapshot>(waitlisted, booked)
            .addOnSuccessListener { results ->
                val waitlistedCampsites = results[0].documents
                val bookedCampsites = results[1].documents
                val batch = db.batch()
                for (campsite in waitlistedCampsites) {
                    batch.update(campsite.reference, "lotteryWaitlist", FieldValue.arrayRemove(userRef))
                } //end for
                for (campsite in bookedCampsites) {
                    batch.update(campsite.reference, "usersBooked", FieldValue.arrayRemove(userRef))
                } //end for
                batch.delete(userRef) // then the user itself
                batch.commit()
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onFailure(it) }
            }
            .addOnFailureListener { onFailure(it) }
    } //end deleteUser
}//end user repository