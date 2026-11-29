/**
 * This is an Owner class
 * This model stores information about an owner including its posted campsites,
 * email, phoneNumber, photoURL, etc
 *
 * Outstanding Issues:
 * More fields may be required as more user stories are implemented
 */
package com.example.utopia_campsite.owner

import com.example.utopia_campsite.user.Reservation
import com.example.utopia_campsite.user.User

/**
 *Stores details about a user
 * @property postedCampsitesId: list of unique ids of campsites the owner posted
 * @property deviceID: unique device id
 * @property photoUrl: image of the owner
 * @property email: email address
 * @property firstName: first name
 * @property lastName: last name
 * @property notificationsEnabled: whether notifications are enabled on the user's device
 * @property phone: phone number
 * @property policyViolated: shows if the owner violated the app policy
 */
data class Owner (
     val postedCampsitesId: MutableList<String> = mutableListOf(),
     val deviceID: String = "",
     val photoUrl: String? = "",
     val email: String = "",
     val firstName: String = "",
     val lastName: String = "",
     val notificationsEnabled: Boolean = true,
     val phone: String = "",
     val policyViolated: Boolean = false,
     val role: String = "owner"
) {
    /**
     * Checks if this owner owns a campsite
     * ownerId also matches campsites of admins in owner mode, who have no postedCampsitesId
     * @param campsite: the campsite to check
     * @return true if the campsite belongs to this owner
     */
    fun owns(campsite: Campsites): Boolean =
        campsite.id in postedCampsitesId || campsite.ownerId == deviceID
}

/**
 * Builds an Owner from an admin's user profile, so an admin can act as an owner
 * admins live in the "users" collection, so they have no "owners" doc of their own
 * @return an Owner with the admin's details and role "admin"
 */
fun User.toOwner(): Owner = Owner(
    deviceID = deviceID,
    email = email,
    firstName = firstName,
    lastName = lastName,
    phone = phone,
    role = role
)