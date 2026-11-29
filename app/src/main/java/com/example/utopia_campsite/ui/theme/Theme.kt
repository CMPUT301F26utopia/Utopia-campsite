/**
 * The app's colour theme: white backgrounds, pale orange cards and text fields,
 * and bright orange buttons with black text
 */

package com.example.utopia_campsite.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Orange, // buttons, switches, checkboxes, loading circles, text buttons
    onPrimary = NearBlack, // text on buttons
    primaryContainer = LightOrange, // floating buttons
    onPrimaryContainer = NearBlack,
    secondary = NearBlack, // selected bottom bar label
    secondaryContainer = LightOrange, // selected bottom bar item
    onSecondaryContainer = NearBlack,
    tertiary = Orange,
    background = Color.White,
    onBackground = NearBlack,
    surface = Color.White,
    onSurface = NearBlack, // text that has no colour of its own
    surfaceVariant = LightOrange, // other people's chat bubbles (not PaleOrange, or cards would get grey text)
    onSurfaceVariant = DarkGrey, // placeholders, icons in text fields, unselected bottom bar items
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, // bottom bar, drop-down menus
    surfaceContainerHigh = OrangeTint, // dialogs, date picker
    surfaceContainerHighest = PaleOrange, // cards, search bar, text fields
    outlineVariant = OrangeOutline // dividers
)

@Composable
fun UtopiacampsiteTheme(
    darkTheme: Boolean = false, // always light, many screens set black text and white backgrounds themselves
    // Dynamic color (Android 12+) would replace the orange with the phone's wallpaper colours
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}