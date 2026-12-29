package com.dokansuite.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.SettingsRepository
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.viewmodel.ExportState
import com.dokansuite.app.viewmodel.ImportState
import com.dokansuite.app.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToUnits: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val storeName by viewModel.storeName.collectAsStateWithLifecycle()
    val customUnits by viewModel.customUnits.collectAsStateWithLifecycle()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val dummyDataState by viewModel.dummyDataState.collectAsStateWithLifecycle()
    val hasDummyData by viewModel.hasDummyData.collectAsStateWithLifecycle()
    val dummyDataMessage by viewModel.dummyDataMessage.collectAsStateWithLifecycle()

    var showEditStoreDialog by remember { mutableStateOf(false) }
    var showAddDummyConfirmDialog by remember { mutableStateOf(false) }
    var showRemoveDummyConfirmDialog by remember { mutableStateOf(false) }
    var showNoDummyMessage by remember { mutableStateOf(false) }

    val currentDateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportData(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.prepareImport(uri)
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "সেটিংস",
                subtitle = "$storeName • দোকান সেটিংস",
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
            // 1. দোকান (Store)
            Text(
                text = "দোকান",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            AppCard {
                SettingsRow(
                    icon = Icons.Default.Store,
                    title = "দোকানের নাম",
                    subtitle = storeName,
                    onClick = { showEditStoreDialog = true }
                )
            }

            // 2. ডেটা (Data)
            Text(
                text = "ডেটা",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            AppCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsRow(
                        icon = Icons.Default.CloudDownload,
                        title = "ব্যাকআপ",
                        subtitle = if (lastBackupTime.isNotBlank()) "শেষ ব্যাকআপ: $lastBackupTime" else "আপনার ডেটা সুরক্ষিত রাখতে ব্যাকআপ নিন",
                        onClick = {
                            exportLauncher.launch("dokan_suite_backup_$currentDateStr.json")
                        }
                    )
                    SettingsRow(
                        icon = Icons.Default.CloudUpload,
                        title = "রিস্টোর",
                        subtitle = "আগের ব্যাকআপ থেকে ডেটা রিস্টোর করুন",
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "*/*"))
                        }
                    )
                }
            }

            // 3. পণ্যের একক (Product Units)
            Text(
                text = "পণ্যের একক",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            AppCard {
                SettingsRow(
                    icon = Icons.Default.Category,
                    title = "নিজস্ব একক",
                    subtitle = "কাস্টম একক: ${BanglaUtils.toBanglaNumber(customUnits.size.toLong())}টি (ডিফল্ট ও কাস্টম একক দেখুন)",
                    onClick = onNavigateToUnits
                )
            }

            // 4. ডিসপ্লে (Display / Dark Mode)
            Text(
                text = "ডিসপ্লে",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            AppCard {
                SettingsRow(
                    icon = Icons.Default.DarkMode,
                    title = "ডার্ক মোড",
                    subtitle = "রাতে ব্যবহারের জন্য গাঢ় রং",
                    onClick = { viewModel.setDarkMode(!darkMode) },
                    trailing = {
                        Switch(
                            checked = darkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) }
                        )
                    }
                )
            }

            // 5. অ্যাপ সম্পর্কে (About App)
            Text(
                text = "অ্যাপ সম্পর্কে",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            AppCard {
                SettingsRow(
                    icon = Icons.Default.Info,
                    title = "অ্যাপ সম্পর্কে",
                    subtitle = "অ্যাপ ভার্সন, ডেভেলপার ও অন্যান্য তথ্য",
                    onClick = onNavigateToAbout
                )
            }

            // 6. টেস্ট ডেটা (Test Data - Debug only)
            if (com.dokansuite.app.BuildConfig.DEBUG) {
                Text(
                    text = "টেস্ট ডেটা",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                AppCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SettingsRow(
                            icon = Icons.Default.Add,
                            title = "ডামি ডেটা যোগ করুন",
                            subtitle = "নমুনা ডেটা দিয়ে অ্যাপ টেস্ট করুন",
                            onClick = { showAddDummyConfirmDialog = true }
                        )
                        SettingsRow(
                            icon = Icons.Default.Delete,
                            title = "ডামি ডেটা মুছুন",
                            subtitle = "সকল ডামি রেকর্ড মুছুন",
                            titleColor = MaterialTheme.colorScheme.error,
                            iconTint = MaterialTheme.colorScheme.onErrorContainer,
                            iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                            onClick = {
                                if (hasDummyData) {
                                    showRemoveDummyConfirmDialog = true
                                } else {
                                    showNoDummyMessage = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Edit Store Name Dialog
    if (showEditStoreDialog) {
        var storeInput by remember(storeName) { mutableStateOf(TextFieldValue(storeName, selection = TextRange(storeName.length))) }
        var isError by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        rememberAutoShowKeyboard(focusRequester)
        AppDialog(
            onDismissRequest = { showEditStoreDialog = false },
            title = "দোকানের নাম পরিবর্তন",
            confirmText = "সংরক্ষণ করুন",
            dismissText = "বাতিল",
            onConfirm = {
                if (storeInput.text.isBlank()) {
                    isError = true
                } else {
                    viewModel.setStoreName(storeInput.text)
                    showEditStoreDialog = false
                }
            }
        ) {
            AppTextFieldValue(
                value = storeInput,
                onValueChange = {
                    storeInput = it
                    if (it.text.isNotBlank()) isError = false
                },
                label = "দোকানের নাম",
                singleLine = true,
                isError = isError,
                errorMessage = if (isError) "দোকানের নাম লিখুন" else null,
                modifier = Modifier.focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (storeInput.text.isBlank()) {
                            isError = true
                        } else {
                            viewModel.setStoreName(storeInput.text)
                            showEditStoreDialog = false
                        }
                    }
                )
            )
        }
    }

    // Export States
    when (val state = exportState) {
        is ExportState.Loading -> {
            AppDialog(onDismissRequest = { }, title = "অপেক্ষা করুন", confirmText = "", dismissText = "", onConfirm = { }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("ডেটা এক্সপোর্ট করা হচ্ছে...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is ExportState.Success -> {
            AppDialog(
                onDismissRequest = { viewModel.dismissExportState() },
                title = "সফল!",
                confirmText = "ঠিক আছে",
                dismissText = "",
                onConfirm = { viewModel.dismissExportState() }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("আপনার ব্যাকআপ ফাইলটি সফলভাবে তৈরি ও সংরক্ষিত হয়েছে।", style = MaterialTheme.typography.bodyMedium)
                    Text("• গ্রাহক: ${state.recordCounts.customersCount} জন", style = MaterialTheme.typography.bodySmall)
                    Text("• লেনদেন: ${state.recordCounts.transactionsCount} টি", style = MaterialTheme.typography.bodySmall)
                    Text("• পণ্য: ${state.recordCounts.productsCount} টি", style = MaterialTheme.typography.bodySmall)
                    Text("• বাজার লিস্ট: ${state.recordCounts.purchaseListsCount} টি", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        is ExportState.Error -> {
            AppDialog(
                onDismissRequest = { viewModel.dismissExportState() },
                title = "ত্রুটি!",
                confirmText = "ঠিক আছে",
                dismissText = "",
                isConfirmDanger = true,
                onConfirm = { viewModel.dismissExportState() }
            ) {
                Text(state.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
        ExportState.Idle -> {}
    }

    // Import States
    when (val state = importState) {
        is ImportState.Validating -> {
            AppDialog(onDismissRequest = { }, title = "অপেক্ষা করুন", confirmText = "", dismissText = "", onConfirm = { }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("ফাইল পরীক্ষা করা হচ্ছে...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is ImportState.Confirmation -> {
            val counts = state.backup.recordCounts
            AppDialog(
                onDismissRequest = { viewModel.dismissImportState() },
                title = "ডেটা রিস্টোর নিশ্চিতকরণ",
                confirmText = "হ্যাঁ, রিস্টোর করুন",
                dismissText = "বাতিল",
                isConfirmDanger = true,
                onConfirm = { viewModel.confirmImport() }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ফাইলে প্রাপ্ত তথ্যাদি:", style = MaterialTheme.typography.titleSmall)
                    Text("• এক্সপোর্টের তারিখ: ${state.backup.exportDateFormatted}", style = MaterialTheme.typography.bodySmall)
                    Text("• গ্রাহক: ${counts.customersCount} জন", style = MaterialTheme.typography.bodySmall)
                    Text("• লেনদেন: ${counts.transactionsCount} টি", style = MaterialTheme.typography.bodySmall)
                    Text("• পণ্য: ${counts.productsCount} টি", style = MaterialTheme.typography.bodySmall)
                    Text("• বাজার লিস্ট: ${counts.purchaseListsCount} টি", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "⚠️ সতর্কতা: রিস্টোর সম্পন্ন করলে অ্যাপের বর্তমান সকল ডেটা মুছে গিয়ে এই ফাইলের ডেটা দিয়ে প্রতিস্থাপন করা হবে। এই প্রক্রিয়াটির পর পূর্বের ডেটা আর ফেরত পাওয়া যাবে না।",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        is ImportState.Importing -> {
            AppDialog(onDismissRequest = { }, title = "অপেক্ষা করুন", confirmText = "", dismissText = "", onConfirm = { }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("ডেটা রিস্টোর করা হচ্ছে...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is ImportState.Success -> {
            AppDialog(
                onDismissRequest = { viewModel.dismissImportState() },
                title = "রিস্টোর সফল!",
                confirmText = "ঠিক আছে",
                dismissText = "",
                onConfirm = { viewModel.dismissImportState() }
            ) {
                Text("সকল ডেটা সফলভাবে রিস্টোর করা হয়েছে।", style = MaterialTheme.typography.bodyMedium)
            }
        }
        is ImportState.Error -> {
            AppDialog(
                onDismissRequest = { viewModel.dismissImportState() },
                title = "ত্রুটি!",
                confirmText = "ঠিক আছে",
                dismissText = "",
                isConfirmDanger = true,
                onConfirm = { viewModel.dismissImportState() }
            ) {
                Text(state.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
        ImportState.Idle -> {}
    }

    // Dummy Data Dialogs & Messages
    if (showAddDummyConfirmDialog) {
        AppConfirmDialog(
            onDismissRequest = { showAddDummyConfirmDialog = false },
            title = "৩ মাসের নমুনা ডেটা তৈরি করুন",
            message = "এটি গত ৩ মাসের (৯০ দিন) জন্য একটি ছোট মুদি দোকানের বাস্তবসম্মত বিক্রি, স্টক ক্রয়, খরচ, কাস্টমার বাকি ও ক্যাশ হিসাবের নমুনা ডেটা তৈরি করবে। আপনি কি নিশ্চিত?",
            confirmText = "হ্যাঁ, ডেটা তৈরি করুন",
            dismissText = "বাতিল",
            isDanger = false,
            onConfirm = {
                showAddDummyConfirmDialog = false
                viewModel.addDummyData()
            }
        )
    }

    when (val state = dummyDataState) {
        is com.dokansuite.app.viewmodel.DummyDataState.Generating -> {
            AppDialog(
                onDismissRequest = { },
                title = "অপেক্ষা করুন",
                confirmText = "",
                dismissText = "",
                onConfirm = { }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("৩ মাসের নমুনা ডেটা তৈরি করা হচ্ছে...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is com.dokansuite.app.viewmodel.DummyDataState.Success -> {
            val res = state.result
            AppDialog(
                onDismissRequest = { viewModel.dismissDummyDataState() },
                title = "নমুনা ডেটা তৈরি সফল!",
                confirmText = "ঠিক আছে",
                dismissText = "",
                onConfirm = { viewModel.dismissDummyDataState() }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("তৈরিকৃত ৩ মাসের হিসাবের বিবরণী:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("• আমার বিনিয়োগ: ${BanglaUtils.formatTaka(res.totalInvestment)}", style = MaterialTheme.typography.bodySmall)
                    Text("• মোট মাল কেনা: ${BanglaUtils.formatTaka(res.totalPurchases)}", style = MaterialTheme.typography.bodySmall)
                    Text("• মোট বিক্রি: ${BanglaUtils.formatTaka(res.totalSales)}", style = MaterialTheme.typography.bodySmall)
                    Text("• মোট তোলা: ${BanglaUtils.formatTaka(res.totalWithdrawals)}", style = MaterialTheme.typography.bodySmall)
                    Text("• হাতে নগদ: ${BanglaUtils.formatTaka(res.cashInHand)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("✅ ব্যবসার হিসাব স্ক্রিনের সাথে হিসাব যাচাই সফল!", color = Color(0xFF2E7D32), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        is com.dokansuite.app.viewmodel.DummyDataState.Error -> {
            AppDialog(
                onDismissRequest = { viewModel.dismissDummyDataState() },
                title = "সতর্কতা",
                confirmText = "ঠিক আছে",
                dismissText = "",
                isConfirmDanger = true,
                onConfirm = { viewModel.dismissDummyDataState() }
            ) {
                Text(state.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
        com.dokansuite.app.viewmodel.DummyDataState.Idle -> {}
    }

    if (showRemoveDummyConfirmDialog) {
        AppConfirmDialog(
            onDismissRequest = { showRemoveDummyConfirmDialog = false },
            title = "ডামি ডেটা মুছে ফেলার নিশ্চিতকরণ",
            message = "আপনি কি নিশ্চিত যে সকল টেস্ট/ডামি ডেটা মুছে ফেলতে চান? আপনার নিজস্ব আসল ডেটা মুছে যাবে না।",
            confirmText = "হ্যাঁ, মুছে ফেলুন",
            dismissText = "বাতিল",
            isDanger = true,
            onConfirm = {
                showRemoveDummyConfirmDialog = false
                viewModel.removeDummyData()
            }
        )
    }

    if (showNoDummyMessage) {
        AppDialog(
            onDismissRequest = { showNoDummyMessage = false },
            title = "তথ্য",
            confirmText = "ঠিক আছে",
            dismissText = "",
            onConfirm = { showNoDummyMessage = false }
        ) {
            Text("বর্তমানে কোনো ডামি ডেটা নেই।", style = MaterialTheme.typography.bodyMedium)
        }
    }

    dummyDataMessage?.let { msg ->
        AppDialog(
            onDismissRequest = { viewModel.dismissDummyDataMessage() },
            title = "তথ্য",
            confirmText = "ঠিক আছে",
            dismissText = "",
            onConfirm = { viewModel.dismissDummyDataMessage() }
        ) {
            Text(msg, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsIcon(
            icon = icon,
            tint = iconTint,
            containerColor = iconContainerColor
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor
                )
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun SettingsIcon(
    icon: ImageVector,
    tint: Color,
    containerColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = tint
            )
        }
    }
}
