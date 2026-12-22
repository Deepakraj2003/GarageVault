package com.garagevault.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.garagevault.app.data.model.Vehicle
import com.garagevault.app.ui.GarageViewModel
import com.garagevault.app.ui.components.GlassCircleIconButton
import com.garagevault.app.ui.components.LogoGradientBox
import com.garagevault.app.ui.components.glassSurface
import com.garagevault.app.ui.components.vaultBackgroundBrush
import com.garagevault.app.ui.theme.AccentAmber
import com.garagevault.app.ui.theme.OverdueBg
import com.garagevault.app.ui.theme.OverdueBorder
import com.garagevault.app.ui.theme.OverdueText
import com.garagevault.app.ui.theme.PlateBg
import com.garagevault.app.ui.theme.PlateBorder
import java.io.File

private data class QuickAction(val label: String, val tab: Int, val icon: @Composable () -> Unit)

@Composable
fun HomeScreen(
    viewModel: GarageViewModel,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenVehicle: (Long, Int) -> Unit,
    onOpenBackup: () -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsState()
    val reminders by viewModel.allReminders.collectAsState()
    var showAddVehicle by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredVehicles = remember(vehicles, searchQuery) {
        if (searchQuery.isBlank()) vehicles
        else vehicles.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.plateNumber.contains(searchQuery, ignoreCase = true)
        }
    }

    val pagerState = rememberPagerState(pageCount = { vehicles.size })
    val hero = vehicles.getOrNull(pagerState.currentPage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(vaultBackgroundBrush(darkTheme))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showAddVehicle = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add vehicle") }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HomeHeader(
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it }
                    )
                }

                if (vehicles.isNotEmpty()) {
                    item {
                        Column {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxWidth()
                            ) { page ->
                                val pageVehicle = vehicles[page]
                                val pageReminder = remember(reminders, pageVehicle) {
                                    val now = System.currentTimeMillis()
                                    reminders.filter {
                                        it.vehicleId == pageVehicle.id && !it.isDone && it.dueDate >= now
                                    }.minByOrNull { it.dueDate }
                                }
                                HeroCard(
                                    vehicle = pageVehicle,
                                    reminderTitle = pageReminder?.title,
                                    daysUntil = pageReminder?.let { daysUntil(it.dueDate) },
                                    onClick = { onOpenVehicle(pageVehicle.id, 0) }
                                )
                            }
                            if (vehicles.size > 1) {
                                Spacer(Modifier.size(8.dp))
                                PagerDots(count = vehicles.size, currentPage = pagerState.currentPage)
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Quick actions",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                item {
                    QuickActionsRow(
                        darkTheme = darkTheme,
                        hasVehicle = hero != null,
                        onDocuments = { hero?.let { onOpenVehicle(it.id, 0) } },
                        onReminders = { hero?.let { onOpenVehicle(it.id, 1) } },
                        onDetails = { hero?.let { onOpenVehicle(it.id, 2) } },
                        onBackup = onOpenBackup
                    )
                }

                item {
                    Text(
                        "Your vehicles",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (filteredVehicles.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(darkTheme, RoundedCornerShape(20.dp))
                                .padding(24.dp)
                        ) {
                            Column {
                                Text("No vehicles yet", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    "Add your first vehicle to start storing documents, photos and reminders.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                items(filteredVehicles) { vehicle ->
                    VehicleGlassCard(
                        vehicle = vehicle,
                        darkTheme = darkTheme,
                        viewModel = viewModel,
                        onClick = { onOpenVehicle(vehicle.id, 0) }
                    )
                }

                item { Spacer(Modifier.size(90.dp)) }
            }
        }
    }

    if (showAddVehicle) {
        AddVehicleDialog(
            onDismiss = { showAddVehicle = false },
            onSave = { name, plate, make, model, year, photoUri ->
                viewModel.saveVehicle(
                    Vehicle(name = name, plateNumber = plate, make = make, model = model, year = year),
                    photoUri
                )
                showAddVehicle = false
            }
        )
    }
}

@Composable
private fun HomeHeader(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit
) {
    var searchOpen by remember { mutableStateOf(false) }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoGradientBox(modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.size(10.dp))
                Text(
                    "Garage Vault",
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 19.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                GlassCircleIconButton(
                    modifier = Modifier.size(37.dp),
                    darkTheme = darkTheme,
                    onClick = { searchOpen = !searchOpen }
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "Search",
                        modifier = Modifier.size(16.dp)
                    )
                }
                GlassCircleIconButton(
                    modifier = Modifier.size(37.dp),
                    darkTheme = darkTheme,
                    onClick = onToggleTheme
                ) {
                    Icon(
                        if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = "Toggle theme",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search vehicles or plate") },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                singleLine = true
            )
        }
    }
}

@Composable
private fun HeroCard(
    vehicle: Vehicle,
    reminderTitle: String?,
    daysUntil: Long?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        if (vehicle.photoPath != null && File(vehicle.photoPath).exists()) {
            AsyncImage(
                model = File(vehicle.photoPath),
                contentDescription = vehicle.name,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(Brush.linearGradient(listOf(Color(0xFFDBE6FB), Color(0xFFEEF3FC)))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Add a cover photo of ${vehicle.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF7D8AA3)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xC70A101E)),
                        startY = 0.35f
                    )
                )
        )
        if (daysUntil != null && reminderTitle != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(AccentAmber.copy(alpha = 0.92f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Warning, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.size(5.dp))
                Text(
                    "$reminderTitle in ${daysUntil}d",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    vehicle.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 19.sp
                )
                val subtitle = listOf(vehicle.make, vehicle.model).filter { it.isNotBlank() }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = Color(0xFFDBE3F2), fontSize = 11.sp)
                }
            }
            if (vehicle.plateNumber.isNotBlank()) {
                PlateBadge(vehicle.plateNumber)
            }
        }
    }
}

