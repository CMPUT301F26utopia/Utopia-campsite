package com.example.utopia_campsite.user

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import android.Manifest
import android.os.Build
import androidx.test.rule.GrantPermissionRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class UserProfileMeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Pre-grant so tapping the switch never opens the system permission dialog (flaky on CI).
    @get:Rule
    val notificationPermission: GrantPermissionRule =
        if (Build.VERSION.SDK_INT >= 33) GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
        else GrantPermissionRule.grant() // below Android 13 notifications need no permission

    private lateinit var userA: User


    @Before
    fun setup(){
        userA = User(
                deviceID = "abcdefghijklmnopqrstuvwxyz",
                photoUrl = "https://tse2.mm.bing.net/th/id/OIP.SkTfUkSX5MfSRNtdYb0R-gHaJI?r=0&rs=1&pid=ImgDetMain&o=7&rm=3",
                email = "bayharbor@butcher.com",
                lastName = "Morgan",
                firstName = "Dexter",
                notificationsEnabled = true,
                phone = "123456789",
                currentReservations = mutableListOf(),
                pastReservations = mutableListOf()
        )

        composeTestRule.setContent {
            UserProfileScreen(user = userA)
        }
    }//end setup



    @Test
    fun testProfilePicDisplaysProperly(){
        //im making this a separate test because displaying an image is different from displaying text
        composeTestRule.onNodeWithContentDescription("Profile Picture").assertIsDisplayed()
    }//end testProfilePicDisplaysProperly

    @Test
    fun testUserInfoDisplaysProperly(){
        composeTestRule.onNodeWithText("Name: Dexter Morgan").assertIsDisplayed()
        composeTestRule.onNodeWithText("Email: bayharbor@butcher.com").assertIsDisplayed()
        composeTestRule.onNodeWithText("Phone number: 123456789").assertIsDisplayed()
        composeTestRule.onNodeWithText("Notifications: Enabled").assertIsDisplayed()
    }//end testUserInfoDisplaysProperly

    @Test
    fun testAllTextFieldsDisplayProperly(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("firstNameTextField").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lastNameTextField").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emailTextField").assertIsDisplayed()
        composeTestRule.onNodeWithTag("phoneTextField").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notificationsSwitch").assertIsDisplayed()
    }//end testAllTextFieldsDisplayProperly

    @Test
    fun  testUpdateProfile(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("firstNameTextField").performTextInput("Jim")
        composeTestRule.onNodeWithTag("lastNameTextField").performTextInput("Lindsay")
        composeTestRule.onNodeWithTag("emailTextField").performTextInput("ironLake@gmail.com")
        composeTestRule.onNodeWithTag("phoneTextField").performTextInput("987654321")
        // Permission is granted, so the switch starts on and this tap turns it off
        composeTestRule.onNodeWithTag("notificationsSwitch").performClick()

        composeTestRule.onNodeWithTag("applyChangesButton").performClick()
        composeTestRule.onNodeWithText("Name: Jim Lindsay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Email: ironLake@gmail.com").assertIsDisplayed()
        composeTestRule.onNodeWithText("Phone number: 987654321").assertIsDisplayed()
        composeTestRule.onNodeWithText("Notifications: Disabled").assertIsDisplayed()
    }//end testUpdateProfile

    // Checks the Me screen after saving; the photo check catches the profile pic being wiped
    private fun assertProfileShows(name: String, email: String, phone: String) {
        composeTestRule.onNodeWithText("Name: $name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Email: $email").assertIsDisplayed()
        composeTestRule.onNodeWithText("Phone number: $phone").assertIsDisplayed()
        composeTestRule.onNodeWithText("Notifications: Enabled").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Profile Picture").assertIsDisplayed()
    }//end assertProfileShows

    @Test
    fun testApplyWithAllFieldsBlankKeepsEverything(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("applyChangesButton").performClick()
        assertProfileShows("Dexter Morgan", "bayharbor@butcher.com", "123456789")
    }//end testApplyWithAllFieldsBlankKeepsEverything

    @Test
    fun testOnlyFirstNameChangedKeepsOtherFields(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("firstNameTextField").performTextInput("Jim")
        composeTestRule.onNodeWithTag("applyChangesButton").performClick()
        assertProfileShows("Jim Morgan", "bayharbor@butcher.com", "123456789")
    }//end testOnlyFirstNameChangedKeepsOtherFields

    @Test
    fun testOnlyLastNameChangedKeepsOtherFields(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("lastNameTextField").performTextInput("Lindsay")
        composeTestRule.onNodeWithTag("applyChangesButton").performClick()
        assertProfileShows("Dexter Lindsay", "bayharbor@butcher.com", "123456789")
    }//end testOnlyLastNameChangedKeepsOtherFields

    @Test
    fun testOnlyEmailChangedKeepsOtherFields(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("emailTextField").performTextInput("ironLake@gmail.com")
        composeTestRule.onNodeWithTag("applyChangesButton").performClick()
        assertProfileShows("Dexter Morgan", "ironLake@gmail.com", "123456789")
    }//end testOnlyEmailChangedKeepsOtherFields

    @Test
    fun testOnlyPhoneChangedKeepsOtherFields(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("phoneTextField").performTextInput("987654321")
        composeTestRule.onNodeWithTag("applyChangesButton").performClick()
        assertProfileShows("Dexter Morgan", "bayharbor@butcher.com", "987654321")
    }//end testOnlyPhoneChangedKeepsOtherFields

    @Test
    fun testClearProfilePictureThenApplyRemovesPhoto(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("clearProfilePictureButton").performClick()
        composeTestRule.onNodeWithTag("applyChangesButton").performClick()
        composeTestRule.onNodeWithContentDescription("Profile Picture").assertDoesNotExist()
        composeTestRule.onNodeWithText("Name: Dexter Morgan").assertIsDisplayed() // other fields untouched
    }//end testClearProfilePictureThenApplyRemovesPhoto

    @Test
    fun testClearProfilePictureThenCancelKeepsPhoto(){
        composeTestRule.onNodeWithTag("editProfileButton").performClick()
        composeTestRule.onNodeWithTag("clearProfilePictureButton").performClick()
        composeTestRule.onNodeWithTag("cancelButton").performClick()
        assertProfileShows("Dexter Morgan", "bayharbor@butcher.com", "123456789")
    }//end testClearProfilePictureThenCancelKeepsPhoto

    @Test
    fun appPolicyTest() {
        composeTestRule.onNodeWithTag("appPolicyButton").performClick()
        composeTestRule.onNodeWithText("Utopia", substring = true, ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("close").assertIsDisplayed()
        composeTestRule.onNodeWithText("close").performClick()
    }//end appPolicyTest
}
