package com.dokansuite.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.SettingsRepository
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.viewmodel.SettingsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductUnitsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit
) {
    val customUnits by viewModel.customUnits.collectAsStateWithLifecycle()
    val unitUsageCounts by viewModel.unitUsageCounts.collectAsStateWithLifecycle()
    val unitError by viewModel.unitError.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var unitToEdit by remember { mutableStateOf<String?>(null) }
    var unitToDelete by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(customUnits) {
        viewModel.refreshUnitUsageCounts()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "পণ্যের এককসমূহ",
                onBackClick = onBackClick
            )
        },
        contentWindowInsets = WindowInsets(0)
    ) { paddingVals ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Default Units Section
            Text(
                text = "ডিফল্ট এককসমূহ:",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsRepository.DEFAULT_UNITS.forEach { unit ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Custom Units Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val customCountBn = BanglaUtils.toBanglaNumber(customUnits.size.toLong())
                Text(
                    text = "কাস্টম এককসমূহ (${customCountBn}টি):",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (customUnits.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "কোনো কাস্টম একক যোগ করা হয়নি।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    customUnits.forEach { unit ->
                        val usageCount = unitUsageCounts[unit] ?: 0
                        CustomUnitRow(
                            unit = unit,
                            usageCount = usageCount,
                            onEdit = { unitToEdit = unit },
                            onDelete = { unitToDelete = unit }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            thickness = 0.5.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // + নতুন একক Button at bottom
            AppPrimaryButton(
                text = "+ নতুন একক",
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Add Unit Dialog
    if (showAddDialog) {
        AddEditUnitDialog(
            title = "নতুন একক যোগ করুন",
            existingUnits = customUnits,
            onDismiss = { showAddDialog = false },
            onSave = { newUnit ->
                viewModel.addCustomUnit(newUnit) { success, _ ->
                    if (success) {
                        showAddDialog = false
                    }
                }
            }
        )
    }

    // Edit Unit Dialog
    unitToEdit?.let { oldUnit ->
        AddEditUnitDialog(
            title = "একক সম্পাদনা করুন",
            initialValue = oldUnit,
            existingUnits = customUnits,
            onDismiss = { unitToEdit = null },
            onSave = { newUnit ->
                viewModel.editCustomUnit(oldUnit, newUnit) { success, _ ->
                    if (success) {
                        unitToEdit = null
                    }
                }
            }
        )
    }

    // Delete Unit Confirmation
    unitToDelete?.let { unit ->
        AppConfirmDialog(
            onDismissRequest = { unitToDelete = null },
            title = "একক মুছে ফেলুন?",
            message = "আপনি কি নিশ্চিতভাবে '$unit' এককটি মুছে ফেলতে চান?",
            confirmText = "মুছে ফেলুন",
            dismissText = "বাতিল",
            isDanger = true,
            onConfirm = {
                viewModel.removeCustomUnit(unit)
                unitToDelete = null
            }
        )
    }

    // Unit Error Dialog (in use or validation error)
    unitError?.let { err ->
        AppDialog(
            onDismissRequest = { viewModel.dismissUnitError() },
            title = "মুছে ফেলা সম্ভব নয়",
            confirmText = "ঠিক আছে",
            dismissText = "",
            isConfirmDanger = true,
            onConfirm = { viewModel.dismissUnitError() }
        ) {
            Text(err, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun CustomUnitRow(
    unit: String,
    usageCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = unit,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (usageCount > 0) {
                val countBn = BanglaUtils.toBanglaNumber(usageCount.toLong())
                Text(
                    text = "${countBn}টি পণ্যে ব্যবহৃত",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "মেনু",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("সংশোধন") },
                    onClick = {
                        showMenu = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text("মুছুন", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        showMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
fun AddEditUnitDialog(
    title: String,
    initialValue: String = "",
    existingUnits: List<String>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var textValue by remember(initialValue) {
        mutableStateOf(TextFieldValue(initialValue, selection = TextRange(initialValue.length)))
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    AppDialog(
        onDismissRequest = onDismiss,
        title = title,
        confirmText = "Done",
        dismissText = "বাতিল",
        onConfirm = {
            val trimmed = textValue.text.trim()
            if (trimmed.isBlank()) {
                errorMessage = "এককের নাম খালি রাখা যাবে না"
            } else if (SettingsRepository.DEFAULT_UNITS.contains(trimmed) || (existingUnits.contains(trimmed) && trimmed != initialValue)) {
                errorMessage = "এই এককটি ইতিমধ্যে রয়েছে"
            } else {
                onSave(trimmed)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppTextFieldValue(
                value = textValue,
                onValueChange = {
                    textValue = it
                    errorMessage = null
                },
                label = "এককের নাম",
                singleLine = true,
                isError = errorMessage != null,
                errorMessage = errorMessage,
                modifier = Modifier.focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    val trimmed = textValue.text.trim()
                    if (trimmed.isBlank()) {
                        errorMessage = "এককের নাম খালি রাখা যাবে না"
                    } else if (SettingsRepository.DEFAULT_UNITS.contains(trimmed) || (existingUnits.contains(trimmed) && trimmed != initialValue)) {
                        errorMessage = "এই এককটি ইতিমধ্যে রয়েছে"
                    } else {
                        onSave(trimmed)
                    }
                })
            )
        }
    }
}
