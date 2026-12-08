package io.appfactory.kerfcraft.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Birch-Ply Workshop (Light)
val BirchSurface = Color(0xFFF7F2E8)
val BirchSurfaceLow = Color(0xFFEFE8DA)
val BirchSurfaceContainer = Color(0xFFEAE1D0)
val BirchSurfaceHigh = Color(0xFFE2D6C0)
val InkCharcoal = Color(0xFF1C1915)
val InkMuted = Color(0xFF575046)
val VermilionLight = Color(0xFFB33315)
val VermilionContainerLight = Color(0xFFFDE3DC)
val OnVermilionContainerLight = Color(0xFF5E1707)
val BlueprintBlueLight = Color(0xFF1D4ED8)
val BlueprintContainerLight = Color(0xFFDBEAFE)
val OnBlueprintContainerLight = Color(0xFF102A6B)
val CedarGreenLight = Color(0xFF1E6424)
val CedarContainerLight = Color(0xFFDCFCE7)
val OnCedarContainerLight = Color(0xFF14532D)
val BirchOutline = Color(0xFFB8AC99)
val BirchOutlineVariant = Color(0xFFD7CCBA)

// Charred Shou-Sugi-Ban Studio (Dark)
val CharredSurface = Color(0xFF161412)
val CharredSurfaceLow = Color(0xFF1F1C19)
val CharredSurfaceContainer = Color(0xFF27231F)
val CharredSurfaceHigh = Color(0xFF322D28)
val ChalkInk = Color(0xFFF4EFE6)
val ChalkMuted = Color(0xFFBEB4A4)
val VermilionDark = Color(0xFFF26D4B)
val OnVermilionDark = Color(0xFF2E0A02)
val VermilionContainerDark = Color(0xFF5E1D0E)
val OnVermilionContainerDark = Color(0xFFFFDAD0)
val BlueprintBlueDark = Color(0xFF60A5FA)
val OnBlueprintDark = Color(0xFF0B2249)
val BlueprintContainerDark = Color(0xFF1B355F)
val OnBlueprintContainerDark = Color(0xFFDBEAFE)
val CedarGreenDark = Color(0xFF66BB6A)
val OnCedarDark = Color(0xFF072B0C)
val CedarContainerDark = Color(0xFF163B1B)
val OnCedarContainerDark = Color(0xFFC8F5CC)
val CharredOutline = Color(0xFF4C453D)
val CharredOutlineVariant = Color(0xFF36312B)

val KerfCraftLightColors =
    lightColorScheme(
        primary = VermilionLight,
        onPrimary = Color.White,
        primaryContainer = VermilionContainerLight,
        onPrimaryContainer = OnVermilionContainerLight,
        secondary = BlueprintBlueLight,
        onSecondary = Color.White,
        secondaryContainer = BlueprintContainerLight,
        onSecondaryContainer = OnBlueprintContainerLight,
        tertiary = CedarGreenLight,
        onTertiary = Color.White,
        tertiaryContainer = CedarContainerLight,
        onTertiaryContainer = OnCedarContainerLight,
        background = BirchSurface,
        onBackground = InkCharcoal,
        surface = BirchSurface,
        onSurface = InkCharcoal,
        surfaceVariant = BirchSurfaceContainer,
        onSurfaceVariant = InkMuted,
        surfaceContainerLowest = Color(0xFFFDFBF6),
        surfaceContainerLow = BirchSurfaceLow,
        surfaceContainer = BirchSurfaceContainer,
        surfaceContainerHigh = BirchSurfaceHigh,
        surfaceContainerHighest = Color(0xFFD8CAB2),
        outline = BirchOutline,
        outlineVariant = BirchOutlineVariant,
    )

val KerfCraftDarkColors =
    darkColorScheme(
        primary = VermilionDark,
        onPrimary = OnVermilionDark,
        primaryContainer = VermilionContainerDark,
        onPrimaryContainer = OnVermilionContainerDark,
        secondary = BlueprintBlueDark,
        onSecondary = OnBlueprintDark,
        secondaryContainer = BlueprintContainerDark,
        onSecondaryContainer = OnBlueprintContainerDark,
        tertiary = CedarGreenDark,
        onTertiary = OnCedarDark,
        tertiaryContainer = CedarContainerDark,
        onTertiaryContainer = OnCedarContainerDark,
        background = CharredSurface,
        onBackground = ChalkInk,
        surface = CharredSurface,
        onSurface = ChalkInk,
        surfaceVariant = CharredSurfaceContainer,
        onSurfaceVariant = ChalkMuted,
        surfaceContainerLowest = Color(0xFF100E0D),
        surfaceContainerLow = CharredSurfaceLow,
        surfaceContainer = CharredSurfaceContainer,
        surfaceContainerHigh = CharredSurfaceHigh,
        surfaceContainerHighest = Color(0xFF3D3731),
        outline = CharredOutline,
        outlineVariant = CharredOutlineVariant,
    )

val BlueprintPartPaletteLight =
    listOf(
        Color(0xFFDBEAFE),
        Color(0xFFFDE3DC),
        Color(0xFFDCFCE7),
        Color(0xFFFEF3C7),
        Color(0xFFE0E7FF),
        Color(0xFFF3E8FF),
    )

val BlueprintPartPaletteDark =
    listOf(
        Color(0xFF1E3A5F),
        Color(0xFF5A271B),
        Color(0xFF1B4326),
        Color(0xFF4F3B12),
        Color(0xFF2B3166),
        Color(0xFF432459),
    )
