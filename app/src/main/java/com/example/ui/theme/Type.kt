package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Sistema tipográfico global inspirado na família San Francisco (SF Pro Display / SF Pro Text / SF Mono)
 * do iOS moderno (Apple HIG iOS 18–26), utilizando os eixos variáveis reais (`wght` + `opsz`) da
 * fonte local Inter (`res/font/inter.ttf`) e JetBrains Mono (`res/font/jetbrains_mono.ttf`).
 */
@OptIn(ExperimentalTextApi::class)
private fun interVariableFont(
    weight: FontWeight,
    opticalSize: Float,
): Font = Font(
    resId = R.font.inter,
    weight = weight,
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize),
    ),
)

@OptIn(ExperimentalTextApi::class)
private fun monoVariableFont(
    weight: FontWeight,
): Font = Font(
    resId = R.font.jetbrains_mono,
    weight = weight,
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
    ),
)

/** SF Pro Display — títulos grandes, saldos e destaques (opsz = 28). */
val SanFranciscoDisplayFontFamily = FontFamily(
    interVariableFont(FontWeight.Normal, 28f),
    interVariableFont(FontWeight.Medium, 28f),
    interVariableFont(FontWeight.SemiBold, 28f),
    interVariableFont(FontWeight.Bold, 28f),
    interVariableFont(FontWeight.ExtraBold, 28f),
)

/** SF Pro Text — corpo, botões, navegação e legendas (opsz = 14). */
val SanFranciscoTextFontFamily = FontFamily(
    interVariableFont(FontWeight.Normal, 14f),
    interVariableFont(FontWeight.Medium, 14f),
    interVariableFont(FontWeight.SemiBold, 14f),
    interVariableFont(FontWeight.Bold, 14f),
    interVariableFont(FontWeight.ExtraBold, 14f),
)

/** Alias público mantido para compatibilidade. */
val SanFranciscoFontFamily = SanFranciscoTextFontFamily

/** SF Mono — códigos Master (`KNX-...`), Nº de Conta (`AM-...`) e identificadores técnicos. */
val SanFranciscoMonoFontFamily = FontFamily(
    monoVariableFont(FontWeight.Normal),
    monoVariableFont(FontWeight.Medium),
    monoVariableFont(FontWeight.SemiBold),
    monoVariableFont(FontWeight.Bold),
)

/** Ativa dígitos tabulares (`tnum`) ao estilo Apple Wallet / SF Pro em valores e contadores. */
fun TextStyle.iosTabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Aplica família monoespaçada tabular ao estilo SF Mono para códigos e números de conta. */
fun TextStyle.iosMono(): TextStyle = copy(
    fontFamily = SanFranciscoMonoFontFamily,
    fontFeatureSettings = "tnum",
)

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = SanFranciscoDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.8).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = SanFranciscoDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.65).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = SanFranciscoDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = SanFranciscoDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.45).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = SanFranciscoDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.35).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = SanFranciscoDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.28).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = SanFranciscoDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.22).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.18).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.12).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.16).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodySmall = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SanFranciscoTextFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.08.sp,
    ),
)