@Composable
private fun PagerDots(count: Int, currentPage: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (index == currentPage) 7.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (index == currentPage) MaterialTheme.colorScheme.primary
                        else Color(0xFFC3CCDC)
                    )
            )
        }
    }
}

@Composable
private fun PlateBadge(plate: String) {
    Text(
        plate,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(PlateBg)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        color = PlateBorder,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        fontSize = 11.5.sp
    )
}

@Composable
private fun QuickActionsRow(
    darkTheme: Boolean,
    hasVehicle: Boolean,
    onDocuments: () -> Unit,
    onReminders: () -> Unit,
    onDetails: () -> Unit,
    onBackup: () -> Unit
) {
    val actions = listOf(
        Triple("Documents", Icons.Filled.Description, onDocuments),
        Triple("Reminders", Icons.Filled.NotificationsActive, onReminders),
        Triple("Details", Icons.Filled.History, onDetails),
        Triple("Backup", Icons.Filled.CloudUpload, onBackup)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        actions.forEach { (label, icon, action) ->
            val enabled = label == "Backup" || hasVehicle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(enabled = enabled) { action() }
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .glassSurface(darkTheme, RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (enabled) MaterialTheme.colorScheme.primary else Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.size(6.dp))
                Text(label, fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun VehicleGlassCard(
    vehicle: Vehicle,
    darkTheme: Boolean,
    viewModel: GarageViewModel,
    onClick: () -> Unit
) {
    val documents by viewModel.documentsFlow(vehicle.id).collectAsState(initial = emptyList())
    val reminders by viewModel.remindersFlow(vehicle.id).collectAsState(initial = emptyList())
    val overdue = remember(reminders) {
        val now = System.currentTimeMillis()
        reminders.filter { !it.isDone && it.dueDate < now }.minByOrNull { it.dueDate }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(darkTheme, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (vehicle.photoPath != null && File(vehicle.photoPath).exists()) {
                AsyncImage(
                    model = File(vehicle.photoPath),
                    contentDescription = vehicle.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFDBE6FB), Color(0xFFEEF3FC)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = Color(0xFF7D8AA3))
                }
            }
        }
        Spacer(Modifier.size(13.dp))
        Column(Modifier.weight(1f)) {
            Text(vehicle.name, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
            val subtitle = listOf(vehicle.make, vehicle.model).filter { it.isNotBlank() }.joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, fontSize = 11.sp)
            }
            Spacer(Modifier.size(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (vehicle.plateNumber.isNotBlank()) {
                    PlateBadge(vehicle.plateNumber)
                    Spacer(Modifier.size(8.dp))
                }
                Text("${documents.size} docs", fontSize = 10.5.sp, color = Color(0xFF64748B))
            }
            if (overdue != null) {
                Spacer(Modifier.size(7.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(OverdueBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Warning, contentDescription = null,
                        tint = OverdueText, modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.size(5.dp))
                    Text(
                        "${overdue.title} overdue",
                        fontSize = 10.5.sp,
                        color = OverdueText,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun daysUntil(dueDate: Long): Long {
    val diff = dueDate - System.currentTimeMillis()
    return (diff / (1000 * 60 * 60 * 24)).coerceAtLeast(0)
}

@Composable
private fun AddVehicleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Uri?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        photoUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add vehicle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Name (e.g. My Swift)") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = plate, onValueChange = { plate = it },
                    label = { Text("Plate number") }, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = make, onValueChange = { make = it },
                        label = { Text("Make") }, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = model, onValueChange = { model = it },
                        label = { Text("Model") }, modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = year, onValueChange = { year = it },
                    label = { Text("Year") }, modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { pickPhoto.launch("image/*") }) {
                    Text(if (photoUri == null) "Choose photo" else "Photo selected")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onSave(name, plate, make, model, year, photoUri) },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
