package com.wai.wnano.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

object SwipeBackGuard {
    var locks by mutableIntStateOf(0)
        private set

    val isBlocked: Boolean get() = locks > 0

    fun lock() {
        locks++
    }

    fun unlock() {
        if (locks > 0) locks--
    }
}
