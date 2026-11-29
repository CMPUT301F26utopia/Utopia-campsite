package com.example.utopia_campsite.user

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.rule.GrantPermissionRule
import com.example.utopia_campsite.owner.Campsites
import com.example.utopia_campsite.owner.qrScanner
import com.example.utopia_campsite.user.util.CampsiteDetailsContent
import com.example.utopia_campsite.user.util.CampsiteListContent
import junit.framework.TestCase.assertTrue
import org.junit.Rule
import org.junit.Test

class UserCampsiteQrCodeTests {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    // scrollTo, testCampsite and setContent reused from CampsiteReviewTest - shenura
    private val testCampsite = Campsites(
        id = "camp_001",
        name = "Banff Mountain Campground",
        photoUrl = null,
        address = "Banff, Alberta, Canada",
        description = "Mountain campsite"
    )

    private fun setContent(
        campsite: Campsites = testCampsite,
        onBack: (() -> Unit)? = null,
        onPostReview: ((String, () -> Unit, (Exception) -> Unit) -> Unit)? = { _, _, _ -> }
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                CampsiteDetailsContent(
                    campsite = campsite,
                    onBack = onBack,
                    onPostReview = onPostReview
                )
            }
        }
    } //end setContent

    private fun scrollTo(text: String) {
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    } //end scrollTo

    @Test
    fun generateQrCode() {
        setContent()
        scrollTo("Generate QR Code")
        composeTestRule.onNodeWithTag("generateQR").assertIsDisplayed()
        composeTestRule.onNodeWithTag("generateQR").performClick()
        composeTestRule.onNodeWithTag("closeQr").assertIsDisplayed()
        composeTestRule.onNodeWithTag("closeQr").performClick()
    }


    //gemeni was used to understand how to test the qr code scanner element (as it involved the device camera)
    @Test
    fun testQrCodeScannerOpensAndCloses() {
        composeTestRule.setContent {
            MaterialTheme {
                CampsiteListContent(
                    onFilterClick = {},
                    onCampsiteClick = {}
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Scan QR Code").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Scan QR Code").performClick()

        composeTestRule.onNodeWithTag("closeQrScanner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("closeQrScanner").performClick()
    }

    @Test
    fun testQrScannerComponent() {
        var scanResultCalled = false
        composeTestRule.setContent {
            MaterialTheme {
                qrScanner(
                    onScanResult = { _ ->
                        scanResultCalled = true
                    }
                )
            }
        }
        assertTrue(!scanResultCalled)
    }
}
