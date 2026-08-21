package com.example.ui.screens

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppItem(val name: String, val packageName: String, val icon: android.graphics.Bitmap?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSelectorScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var installedApps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val appList = packages.filter { 
                pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != context.packageName
            }.map { appInfo ->
                val name = pm.getApplicationLabel(appInfo).toString()
                val iconDrawable = pm.getApplicationIcon(appInfo)
                val bitmap = iconDrawable.toBitmap(120, 120) // Convert drawable to bitmap for Compose
                AppItem(name, appInfo.packageName, bitmap)
            }.sortedBy { it.name.lowercase() }
            
            installedApps = appList
            isLoading = false
        }
    }

    Scaffold(
        containerColor = SleekBackground,
        topBar = {
            TopAppBar(
                title = { Text("Per-App Proxy", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SleekBackground)
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SleekPrimary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    Text(
                        text = "Select apps that should BYPASS the proxy tunnel and connect directly to the internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SleekMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                
                items(installedApps, key = { it.packageName }) { app ->
                    val isBypassed = uiState.bypassedApps.contains(app.packageName)
                    ListItem(
                        headlineContent = { Text(app.name, color = Color.White) },
                        supportingContent = { Text(app.packageName, color = SleekMuted) },
                        leadingContent = {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon.asImageBitmap(),
                                    contentDescription = app.name,
                                    modifier = Modifier.size(40.dp)
                                )
                            } else {
                                Box(modifier = Modifier.size(40.dp))
                            }
                        },
                        trailingContent = {
                            Switch(
                                checked = isBypassed,
                                onCheckedChange = { bypass ->
                                    viewModel.toggleAppBypass(app.packageName, bypass)
                                }
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = SleekSecondary.copy(alpha = 0.3f))
                }
            }
        }
    }
}
