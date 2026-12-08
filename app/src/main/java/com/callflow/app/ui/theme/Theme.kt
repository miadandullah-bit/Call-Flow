package com.callflow.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val BrandLight = lightColorScheme(
    primary = Color(0xFF0B7285),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC5F0F7),
    onPrimaryContainer = Color(0xFF00282E),
    secondary = Color(0xFF1864AB),
    tertiary = Color(0xFF2F9E44),
)

private val BrandDark = darkColorScheme(
    primary = Color(0xFF66D9E8),
    onPrimary = Color(0xFF00363D),
    primaryContainer = Color(0xFF0B4A57),
    onPrimaryContainer = Color(0xFFC5F0F7),
    secondary = Color(0xFF74C0FC),
    tertiary = Color(0xFF69DB7C),
)

@Composable
fun CallFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> BrandDark
        else -> BrandLight
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
