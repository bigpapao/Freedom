package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppVpnService
import com.example.ConnectionState
import com.example.MainViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToServerList: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // VPN Permission Launcher
    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            startVpnService(context, uiState.enableKillSwitch, uiState.bypassLan, uiState.bypassedApps)
            viewModel.toggleConnection()
        }
    }

    Scaffold(
        containerColor = SleekBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top App Bar Custom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SECURE TUNNEL",
                        color = SleekPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "FreedomProxy",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SleekSecondary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = SleekOnSecondary
                    )
                }
            }

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Background Glow Effect
                Box(
                    modifier = Modifier
                        .size(256.dp)
                        .clip(CircleShape)
                        .background(SleekPrimary.copy(alpha = 0.05f))
                    // .blur(100.dp) - Blur modifier can be heavy, skipping for performance
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Connection Status
                    val isConnected = uiState.connectionState == ConnectionState.CONNECTED
                    val statusColor = if (isConnected) SleekSuccess else SleekError
                    val statusText = when (uiState.connectionState) {
                        ConnectionState.DISCONNECTED -> "Disconnected"
                        ConnectionState.CONNECTING -> "Connecting..."
                        ConnectionState.CONNECTED -> "Connected"
                    }

                    // Pulse effect for dot
                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                    val pulseAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.4f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "pulseAlpha"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = if (uiState.connectionState == ConnectionState.CONNECTING) pulseAlpha else 1f))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap to shield your connection",
                        color = SleekMuted,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(48.dp))

                    // Central Toggle Button
                    val buttonScale by animateFloatAsState(
                        targetValue = if (uiState.connectionState == ConnectionState.CONNECTING) 0.95f else 1f,
                        animationSpec = tween(200),
                        label = "buttonScale"
                    )

                    Box(
                        modifier = Modifier
                            .size(224.dp)
                            .scale(buttonScale)
                            .clip(CircleShape)
                            .background(SleekBackground)
                            .border(2.dp, SleekSecondary, CircleShape)
                            .clickable {
                                if (uiState.connectionState == ConnectionState.DISCONNECTED) {
                                    val vpnIntent = VpnService.prepare(context)
                                    if (vpnIntent != null) {
                                        vpnPermissionLauncher.launch(vpnIntent)
                                    } else {
                                        startVpnService(context, uiState.enableKillSwitch, uiState.bypassLan, uiState.bypassedApps)
                                        viewModel.toggleConnection()
                                    }
                                } else {
                                    stopVpnService(context)
                                    viewModel.toggleConnection()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Dashed Border
                        val dashedColor = SleekMuted.copy(alpha = 0.3f)
                        Box(
                            modifier = Modifier
                                .size(192.dp)
                                .drawBehind {
                                    drawCircle(
                                        color = dashedColor,
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                        )
                                    )
                                }
                        )

                        // Inner Gradient Button
                        val gradientStart = if (isConnected) SleekSuccess else SleekGradientStart
                        val gradientEnd = if (isConnected) SleekSuccess.copy(alpha = 0.7f) else SleekGradientEnd
                        val iconColor = if (isConnected) SleekBackground else SleekPrimary

                        Box(
                            modifier = Modifier
                                .size(160.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(gradientStart, gradientEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = "Toggle Connection",
                                tint = iconColor,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(48.dp))

                    // Latency & Node Info Grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Latency Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(SleekSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, SleekSecondary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "REAL LATENCY",
                                    fontSize = 10.sp,
                                    color = SleekMuted,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (uiState.pingMs != null) "${uiState.pingMs} ms" else "-- ms",
                                    fontSize = 20.sp,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Bypass Info Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(SleekSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, SleekSecondary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "BYPASS IRAN",
                                    fontSize = 10.sp,
                                    color = SleekMuted,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (uiState.enableIranBypass) "ENABLED" else "DISABLED",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (uiState.enableIranBypass) SleekSuccess else SleekMuted,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Traffic Info Grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Download Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(SleekSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, SleekSecondary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "DOWNLOAD",
                                    fontSize = 10.sp,
                                    color = SleekMuted,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = uiState.downloadSpeed,
                                    fontSize = 16.sp,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Upload Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(SleekSurface, RoundedCornerShape(16.dp))
                                .border(1.dp, SleekSecondary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "UPLOAD",
                                    fontSize = 10.sp,
                                    color = SleekMuted,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = uiState.uploadSpeed,
                                    fontSize = 16.sp,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Info Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .background(SleekSecondary, RoundedCornerShape(28.dp))
                    .clickable { onNavigateToServerList() }
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isConnected = uiState.connectionState == ConnectionState.CONNECTED
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SleekGradientStart),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🌍", fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isConnected) "Active Server" else "Selected Server",
                                color = SleekPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = uiState.selectedServerName,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun startVpnService(context: Context, enableKillSwitch: Boolean, bypassLan: Boolean, bypassedApps: Set<String>) {
    val intent = Intent(context, AppVpnService::class.java).apply {
        action = "START"
        putExtra("KILL_SWITCH", enableKillSwitch)
        putExtra("BYPASS_LAN", bypassLan)
        putStringArrayListExtra("DISALLOWED_APPS", ArrayList(bypassedApps))
    }
    context.startService(intent)
}

private fun stopVpnService(context: Context) {
    val intent = Intent(context, AppVpnService::class.java).apply {
        action = "STOP"
    }
    context.startService(intent)
}
