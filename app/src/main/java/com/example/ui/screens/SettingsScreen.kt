package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.ui.theme.*

import androidx.compose.material.icons.filled.Apps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToAppSelector: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var isIgnoringBatteryOptimizations by remember { mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isIgnoringBatteryOptimizations = powerManager.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        containerColor = SleekBackground,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SleekBackground)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ListItem(
                headlineContent = { Text("Connection Logs", color = Color.White) },
                supportingContent = { Text("View real-time proxy events and errors", color = SleekMuted) },
                leadingContent = {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = SleekPrimary)
                },
                modifier = Modifier.clickable { onNavigateToLogs() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            Divider(color = SleekSecondary.copy(alpha = 0.3f))
            ListItem(
                headlineContent = { Text("Iran Anti-Blocking Bypass", color = Color.White) },
                supportingContent = { Text("Automatically routes traffic for ir domains directly, bypassing the proxy. Uses geosite:ir and geoip:ir rules.", color = SleekMuted) },
                trailingContent = {
                    Switch(
                        checked = uiState.enableIranBypass,
                        onCheckedChange = { viewModel.toggleIranBypass(it) }
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            Divider(color = SleekSecondary.copy(alpha = 0.3f))
            ListItem(
                headlineContent = { Text("Per-App Proxy (Split Tunneling)", color = Color.White) },
                supportingContent = { Text("Select which apps should bypass the VPN tunnel.", color = SleekMuted) },
                leadingContent = {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = SleekPrimary)
                },
                modifier = Modifier.clickable { onNavigateToAppSelector() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            Divider(color = SleekSecondary.copy(alpha = 0.3f))
            ListItem(
                headlineContent = { Text("Split Tunneling (Bypass LAN)", color = Color.White) },
                supportingContent = { Text("Allow local network devices and domestic IP ranges to bypass the VPN tunnel.", color = SleekMuted) },
                trailingContent = {
                    Switch(
                        checked = uiState.bypassLan,
                        onCheckedChange = { viewModel.toggleBypassLan(it) }
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            Divider(color = SleekSecondary.copy(alpha = 0.3f))
            ListItem(
                headlineContent = { Text("TLS Fragment (Anti-DPI)", color = Color.White) },
                supportingContent = { Text("Fragments TLS Client Hello packets to evade Deep Packet Inspection (DPI). Required for some networks.", color = SleekMuted) },
                trailingContent = {
                    Switch(
                        checked = uiState.enableTlsFragment,
                        onCheckedChange = { viewModel.toggleTlsFragment(it) }
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            Divider(color = SleekSecondary.copy(alpha = 0.3f))
            ListItem(
                headlineContent = { Text("VPN Kill Switch", color = Color.White) },
                supportingContent = { Text("Block all internet traffic if the proxy connection drops unexpectedly.", color = SleekMuted) },
                trailingContent = {
                    Switch(
                        checked = uiState.enableKillSwitch,
                        onCheckedChange = { viewModel.toggleKillSwitch(it) }
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            Divider(color = SleekSecondary.copy(alpha = 0.3f))
            ListItem(
                headlineContent = { Text("Unrestricted Battery", color = Color.White) },
                supportingContent = { Text("Prevent Android from killing the background connection. Strongly recommended.", color = SleekMuted) },
                leadingContent = {
                    Icon(
                        imageVector = if (isIgnoringBatteryOptimizations) Icons.Default.BatteryStd else Icons.Default.BatteryAlert,
                        contentDescription = null,
                        tint = if (isIgnoringBatteryOptimizations) SleekSuccess else SleekError
                    )
                },
                trailingContent = {
                    if (!isIgnoringBatteryOptimizations) {
                        TextButton(onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }) {
                            Text("REQUEST", color = SleekPrimary)
                        }
                    } else {
                        Text("GRANTED", color = SleekSuccess, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            Divider(color = SleekSecondary.copy(alpha = 0.3f))
            
            Spacer(modifier = Modifier.weight(1f))
            
            Text(
                text = "Core Engine: sing-box (v1.8.0)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(16.dp)
            )
        }
    }
}
