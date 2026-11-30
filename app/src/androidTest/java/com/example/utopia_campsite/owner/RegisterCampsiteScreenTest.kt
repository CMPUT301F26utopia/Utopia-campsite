package com.example.utopia_campsite.owner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

/**
 * UI tests for the form an owner fills in to register a campsite:
 * every campsite detail (US 02.01.02), the registration period (US 02.04.03) and the number of winners (US 02.04.05)
 * Nothing is saved, so the tests don't write to firebase
 */
class RegisterCampsiteScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Types into one of the form's text fields and checks that the text is shown
     * @param field: the text field's position in the form, counted from the top starting at 0
     * @param text: the text to type
     */
    private fun typeAndCheck(field: Int, text: String){
        composeTestRule.onAllNodes(hasSetTextAction())[field].performScrollTo().performTextInput(text)
        composeTestRule.onNodeWithText(text).assertIsDisplayed()
    } //end typeAndCheck

    @Test
    fun registerForm_typeDetails_areShown(){
        composeTestRule.setContent { RegisterCampsiteScreen() }

        typeAndCheck(0, "Lakeside") // name
        typeAndCheck(1, "https://example.com/lake.jpg") // optional image
        typeAndCheck(2, "Banff, AB") // location
        typeAndCheck(5, "Quiet spot by the lake") // description
        typeAndCheck(10, "8") // maximum occupancy
    } //end registerForm_typeDetails_areShown

    @Test
    fun registerForm_addTag_isShown(){
        composeTestRule.setContent { RegisterCampsiteScreen() }

        composeTestRule.onNodeWithText("Tag(s)").performScrollTo().performClick()
        composeTestRule.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("hiking")
        composeTestRule.onNodeWithText("Add").performClick()

        composeTestRule.onNodeWithText("hiking").assertIsDisplayed()
    } //end registerForm_addTag_isShown

    @Test
    fun registerForm_typePeriodAndWinners_areShown(){
        composeTestRule.setContent { RegisterCampsiteScreen() }

        typeAndCheck(3, "2") // number of winners
        typeAndCheck(6, "01/12/2026") // registration start
        typeAndCheck(7, "05/12/2026") // registration end
    } //end registerForm_typePeriodAndWinners_areShown

    @Test
    fun registerForm_nothingTyped_showsError(){
        composeTestRule.setContent { RegisterCampsiteScreen() }

        composeTestRule.onNodeWithText("Create Campsite Listing").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Please fill in every required field and check your dates.")
            .performScrollTo().assertIsDisplayed()
    } //end registerForm_nothingTyped_showsError
}
