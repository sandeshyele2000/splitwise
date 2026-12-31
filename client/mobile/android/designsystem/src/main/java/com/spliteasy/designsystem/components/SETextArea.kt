package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SETheme

/** Multiline text with a Unicode code-point counter matching server-side character limits. */
@Composable
fun SETextArea(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxCharacters: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
) {
    require(maxCharacters > 0)
    val count = value.codePointCount(0, value.length)
    val invalid = isError || count > maxCharacters
    SETextField(
        value,
        onValueChange,
        modifier = modifier,
        labelText = label,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = false,
        minLines = SETheme.appearance.textAreaMinLines,
        maxLines = SETheme.appearance.textAreaMaxLines,
        isError = invalid,
        supportingText = {
            SEText(
                stringResource(R.string.se_character_count, count, maxCharacters),
                modifier = Modifier.fillMaxWidth(),
                style = SETheme.typography.bodySmall,
                color = if (invalid) SETheme.colors.error else SETheme.colors.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        },
    )
}
