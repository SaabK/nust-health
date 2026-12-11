package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.ui.components.CenteredScrollColumn
import pk.edu.nust.nusthealth.viewmodel.DisplayNameViewModel
import pk.edu.nust.nusthealth.viewmodel.NUST_DEPARTMENTS

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayNameScreen(
    onSaved: () -> Unit,
    viewModel: DisplayNameViewModel = viewModel()
) {
    var departmentMenuExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    fun save() {
        focusManager.clearFocus()
        viewModel.onSaveClicked(onSuccess = onSaved)
    }

    // Scrolls when the keyboard is open, so no field or the Continue button is ever hidden.
    CenteredScrollColumn {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Set Up Your Profile",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Your name shows on the leaderboard. Height and weight are only used to estimate distance and calories.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = viewModel.name,
            onValueChange = viewModel::onNameChanged,
            label = { Text("Display name") },
            placeholder = { Text("e.g. Ali K.") },
            singleLine = true,
            isError = viewModel.errorMessage != null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        ExposedDropdownMenuBox(
            expanded = departmentMenuExpanded,
            onExpandedChange = { departmentMenuExpanded = it }
        ) {
            OutlinedTextField(
                value = viewModel.department,
                onValueChange = {},
                readOnly = true,
                label = { Text("Department") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = departmentMenuExpanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = departmentMenuExpanded,
                onDismissRequest = { departmentMenuExpanded = false }
            ) {
                NUST_DEPARTMENTS.forEach { dept ->
                    DropdownMenuItem(
                        text = { Text(dept) },
                        onClick = {
                            viewModel.onDepartmentSelected(dept)
                            departmentMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = viewModel.heightText,
                onValueChange = viewModel::onHeightChanged,
                label = { Text("Height") },
                placeholder = { Text("170") },
                suffix = { Text("cm") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = viewModel.weightText,
                onValueChange = viewModel::onWeightChanged,
                label = { Text("Weight") },
                placeholder = { Text("65") },
                suffix = { Text("kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier.weight(1f)
            )
        }

        if (viewModel.errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = viewModel.errorMessage ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { save() },
            enabled = !viewModel.isSaving,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (viewModel.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Continue", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}