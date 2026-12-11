package com.example.myapplication.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

// PALETA OUR SOUR
val OurSourBlack = Color(0xFF101010)
val OurSourGray = Color(0xFF292929)
val OurSourGold = Color(0xFFF2C14E)
val OurSourWhite = Color(0xFFFFFFFF)
val OurSourSecondaryText = Color(0xFFBDBDBD)

// TEMA OSCURO PARA TODA LA APP
private val OurSourColors = darkColorScheme(

    primary = OurSourGold,
    onPrimary = OurSourBlack,

    primaryContainer = OurSourGray,
    onPrimaryContainer = OurSourWhite,

    secondary = OurSourGold,
    onSecondary = OurSourBlack,

    background = OurSourBlack,
    onBackground = OurSourWhite,

    surface = OurSourGray,
    onSurface = OurSourWhite,

    surfaceVariant = Color(0xFF353535),
    onSurfaceVariant = OurSourWhite,

    surfaceContainerLowest = OurSourBlack,
    surfaceContainerLow = Color(0xFF202020),
    surfaceContainer = OurSourGray,
    surfaceContainerHigh = Color(0xFF353535),
    surfaceContainerHighest = Color(0xFF404040),

    outline = Color(0xFF777777),
    outlineVariant = Color(0xFF505050),

    error = Color(0xFFFF7777),
    onError = OurSourBlack
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {

    MaterialTheme(
        colorScheme = OurSourColors,
        typography = Typography
    ) {

        // Keep the approved black/gold palette and supply a readable default
        // foreground to screens whose Text does not override its color.
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = OurSourBlack,
            contentColor = OurSourWhite
        ) {
            content()
        }
    }
}
