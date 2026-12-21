package com.example.foodbill.core.designsystem.component

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.foodbill.core.designsystem.R
import com.example.foodbill.core.domain.model.DecimalInput

@Composable
fun DecimalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    clearable: Boolean = false,
) {
    var text by rememberSaveable { mutableStateOf(value) }
    var hasPendingEdit by rememberSaveable { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value, isFocused) {
        val matches = DecimalInput.parse(text) == DecimalInput.parse(value)
        when {
            !isFocused -> {
                text = value
                hasPendingEdit = false
            }
            matches -> hasPendingEdit = false
            !hasPendingEdit -> text = value
        }
    }

    fun edit(input: String) {
        text = input
        hasPendingEdit = true
        if (!input.endsWith('.') && !input.endsWith(',')) onValueChange(input)
    }

    OutlinedTextField(
        value = text,
        onValueChange = ::edit,
        modifier = modifier.onFocusChanged { state ->
            if (isFocused && !state.isFocused && hasPendingEdit) onValueChange(text)
            isFocused = state.isFocused
        },
        label = if (label != null) {
            { Text(label) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        trailingIcon = if (clearable && text.isNotEmpty()) {
            {
                IconButton(onClick = { edit("") }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.designsystem_clear))
                }
            }
        } else {
            null
        },
    )
}
