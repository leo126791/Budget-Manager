package com.example.debit.ui.utils

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.debit.data.AppLanguage
import java.util.Calendar

/**
 * M3E Physics-Based Spring Tokens
 */
object DebitSprings {
    fun <T> expressiveSpatial() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )

    fun <T> snappyPress() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 520f
    )

    fun <T> smoothUtility() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Architectural Concentric & Expressive Shapes
 */
val OrganicShapeLarge = RoundedCornerShape(26.dp)
val OrganicShapeMedium = RoundedCornerShape(20.dp)
val OrganicShapeChip = RoundedCornerShape(12.dp)

/**
 * Tactile press-compression modifier using graphicsLayer (zero layout thrash!) + optional haptics.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    hapticType: HapticFeedbackType? = HapticFeedbackType.TextHandleMove,
    onClick: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = DebitSprings.snappyPress(),
        label = "m3eTactilePressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = {
                hapticType?.let { haptic.performHapticFeedback(it) }
                onClick()
            }
        )
}

/**
 * Returns a contextual time-of-day greeting
 */
fun getWarmTimeGreeting(language: AppLanguage): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val isZh = language == AppLanguage.ZH

    return when (hour) {
        in 5..11 -> if (isZh) "早安 · 今日收支準備就緒" else "Good morning · Ready for today"
        in 12..17 -> if (isZh) "午安 · 即時掌握預算節奏" else "Good afternoon · On track today"
        in 18..22 -> if (isZh) "晚安 · 回顧今日帳本動態" else "Good evening · Review today's ledger"
        else -> if (isZh) "深夜靜謐 · 財務井然有序" else "Late night · Finances in order"
    }
}
