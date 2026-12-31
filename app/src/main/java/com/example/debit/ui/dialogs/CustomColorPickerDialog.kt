package com.example.debit.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.debit.data.AppLanguage
import com.example.debit.data.AppThemeColor
import com.example.debit.data.primaryColorInt
import com.example.debit.ui.theme.DebitDesign
import com.example.debit.ui.theme.tabular
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomColorPickerDialog(
    language: AppLanguage,
    initialColorHex: String?,
    onDismissRequest: () -> Unit,
    onConfirmColor: (hex: String) -> Unit
) {
    val isZh = language == AppLanguage.ZH
    val ext = DebitDesign.colors

    val initialColorInt = remember(initialColorHex) {
        try {
            val clean = initialColorHex?.trim() ?: "#145338"
            val formatted = if (clean.startsWith("#")) clean else "#$clean"
            android.graphics.Color.parseColor(formatted)
        } catch (_: Exception) {
            android.graphics.Color.parseColor("#145338")
        }
    }

    val initialHsv = remember(initialColorInt) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColorInt, hsv)
        hsv
    }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.15f, 1.0f)) }

    val currentColorInt = remember(hue, saturation, brightness) {
        android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
    }
    val currentColor = Color(currentColorInt)
    val isCurrentLight = remember(currentColorInt) {
        ColorUtils.calculateLuminance(currentColorInt) > 0.45
    }
    val onCurrentColor = if (isCurrentLight) Color(0xFF0F1714) else Color.White
    val hexCode = remember(currentColorInt) {
        String.format("#%06X", 0xFFFFFF and currentColorInt)
    }

    var hexText by remember(hexCode) { mutableStateOf(hexCode) }

    LaunchedEffect(hexCode) {
        hexText = hexCode
    }

    val curatedSwatches = remember {
        AppThemeColor.entries.filter { it != AppThemeColor.CUSTOM }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = currentColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = currentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isZh) "主題調色盤" else "Theme Color Palette",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isZh) "精選金融色票或自訂全系統強調色" else "Curated Fintech swatches or custom HSV",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Curated Fintech Presets (ui-ux-pro-max)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isZh) "精選金融色票" else "Curated Fintech Palettes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        curatedSwatches.forEach { preset ->
                            val presetHex = String.format("#%06X", 0xFFFFFF and preset.primaryColorInt)
                            val isSelected = hexCode.equals(presetHex, ignoreCase = true)
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) preset.primaryColor.copy(alpha = 0.16f) else ext.cardElevated,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) preset.primaryColor else ext.cardBorder
                                ),
                                modifier = Modifier.clickable {
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(preset.primaryColorInt, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    brightness = hsv[2].coerceIn(0.15f, 1.0f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(preset.primaryColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isZh) preset.displayNameZh else preset.displayNameEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Circular HSV Color Wheel
                HsvColorWheel(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f),
                    hue = hue,
                    saturation = saturation,
                    brightness = brightness,
                    currentColor = currentColor,
                    onColorChanged = { newHue, newSat ->
                        hue = newHue
                        saturation = newSat
                    }
                )

                // Brightness Slider
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BrightnessMedium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isZh) "色彩明暗度" else "Brightness",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${(brightness * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = currentColor,
                            activeTrackColor = currentColor,
                            inactiveTrackColor = currentColor.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Current Color Preview & Hex Display
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(currentColor)
                                .border(2.dp, Color.White, CircleShape)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isZh) "即時預覽色碼" else "Live Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = hexCode,
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        OutlinedTextField(
                            value = hexText,
                            onValueChange = { input ->
                                hexText = input
                                try {
                                    val formatted = if (input.startsWith("#")) input else "#$input"
                                    if (formatted.length == 7) {
                                        val parsed = android.graphics.Color.parseColor(formatted)
                                        val hsv = FloatArray(3)
                                        android.graphics.Color.colorToHSV(parsed, hsv)
                                        hue = hsv[0]
                                        saturation = hsv[1]
                                        brightness = hsv[2].coerceIn(0.15f, 1.0f)
                                    }
                                } catch (_: Exception) {}
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.width(110.dp),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.bodySmall.tabular().copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        val c = android.graphics.Color.parseColor("#145338")
                        val hsv = FloatArray(3)
                        android.graphics.Color.colorToHSV(c, hsv)
                        hue = hsv[0]
                        saturation = hsv[1]
                        brightness = hsv[2].coerceIn(0.15f, 1.0f)
                        hexText = "#145338"
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isZh) "重設翡翠綠" else "Default", fontSize = 13.sp)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(if (isZh) "取消" else "Cancel", fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            onConfirmColor(hexCode)
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentColor,
                            contentColor = onCurrentColor
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isZh) "確認套用" else "Apply Color",
                            fontWeight = FontWeight.Bold,
                            color = onCurrentColor,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun HsvColorWheel(
    modifier: Modifier = Modifier,
    hue: Float,
    saturation: Float,
    brightness: Float,
    currentColor: Color,
    onColorChanged: (hue: Float, sat: Float) -> Unit
) {
    var wheelCenter by remember { mutableStateOf(Offset.Zero) }
    var wheelRadius by remember { mutableFloatStateOf(0f) }

    fun updateTouch(position: Offset) {
        if (wheelRadius <= 0f) return
        val dx = position.x - wheelCenter.x
        val dy = position.y - wheelCenter.y
        val dist = sqrt(dx * dx + dy * dy)
        val angleRad = atan2(dy.toDouble(), dx.toDouble())
        var deg = Math.toDegrees(angleRad).toFloat()
        if (deg < 0f) deg += 360f

        val newHue = (360f - deg) % 360f
        val sat = (dist / wheelRadius).coerceIn(0f, 1f)
        onColorChanged(newHue, sat)
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset -> updateTouch(offset) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateTouch(change.position)
                }
            }
    ) {
        val sizeMin = size.minDimension
        val radius = sizeMin / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        wheelCenter = center
        wheelRadius = radius

        val sweepBrush = Brush.sweepGradient(
            colors = listOf(
                Color(0xFFFF0000),
                Color(0xFFFF00FF),
                Color(0xFF0000FF),
                Color(0xFF00FFFF),
                Color(0xFF00FF00),
                Color(0xFFFFFF00),
                Color(0xFFFF0000)
            ),
            center = center
        )
        drawCircle(brush = sweepBrush, radius = radius, center = center)

        val radialBrush = Brush.radialGradient(
            colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
            center = center,
            radius = radius
        )
        drawCircle(brush = radialBrush, radius = radius, center = center)

        if (brightness < 1.0f) {
            drawCircle(
                color = Color.Black.copy(alpha = (1.0f - brightness).coerceIn(0f, 1f)),
                radius = radius,
                center = center
            )
        }

        drawCircle(
            color = Color.Black.copy(alpha = 0.15f),
            radius = radius,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
        )

        val currentAngle = (360f - hue) % 360f
        val currentRad = Math.toRadians(currentAngle.toDouble())
        val currentDist = saturation * radius
        val thumbX = center.x + (currentDist * cos(currentRad)).toFloat()
        val thumbY = center.y + (currentDist * sin(currentRad)).toFloat()
        val thumbCenter = Offset(thumbX, thumbY)

        drawCircle(
            color = Color.Black.copy(alpha = 0.4f),
            radius = 15.dp.toPx(),
            center = Offset(thumbX, thumbY + 1.5.dp.toPx())
        )
        drawCircle(color = Color.White, radius = 13.dp.toPx(), center = thumbCenter)
        drawCircle(color = currentColor, radius = 9.5.dp.toPx(), center = thumbCenter)
    }
}
