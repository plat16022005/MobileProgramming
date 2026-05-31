package com.group02.mobile.ui.screens

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.group02.mobile.navigation.AuthNavGraph
import com.group02.mobile.navigation.AuthScreen
import com.group02.mobile.ui.theme.NotoSansJP
import com.group02.mobile.ui.theme.SakuraPink
import com.group02.mobile.ui.theme.TextPrimary
import com.group02.mobile.viewmodel.AiChatViewModel
import com.group02.mobile.viewmodel.AuthViewModel
import com.group02.mobile.viewmodel.CustomPracticeViewModel
import com.group02.mobile.viewmodel.DictionaryViewModel
import com.group02.mobile.viewmodel.GrammarViewModel
import com.group02.mobile.viewmodel.KanaViewModel
import com.group02.mobile.viewmodel.KanjiViewModel
import com.group02.mobile.viewmodel.NotificationViewModel
import com.group02.mobile.viewmodel.ReviewViewModel
import com.group02.mobile.viewmodel.SharedPracticeViewModel
import com.group02.mobile.viewmodel.UserVocabularyViewModel
import com.group02.mobile.viewmodel.ViewModelFactories

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun HomeScreen(
    authViewModel: AuthViewModel,
    aiChatViewModel: AiChatViewModel,
    dictionaryViewModel: DictionaryViewModel,
    grammarViewModel: GrammarViewModel,
    kanaViewModel: KanaViewModel,
    kanjiViewModel: KanjiViewModel,
    reviewViewModel: ReviewViewModel,
    sharedPracticeViewModel: SharedPracticeViewModel,
    userVocabularyViewModel: UserVocabularyViewModel,
    customPracticeViewModel: CustomPracticeViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val currentUser = authViewModel.currentUser.value

    // Fetch user vocabulary when the user is logged in
    if (currentUser != null) {
        userVocabularyViewModel.fetchUserVocabulary(currentUser.uid)
    }

    Scaffold(
        bottomBar = {
            if (currentRoute != AuthScreen.Login.route && currentRoute != AuthScreen.Register.route && currentRoute != AuthScreen.ForgotPassword.route && currentRoute != AuthScreen.SetupProfile.route) {
                BottomNavigationBar(navController = navController)
            } else {
                null
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            // Main content area, including the greeting and navigation
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .weight(1f) // Allows this column to take available space
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Greeting
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Chào mừng bạn trở lại,",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentUser?.displayName ?: "Người dùng",
                        color = SakuraPink,
                        fontSize = 20.sp,
                        fontFamily = NotoSansJP
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Main Section Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Trợ Lý Học Tiếng Nhật",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Luyện giao tiếp tiếng Nhật Realtime",
                        color = SakuraPink,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Button to navigate to Custom Practice
                    Button(
                        onClick = { navController.navigate("custom_practice") }, // Replace "custom_practice" with your actual route for the CustomPractice screen
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(backgroundColor = SakuraPink)
                    ) {
                        Text("Luyện từ vựng tùy chỉnh", color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Example Button: AI Chat
                    Button(
                        onClick = { navController.navigate("ai_chat") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(backgroundColor = SakuraPink)
                    ) {
                        Text("Trợ Lý Ảo Kaguya AI", color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.weight(1f)) // Pushes content to the top
            }

            // Navigation Graph
            AuthNavGraph(
                navController = navController,
                authViewModel = authViewModel,
                aiChatViewModel = aiChatViewModel,
                dictionaryViewModel = dictionaryViewModel,
                grammarViewModel = grammarViewModel,
                kanaViewModel = kanaViewModel,
                kanjiViewModel = kanjiViewModel,
                reviewViewModel = reviewViewModel,
                sharedPracticeViewModel = sharedPracticeViewModel,
                userVocabularyViewModel = userVocabularyViewModel,
                customPracticeViewModel = customPracticeViewModel
            )
        }
    }
}

// Preview function (optional)
/*
@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    // You would need to provide mock ViewModels here for a proper preview
    HomeScreen(
        authViewModel = AuthViewModel(),
        aiChatViewModel = AiChatViewModel(),
        dictionaryViewModel = DictionaryViewModel(),
        grammarViewModel = GrammarViewModel(),
        kanaViewModel = KanaViewModel(),
        kanjiViewModel = KanjiViewModel(),
        reviewViewModel = ReviewViewModel(),
        sharedPracticeViewModel = SharedPracticeViewModel(),
        userVocabularyViewModel = UserVocabularyViewModel(),
        customPracticeViewModel = CustomPracticeViewModel()
    )
}
*/
