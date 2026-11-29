package com.example.utopia_campsite

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Keeps the initial navigation destination stable when authentication
 * or the user's role changes.
 */
@Composable
internal fun rememberInitialDestination(
    isSignedIn: Boolean,
    homeRoute: String
): String =
    remember {
        if (isSignedIn) homeRoute else "welcome"
    }