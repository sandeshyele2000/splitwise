package com.spliteasy.designsystem.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SETheme
import java.util.Locale
import kotlin.math.roundToInt

/** Controlled opaque sRGB picker. Invalid/partial hex input stays local until valid. */
@Composable
fun SEColorPicker(
    color: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val initial = remember { FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) } }
    var hue by rememberSaveable { mutableFloatStateOf(initial[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(initial[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(initial[2]) }
    var hex by rememberSaveable { mutableStateOf(color.opaqueHex()) }
    fun currentColor() = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    // Retain the chosen hue at zero saturation/brightness; converting grey back to HSV loses it.
    LaunchedEffect(color) {
        if (currentColor().toArgb() != color.toArgb()) {
            val hsv = FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }
            hue = hsv[0]
            saturation = hsv[1]
            brightness = hsv[2]
        }
        hex = color.opaqueHex()
    }
    fun publish() {
        val selected = currentColor()
        hex = selected.opaqueHex()
        onColorChange(selected)
    }
    val previewDescription = stringResource(R.string.se_color_preview, color.opaqueHex())
    val valid = parseSEColorHex(hex) != null
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(SETheme.dimensions.touchTarget)
                    .background(color, SETheme.shapes.small)
                    .border(
                        SETheme.dimensions.border,
                        SETheme.colors.outlineVariant,
                        SETheme.shapes.small,
                    )
                    .semantics { contentDescription = previewDescription }
            )
            SETextField(
                hex,
                { value ->
                    hex = value
                    parseSEColorHex(value)?.let { selected ->
                        val hsv =
                            FloatArray(3).also { AndroidColor.colorToHSV(selected.toArgb(), it) }
                        hue = hsv[0]
                        saturation = hsv[1]
                        brightness = hsv[2]
                        onColorChange(selected)
                    }
                },
                modifier = Modifier.weight(1f),
                labelText = stringResource(R.string.se_color_hex),
                enabled = enabled,
                isError = !valid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                supportingText = { if (!valid) SEText(stringResource(R.string.se_color_invalid)) },
            )
        }
        ColorChannel(
            stringResource(R.string.se_color_hue),
            hue,
            0f..360f,
            stringResource(
                R.string.se_color_channel_value,
                stringResource(R.string.se_color_hue),
                hue.roundToInt(),
            ),
            enabled,
            {
                hue = it
                publish()
            },
            spectrum = true,
        )
        ColorChannel(
            stringResource(R.string.se_color_saturation),
            saturation,
            0f..1f,
            stringResource(
                R.string.se_color_percent_value,
                stringResource(R.string.se_color_saturation),
                (saturation * 100).roundToInt(),
            ),
            enabled,
            {
                saturation = it
                publish()
            },
        )
        ColorChannel(
            stringResource(R.string.se_color_brightness),
            brightness,
            0f..1f,
            stringResource(
                R.string.se_color_percent_value,
                stringResource(R.string.se_color_brightness),
                (brightness * 100).roundToInt(),
            ),
            enabled,
            {
                brightness = it
                publish()
            },
        )
    }
}

@Composable
private fun ColorChannel(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    description: String,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    spectrum: Boolean = false,
) {
    Column {
        SEText(description, style = SETheme.typography.labelMedium)
        if (spectrum) {
            val colors = remember {
                (0..6).map { Color(AndroidColor.HSVToColor(floatArrayOf(it * 60f, 1f, 1f))) }
            }
            Box(
                Modifier.fillMaxWidth()
                    .height(SETheme.dimensions.colorSpectrumHeight)
                    .background(Brush.horizontalGradient(colors), SETheme.shapes.extraSmall)
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            modifier =
                Modifier.fillMaxWidth().heightIn(min = SETheme.dimensions.touchTarget).semantics {
                    contentDescription = label
                },
        )
    }
}

internal fun Color.opaqueHex(): String = String.format(Locale.ROOT, "#%06X", toArgb() and 0xFFFFFF)

internal fun parseSEColorHex(value: String): Color? =
    value
        .takeIf { it.matches(Regex("#[0-9a-fA-F]{6}")) }
        ?.let { Color(AndroidColor.parseColor(it)) }
