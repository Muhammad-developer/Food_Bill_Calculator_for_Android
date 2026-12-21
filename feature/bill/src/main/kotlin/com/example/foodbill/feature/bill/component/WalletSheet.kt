package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.BouncyButton
import com.example.foodbill.core.designsystem.component.ButtonIconLabel
import com.example.foodbill.core.designsystem.component.GlassTextField
import com.example.foodbill.core.designsystem.component.SectionLabel
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.pressable
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.wallet.Wallet
import com.example.foodbill.core.domain.wallet.WalletParser
import com.example.foodbill.core.domain.wallet.WalletProvider
import com.example.foodbill.feature.bill.R

private val OptionShape = RoundedCornerShape(20.dp)
private const val OTHER_BANK = -1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WalletSheet(wallet: Wallet?, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val featured = WalletProvider.featured
    val initialIndex = when {
        wallet == null -> 0
        wallet.provider in featured -> featured.indexOf(wallet.provider)
        else -> OTHER_BANK
    }
    var selected by rememberSaveable { mutableIntStateOf(initialIndex) }
    var otherBank by rememberSaveable {
        mutableStateOf(if (initialIndex == OTHER_BANK) wallet?.title.orEmpty() else "")
    }
    var number by rememberSaveable { mutableStateOf(wallet?.number.orEmpty()) }
    val bankLabel = if (selected == OTHER_BANK) otherBank.trim().ifEmpty { null } else featured[selected].title
    val parsed = WalletParser.parse(listOfNotNull(bankLabel, number).joinToString(" "))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionLabel(stringResource(R.string.bill_wallet_overline))
            Text(
                text = stringResource(R.string.bill_wallet_sheet_title),
                style = MaterialTheme.typography.headlineMedium,
                color = FoodBillTheme.colors.onHero,
            )
            SectionLabel(stringResource(R.string.bill_wallet_bank), Modifier.padding(top = 8.dp))
            featured.forEachIndexed { index, provider ->
                BankOption(
                    badge = provider.shortLabel,
                    title = provider.title,
                    selected = selected == index,
                    onClick = { selected = index },
                )
            }
            BankOption(
                badge = "+",
                title = stringResource(R.string.bill_wallet_other_bank),
                selected = selected == OTHER_BANK,
                onClick = { selected = OTHER_BANK },
            )
            AnimatedVisibility(
                visible = selected == OTHER_BANK,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                GlassTextField(
                    value = otherBank,
                    onValueChange = { otherBank = it },
                    placeholder = stringResource(R.string.bill_wallet_other_bank_name),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            SectionLabel(stringResource(R.string.bill_wallet_number), Modifier.padding(top = 8.dp))
            GlassTextField(
                value = number,
                onValueChange = { number = it },
                placeholder = stringResource(R.string.bill_wallet_input_placeholder),
                leadingIcon = Icons.Default.AccountBalanceWallet,
                isError = number.isNotBlank() && parsed == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            )
            val invalid = number.isNotBlank() && parsed == null
            Text(
                text = stringResource(if (invalid) R.string.bill_wallet_invalid else R.string.bill_wallet_number_hint),
                style = MaterialTheme.typography.bodySmall,
                color = if (invalid) FoodBillTheme.colors.danger else FoodBillTheme.colors.muted,
            )
            AnimatedVisibility(
                visible = parsed != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.bill_wallet_preview), Modifier.padding(top = 8.dp))
                    parsed?.let { WalletRow(wallet = it, onCopy = {}) }
                }
            }
            BouncyButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                enabled = parsed != null,
                onClick = { parsed?.let { onSave(it.toInput()) } },
            ) {
                ButtonIconLabel(Icons.Default.Check, stringResource(R.string.bill_save))
            }
            if (wallet != null) {
                TextButton(modifier = Modifier.fillMaxWidth(), onClick = { onSave("") }) {
                    Text(stringResource(R.string.bill_wallet_remove), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BankOption(badge: String, title: String, selected: Boolean, onClick: () -> Unit) {
    val colors = FoodBillTheme.colors
    val border by animateColorAsState(if (selected) colors.accent else colors.stroke, label = "bankBorder")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(OptionShape, strong = selected, borderColor = border)
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BankBadge(badge)
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onHero,
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .then(
                    if (selected) {
                        Modifier.background(FoodBillTheme.brushes.aurora, CircleShape)
                    } else {
                        Modifier.border(1.5.dp, colors.muted, CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
