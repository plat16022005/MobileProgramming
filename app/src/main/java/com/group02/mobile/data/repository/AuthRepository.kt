package com.group02.mobile.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.group02.mobile.data.remote.NihonlishBackendClient
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>()
    data class Error(val message: String) : AuthResult<Nothing>()
    object Loading : AuthResult<Nothing>()
}

data class UserAccount(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val totalPoints: Int = 0,
    val profileCompleted: Boolean = false
)

data class AuthAccountBundle(
    val user: FirebaseUser,
    val account: UserAccount,
    val profile: UserProfile
)

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val phoneNumber: String = "",
    val birthDate: String = "",
    val gender: String = "",
    val studyLevel: String = "",
    val address: String = "",
    val avatarUrl: String = "",
    val lastLevelChange: Long = 0L
)

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val isLoggedIn: Boolean
        get() = auth.currentUser != null

    suspend fun signInWithEmail(email: String, password: String): AuthResult<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: return AuthResult.Error("Đăng nhập thất bại")
            AuthResult.Success(user)
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseError(e.message))
        }
    }

    suspend fun registerWithEmail(
        email: String,
        password: String
    ): AuthResult<AuthAccountBundle> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user ?: return AuthResult.Error("Đăng ký thất bại")

            val account = UserAccount(
                uid = user.uid,
                email = email,
                profileCompleted = false
            )
            saveUserAccount(account)

            val profile = UserProfile(
                uid = user.uid,
                photoUrl = "👤",
                studyLevel = "",
                lastLevelChange = 0L
            )
            saveUserProfile(profile)

            AuthResult.Success(AuthAccountBundle(user, account, profile))
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseError(e.message))
        }
    }

    suspend fun signInWithGoogle(idToken: String): AuthResult<FirebaseUser> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user ?: return AuthResult.Error("Đăng nhập Google thất bại")

            if (result.additionalUserInfo?.isNewUser == true) {
                val account = UserAccount(
                    uid = user.uid,
                    displayName = user.displayName ?: "",
                    email = user.email ?: ""
                )
                saveUserAccount(account)

                val profile = UserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: "",
                    photoUrl = "👤",
                    avatarUrl = user.photoUrl?.toString() ?: "",
                    studyLevel = "",
                    lastLevelChange = 0L
                )
                saveUserProfile(profile)
            }

            AuthResult.Success(user)
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseError(e.message))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): AuthResult<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseError(e.message))
        }
    }

    fun signOut() {
        auth.signOut()
    }

    suspend fun saveUserAccount(account: UserAccount): AuthResult<Unit> {
        return try {
            NihonlishBackendClient.upsertAccount(account)
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Không thể lưu thông tin tài khoản.")
        }
    }

    suspend fun getUserAccount(uid: String): UserAccount? {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return null
        return try {
            NihonlishBackendClient.getAccount()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): AuthResult<Unit> {
        return try {
            NihonlishBackendClient.upsertProfileDetails(profile)
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Không thể lưu hồ sơ người dùng.")
        }
    }

    suspend fun getUserProfile(uid: String): UserProfile? {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return null
        return try {
            NihonlishBackendClient.getProfileDetails()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteTodayDailyPlan(uid: String) {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        try {
            NihonlishBackendClient.deleteDailyPlan(today)
        } catch (_: Exception) {
            // Plan may not exist
        }
    }

    suspend fun updateAvatarUrl(uid: String, avatarUrl: String): AuthResult<Unit> {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            return AuthResult.Error("Bạn cần đăng nhập để cập nhật ảnh đại diện.")
        }
        return try {
            NihonlishBackendClient.updateAvatar(avatarUrl)
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Không thể cập nhật ảnh đại diện.")
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): AuthResult<Unit> {
        return try {
            val user = auth.currentUser ?: return AuthResult.Error("Người dùng chưa đăng nhập")

            val hasPasswordProvider = user.providerData.any {
                it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
            }
            if (!hasPasswordProvider) {
                return AuthResult.Error("Tài khoản đăng nhập bằng Google hoặc phương thức khác không thể đổi mật khẩu tại đây.")
            }

            val email = user.email ?: return AuthResult.Error("Không tìm thấy email")

            val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()

            user.updatePassword(newPassword).await()
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseError(e.message))
        }
    }

    private fun mapFirebaseError(message: String?): String {
        if (message == null) return "Đã xảy ra lỗi không xác định"

        val msg = message.lowercase()
        return when {
            msg.contains("email address is already in use") || msg.contains("email_already_in_use") ->
                "Email này đã được sử dụng"
            msg.contains("email address is badly formatted") || msg.contains("invalid_email") ->
                "Định dạng email không hợp lệ"
            msg.contains("password is invalid") || msg.contains("wrong-password") || msg.contains("invalid_credential") || msg.contains("invalid login credentials") ->
                "Tài khoản hoặc mật khẩu không chính xác"
            msg.contains("no user record") || msg.contains("user-not-found") ->
                "Tài khoản không tồn tại"
            msg.contains("too many requests") ->
                "Quá nhiều yêu cầu, vui lòng thử lại sau"
            msg.contains("network error") || msg.contains("network_error") ->
                "Lỗi kết nối mạng"
            msg.contains("weak-password") || msg.contains("password should be at least") ->
                "Mật khẩu quá yếu (phải có ít nhất 6 ký tự)"
            else -> "Email hoặc mật khẩu không chính xác"
        }
    }
}
