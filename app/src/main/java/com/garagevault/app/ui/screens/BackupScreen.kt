package com.garagevault.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.garagevault.app.ui.GarageViewModel
import com.garagevault.app.ui.components.glassSurface
import com.garagevault.app.ui.components.vaultBackgroundBrush
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(viewModel: GarageViewModel, darkTheme: Boolean, onBack: () -> Unit) {
    var status by remember { mutableStateOf("") }
    val sizeBytes = remember { viewModel.storageSizeBytes() }
    val sizeText = remember(sizeBytes) {
        when {
            sizeBytes > 1_000_000 -> "%.1f MB".format(sizeBytes / 1_000_000.0)
            sizeBytes > 1_000 -> "%.1f KB".format(sizeBytes / 1_000.0)
            else -> "$sizeBytes bytes"
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { ok ->
                status = if (ok) "Backup saved successfully." else "Backup failed."
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri) { ok ->
                status = if (ok) "Backup restored successfully." else "Restore failed."
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(vaultBackgroundBrush(darkTheme))) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().glassSurface(darkTheme, RoundedCornerShape(20.dp))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Local storage used", style = MaterialTheme.typography.titleMedium)
                    Text(sizeText, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "All your vehicle photos and documents are stored only on this device.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text(
                "Export a backup .zip to keep a safe copy, or restore from one you made earlier.",
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                    exportLauncher.launch("garage_vault_backup_$stamp.zip")
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Export backup") }

            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/zip")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Restore from backup") }

            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    }
}
