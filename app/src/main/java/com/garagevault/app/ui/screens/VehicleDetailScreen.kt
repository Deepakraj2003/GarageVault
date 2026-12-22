package com.garagevault.app.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.garagevault.app.data.files.FileActions
import com.garagevault.app.data.model.DocumentItem
import com.garagevault.app.data.model.RecurrenceType
import com.garagevault.app.data.model.Reminder
import com.garagevault.app.data.model.VehicleDetail
import com.garagevault.app.ui.GarageViewModel
import com.garagevault.app.ui.components.glassSurface
import com.garagevault.app.ui.components.vaultBackgroundBrush
import com.garagevault.app.ui.theme.AccentAmber
import com.garagevault.app.ui.theme.AccentGreen
import com.garagevault.app.ui.theme.AccentRed
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val DEFAULT_CATEGORIES = listOf("Insurance", "RC / Registration", "Service & Bills", "Photos")

private fun categoryColor(category: String): Color = when (category) {
    "Insurance" -> Color(0xFF1D41C9)
    "RC / Registration" -> AccentGreen
    "Service & Bills" -> AccentAmber
    "Photos" -> Color(0xFF7D8AA3)
    else -> Color(0xFF2457FF)
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
    }.getOrNull()
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(
    vehicleId: Long,
    initialTab: Int,
    viewModel: GarageViewModel,
    darkTheme: Boolean,
    onBack: () -> Unit
) {
    LaunchedEffect(vehicleId) { viewModel.selectVehicle(vehicleId) }

    val vehicles by viewModel.vehicles.collectAsState()
    val vehicle = vehicles.firstOrNull { it.id == vehicleId }
    val documents by viewModel.documentsForSelected.collectAsState()
    val reminders by viewModel.remindersForSelected.collectAsState()
    val details by viewModel.detailsForSelected.collectAsState()

    var tab by remember { mutableStateOf(initialTab) }
    var showAddDocument by remember { mutableStateOf(false) }
    var showAddReminder by remember { mutableStateOf(false) }
    var showAddDetail by remember { mutableStateOf(false) }
    var detailEditMode by remember { mutableStateOf(false) }
    var editingDetail by remember { mutableStateOf<VehicleDetail?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDeleteVehicleConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(tab) { if (tab != 2) detailEditMode = false }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vaultBackgroundBrush(darkTheme))
    ) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(vehicle?.name ?: "Vehicle") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (tab == 2 && details.isNotEmpty()) {
                        TextButton(onClick = { detailEditMode = !detailEditMode }) {
                            Icon(
                                if (detailEditMode) Icons.Filled.Check else Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (detailEditMode) "Done" else "Edit")
                        }
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Delete vehicle") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = AccentRed)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showDeleteVehicleConfirm = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                when (tab) {
                    0 -> showAddDocument = true
                    1 -> showAddReminder = true
                    else -> showAddDetail = true
                }
            }) { Icon(Icons.Filled.Add, contentDescription = "Add") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Documents") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Reminders") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Details") })
            }

            when (tab) {
                0 -> DocumentsTab(documents, viewModel, darkTheme)
                1 -> RemindersTab(reminders, viewModel, darkTheme)
                else -> DetailsTab(
                    details = details,
                    darkTheme = darkTheme,
                    editMode = detailEditMode,
                    onEditRequest = { editingDetail = it },
                    onDeleteRequest = { viewModel.deleteDetail(it) }
                )
            }
        }
    }
    }

    if (showAddDocument) {
        AddDocumentDialog(
            existingCategories = documents.map { it.category }.distinct(),
            onDismiss = { showAddDocument = false },
            onSave = { category, title, uri, fileName ->
                viewModel.addDocument(vehicleId, category, title, uri, fileName)
                showAddDocument = false
            }
        )
    }
    if (showAddReminder) {
        AddReminderDialog(
            onDismiss = { showAddReminder = false },
            onSave = { title, notes, dueDate, recurrence, customDays ->
                viewModel.saveReminder(
                    Reminder(
                        vehicleId = vehicleId, title = title, notes = notes,
                        dueDate = dueDate, recurrence = recurrence, customDays = customDays
                    )
                )
                showAddReminder = false
            }
        )
    }
    if (showAddDetail) {
        DetailFormDialog(
            title = "Add detail",
            onDismiss = { showAddDetail = false },
            onSave = { label, value ->
                viewModel.saveDetail(VehicleDetail(vehicleId = vehicleId, label = label, value = value))
                showAddDetail = false
            }
        )
    }
    editingDetail?.let { detail ->
        DetailFormDialog(
            title = "Edit detail",
            initialLabel = detail.label,
            initialValue = detail.value,
            confirmText = "Update",
            onDismiss = { editingDetail = null },
            onSave = { label, value ->
                viewModel.saveDetail(detail.copy(label = label, value = value))
                editingDetail = null
            }
        )
    }
    if (showDeleteVehicleConfirm && vehicle != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteVehicleConfirm = false },
            title = { Text("Delete ${vehicle.name}?") },
            text = {
                Text(
                    "This permanently deletes this vehicle along with all its documents, " +
                        "photos, reminders and custom details. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteVehicle(vehicle)
                    showDeleteVehicleConfirm = false
                    onBack()
                }) { Text("Delete", color = AccentRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteVehicleConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DocumentsTab(documents: List<DocumentItem>, viewModel: GarageViewModel, darkTheme: Boolean) {
    val grouped = documents.groupBy { it.category }
    val orderedCategories = remember(grouped.keys) {
        grouped.keys.sortedBy { cat ->
            when (cat) {
                "Photos" -> 2
                "Service & Bills" -> 1
                else -> 0
            }
        }
    }
    var collapsedCategories by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (documents.isEmpty()) {
            item { Text("No documents yet. Tap + to add a bill, insurance paper or photo.") }
        }
        orderedCategories.forEach { category ->
            val items = grouped.getValue(category)
            val isCollapsed = category in collapsedCategories
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clickable {
                            collapsedCategories = if (isCollapsed) {
                                collapsedCategories - category
                            } else {
                                collapsedCategories + category
                            }
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(categoryColor(category))
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(category, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "(${items.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF8792A6)
                        )
                    }
                    Icon(
                        if (isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                        contentDescription = if (isCollapsed) "Expand" else "Collapse",
                        tint = Color(0xFF8792A6)
                    )
                }
            }
            if (!isCollapsed) {
                items(items) { doc ->
                    DocumentRow(doc, viewModel, darkTheme)
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun DocumentRow(doc: DocumentItem, viewModel: GarageViewModel, darkTheme: Boolean) {
    val context = LocalContext.current
    val versions by viewModel.versionsFlow(doc.id).collectAsState(initial = emptyList())
    val latest = versions.firstOrNull()
    var showVersions by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val color = categoryColor(doc.category)
    val addVersionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: latest?.fileName ?: doc.title
            viewModel.addVersion(doc.vehicleId, doc.id, uri, name)
        }
    }

    Box(modifier = Modifier.fillMaxWidth().glassSurface(darkTheme, RoundedCornerShape(16.dp))) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                val latestFile = latest?.let { File(it.filePath) }
                if (latest != null && latestFile != null && latestFile.exists() && latest.mimeType.startsWith("image/")) {
                    AsyncImage(
                        model = latestFile,
                        contentDescription = doc.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = color)
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
                Text("${versions.size} version(s)", style = MaterialTheme.typography.bodyMedium, fontSize = 11.sp)
            }
            IconButton(
                onClick = {
                    latest?.let { FileActions.viewFile(context, File(it.filePath), it.mimeType) }
                },
                enabled = latest != null
            ) {
                Icon(Icons.Filled.Visibility, contentDescription = "View", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = {
                    latest?.let { FileActions.downloadToDevice(context, File(it.filePath), it.fileName, it.mimeType) }
                },
                enabled = latest != null
            ) {
                Icon(Icons.Filled.Download, contentDescription = "Download", tint = MaterialTheme.colorScheme.primary)
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Version history") },
                        leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) },
                        onClick = { showMenu = false; showVersions = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Add new version") },
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        onClick = { showMenu = false; addVersionLauncher.launch("*/*") }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = AccentRed) },
                        onClick = { showMenu = false; viewModel.deleteDocument(doc) }
                    )
                }
            }
        }
    }

    if (showVersions) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showVersions = false },
            title = { Text("${doc.title} — versions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    versions.forEach { v ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("v${v.versionNumber} · ${v.fileName}", style = MaterialTheme.typography.bodyMedium)
                                Text("${v.sizeBytes / 1024} KB", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = { FileActions.viewFile(context, File(v.filePath), v.mimeType) }) {
                                Icon(Icons.Filled.Visibility, contentDescription = "View")
                            }
                            IconButton(onClick = { FileActions.downloadToDevice(context, File(v.filePath), v.fileName, v.mimeType) }) {
                                Icon(Icons.Filled.Download, contentDescription = "Download")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVersions = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun RemindersTab(reminders: List<Reminder>, viewModel: GarageViewModel, darkTheme: Boolean) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (reminders.isEmpty()) {
            item { Text("No reminders yet. Tap + to add a renewal or bill reminder.") }
        }
        items(reminders) { reminder ->
            val daysUntil = (reminder.dueDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)
            val urgencyColor = when {
                daysUntil < 0 -> AccentRed
                daysUntil <= 14 -> AccentAmber
                else -> Color(0xFF2457FF)
            }
            Box(modifier = Modifier.fillMaxWidth().glassSurface(darkTheme, RoundedCornerShape(16.dp))) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(urgencyColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(reminder.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${dateFormat.format(Date(reminder.dueDate))}" +
                                if (daysUntil < 0) "  ·  overdue" else "  ·  in ${daysUntil}d",
                            style = MaterialTheme.typography.bodyMedium,
                            color = urgencyColor
                        )
                        if (reminder.notes.isNotBlank()) {
                            Text(reminder.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    TextButton(onClick = { viewModel.markReminderDone(reminder) }) { Text("Done") }
                    IconButton(onClick = { viewModel.deleteReminder(reminder) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun DetailsTab(
    details: List<VehicleDetail>,
    darkTheme: Boolean,
    editMode: Boolean,
    onEditRequest: (VehicleDetail) -> Unit,
    onDeleteRequest: (VehicleDetail) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        if (details.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().glassSurface(darkTheme, RoundedCornerShape(20.dp))
                    .padding(24.dp)
            ) {
                Column {
                    Text("No custom details yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.size(4.dp))
                    Text(
                        "Tap + to add engine number, chassis number, insurer, fuel type and more.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${details.size} detail${if (details.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF7D8AA3)
                )
                if (editMode) {
                    Text(
                        "Tap a row to edit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().glassSurface(darkTheme, RoundedCornerShape(18.dp))) {
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    details.forEachIndexed { index, detail ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (editMode) Modifier.clickable { onEditRequest(detail) } else Modifier)
                                .padding(vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                detail.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF8792A6),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                detail.value,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(detail.value))
                                    Toast.makeText(context, "Copied ${detail.label}", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = "Copy ${detail.label}",
                                    tint = Color(0xFF8792A6),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (editMode) {
                                IconButton(onClick = { onDeleteRequest(detail) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete",
                                        tint = AccentRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (index != details.lastIndex) {
                            HorizontalDivider(
                                color = if (darkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(80.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDocumentDialog(
    existingCategories: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (String, String, Uri, String) -> Unit
) {
    val baseCategories = remember(existingCategories) { (DEFAULT_CATEGORIES + existingCategories).distinct() }
    var category by remember { mutableStateOf(baseCategories.first()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var addingNewCategory by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedName by remember { mutableStateOf("") }
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        pickedUri = uri
        pickedName = uri?.let { queryDisplayName(context, it) } ?: uri?.lastPathSegment ?: ""
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add document") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("Title") }, modifier = Modifier.fillMaxWidth()
                )
                if (addingNewCategory) {
                    androidx.compose.material3.OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("New category name") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = {
                                addingNewCategory = false
                                if (category.isBlank()) category = baseCategories.first()
                            }) {
                                Icon(Icons.Filled.Check, contentDescription = "Done")
                            }
                        }
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = it }
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        DropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            baseCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        category = cat
                                        categoryExpanded = false
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("New category\u2026") },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                onClick = {
                                    categoryExpanded = false
                                    addingNewCategory = true
                                    category = ""
                                }
                            )
                        }
                    }
                }
                TextButton(onClick = { launcher.launch("*/*") }) {
                    Text(if (pickedUri == null) "Choose file" else "Selected: $pickedName")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val uri = pickedUri
                    if (title.isNotBlank() && category.isNotBlank() && uri != null) {
                        onSave(category, title, uri, pickedName.ifBlank { title })
                    }
                },
                enabled = title.isNotBlank() && category.isNotBlank() && pickedUri != null
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Long, RecurrenceType, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val defaultDueMillis = remember { Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 30) }.timeInMillis }
    var dueDateMillis by remember { mutableStateOf(defaultDueMillis) }
    var showDatePicker by remember { mutableStateOf(false) }
    var recurrence by remember { mutableStateOf(RecurrenceType.NONE) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("Title (e.g. Insurance renewal)") }, modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text("Notes") }, modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = dateFormat.format(Date(dueDateMillis)),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Remind me on") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick date")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }
                )
                Text("Repeat", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RecurrenceType.entries.forEach { r ->
                        TextButton(onClick = { recurrence = r }) {
                            Text(if (r == recurrence) "[${r.name}]" else r.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, notes, dueDateMillis, recurrence, 30)
                    }
                },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { dueDateMillis = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DetailFormDialog(
    title: String,
    initialLabel: String = "",
    initialValue: String = "",
    confirmText: String = "Save",
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var label by remember { mutableStateOf(initialLabel) }
    var value by remember { mutableStateOf(initialValue) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = label, onValueChange = { label = it },
                    label = { Text("Label (e.g. Engine number)") }, modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = value, onValueChange = { value = it },
                    label = { Text("Value") }, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (label.isNotBlank()) onSave(label, value) },
                enabled = label.isNotBlank()
            ) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
