package com.example.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory reactive store updated by [com.example.service.LauncherNotificationListener]
 * holding active unread notification counts keyed by package name.
 */
object NotificationBadgeStore {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    fun updateCounts(newCounts: Map<String, Int>) {
        _counts.value = newCounts
    }

    fun clear() {
        _counts.value = emptyMap()
    }
}
