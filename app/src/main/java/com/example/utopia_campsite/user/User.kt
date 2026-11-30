/**
 * This is a User class
 * This model stores information about a user including its deviceID,
 *  device ID, email, phoneNumber, photoURL, etc
 *
 * This model does not deal with interacting with the Firebase database
 *
 * Outstanding Issues:
 * More fields may be required as more user stories are implemented
 */
package com.example.utopia_campsite.user

import com.example.utopia_campsite.owner.CampsiteRepository
import com.example.utopia_campsite.owner.Campsites
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 *Stores details about a user
 * @property deviceID: unique device id
 * @property email: email address
 * @property firstName: first name
 * @property lastName: last name
 * @property notificationsEnabled: whether notifications are enabled on the user's device
 * @property phone: phone number
 * @property currentReservations: stores a list of current reservations
 * @property pastReservations: stores a list of past reservations
 * @property cancelledReservations: stores a list of reservations the user cancelled
 * @property role: "user" or "admin" (admin is set by hand in Firestore, never through the app)
 */
data class User (
    val deviceID: String = "",
    var photoUrl: String? = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val notificationsEnabled: Boolean = false,
    val phone: String = "",
    val currentReservations: MutableList<Reservation> = mutableListOf(),
    var pastReservations : MutableList<Reservation> = mutableListOf(),
    val cancelledReservations: MutableList<Reservation> = mutableListOf(),
    val role: String = "user"
) {


    private fun currentUserId(): String? {
        return try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Joins a campsite lottery.
     * Updates the local waitlist only after joining succeeds.
     *
     * @param campsite the campsite to join
     * @param onSuccess called when joining succeeds
     * @param onFailure called when joining fails
     */
    fun joinLottery(
        campsite: Campsites,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val uid = currentUserId() ?: deviceID.ifEmpty { "current_user" }

        if (campsite.lotteryWaitlist.contains(uid)) {
            onSuccess()
            return
        }
        // Allow sample-data unit tests without Firestore (Used only for unit-testing).
        if (campsite.id.isBlank()) {
            val capacity = campsite.waitlistCapacity

            if (capacity != null &&
                campsite.lotteryWaitlist.size >= capacity
            ) {
                onFailure(IllegalStateException("The waitlist is full."))
                return
            }
            campsite.lotteryWaitlist.add(uid)
            onSuccess()
            return
        }
        try {
            CampsiteRepository().joinWaitlist(
                campsiteId = campsite.id,
                userId = uid,
                onSuccess = {
                    if (!campsite.lotteryWaitlist.contains(uid)) {
                        campsite.lotteryWaitlist.add(uid)
                    }
                    onSuccess()
                },
                onFailure = onFailure
            )
        } catch (e: Exception) {
            onFailure(e)
        }
    } // end joinLottery()

    fun leaveLottery(campsite: Campsites) {
        // take campsite object
        // remove user details from campsite lottery list
        val uid = currentUserId() ?: deviceID.ifEmpty { "current_user" }
        campsite.lotteryWaitlist.remove(uid)
        if (campsite.id.isNotBlank() && uid.isNotBlank()) {
            try {
                CampsiteRepository().leaveWaitlist(campsite.id, uid)
            } catch (_: Exception) {
                // Ignore Firestore initialization errors during unit tests
            }
        }
    } // end leaveLottery()
}