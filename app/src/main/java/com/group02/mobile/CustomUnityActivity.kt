package com.group02.mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.unity3d.player.UnityPlayer
import com.unity3d.player.UnityPlayerActivity
import org.json.JSONObject

class CustomUnityActivity : UnityPlayerActivity() {

    companion object {
        const val EXTRA_USER_UID = "USER_UID"
        const val EXTRA_DISPLAY_NAME = "DISPLAY_NAME"
        const val EXTRA_STUDY_LEVEL = "STUDY_LEVEL"
        const val EXTRA_AVATAR_URL = "AVATAR_URL"
        const val EXTRA_GOLD_AMOUNT = "GOLD_AMOUNT"

        const val UNITY_BRIDGE_OBJECT = "NihonlishUserSession"
        const val UNITY_BRIDGE_METHOD = "OnReceiveAndroidUserJson"

        private const val TAG = "CustomUnityActivity"

        fun createLaunchIntent(
            context: Context,
            uid: String,
            displayName: String,
            studyLevel: String,
            avatarUrl: String,
            goldAmount: Int = -1
        ): Intent {
            return Intent(context, CustomUnityActivity::class.java).apply {
                putExtra(EXTRA_USER_UID, uid)
                putExtra(EXTRA_DISPLAY_NAME, displayName)
                putExtra(EXTRA_STUDY_LEVEL, studyLevel)
                putExtra(EXTRA_AVATAR_URL, avatarUrl)
                putExtra(EXTRA_GOLD_AMOUNT, goldAmount)
            }
        }

        private fun buildUserJson(intent: Intent?): String {
            return JSONObject().apply {
                put("uid", intent?.getStringExtra(EXTRA_USER_UID).orEmpty())
                put("displayName", intent?.getStringExtra(EXTRA_DISPLAY_NAME).orEmpty())
                put("studyLevel", intent?.getStringExtra(EXTRA_STUDY_LEVEL).orEmpty())
                put("avatarUrl", intent?.getStringExtra(EXTRA_AVATAR_URL).orEmpty())
                put("goldAmount", intent?.getIntExtra(EXTRA_GOLD_AMOUNT, -1) ?: -1)
            }.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        configureFirestoreMemoryCache()
        super.onCreate(savedInstanceState)
    }

    private fun configureFirestoreMemoryCache() {
        try {
            val firestore = FirebaseFirestore.getInstance()
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                .build()
            firestore.firestoreSettings = settings
            Log.d(TAG, "Configured Firestore memory cache for :unity process")
        } catch (e: Throwable) {
            Log.w(TAG, "Could not configure Firestore memory cache: ${e.message}")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sendUserPayloadToUnity(intent)
    }

    private fun sendUserPayloadToUnity(intent: Intent?) {
        try {
            val payload = buildUserJson(intent)
            UnityPlayer.UnitySendMessage(UNITY_BRIDGE_OBJECT, UNITY_BRIDGE_METHOD, payload)
            Log.d(TAG, "Sent user payload to Unity")
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to send user payload to Unity: ${e.message}")
        }
    }

    override fun onUnityPlayerUnloaded() {
        // Khi nhận sự kiện Unload từ Unity, đóng Activity này.
        // Khi Activity đóng và gọi onDestroy, tiến trình :unity sẽ kết thúc an toàn,
        // trả quyền điều khiển về tiến trình chính (MainActivity) của bạn.
        finish()
    }

    // Bắt phím Back vật lý / cử chỉ vuốt Back để gọi finish
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            finish()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
