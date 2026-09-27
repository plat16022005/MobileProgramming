package com.group02.mobile

import android.os.Bundle
import android.view.KeyEvent
import com.unity3d.player.UnityPlayerActivity

class CustomUnityActivity : UnityPlayerActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
