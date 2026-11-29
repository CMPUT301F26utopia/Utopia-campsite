package com.example.utopia_campsite

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Rule
import org.junit.Test

/**
 * Checks that the Welcome screen remains visible after profile deletion
 * changes the user's login and role state.
 *
 * This test simulates deletion; it does not delete a Firebase account.
 */
class DeleteProfileNavigationTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun signOutAndRoleChangeKeepWelcomeVisible() {
        var signedIn by mutableStateOf(true)
        var homeRoute by mutableStateOf("owner/home")

        rule.setContent {
            val controller = rememberNavController()

            val start = rememberInitialDestination(
                isSignedIn = signedIn,
                homeRoute = homeRoute
            )

            NavHost(
                navController = controller,
                startDestination = start
            ) {
                composable("owner/home") {
                    Button(
                        onClick = {
                            // Simulate the state changes after deletion.
                            signedIn = false
                            homeRoute = "user/home"

                            controller.navigate("welcome") {
                                popUpTo(controller.graph.id) {
                                    inclusive = true
                                }
                            }
                        }
                    ) {
                        Text("Delete profile")
                    }
                }

                composable("user/home") {
                    Text("Entrant home")
                }

                composable("welcome") {
                    Text("Welcome")
                }
            }
        }

        // Simulate deleting the profile.
        rule.onNodeWithText("Delete profile").performClick()

        // Welcome should be visible, not the entrant home.
        rule.onNodeWithText("Welcome").assertIsDisplayed()
        rule.onNodeWithText("Entrant home").assertDoesNotExist()
    }
}
