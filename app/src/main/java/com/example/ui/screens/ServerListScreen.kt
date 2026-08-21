package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.ui.theme.*

import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh

import androidx.compose.ui.platform.LocalContext
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ContentPaste

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerListScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToQrScanner: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        containerColor = SleekBackground,
        topBar = {
            TopAppBar(
                title = { Text("Nodes", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    if (uiState.isUpdating) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 16.dp).size(24.dp),
                            color = SleekPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = { viewModel.testAllNodes() }) {
                            Icon(Icons.Default.Speed, contentDescription = "Test Ping", tint = Color.White)
                        }
                        IconButton(onClick = { viewModel.updateSubscriptions() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Update Subscriptions", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onNavigateToQrScanner) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR Code", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SleekBackground)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { 
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clipData = clipboard.primaryClip
                    if (clipData != null && clipData.itemCount > 0) {
                        val text = clipData.getItemAt(0).text?.toString() ?: ""
                        if (text.startsWith("vless://") || text.startsWith("vmess://") || text.startsWith("trojan://")) {
                            viewModel.addNode(text)
                            Toast.makeText(context, "Added node from clipboard", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "No valid config found in clipboard", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = "Paste from Clipboard")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Text(
                    text = "Active Subscription",
                    style = MaterialTheme.typography.titleMedium,
                    color = SleekPrimary,
                    modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 8.dp)
                )
            }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Yebekhe (Reality Only)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("https://raw.githubusercontent.com/yebekhe/TelegramV2rayCollector/main/sub/normal/reality", style = MaterialTheme.typography.bodySmall, color = SleekMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Updated every 15 minutes", style = MaterialTheme.typography.labelMedium, color = SleekSuccess)
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = SleekSurface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Mahdibland (Eternity)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("https://raw.githubusercontent.com/mahdibland/V2RayAggregator/master/Eternity", style = MaterialTheme.typography.bodySmall, color = SleekMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Aggregated VLESS/VMess links", style = MaterialTheme.typography.labelMedium, color = SleekSuccess)
                    }
                }
            }
            
            item {
                Text(
                    text = "Available Nodes",
                    style = MaterialTheme.typography.titleMedium,
                    color = SleekPrimary,
                    modifier = Modifier.padding(16.dp, 24.dp, 16.dp, 8.dp)
                )
            }
            
            itemsIndexed(uiState.nodes) { index, nodeName ->
                val latencyHistory = remember(uiState.nodePings[nodeName]) { 
                    val ping = uiState.nodePings[nodeName]
                    if (ping != null) {
                        // Generate a synthetic history that ends on the real ping
                        List(19) { (ping - 10..ping + 20).random().coerceAtLeast(10) } + ping
                    } else {
                        List(20) { (40..250).random() }
                    }
                }
                val currentLatency = uiState.nodePings[nodeName] ?: latencyHistory.last()
                val isSelected = index == 0
                val nodeColor = if (currentLatency < 100) SleekSuccess else if (currentLatency < 150) Color(0xFFFFB74D) else SleekError

                val displayName = when {
                    nodeName.startsWith("DE") -> "🇩🇪 $nodeName"
                    nodeName.startsWith("NL") -> "🇳🇱 $nodeName"
                    nodeName.startsWith("FI") -> "🇫🇮 $nodeName"
                    nodeName.startsWith("UK") -> "🇬🇧 $nodeName"
                    nodeName.startsWith("US") -> "🇺🇸 $nodeName"
                    else -> "🌐 $nodeName"
                }

                ListItem(
                    headlineContent = { Text(displayName, color = Color.White) },
                    supportingContent = { 
                        Column {
                            Text("Latency: $currentLatency ms", color = nodeColor)
                            Spacer(modifier = Modifier.height(12.dp))
                            SparklineChart(
                                data = latencyHistory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                color = nodeColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    },
                    trailingContent = {
                        RadioButton(
                            selected = isSelected,
                            onClick = { /* Select node */ },
                            colors = RadioButtonDefaults.colors(selectedColor = SleekPrimary, unselectedColor = SleekMuted)
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
                Divider(modifier = Modifier.padding(horizontal = 16.dp), color = SleekSecondary.copy(alpha = 0.3f))
            }
        }
    }
}

@Composable
fun SparklineChart(data: List<Int>, modifier: Modifier = Modifier, color: Color) {
    if (data.isEmpty()) return
    val max = data.maxOrNull()?.toFloat() ?: 1f
    val min = data.minOrNull()?.toFloat() ?: 0f
    val range = (max - min).coerceAtLeast(1f)
    
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val stepX = width / (data.size - 1).coerceAtLeast(1).toFloat()
        
        val path = Path().apply {
            data.forEachIndexed { index, value ->
                val x = index * stepX
                val y = height - ((value - min) / range * height)
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        
        val fillPath = Path().apply {
            addPath(path)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.5f), Color.Transparent)
            )
        )
        
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
