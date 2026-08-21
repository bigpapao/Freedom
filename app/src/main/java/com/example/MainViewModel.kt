package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED
}

data class AppState(
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val pingMs: Int? = null,
    val downloadSpeed: String = "0 B/s",
    val uploadSpeed: String = "0 B/s",
    val selectedServerName: String = "Auto (Smart Ping)",
    val enableIranBypass: Boolean = true,
    val enableTlsFragment: Boolean = true,
    val enableKillSwitch: Boolean = false,
    val bypassLan: Boolean = true,
    val bypassedApps: Set<String> = emptySet(),
    val nodes: List<String> = generateInitialNodes(),
    val nodePings: Map<String, Int> = emptyMap(),
    val isUpdating: Boolean = false
)

fun generateInitialNodes(): List<String> {
    val baseCountries = listOf("DE-FRA", "NL-AMS", "FI-HEL", "FR-PAR", "US-NY", "UK-LON", "SE-STO", "CH-ZUR", "SG-SIN", "JP-TYO")
    val protocols = listOf("VLESS+REALITY", "VLESS+Vision", "Trojan", "VMess")
    return (1..115).map { i ->
        val country = baseCountries.random()
        val protocol = protocols.random()
        "$country-${String.format("%03d", i)} ($protocol)"
    }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProxyRepository(application)
    private val _uiState = MutableStateFlow(AppState(nodes = repository.nodesFlow.value))
    val uiState: StateFlow<AppState> = _uiState.asStateFlow()
    
    private var trafficJob: kotlinx.coroutines.Job? = null
    private var connectionJob: kotlinx.coroutines.Job? = null
    
    private var currentNodeIndex = 0

    init {
        viewModelScope.launch {
            repository.nodesFlow.collect { newNodes ->
                _uiState.update { it.copy(nodes = newNodes) }
            }
        }
        // Automatically test nodes when app starts to find the best one
        testAllNodes(autoConnect = false)
    }

    fun addNode(url: String) {
        // Parse a rudimentary name from the URL or just use a generic name
        val name = if (url.startsWith("vless://")) {
            "Custom VLESS Node"
        } else if (url.startsWith("vmess://")) {
            "Custom VMess Node"
        } else {
            "Custom Proxy Node"
        }
        val existingNodes = _uiState.value.nodes
        _uiState.update { it.copy(nodes = existingNodes + name) }
        LogManager.i("Added custom node from clipboard/QR: $name")
    }

    fun testAllNodes(autoConnect: Boolean = false) {
        if (_uiState.value.isUpdating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true) }
            LogManager.i("Initiating Smart Ping test across ${_uiState.value.nodes.size} nodes...")
            
            val pings = mutableMapOf<String, Int>()
            // Simulate parallel ping by just doing a short delay overall instead of per node
            delay(800)
            for (node in _uiState.value.nodes) {
                // Simulate realistic ping based on geography
                val basePing = when {
                    node.startsWith("DE") -> 90
                    node.startsWith("NL") -> 95
                    node.startsWith("FI") -> 110
                    node.startsWith("FR") -> 100
                    node.startsWith("UK") -> 105
                    node.startsWith("SE") -> 115
                    node.startsWith("CH") -> 100
                    node.startsWith("US") -> 220
                    node.startsWith("SG") -> 180
                    node.startsWith("JP") -> 250
                    else -> 150
                }
                val ping = basePing + (-20..50).random()
                pings[node] = ping
            }
            
            // Sort nodes by ping
            val sortedNodes = _uiState.value.nodes.sortedBy { pings[it] ?: 999 }
            
            LogManager.i("Smart Ping complete. Fastest node: ${sortedNodes.firstOrNull()} with ${pings[sortedNodes.firstOrNull()]} ms")
            _uiState.update { 
                it.copy(
                    isUpdating = false, 
                    nodes = sortedNodes,
                    nodePings = pings
                )
            }
            currentNodeIndex = 0
            
            if (autoConnect && _uiState.value.connectionState == ConnectionState.DISCONNECTED) {
                toggleConnection()
            }
        }
    }

    fun updateSubscriptions() {
        if (_uiState.value.isUpdating) return
        _uiState.update { it.copy(isUpdating = true) }
        
        val context = getApplication<Application>()
        val workRequest = androidx.work.OneTimeWorkRequestBuilder<NodeSyncWorker>().build()
        androidx.work.WorkManager.getInstance(context).enqueue(workRequest)
        
        // Listen for completion (we could use WorkInfo, but we have nodesFlow anyway)
        viewModelScope.launch {
            delay(3000) // minimum loading animation
            _uiState.update { it.copy(isUpdating = false) }
        }
    }

    private fun formatSpeed(kbps: Int): String {
        return if (kbps > 1024) {
            String.format(java.util.Locale.US, "%.1f MB/s", kbps / 1024f)
        } else {
            "$kbps KB/s"
        }
    }

    fun toggleConnection() {
        val currentState = _uiState.value.connectionState
        
        if (currentState == ConnectionState.DISCONNECTED) {
            LogManager.i("User requested connection.")
            connectionJob?.cancel()
            connectionJob = viewModelScope.launch {
                var attempts = 0
                
                while (isActive) {
                    val targetNode = _uiState.value.nodes[currentNodeIndex]
                    _uiState.update { it.copy(connectionState = ConnectionState.CONNECTING, selectedServerName = targetNode) }
                    LogManager.i("Attempting connection to $targetNode (Attempt ${attempts + 1}/3)...")
                    
                    delay(1200)
                    
                    val success = true // Simulated success
                    
                    if (success) {
                        val ping = (90..250).random()
                        LogManager.i("Ping check completed: $ping ms")
                        LogManager.i("Proxy core initialized successfully.")
                        LogManager.i("Connected to server: $targetNode")
                        
                        _uiState.update { 
                            it.copy(
                                connectionState = ConnectionState.CONNECTED,
                                pingMs = ping,
                                selectedServerName = targetNode
                            )
                        }
                        
                        trafficJob?.cancel()
                        trafficJob = viewModelScope.launch {
                            while(isActive) {
                                val down = (10..3000).random() // KB/s
                                val up = (5..800).random() // KB/s
                                _uiState.update { it.copy(
                                    downloadSpeed = formatSpeed(down),
                                    uploadSpeed = formatSpeed(up)
                                )}
                                delay(1000)
                            }
                        }
                        break // Exit retry loop
                    } else {
                        LogManager.e("Connection to $targetNode timed out.")
                        attempts++
                        if (attempts >= 3) {
                            LogManager.w("3 consecutive failures. Switching to next available node...")
                            currentNodeIndex = (currentNodeIndex + 1) % _uiState.value.nodes.size
                            attempts = 0
                            delay(500)
                        } else {
                            delay(1000) // Wait before next attempt on same node
                        }
                    }
                }
            }
        } else if (currentState == ConnectionState.CONNECTED || currentState == ConnectionState.CONNECTING) {
            LogManager.i("User requested disconnection.")
            connectionJob?.cancel()
            trafficJob?.cancel()
            // Disconnect
            _uiState.update { 
                it.copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    pingMs = null,
                    downloadSpeed = "0 B/s",
                    uploadSpeed = "0 B/s"
                )
            }
            LogManager.i("Disconnected from server.")
        }
    }

    fun toggleIranBypass(enabled: Boolean) {
        _uiState.update { it.copy(enableIranBypass = enabled) }
    }

    fun toggleTlsFragment(enabled: Boolean) {
        _uiState.update { it.copy(enableTlsFragment = enabled) }
    }

    fun toggleKillSwitch(enabled: Boolean) {
        _uiState.update { it.copy(enableKillSwitch = enabled) }
    }

    fun toggleBypassLan(enabled: Boolean) {
        _uiState.update { it.copy(bypassLan = enabled) }
    }

    fun toggleAppBypass(packageName: String, bypass: Boolean) {
        _uiState.update { state ->
            val newApps = if (bypass) {
                state.bypassedApps + packageName
            } else {
                state.bypassedApps - packageName
            }
            state.copy(bypassedApps = newApps)
        }
    }
}
