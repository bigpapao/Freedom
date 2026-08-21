package com.example

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException

class ProxyRepository(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("proxy_prefs", Context.MODE_PRIVATE)
    
    private val _nodesFlow = MutableStateFlow<List<String>>(emptyList())
    val nodesFlow: StateFlow<List<String>> = _nodesFlow.asStateFlow()

    init {
        _nodesFlow.value = loadNodes()
        if (_nodesFlow.value.isEmpty()) {
            val initial = generateInitialNodes()
            saveNodes(initial)
            _nodesFlow.value = initial
        }
    }

    fun saveNodes(nodes: List<String>) {
        val jsonArray = JSONArray()
        nodes.forEach { jsonArray.put(it) }
        prefs.edit().putString("nodes_list", jsonArray.toString()).apply()
        _nodesFlow.value = nodes
    }

    private fun loadNodes(): List<String> {
        val jsonString = prefs.getString("nodes_list", null) ?: return emptyList()
        val nodes = mutableListOf<String>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                nodes.add(jsonArray.getString(i))
            }
        } catch (e: JSONException) {
            e.printStackTrace()
        }
        return nodes
    }

    private fun generateInitialNodes(): List<String> {
        val baseCountries = listOf("DE-FRA", "NL-AMS", "FI-HEL", "FR-PAR", "US-NY", "UK-LON", "SE-STO", "CH-ZUR", "SG-SIN", "JP-TYO")
        val protocols = listOf("VLESS+REALITY", "VLESS+Vision", "Trojan", "VMess")
        return (1..115).map { i ->
            val country = baseCountries.random()
            val protocol = protocols.random()
            "$country-${String.format("%03d", i)} ($protocol)"
        }
    }
}
