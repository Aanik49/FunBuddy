package com.funbuddy.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.funbuddy.app.R

/** Brand palette, sampled from the mock. The app has one fixed theme, so there is no dark set. */
object FunColors {
    val Sun = Color(0xFFFFCB12)
    val SunLight = Color(0xFFFFE34D)
    val SunDeep = Color(0xFFFF9D0A)
    val Cream = Color(0xFFFFF4DC)
    val Card = Color(0xFFFFFBF1)
    val Navy = Color(0xFF0B1B4D)
    val Red = Color(0xFFF30D16)
    val Orange = Color(0xFFFF7A12)
    val Purple = Color(0xFF7A35F0)
    val Green = Color(0xFF0BBF45)
    val Crimson = Color(0xFFF5123F)
    val Blue = Color(0xFF0A8CFF)
    val Pink = Color(0xFFFF2E7E)
}

/** Baloo Da 2 covers Bangla and English. Titles and buttons use it; body text keeps the system font. */
@OptIn(ExperimentalTextApi::class)
val Baloo = FontFamily(
    listOf(FontWeight.Bold, FontWeight.ExtraBold).map {
        Font(R.font.baloo_da_2, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    },
)

private fun style(size: Int, line: Int, weight: FontWeight, family: FontFamily = FontFamily.Default) =
    TextStyle(color = FunColors.Navy, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, fontFamily = family)

private val FunTypography = Typography(
    headlineLarge = style(36, 40, FontWeight.ExtraBold, Baloo),
    headlineSmall = style(26, 30, FontWeight.ExtraBold, Baloo), // dialog titles
    titleLarge = style(22, 25, FontWeight.ExtraBold, Baloo),
    titleMedium = style(19, 23, FontWeight.Bold, Baloo),
    bodyLarge = style(17, 24, FontWeight.Medium),
    labelLarge = style(20, 24, FontWeight.Bold, Baloo),
    labelSmall = style(11, 14, FontWeight.Bold),
)

@Composable
fun FunBuddyTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = FunColors.Red,
        secondary = FunColors.Orange,
        background = FunColors.Cream,
        onBackground = FunColors.Navy,
        surface = FunColors.Card,
        onSurface = FunColors.Navy,
    ),
    typography = FunTypography,
    content = content,
)
