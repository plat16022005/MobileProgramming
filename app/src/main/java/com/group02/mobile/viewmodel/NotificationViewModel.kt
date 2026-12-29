package com.group02.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class NotificationViewModel : ViewModel() {
    private val repository = NotificationRepository()
    private val auth = FirebaseAuth.getInstance()

    private val _scheduleState = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val scheduleState: StateFlow<Map<String, List<String>>> = _scheduleState

    fun asyncStateSystem() {
        viewModelScope.launch {
            repository.updateStatusAndToken()
        }
    }

    fun loadSchedules() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                _scheduleState.value = NihonlishBackendClient.getNotificationSchedules()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveSchedules(scheduledHours: Map<String, List<String>>, onResult: (Boolean) -> Unit) {
        if (auth.currentUser == null) {
            onResult(false)
            return
        }

        viewModelScope.launch {
            try {
                NihonlishBackendClient.updateNotificationSchedules(scheduledHours)
                _scheduleState.value = scheduledHours
                onResult(true)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false)
            }
        }
    }
}
