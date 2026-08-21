package com.example

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class LogLevel { INFO, WARN, ERROR, DEBUG }

data class LogMessage(
    val timestamp: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val message: String
)

object LogManager {
    private val _logs = MutableStateFlow<List<LogMessage>>(emptyList())
    val logs: StateFlow<List<LogMessage>> = _logs.asStateFlow()

    fun log(level: LogLevel, message: String) {
        _logs.update { current ->
            val newLogs = current.toMutableList()
            newLogs.add(LogMessage(level = level, message = message))
            // Keep the last 500 logs to prevent memory bloat
            if (newLogs.size > 500) {
                newLogs.removeAt(0)
            }
            newLogs
        }
    }

    fun i(message: String) = log(LogLevel.INFO, message)
    fun e(message: String) = log(LogLevel.ERROR, message)
    fun w(message: String) = log(LogLevel.WARN, message)
    fun d(message: String) = log(LogLevel.DEBUG, message)
    
    fun clear() {
        _logs.value = emptyList()
    }
}
