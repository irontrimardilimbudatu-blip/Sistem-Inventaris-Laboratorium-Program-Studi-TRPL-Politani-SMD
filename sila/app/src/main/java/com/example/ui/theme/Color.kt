package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Core Brand: Biru Laboratorium Modern & Teal yang teduh (tidak menyilaukan)
val LabBluePrimary = Color(0xFF103E7E)
val LabBluePrimaryContainer = Color(0xFFD6E4F7)
val LabBlueOnPrimaryContainer = Color(0xFF072147)

val LabTealSecondary = Color(0xFF0B665C)
val LabTealSecondaryContainer = Color(0xFFC0E3DE)
val LabTealOnSecondaryContainer = Color(0xFF042924)

val LabCyanTertiary = Color(0xFF0E6EA3)
val LabCyanTertiaryContainer = Color(0xFFCFE4F5)
val LabCyanOnTertiaryContainer = Color(0xFF06253A)

// Surfaces & Neutrals (Light mode lembut, tidak putih menyilaukan)
val LabBackgroundLight = Color(0xFFECEFF4)
val LabSurfaceLight = Color(0xFFF8FAFC)
val LabSurfaceVariantLight = Color(0xFFE3EAF2)
val LabOutlineLight = Color(0xFFBCC9D8)
val LabOutlineVariantLight = Color(0xFFD5DFEB)
val LabOnSurfaceLight = Color(0xFF111827)
val LabOnSurfaceVariantLight = Color(0xFF475569)

// Dark Mode Tokens (Teduh, kontras nyaman, tanpa pastel menyilaukan)
val LabBluePrimaryDark = Color(0xFF7CB3F8)
val LabBluePrimaryContainerDark = Color(0xFF143561)
val LabBlueOnPrimaryContainerDark = Color(0xFFD8E7FC)

val LabTealSecondaryDark = Color(0xFF4BB8AA)
val LabTealSecondaryContainerDark = Color(0xFF0F3F3A)
val LabTealOnSecondaryContainerDark = Color(0xFFC3ECE6)

val LabCyanTertiaryDark = Color(0xFF6BBEEB)
val LabCyanTertiaryContainerDark = Color(0xFF123A54)
val LabCyanOnTertiaryContainerDark = Color(0xFFCDE9F9)

val LabBackgroundDark = Color(0xFF0A101B)
val LabSurfaceDark = Color(0xFF121B2B)
val LabSurfaceVariantDark = Color(0xFF1A2538)
val LabOutlineDark = Color(0xFF33435C)
val LabOutlineVariantDark = Color(0xFF243247)
val LabOnSurfaceDark = Color(0xFFE6ECF5)
val LabOnSurfaceVariantDark = Color(0xFF9AA8BE)

// Banner & Hero Tokens (Selalu dalam & kontras nyaman di terang maupun gelap)
object LabBannerPalette {
    @Composable
    fun gradientColors(): List<Color> = if (isSystemInDarkTheme()) {
        listOf(Color(0xFF0F2544), Color(0xFF0B373A))
    } else {
        listOf(Color(0xFF103A73), Color(0xFF0A5952))
    }

    @Composable
    fun ctaContainerColor(): Color = if (isSystemInDarkTheme()) {
        Color(0xFF1B3A63)
    } else {
        Color(0xFFF4F8FC)
    }

    @Composable
    fun ctaContentColor(): Color = if (isSystemInDarkTheme()) {
        Color(0xFFEAF2FC)
    } else {
        Color(0xFF103A73)
    }

    @Composable
    fun bannerBorderColor(): Color = if (isSystemInDarkTheme()) {
        Color(0xFF24436B)
    } else {
        Color.Transparent
    }
}

data class LabStatusColorSet(
    val pendingBg: Color,
    val pendingFg: Color,
    val approvedBg: Color,
    val approvedFg: Color,
    val inUseBg: Color,
    val inUseFg: Color,
    val completedBg: Color,
    val completedFg: Color,
    val rejectedBg: Color,
    val rejectedFg: Color,
    val damagedBg: Color,
    val damagedFg: Color,
    val alatBadgeBg: Color,
    val alatBadgeFg: Color,
    val bahanBadgeBg: Color,
    val bahanBadgeFg: Color
)

private val LightStatusColors = LabStatusColorSet(
    pendingBg = Color(0xFFF6E7C1),
    pendingFg = Color(0xFF92400E),
    approvedBg = Color(0xFFD5EFE0),
    approvedFg = Color(0xFF145A32),
    inUseBg = Color(0xFFD7EAF8),
    inUseFg = Color(0xFF0B4F78),
    completedBg = Color(0xFFCDEEE8),
    completedFg = Color(0xFF0B5D56),
    rejectedBg = Color(0xFFF8D8D8),
    rejectedFg = Color(0xFF991B1B),
    damagedBg = Color(0xFFFCE2CE),
    damagedFg = Color(0xFF9A3412),
    alatBadgeBg = Color(0xFFD7E5FA),
    alatBadgeFg = Color(0xFF1E40AF),
    bahanBadgeBg = Color(0xFFCDEEE8),
    bahanBadgeFg = Color(0xFF0B5D56)
)

private val DarkStatusColors = LabStatusColorSet(
    pendingBg = Color(0xFF2F230D),
    pendingFg = Color(0xFFF6C667),
    approvedBg = Color(0xFF112C20),
    approvedFg = Color(0xFF6EE7B7),
    inUseBg = Color(0xFF10283E),
    inUseFg = Color(0xFF7DD3FC),
    completedBg = Color(0xFF0F2D2B),
    completedFg = Color(0xFF5EEAD4),
    rejectedBg = Color(0xFF331518),
    rejectedFg = Color(0xFFFCA5A5),
    damagedBg = Color(0xFF331E12),
    damagedFg = Color(0xFFFDBA74),
    alatBadgeBg = Color(0xFF162B4D),
    alatBadgeFg = Color(0xFF93C5FD),
    bahanBadgeBg = Color(0xFF0F2D2B),
    bahanBadgeFg = Color(0xFF5EEAD4)
)

// Semantic Status Tokens (Tema-aware di Compose + fallback stabil untuk non-Composable)
object LabStatusColors {
    @Composable
    fun current(): LabStatusColorSet = if (isSystemInDarkTheme()) DarkStatusColors else LightStatusColors

    val PendingBg: Color
        @Composable get() = current().pendingBg
    val PendingFg: Color
        @Composable get() = current().pendingFg

    val ApprovedBg: Color
        @Composable get() = current().approvedBg
    val ApprovedFg: Color
        @Composable get() = current().approvedFg

    val InUseBg: Color
        @Composable get() = current().inUseBg
    val InUseFg: Color
        @Composable get() = current().inUseFg

    val CompletedBg: Color
        @Composable get() = current().completedBg
    val CompletedFg: Color
        @Composable get() = current().completedFg

    val RejectedBg: Color
        @Composable get() = current().rejectedBg
    val RejectedFg: Color
        @Composable get() = current().rejectedFg

    val DamagedBg: Color
        @Composable get() = current().damagedBg
    val DamagedFg: Color
        @Composable get() = current().damagedFg

    val AlatBadgeBg: Color
        @Composable get() = current().alatBadgeBg
    val AlatBadgeFg: Color
        @Composable get() = current().alatBadgeFg

    val BahanBadgeBg: Color
        @Composable get() = current().bahanBadgeBg
    val BahanBadgeFg: Color
        @Composable get() = current().bahanBadgeFg
}
