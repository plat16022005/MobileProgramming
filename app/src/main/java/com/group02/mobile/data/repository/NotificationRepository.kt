package com.group02.mobile.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.group02.mobile.data.remote.NihonlishBackendClient
import kotlinx.coroutines.tasks.await

class NotificationRepository {
    private val auth = FirebaseAuth.getInstance()
    private val messaging = FirebaseMessaging.getInstance()

    suspend fun updateStatusAndToken() {
        if (auth.currentUser == null) return
        try {
            val fcmToken = messaging.token.await()
            val currentTime = System.currentTimeMillis()
            NihonlishBackendClient.updateNotificationToken(fcmToken, currentTime)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
