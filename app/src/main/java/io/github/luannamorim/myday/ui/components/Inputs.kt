package io.github.luannamorim.myday.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme

@Composable
fun MyDayTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    imeAction: ImeAction = ImeAction.Default,
    textStyle: TextStyle = MyDayTheme.type.body,
    suffix: String? = null,
    enabled: Boolean = true,
) {
    val c = MyDayTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = c.textTertiary) } },
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        textStyle = textStyle,
        suffix = suffix?.let { { Text(it, color = c.textSecondary) } },
        shape = MyDayShapes.small,
        keyboardOptions = KeyboardOptions(capitalization = capitalization, keyboardType = keyboardType, imeAction = imeAction),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.textPrimary,
            unfocusedBorderColor = c.outline,
            focusedLabelColor = c.textPrimary,
            unfocusedLabelColor = c.textSecondary,
            cursorColor = c.accent,
            focusedContainerColor = c.surface,
            unfocusedContainerColor = c.surface,
            errorBorderColor = c.danger,
            errorLabelColor = c.danger,
            errorSupportingTextColor = c.danger,
            // Locked fields stay readable: same text and surface, only the border and label calm down.
            disabledTextColor = c.textPrimary,
            disabledContainerColor = c.surface,
            disabledBorderColor = c.outline,
            disabledLabelColor = c.textSecondary,
            disabledSupportingTextColor = c.textTertiary,
        ),
    )
}
