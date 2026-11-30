package com.example.utopia_campsite.owner


import com.example.utopia_campsite.user.Reservation
import com.example.utopia_campsite.user.User
import com.example.utopia_campsite.user.UserRepository
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot

class OwnerRepository {
    private val db = FirebaseFirestore.getInstance()


    /**
     * fetches one owner from firebase
     * @param ownerId: the firebase document ID of the owner (their deviceID)
     * @param onSuccess: a callback function that is called when the user is retrieved
     * @param onFailure: a callback function that is called when there is an error retrieving the user
     */
    fun getOwner(
        ownerId: String,
        onSuccess: (Owner) -> Unit,
        onFailure: (Exception) -> Unit
    ) {

        db.collection("owners")
            .document(ownerId)
            .get()
            .addOnSuccessListener { document ->
                val owner = document.toObject(Owner::class.java)?.copy(deviceID = document.id)
                if (owner != null) {
                    onSuccess(owner)
                } else {
                    onFailure(Exception("Owner $ownerId does not exist"))
                }
            }.addOnFailureListener { exception ->
                onFailure(exception)
            }//end onFailureListener
    }//end getOwner

    /**
     * updates an owner's profile details in firebase
     * @param owner: the owner with the updated details
     * @param onSuccess: called once the owner is saved
     * @param onFailure: called if the owner could not be saved
     */
    fun updateOwner(
        owner: Owner,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val updates = mapOf(
            "firstName" to owner.firstName,
            "lastName" to owner.lastName,
            "email" to owner.email,
            "phone" to owner.phone,
            "photoUrl" to owner.photoUrl,
            "notificationsEnabled" to owner.notificationsEnabled
        )

        db.collection("owners")
            .document(owner.deviceID)
            .update(updates)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }//end updateOwner

    /**
     * Deletes an owner's profile and every campsite they posted in the firebase
     * Also removes those campsites' current and past reservations from every user (same as deleteCampsite)
     * Also works for an admin deleting their profile in owner mode: their profile lives in "users",
     * so they are also removed from every campsite's lottery waitlist and booked users (same as deleteUser)
     * Everything happens in one batch, so either all of it is deleted or none of it is
     *
     * @param owner: the owner to delete (for an admin, an Owner built from their user profile)
     * @param onSuccess: called once the owner and their campsites are deleted
     * @param onFailure: called if anything fails, nothing is deleted in that case
     */
    fun deleteOwner(
        owner: Owner,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userRef = db.collection("users").document(owner.deviceID)
        CampsiteRepository().getOwnerCampsites(
            owner = owner,
            onSuccess = { campsites ->
                val campsiteNames = campsites.map { it.name }.toSet()
                val users = db.collection("users").get()
                // campsites store users as document references, so search for the reference
                val waitlisted = db.collection("campsites").whereArrayContains("lotteryWaitlist", userRef).get()
                val booked = db.collection("campsites").whereArrayContains("usersBooked", userRef).get()
                Tasks.whenAllSuccess<QuerySnapshot>(users, waitlisted, booked)
                    .addOnSuccessListener { results ->
                        // shortcut: one batch caps at 500 writes, split it if an owner ever has that many campsites + affected users
                        val batch = db.batch()
                        for (campsite in results[1].documents) {
                            batch.update(campsite.reference, "lotteryWaitlist", FieldValue.arrayRemove(userRef))
                        } //end for
                        for (campsite in results[2].documents) {
                            batch.update(campsite.reference, "usersBooked", FieldValue.arrayRemove(userRef))
                        } //end for
                        for (user in results[0].documents) {
                            val updates = mutableMapOf<String, Any>()
                            for (field in listOf("currentReservations", "pastReservations")) {
                                val reservations = user.get(field) as? List<Map<String, Any?>> ?: emptyList()
                                // matching by campsiteName, same as deleteCampsite
                                val toRemove = reservations.filter { it["campsiteName"] in campsiteNames }
                                if (toRemove.isNotEmpty()) {
                                    updates[field] = FieldValue.arrayRemove(*toRemove.toTypedArray())
                                } //end if
                            } //end for
                            if (updates.isNotEmpty()) {
                                batch.update(user.reference, updates)
                            } //end if
                        } //end for
                        for (campsite in campsites) {
                            batch.delete(db.collection("campsites").document(campsite.id))
                        } //end for
                        // then the profile itself: owners live in "owners", admins in "users"; deleting the missing one is a no-op
                        batch.delete(db.collection("owners").document(owner.deviceID))
                        batch.delete(userRef)
                        batch.commit()
                            .addOnSuccessListener { onSuccess() }
                            .addOnFailureListener { onFailure(it) }
                    }
                    .addOnFailureListener { onFailure(it) }
            },
            onFailure = onFailure
        )
    }//end deleteOwner


    /**
     * fetches all owners from firebase
     *
     * @param onSuccess: a callback function that is called when the users are retrieved
     * @param onFailure: a callback function that is called when there is an error retrieving the owners
     */
    fun getOwners(
        onSuccess: (MutableList<Owner>) -> Unit,
        onFailure: (Exception) -> Unit
    ){
        db.collection("owners")
            .get().addOnSuccessListener { result ->
                var owners = result.documents.mapNotNull { document ->
                    document.toObject(Owner::class.java)?.copy(deviceID = document.id)
                }.toMutableList()
                onSuccess(owners)
            }.addOnFailureListener { exception ->
                onFailure(exception)
            }//end onFailureListener
    }//end getOwners


    /**
     * cancels a user's booking at a campsite in firebase
     * and sends the user a cancellation notification once it is saved
     * @param userId: the firebase document ID of the user (their deviceID)
     * @param campsite: the campsite where the user is booked to
     */

    fun cancelUserReservation(userId: String, campsite: Campsites) {
        db.collection("campsites")
            .document(campsite.id)
            .update("usersBooked", FieldValue.arrayRemove(db.collection("users").document(userId) ))
            .addOnSuccessListener {
                // send() needs the whole user to skip anyone who turned notifications off
                UserRepository().getUser(
                    userId,
                    onSuccess = { user ->
                        NotificationRepository().send(
                            ownerId = FirebaseAuth.getInstance().currentUser?.uid
                                ?: "", // the signed in owner
                            campsiteId = campsite.id,
                            title = "Reservation cancelled",
                            body = "The owner cancelled your reservation at ${campsite.name}.",
                            recipients = listOf(user)
                        )
                    },
                    onFailure = { } // the user's profile was deleted, so there is nobody to notify
                )
            }
    }

    /**
     * Retrieves cancelled reservations belonging to an owner's campsites.
     *
     * Reads users from Firestore and collects reservations whose
     * campsite IDs belong to the owner.
     *
     * @param owner the owner whose reservations are requested
     * @param onSuccess called with the matching users and reservations
     * @param onFailure called if loading fails
     */
    fun getCancelledReservations(
        owner: Owner,
        onSuccess: (List<Pair<User, Reservation>>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection("users")
            .get()
            .addOnSuccessListener { result ->
                val cancellations = mutableListOf<Pair<User, Reservation>>()

                for (document in result.documents) {
                    val user = document.toObject(User::class.java)
                        ?.copy(deviceID = document.id)
                        ?: continue

                    for (reservation in user.cancelledReservations) {
                        if (reservation.campsiteId in owner.postedCampsitesId) {
                            cancellations.add(user to reservation)
                        }
                    }
                }
                onSuccess(cancellations)
            }
            .addOnFailureListener { onFailure(it) }
    }

}