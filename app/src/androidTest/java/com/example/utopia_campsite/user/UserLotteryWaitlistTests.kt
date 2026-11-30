package com.example.utopia_campsite.user

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.utopia_campsite.owner.Campsites
import com.example.utopia_campsite.user.util.CampsiteDetailsContent
import com.google.firebase.auth.FirebaseAuth
import org.junit.Rule
import org.junit.Test

class UserLotteryWaitlistTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testCampsite = Campsites(
        id = "",
        name = "Banff Mountain Campground",
        photoUrl = null,
        address = "Banff, Alberta, Canada",
        description = "Mountain campsite"
    )

    private fun setContent(campsite: Campsites = testCampsite) {
        composeTestRule.setContent {
            MaterialTheme {
                CampsiteDetailsContent(
                    campsite = campsite
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    }

    @Test
    fun testOpenCampsiteDetailsCheckPolicyAndJoinLottery() {
        setContent()

        // 1) Open campsite details screen & check terms and conditions / policy confirmation
        scrollTo("Join Lottery")
        composeTestRule.onNodeWithText("Join Lottery").assertIsNotEnabled()

        scrollTo("I confirm that I have read the terms and conditions.")
        composeTestRule.onNodeWithText("I confirm that I have read the terms and conditions.").performClick()

        // Join lottery
        scrollTo("Join Lottery")
        composeTestRule.onNodeWithText("Join Lottery").assertIsEnabled()
        composeTestRule.onNodeWithText("Join Lottery").performClick()

        // Verify state changed to Leave Lottery
        scrollTo("Leave Lottery")
        composeTestRule.onNodeWithText("Leave Lottery").assertIsDisplayed()
    }

    @Test
    fun testLeaveLottery() {
        val currentUserId =
            FirebaseAuth.getInstance().currentUser?.uid ?: "current_user"

        val joinedCampsite = testCampsite.copy(
            id = "",
            lotteryWaitlist = mutableListOf(currentUserId)
        )

        setContent(campsite = joinedCampsite)
        scrollTo("Leave Lottery")
        composeTestRule.onNodeWithText("Leave Lottery")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Leave Lottery")
            .performClick()

        scrollTo("Join Lottery")
        composeTestRule.onNodeWithText("Join Lottery")
            .assertIsDisplayed()
    }
}
