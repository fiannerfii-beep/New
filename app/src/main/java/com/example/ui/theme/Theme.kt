package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppTheme(
    val key: String,
    val label: String,
    val emoji: String,
    val primary: Color,
    val primaryDeep: Color,
    val primaryBright: Color,
    val container: Color,
    val onContainer: Color,
    val darkPrimary: Color,
    val lightBg: Color
) {
    EMERALD(
        key = "EMERALD",
        label = "Zamrud",
        emoji = "🌿",
        primary = EmeraldPrimary,
        primaryDeep = EmeraldDeep,
        primaryBright = EmeraldBright,
        container = EmeraldContainer,
        onContainer = EmeraldOnContainer,
        darkPrimary = Color(0xFF34D399),
        lightBg = Color(0xFFF5F8F6)
    ),
    OCEAN(
        key = "OCEAN",
        label = "Samudra",
        emoji = "🌊",
        primary = OceanPrimary,
        primaryDeep = OceanDeep,
        primaryBright = OceanBright,
        container = OceanContainer,
        onContainer = OceanOnContainer,
        darkPrimary = Color(0xFF60A5FA),
        lightBg = Color(0xFFF4F7FC)
    ),
    SUNSET(
        key = "SUNSET",
        label = "Senja",
        emoji = "🧡",
        primary = SunsetPrimary,
        primaryDeep = SunsetDeep,
        primaryBright = SunsetBright,
        container = SunsetContainer,
        onContainer = SunsetOnContainer,
        darkPrimary = Color(0xFFFB923C),
        lightBg = Color(0xFFFCF7F4)
    ),
    BERRY(
        key = "BERRY",
        label = "Anggur",
        emoji = "🍇",
        primary = BerryPrimary,
        primaryDeep = BerryDeep,
        primaryBright = BerryBright,
        container = BerryContainer,
        onContainer = BerryOnContainer,
        darkPrimary = Color(0xFFA78BFA),
        lightBg = Color(0xFFF7F5FC)
    );

    companion object {
        fun fromKey(key: String): AppTheme =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EMERALD
    }
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.EMERALD }

val KasirShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun KasirKitaTheme(
    themeChoice: AppTheme = AppTheme.EMERALD,
    fontChoice: AppFont = AppFont.JAKARTA,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = themeChoice.darkPrimary,
            onPrimary = Color(0xFF0A1410),
            primaryContainer = themeChoice.primaryDeep,
            onPrimaryContainer = themeChoice.container,
            secondary = DarkSecondary,
            onSecondary = DarkOnSecondary,
            secondaryContainer = DarkSecondaryContainer,
            onSecondaryContainer = DarkOnSecondaryContainer,
            tertiary = themeChoice.primaryBright,
            onTertiary = DarkOnPrimary,
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutline,
            outlineVariant = DarkOutlineVariant,
            error = ErrorRed,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = themeChoice.primary,
            onPrimary = Color.White,
            primaryContainer = themeChoice.container,
            onPrimaryContainer = themeChoice.onContainer,
            secondary = AmberSecondary,
            onSecondary = AmberOnSecondary,
            secondaryContainer = AmberContainer,
            onSecondaryContainer = AmberOnContainer,
            tertiary = TealTertiary,
            onTertiary = TealOnTertiary,
            tertiaryContainer = TealContainer,
            onTertiaryContainer = TealOnContainer,
            background = themeChoice.lightBg,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
            outlineVariant = LightOutlineVariant,
            error = ErrorRed,
            onError = Color.White,
            errorContainer = ErrorContainer,
            onErrorContainer = OnErrorContainer,
        )
    }

    CompositionLocalProvider(LocalAppTheme provides themeChoice) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(fontChoice),
            shapes = KasirShapes,
            content = content
        )
    }
}
