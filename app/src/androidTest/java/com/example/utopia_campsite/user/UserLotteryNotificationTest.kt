package com.example.utopia_campsite.user

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.utopia_campsite.owner.Campsites
import com.example.utopia_campsite.owner.Notification
import com.example.utopia_campsite.owner.NotificationCard
import com.example.utopia_campsite.owner.isRegistrationOver
import com.example.utopia_campsite.owner.pickLosers
import com.example.utopia_campsite.owner.pickWinners
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Tests that the lottery is drawn once registration is over (US 02.05.01)
 * and that entrants get a notification when they win (US 01.03.01) or lose (US 01.03.02)
 * Drawing and sending are stubbed here so the tests don't write to firebase
 */
class UserLotteryNotificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val campsite = Campsites(
        id = "campsite1",
        name = "Lakeside",
        lotteryWinners = 1,
        lotteryWaitlist = mutableListOf("user1", "user2"),
        registrationDate = "10/11/2026-20/11/2026"
    )

    /**
     * Stub of drawEndedLotteries: draws the winners if registration is over and notifies everyone on the waitlist
     * @param today: today's date as DD/MM/YYYY
     * @param inbox: stands in for the firebase notifications collection
     */
    private fun stubDraw(today: String, inbox: MutableList<Notification>){
        if (isRegistrationOver(campsite.registrationDate, today)) {
            val winners = pickWinners(campsite.lotteryWaitlist, campsite.lotteryWinners)
            for (userId in winners) {
                inbox.add(Notification(title = "You won the lottery!", body = "You won the lottery for ${campsite.name}.", recipientId = userId))
            } //end for
            for (userId in pickLosers(campsite.lotteryWaitlist, winners)) {
                inbox.add(Notification(title = "You did not win the lottery", body = "You did not win the lottery for ${campsite.name}.", recipientId = userId))
            } //end for
        } //end if
    } //end stubDraw

    @Test
    fun lotteryDraw_winner_getsWinNotification(){
        val inbox = mutableListOf<Notification>()

        stubDraw("21/11/2026", inbox)

        val notification = inbox.single { it.title == "You won the lottery!" } // one winner is drawn
        assertTrue(notification.recipientId in campsite.lotteryWaitlist)
        composeTestRule.setContent { NotificationCard(notification) }
        composeTestRule.onNodeWithText("You won the lottery!").assertIsDisplayed()
        composeTestRule.onNodeWithText("You won the lottery for Lakeside.").assertIsDisplayed()
    } //end lotteryDraw_winner_getsWinNotification

    @Test
    fun lotteryDraw_loser_getsLoseNotification(){
        val inbox = mutableListOf<Notification>()

        stubDraw("21/11/2026", inbox)

        val notification = inbox.single { it.title == "You did not win the lottery" } // the other entrant lost
        assertEquals(campsite.lotteryWaitlist.toSet(), inbox.map { it.recipientId }.toSet()) // the winner isn't told they lost
        composeTestRule.setContent { NotificationCard(notification) }
        composeTestRule.onNodeWithText("You did not win the lottery").assertIsDisplayed()
        composeTestRule.onNodeWithText("You did not win the lottery for Lakeside.").assertIsDisplayed()
    } //end lotteryDraw_loser_getsLoseNotification

    @Test
    fun lotteryDraw_registrationNotOver_nobodyIsNotified(){
        val inbox = mutableListOf<Notification>()

        stubDraw("20/11/2026", inbox) // the last day, entrants can still join

        assertTrue(inbox.isEmpty())
    } //end lotteryDraw_registrationNotOver_nobodyIsNotified
}
