package com.group02.mobile.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences

import android.net.Uri

import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.group02.mobile.data.repository.AuthRepository
import com.group02.mobile.data.repository.AuthResult
import com.group02.mobile.data.repository.UserProfile
import com.group02.mobile.data.repository.UserAccount
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.google.firebase.auth.FirebaseUser

data class AuthUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val isLoggedIn: Boolean = false,
    val isAuthReady: Boolean = false,
    val isRestoringSession: Boolean = false, // đang chờ Firebase restore → hiện banner
    val isProfileLoaded: Boolean = false,
    val userAccount: UserAccount? = null,
    val userProfile: UserProfile? = null,
    val hasPasswordProvider: Boolean = false
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AuthRepository()
    private val cloudinaryService = com.group02.mobile.data.remote.CloudinaryService()

    companion object {
        private const val WEB_CLIENT_ID = "301401160677-l4t3qa2151shi0o3odff7e9k9lvgkr3d.apps.googleusercontent.com"
    }

    private val prefs: SharedPreferences =
        application.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)

    private fun wasLoggedIn(): Boolean = prefs.getBoolean("was_logged_in", false)
    
    private fun saveCredentials(email: String, password: String) {
        prefs.edit()
            .putString("login_method", "email")
            .putString("saved_email", email)
            .putString("saved_password", password)
            .putBoolean("was_logged_in", true)
            .apply()
    }

    private fun saveGoogleLoginFlag() {
        prefs.edit()
            .putString("login_method", "google")
            .putBoolean("was_logged_in", true)
            .apply()
    }

    private fun clearSavedCredentials() {
        prefs.edit()
            .remove("login_method")
            .remove("saved_email")
            .remove("saved_password")
            .putBoolean("was_logged_in", false)
            .apply()
    }

    // Thực hiện đăng nhập ngầm tự động dựa trên phương thức đăng nhập trước đó
    fun checkAndAutoSignIn(context: Context) {
        viewModelScope.launch {
            // Cho phép Firebase SDK tải cache user từ bộ nhớ (thường mất 50-100ms)
            if (FirebaseAuth.getInstance().currentUser == null) {
                kotlinx.coroutines.delay(150)
            }

            val existingUser = FirebaseAuth.getInstance().currentUser
            if (existingUser != null) {
                android.util.Log.d("AUTH_DEBUG", "checkAndAutoSignIn: User is already logged in to Firebase. Bypassing auto signin.")
                val hasPassword = existingUser.providerData.any {
                    it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
                }
                val (account, profile) = loadOrCreateAccountAndProfile(existingUser)
                _uiState.value = _uiState.value.copy(
                    isLoggedIn = true,
                    isAuthReady = true,
                    isRestoringSession = false,
                    isProfileLoaded = true,
                    userAccount = account,
                    userProfile = profile,
                    hasPasswordProvider = hasPassword
                )
                return@launch
            }
            if (_uiState.value.isLoggedIn) {
                _uiState.value = _uiState.value.copy(
                    isLoggedIn = true,
                    isAuthReady = true,
                    isRestoringSession = false
                )
                return@launch
            }

            val previouslyLoggedIn = wasLoggedIn()
            val loginMethod = prefs.getString("login_method", null)
            android.util.Log.d("AUTH_DEBUG", "checkAndAutoSignIn: previouslyLoggedIn=$previouslyLoggedIn, method=$loginMethod")
            
            if (!previouslyLoggedIn) {
                _uiState.value = _uiState.value.copy(
                    isRestoringSession = false,
                    isAuthReady = true
                )
                return@launch
            }

            when (loginMethod) {
                "email" -> {
                    val savedEmail = prefs.getString("saved_email", null)
                    val savedPassword = prefs.getString("saved_password", null)
                    if (!savedEmail.isNullOrBlank() && !savedPassword.isNullOrBlank()) {
                        android.util.Log.d("AUTH_DEBUG", "Auto signing in with Email...")
                        when (val result = repository.signInWithEmail(savedEmail, savedPassword)) {
                            is AuthResult.Success -> {
                                android.util.Log.d("AUTH_DEBUG", "Auto Email signin success")
                                val (account, profile) = loadOrCreateAccountAndProfile(result.data)
                                val hasPassword = result.data.providerData.any {
                                    it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
                                }
                                _uiState.value = _uiState.value.copy(
                                    isLoggedIn = true,
                                    isAuthReady = true,
                                    isRestoringSession = false,
                                    isProfileLoaded = true,
                                    userAccount = account,
                                    userProfile = profile,
                                    hasPasswordProvider = hasPassword
                                )
                            }
                            is AuthResult.Error -> {
                                android.util.Log.e("AUTH_DEBUG", "Auto Email signin failed: ${result.message}")
                                // Chỉ xóa credentials nếu lỗi là sai mật khẩu/tài khoản
                                if (result.message?.contains("password", ignoreCase = true) == true || 
                                    result.message?.contains("user", ignoreCase = true) == true ||
                                    result.message?.contains("invalid", ignoreCase = true) == true) {
                                    clearSavedCredentials()
                                }
                                _uiState.value = _uiState.value.copy(
                                    isRestoringSession = false,
                                    isAuthReady = true
                                )
                            }
                            else -> {}
                        }
                    } else {
                        clearSavedCredentials()
                        _uiState.value = _uiState.value.copy(
                            isRestoringSession = false,
                            isAuthReady = true
                        )
                    }
                }
                "google" -> {
                    android.util.Log.d("AUTH_DEBUG", "Auto signing in with Google...")
                    try {
                        val credentialManager = CredentialManager.create(context)
                        val googleIdOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(true) // Lấy tài khoản Google đã liên kết trước đó
                            .setAutoSelectEnabled(true)          // Tự chọn nếu chỉ có 1 tài khoản
                            .setServerClientId(WEB_CLIENT_ID)
                            .build()
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(googleIdOption)
                            .build()
                        
                        val result = credentialManager.getCredential(context = context, request = request)
                        val credential = result.credential
                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        val idToken = googleIdTokenCredential.idToken

                        android.util.Log.d("AUTH_DEBUG", "Auto Google token retrieved, signing into Firebase...")
                        when (val authResult = repository.signInWithGoogle(idToken)) {
                            is AuthResult.Success -> {
                                android.util.Log.d("AUTH_DEBUG", "Auto Google signin success")
                                saveGoogleLoginFlag()
                                val (account, profile) = loadOrCreateAccountAndProfile(authResult.data)
                                val hasPassword = authResult.data.providerData.any {
                                    it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
                                }
                                _uiState.value = _uiState.value.copy(
                                    isLoggedIn = true,
                                    isAuthReady = true,
                                    isRestoringSession = false,
                                    isProfileLoaded = true,
                                    userAccount = account,
                                    userProfile = profile,
                                    hasPasswordProvider = hasPassword
                                )
                            }
                            is AuthResult.Error -> {
                                android.util.Log.e("AUTH_DEBUG", "Auto Google Firebase signin failed: ${authResult.message}")
                                // Chỉ xóa khi có lỗi xác thực rõ ràng, lỗi mạng giữ lại
                                if (authResult.message?.contains("invalid", ignoreCase = true) == true ||
                                    authResult.message?.contains("credential", ignoreCase = true) == true) {
                                    clearSavedCredentials()
                                }
                                _uiState.value = _uiState.value.copy(
                                    isRestoringSession = false,
                                    isAuthReady = true
                                )
                            }
                            else -> {}
                        }
                    } catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
                        android.util.Log.d("AUTH_DEBUG", "User cancelled Google selector - keeping flag for next start")
                        _uiState.value = _uiState.value.copy(
                            isRestoringSession = false,
                            isAuthReady = true
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("AUTH_DEBUG", "Auto Google signin exception: ${e.localizedMessage}")
                        _uiState.value = _uiState.value.copy(
                            isRestoringSession = false,
                            isAuthReady = true
                        )
                    }
                }
                else -> {
                    clearSavedCredentials()
                    _uiState.value = _uiState.value.copy(
                        isRestoringSession = false,
                        isAuthReady = true
                    )
                }
            }
        }
    }


    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _isUploadingAvatar = MutableStateFlow(false)
    val isUploadingAvatar: StateFlow<Boolean> = _isUploadingAvatar.asStateFlow()

    private val _uploadAvatarError = MutableStateFlow<String?>(null)
    val uploadAvatarError: StateFlow<String?> = _uploadAvatarError.asStateFlow()


    // Lắng nghe thay đổi auth state từ Firebase
    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val currentUser = firebaseAuth.currentUser
        val hasPassword = currentUser?.providerData?.any {
            it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
        } ?: false
        val loggedIn = currentUser != null
        val wasRestoring = _uiState.value.isRestoringSession
        android.util.Log.d("AUTH_DEBUG", "AuthStateListener: user=${currentUser?.uid}, loggedIn=$loggedIn, wasRestoring=$wasRestoring")

        if (loggedIn) {
            _uiState.value = _uiState.value.copy(
                isLoggedIn = true,
                isAuthReady = true,
                isRestoringSession = false,
                hasPasswordProvider = hasPassword
            )
        } else if (wasRestoring) {
            // Null fire trong khi đang restore → Chỉ ghi nhận log và đợi checkAndAutoSignIn thực hiện xong
            android.util.Log.d("AUTH_DEBUG", "AuthStateListener: Firebase session is null, waiting for checkAndAutoSignIn")
        } else {
            // Null fire khi không restore → chắc chắn chưa đăng nhập
            clearSavedCredentials()
            _uiState.value = _uiState.value.copy(
                isLoggedIn = false,
                isAuthReady = true,
                isRestoringSession = false,
                isProfileLoaded = false,
                userAccount = null,
                userProfile = null,
                hasPasswordProvider = false
            )
        }
    }

    init {
        val previouslyLoggedIn = wasLoggedIn()
        android.util.Log.d("AUTH_DEBUG", "AuthViewModel init: previouslyLoggedIn=$previouslyLoggedIn")
        
        // Khởi động ban đầu:
        // - Nếu đã đăng nhập trước đó: isRestoringSession = true, isAuthReady = false (chờ kiểm tra hoặc auto signin)
        // - Nếu chưa: isRestoringSession = false, isAuthReady = true (cho phép đăng nhập ngay)
        _uiState.value = AuthUiState(
            isLoggedIn = false,
            isAuthReady = !previouslyLoggedIn,
            isRestoringSession = previouslyLoggedIn
        )
        FirebaseAuth.getInstance().addAuthStateListener(authStateListener)

        // Safety timeout: sau 30s nếu vẫn k đăng nhập được thì mở khoá màn Login
        if (previouslyLoggedIn) {
            viewModelScope.launch {
                kotlinx.coroutines.delay(30_000)
                if (_uiState.value.isRestoringSession) {
                    android.util.Log.d("AUTH_DEBUG", "Restore timeout – clearing banner")
                    clearSavedCredentials()
                    _uiState.value = _uiState.value.copy(isRestoringSession = false, isAuthReady = true)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        FirebaseAuth.getInstance().removeAuthStateListener(authStateListener)
    }

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng điền đầy đủ thông tin")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isSuccess = false,
                isProfileLoaded = false,
                errorMessage = null
            )
            when (val result = repository.signInWithEmail(email, password)) {
                is AuthResult.Success -> {
                    saveCredentials(email, password)
                    val (account, profile) = loadOrCreateAccountAndProfile(result.data)
                    val hasPassword = result.data.providerData.any {
                        it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSuccess = true,
                        isLoggedIn = true,
                        isAuthReady = true,
                        isRestoringSession = false,
                        isProfileLoaded = true,
                        userAccount = account,
                        userProfile = profile,
                        hasPasswordProvider = hasPassword
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                else -> {}
            }
        }
    }

    fun registerWithEmail(email: String, password: String, confirmPassword: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng điền đầy đủ thông tin")
            return
        }
        if (password != confirmPassword) {
            _uiState.value = _uiState.value.copy(errorMessage = "Mật khẩu xác nhận không khớp")
            return
        }
        if (password.length < 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Mật khẩu phải có ít nhất 6 ký tự")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isSuccess = false,
                isProfileLoaded = false,
                errorMessage = null
            )
            when (val result = repository.registerWithEmail(email, password)) {
                is AuthResult.Success -> {
                    val bundle = result.data
                    saveCredentials(email, password)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSuccess = true,
                        isLoggedIn = true,
                        isAuthReady = true,
                        isRestoringSession = false,
                        isProfileLoaded = true,
                        userAccount = bundle.account,
                        userProfile = bundle.profile,
                        hasPasswordProvider = true
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                else -> {}
            }
        }
    }

    fun signInWithGoogle(context: Context, webClientId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isSuccess = false,
                isProfileLoaded = false,
                errorMessage = null
            )
            try {
                val credentialManager = CredentialManager.create(context)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = credentialManager.getCredential(context = context, request = request)
                val credential = result.credential
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken

                when (val authResult = repository.signInWithGoogle(idToken)) {
                    is AuthResult.Success -> {
                        saveGoogleLoginFlag()
                        val (account, profile) = loadOrCreateAccountAndProfile(authResult.data)
                        val hasPassword = authResult.data.providerData.any {
                            it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
                        }
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSuccess = true,
                            isLoggedIn = true,
                            isAuthReady = true,
                            isRestoringSession = false,
                            isProfileLoaded = true,
                            userAccount = account,
                            userProfile = profile,
                            hasPasswordProvider = hasPassword
                        )
                    }
                    is AuthResult.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = authResult.message
                        )
                    }
                    else -> {}
                }
            } catch (e: GetCredentialException) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Đăng nhập Google bị hủy"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Lỗi Google Sign-In: ${e.localizedMessage}"
                )
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập email")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = repository.sendPasswordResetEmail(email)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSuccess = true
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                else -> {}
            }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        if (currentPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập đầy đủ thông tin")
            return
        }
        if (newPassword != confirmPassword) {
            _uiState.value = _uiState.value.copy(errorMessage = "Mật khẩu xác nhận không khớp")
            return
        }
        if (newPassword.length < 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Mật khẩu mới phải có ít nhất 6 ký tự")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = repository.changePassword(currentPassword, newPassword)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSuccess = true
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                else -> {}
            }
        }
    }

    private suspend fun loadOrCreateAccountAndProfile(currentUser: FirebaseUser): Pair<UserAccount, UserProfile> =
        coroutineScope {
            val accountDeferred = async { repository.getUserAccount(currentUser.uid) }
            val profileDeferred = async { repository.getUserProfile(currentUser.uid) }

            var account = accountDeferred.await()
            var profile = profileDeferred.await()

            if (account == null) {
                account = UserAccount(
                    uid = currentUser.uid,
                    displayName = currentUser.displayName ?: "",
                    email = currentUser.email ?: "",
                    profileCompleted = false
                )
                repository.saveUserAccount(account)
            }

            if (profile == null) {
                profile = UserProfile(
                    uid = currentUser.uid,
                    displayName = currentUser.displayName ?: "",
                    photoUrl = "👤", // default human emoji avatar
                    avatarUrl = currentUser.photoUrl?.toString() ?: "", // Google avatar
                    studyLevel = "",
                    lastLevelChange = 0L
                )
                repository.saveUserProfile(profile)
            }

            account to profile
        }

    fun fetchUserProfile() {
        val currentUser = repository.currentUser
        if (currentUser == null) {
            _uiState.value = _uiState.value.copy(
                isLoggedIn = false,
                isProfileLoaded = false,
                userAccount = null,
                userProfile = null
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val (account, profile) = loadOrCreateAccountAndProfile(currentUser)

            val hasPassword = currentUser.providerData.any {
                it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
            }

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isProfileLoaded = true,
                userAccount = account,
                userProfile = profile,
                hasPasswordProvider = hasPassword
            )
        }
    }

    fun updateUserProfile(
        displayName: String,
        phoneNumber: String,
        birthDate: String,
        gender: String,
        studyLevel: String,
        address: String = "",
        photoUrl: String = "",
        onSuccess: () -> Unit = {}
    ) {
        val currentAccount = _uiState.value.userAccount ?: return
        val currentProfile = _uiState.value.userProfile ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            
            val isInitialSetup = !currentAccount.profileCompleted || currentProfile.lastLevelChange == 0L
            val studyLevelChanged = currentProfile.studyLevel != studyLevel
            
            // Chỉ kiểm tra giới hạn 24 giờ khi người dùng thay đổi bậc học sau khi đã hoàn tất hồ sơ ban đầu
            if (studyLevelChanged && !isInitialSetup) {
                val currentTime = System.currentTimeMillis()
                val lastChange = currentProfile.lastLevelChange
                val twentyFourHours = 24 * 60 * 60 * 1000L
                
                if (currentTime - lastChange < twentyFourHours) {
                    val remainingMillis = twentyFourHours - (currentTime - lastChange)
                    val remainingHours = remainingMillis / (60 * 60 * 1000L)
                    val remainingMinutes = (remainingMillis % (60 * 60 * 1000L)) / (60 * 1000L)
                    
                    val timeMsg = if (remainingHours > 0) {
                        "$remainingHours giờ $remainingMinutes phút"
                    } else {
                        "$remainingMinutes phút"
                    }
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Bạn chỉ có thể đổi mục tiêu học tập sau mỗi 24 giờ. Vui lòng thử lại sau $timeMsg."
                    )
                    return@launch
                }
            }

            val updatedAccount = currentAccount.copy(
                displayName = displayName,
                profileCompleted = true
            )
            val updatedProfile = currentProfile.copy(
                displayName = displayName,
                phoneNumber = phoneNumber,
                birthDate = birthDate,
                gender = gender,
                studyLevel = studyLevel,
                address = address,
                photoUrl = photoUrl,
                lastLevelChange = if (studyLevelChanged || isInitialSetup) System.currentTimeMillis() else currentProfile.lastLevelChange
            )

            if (studyLevelChanged && !isInitialSetup) {
                repository.deleteTodayDailyPlan(currentAccount.uid)
            }
            
            val accResult = repository.saveUserAccount(updatedAccount)
            val profResult = repository.saveUserProfile(updatedProfile)
            
            if (accResult is AuthResult.Success && profResult is AuthResult.Success) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    userAccount = updatedAccount,
                    userProfile = updatedProfile,
                    isSuccess = true
                )
                onSuccess()
            } else {
                val errorMsg = when {
                    accResult is AuthResult.Error -> accResult.message
                    profResult is AuthResult.Error -> profResult.message
                    else -> "Đã xảy ra lỗi khi lưu thông tin"
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = errorMsg
                )
            }
        }
    }

    fun saveBasicProfileBeforePlacement(
        displayName: String,
        phoneNumber: String,
        birthDate: String,
        gender: String,
        address: String = "",
        photoUrl: String = "",
        onSuccess: () -> Unit = {}
    ) {
        val currentAccount = _uiState.value.userAccount ?: return
        val currentProfile = _uiState.value.userProfile ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val updatedAccount = currentAccount.copy(
                displayName = displayName,
                profileCompleted = false
            )
            val updatedProfile = currentProfile.copy(
                displayName = displayName,
                phoneNumber = phoneNumber,
                birthDate = birthDate,
                gender = gender,
                address = address,
                photoUrl = photoUrl
            )

            val accResult = repository.saveUserAccount(updatedAccount)
            val profResult = repository.saveUserProfile(updatedProfile)

            if (accResult is AuthResult.Success && profResult is AuthResult.Success) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    userAccount = updatedAccount,
                    userProfile = updatedProfile,
                    errorMessage = null
                )
                onSuccess()
            } else {
                val errorMsg = when {
                    accResult is AuthResult.Error -> accResult.message
                    profResult is AuthResult.Error -> profResult.message
                    else -> "Đã xảy ra lỗi khi lưu thông tin"
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = errorMsg
                )
            }
        }
    }

    fun completePlacementTest(
        assignedLevel: String,
        isRetake: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        val currentAccount = _uiState.value.userAccount ?: return
        val currentProfile = _uiState.value.userProfile ?: return
        val safeLevel = if (assignedLevel in listOf("N5", "N4", "N3", "N2", "N1")) assignedLevel else "N5"
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val levelChanged = currentProfile.studyLevel != safeLevel

            val updatedAccount = currentAccount.copy(profileCompleted = true)
            val updatedProfile = currentProfile.copy(
                studyLevel = safeLevel,
                lastLevelChange = System.currentTimeMillis()
            )

            if (isRetake && levelChanged) {
                repository.deleteTodayDailyPlan(currentAccount.uid)
            }

            val accResult = repository.saveUserAccount(updatedAccount)
            val profResult = repository.saveUserProfile(updatedProfile)

            if (accResult is AuthResult.Success && profResult is AuthResult.Success) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    userAccount = updatedAccount,
                    userProfile = updatedProfile,
                    isSuccess = true,
                    errorMessage = null
                )
                onSuccess()
            } else {
                val errorMsg = when {
                    accResult is AuthResult.Error -> accResult.message
                    profResult is AuthResult.Error -> profResult.message
                    else -> "Không thể lưu kết quả kiểm tra trình độ."
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = errorMsg
                )
            }
        }
    }

    fun signOut() {
        clearSavedCredentials()
        repository.signOut()
        _uiState.value = AuthUiState(
            isLoggedIn = false,
            isAuthReady = true,
            isProfileLoaded = false,
            userAccount = null,
            userProfile = null
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun resetSuccess() {
        _uiState.value = _uiState.value.copy(isSuccess = false)
    }
    fun uploadAndSaveAvatar(imageUri: Uri, context: Context) {
        val currentUser = repository.currentUser ?: return
        viewModelScope.launch {
            _isUploadingAvatar.value = true
            _uploadAvatarError.value = null
            
            val result = cloudinaryService.uploadImage(imageUri, context)
            if (result.isSuccess) {
                val secureUrl = result.getOrNull() ?: ""
                val updateResult = repository.updateAvatarUrl(currentUser.uid, secureUrl)
                if (updateResult is AuthResult.Success) {
                    val currentProfile = _uiState.value.userProfile
                    if (currentProfile != null) {
                        _uiState.value = _uiState.value.copy(
                            userProfile = currentProfile.copy(avatarUrl = secureUrl)
                        )
                    }
                } else if (updateResult is AuthResult.Error) {
                    _uploadAvatarError.value = updateResult.message
                }
            } else {
                _uploadAvatarError.value = result.exceptionOrNull()?.message ?: "Upload failed"
            }
            
            _isUploadingAvatar.value = false
        }
    }

}
