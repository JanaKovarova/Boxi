package com.example.boxi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    // PRIMARY - hlavna farba znacky, najvyraznejsie prvky
    primary = BoxiOrange,
    onPrimary = BoxiWhite,
    primaryContainer = BoxiOrangeLight,
    onPrimaryContainer = BoxiNavy,
    // SECONDARY - doplnkova farba, menej vyrazne prvky a akcenty
    secondary = BoxiNavy,
    onSecondary = BoxiWhite,
    secondaryContainer = BoxiNavyLight,
    onSecondaryContainer = BoxiWhite,
    // BACKGROUND - hlavne pozadie obrazoviek
    background = BoxiBackground,
    onBackground = BoxiNavy,
    // SURFACE - povrch komponentov (karty, dialogy, bottom sheety, listy)
    surface = BoxiSurface,
    onSurface = BoxiNavy,
    surfaceVariant = BoxiOrangeLight,
    onSurfaceVariant = BoxiNavy,
)

private val DarkColorScheme = darkColorScheme(
    primary = BoxiOrangeDark,
    onPrimary = BoxiWhite,
    primaryContainer = BoxiNavy,
    onPrimaryContainer = BoxiOrangeLight,

    secondary = BoxiOrangeLight,
    onSecondary = BoxiNavy,
    secondaryContainer = BoxiOrangeDark,
    onSecondaryContainer = BoxiWhite,

    background = BoxiNavy,
    onBackground = BoxiWhite,

    surface = BoxiNavyLight,
    onSurface = BoxiWhite,
    surfaceVariant = BoxiNavyLight,
    onSurfaceVariant = BoxiOrangeLight,
)

@Composable
fun BoxiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // content = to co bude vnutri temy.
    // @Composable () -> Unit : Composable funkcia bez parametrov
    content: @Composable () -> Unit
) {
    //dynamicColor vypnute - pouzivame Boxi farby
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // MaterialTheme aplikuje farby + typografiu na cely content vnutri
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}