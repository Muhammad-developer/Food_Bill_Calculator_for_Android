package com.example.foodbill.feature.bill.tab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.AccentTextButton
import com.example.foodbill.core.designsystem.component.Avatar
import com.example.foodbill.core.designsystem.component.AvatarSize
import com.example.foodbill.core.designsystem.component.BouncyOutlinedButton
import com.example.foodbill.core.designsystem.component.ButtonIconLabel
import com.example.foodbill.core.designsystem.component.EmptyState
import com.example.foodbill.core.designsystem.component.GlassTextField
import com.example.foodbill.core.designsystem.component.pressable
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.BillUiState
import com.example.foodbill.feature.bill.R

private val CellWidth = 72.dp
private const val SELECTED_SCALE = 1.06f

@Composable
internal fun PeopleTab(
    state: BillUiState,
    onAction: (BillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val people = state.people
    val participants = state.bill.participants
    val selectedIds = remember(participants) { participants.mapTo(HashSet()) { it.id } }
    val query = input.trim()
    val visible = remember(people, query) { people.filter { it.name.contains(query, ignoreCase = true) } }
    val submit = {
        if (query.isNotEmpty()) {
            onAction(BillAction.AddPerson(query))
            input = ""
        }
    }

    TabList(modifier) {
        item(key = "input") {
            GlassTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = stringResource(R.string.bill_people_new),
                modifier = Modifier.focusRequester(focusRequester),
                leadingIcon = Icons.Default.PersonAdd,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
        }
        item(key = "grid") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                maxItemsInEachRow = 4,
            ) {
                visible.forEach { person ->
                    PersonCell(
                        person = person,
                        selected = person.id in selectedIds,
                        onClick = { onAction(BillAction.ToggleParticipant(person.id)) },
                    )
                }
                NewPersonCell(
                    label = if (query.isEmpty()) stringResource(R.string.bill_people_add) else query,
                    onClick = { if (query.isEmpty()) focusRequester.requestFocus() else submit() },
                )
            }
        }
        if (visible.isEmpty() && query.isNotEmpty()) {
            item(key = "nothing-found") {
                EmptyState(icon = Icons.Default.PersonSearch, text = stringResource(R.string.bill_people_nothing_found))
            }
        }
        item(key = "actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                BouncyOutlinedButton(
                    onClick = { onAction(BillAction.SelectAllParticipants) },
                    enabled = people.isNotEmpty() && participants.size < people.size,
                ) {
                    ButtonIconLabel(Icons.Default.DoneAll, stringResource(R.string.bill_people_select_all))
                }
                AccentTextButton(
                    text = stringResource(R.string.bill_people_clear),
                    icon = Icons.Default.Clear,
                    onClick = { onAction(BillAction.ClearParticipants) },
                    enabled = participants.isNotEmpty(),
                )
            }
        }
    }
}

@Composable
private fun PersonCell(person: Person, selected: Boolean, onClick: () -> Unit) {
    val colors = FoodBillTheme.colors
    val scale by animateFloatAsState(if (selected) SELECTED_SCALE else 1f, Motion.avatarBump, label = "avatarScale")
    Column(
        modifier = Modifier
            .width(CellWidth)
            .pressable(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        ) {
            Avatar(name = person.name, size = AvatarSize.Large, highlighted = selected)
            AnimatedVisibility(
                visible = selected,
                modifier = Modifier.align(Alignment.BottomEnd),
                enter = scaleIn(Motion.avatarBump),
                exit = scaleOut(Motion.fade),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(MaterialTheme.colorScheme.background, CircleShape)
                        .border(BorderStroke(2.dp, MaterialTheme.colorScheme.background), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Text(
            text = person.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onHero else colors.muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NewPersonCell(label: String, onClick: () -> Unit) {
    val colors = FoodBillTheme.colors
    Column(
        modifier = Modifier
            .width(CellWidth)
            .pressable(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(AvatarSize.Large.dimension)
                .border(1.dp, colors.muted.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = colors.muted)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
