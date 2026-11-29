package com.example.utopia_campsite.admin

import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot

class AdminRepository {

    private val db = FirebaseFirestore.getInstance()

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

        val waitlisted = db.collection("campsites").whereArrayContains("lotteryWaitlist", userRef).get()
        val booked = db.collection("campsites")
            .whereArrayContains("usersBooked", userId)
            .get()
        val notifications = db.collection("notifications")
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
}