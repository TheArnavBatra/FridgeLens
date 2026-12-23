package com.cs407.fridgelens.ui.screens.fridge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.connectivity.AndroidConnectivityMonitor
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * How many changes are waiting to upload while the phone is offline (AC-21).
 * Online, changes upload within moments, so nothing is reported.
 */
class SyncStatusViewModel(
    pendingCount: Flow<Int>,
    isOnline: Flow<Boolean>
) : ViewModel() {

    /** Changes that will sync when the connection returns; 0 while online. */
    val waitingOffline: StateFlow<Int> = combine(pendingCount, isOnline) { count, online ->
        if (online) 0 else count
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                SyncStatusViewModel(
                    pendingCount = FridgeLensDatabase.get(app).itemDao().observePendingSharedCount(),
                    isOnline = AndroidConnectivityMonitor(app).isOnline
                )
            }
        }
    }
}
