package com.group02.mobile.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.group02.mobile.navigation.AuthScreen
import com.group02.mobile.ui.screens.grammar.GrammarListScreen
import com.group02.mobile.ui.screens.vocabulary.DictionarySelectionScreen
import com.group02.mobile.ui.screens.vocabulary.PracticeSelectionScreen
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.*
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.CustomUnityActivity
import androidx.compose.ui.platform.LocalContext

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Home : BottomNavItem(AuthScreen.Home.route, Icons.Default.Home, "Trang chủ")
    object Search : BottomNavItem(AuthScreen.DictionarySelection.route, Icons.Default.Search, "Tra cứu")
    object Scan : BottomNavItem(AuthScreen.ObjectScan.route, Icons.Default.CameraAlt, "Quét")
    object Grammar : BottomNavItem(AuthScreen.GrammarList.route, Icons.Default.Translate, "Ngữ pháp")
    object Practice : BottomNavItem(AuthScreen.PracticeSelection.route, Icons.Default.School, "Luyện tập")
    object Entertainment : BottomNavItem("entertainment", Icons.Default.SportsEsports, "Giải trí")
    object Translation : BottomNavItem(AuthScreen.Translation.route, Icons.Default.GTranslate, "Dịch thuật")
}

@Composable
fun MainScreen(
    authViewModel: AuthViewModel,
    reviewViewModel: ReviewViewModel,
    grammarViewModel: GrammarViewModel,
    onNavigateToSetupProfile: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToAlphabet: () -> Unit,
    onNavigateToKanjiList: (String?) -> Unit,
    onNavigateToDictionary: (String?) -> Unit,
    onNavigateToNotificationSetting: () -> Unit,
    onNavigateToReview: () -> Unit,
    onNavigateToDailyLesson: () -> Unit,
    onNavigateToGrammarLevel: (String) -> Unit,
    onNavigateToAiChat: () -> Unit,
    onNavigateToReadingPractice: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToCustomPractice: () -> Unit,
    onNavigateToTranslation: () -> Unit,
    onNavigateToObjectScan: () -> Unit,
    onSignOut: () -> Unit,
    completedLessonsCount: Int = 0,
    totalLessonsCount: Int = 79,
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToRadicals: () -> Unit = {},
    onNavigateToCounters: () -> Unit = {},
    onNavigateToExpressions: () -> Unit = {},
    onNavigateToAteji: () -> Unit = {},
    onNavigateToSmartPractice: (String, String, Int) -> Unit = { _, _, _ -> },
    onNavigateToKanjiPractice: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val context = LocalContext.current

    val leftItems = listOf(
        BottomNavItem.Search,
        BottomNavItem.Grammar
    )
    val rightItems = listOf(
        BottomNavItem.Practice,
        BottomNavItem.Translation
    )

    Scaffold(
        bottomBar = {
            val items = listOf(
                BottomNavItem.Search,
                BottomNavItem.Grammar,
                BottomNavItem.Scan,
                BottomNavItem.Entertainment,
                BottomNavItem.Translation
            )

            NavigationBar(
                containerColor = InkDark,
                contentColor = TextSecondary,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .height(110.dp)
                    .navigationBarsPadding()
            ) {
                items.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == item.route
                    } == true
                    val isScan = item == BottomNavItem.Scan

                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (item == BottomNavItem.Entertainment) {
                                val firebaseUser = FirebaseAuth.getInstance().currentUser
                                val authState = authViewModel.uiState.value
                                val uid = firebaseUser?.uid
                                    ?: authState.userAccount?.uid
                                    ?: authState.userProfile?.uid
                                    ?: ""
                                val displayName = listOfNotNull(
                                    authState.userAccount?.displayName?.takeIf { it.isNotBlank() },
                                    authState.userProfile?.displayName?.takeIf { it.isNotBlank() },
                                    firebaseUser?.displayName?.takeIf { it.isNotBlank() },
                                    firebaseUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                                ).firstOrNull() ?: "Nihonlish Learner"
                                val studyLevel = authState.userProfile?.studyLevel
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "N5"
                                val avatarUrl = listOfNotNull(
                                    authState.userProfile?.avatarUrl?.takeIf { it.isNotBlank() },
                                    firebaseUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
                                ).firstOrNull() ?: ""

                                val intent = CustomUnityActivity.createLaunchIntent(
                                    context = context,
                                    uid = uid,
                                    displayName = displayName,
                                    studyLevel = studyLevel,
                                    avatarUrl = avatarUrl
                                )
                                context.startActivity(intent)
                            } else {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            if (isScan) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(NihonRed, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) SakuraPink else TextSecondary,
                                    modifier = Modifier.size(if (selected) 28.dp else 26.dp)
                                )
                            }
                        },
                        label = if (isScan) null else {
                            {
                                Text(
                                    text = item.label,
                                    fontFamily = NotoSansJP,
                                    fontSize = 12.sp,
                                    color = if (selected) SakuraPink else TextSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        },
                        alwaysShowLabel = !isScan,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = if (isScan) Color.White else SakuraPink,
                            selectedTextColor = SakuraPink,
                            unselectedIconColor = if (isScan) Color.White else TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AuthScreen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AuthScreen.Home.route) {
                HomeScreen(
                    viewModel = authViewModel,
                    reviewViewModel = reviewViewModel,
                    onNavigateToSetupProfile = onNavigateToSetupProfile,
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToAlphabet = onNavigateToAlphabet,
                    onNavigateToKanjiList = onNavigateToKanjiList,
                    onNavigateToDictionary = onNavigateToDictionary,
                    onNavigateToNotificationSetting = onNavigateToNotificationSetting,
                    onNavigateToReview = onNavigateToReview,
                    onNavigateToDailyLesson = onNavigateToDailyLesson,
                    onNavigateToGrammarList = {
                        navController.navigate(AuthScreen.GrammarList.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                    onNavigateToGrammarLevel = onNavigateToGrammarLevel,
                    onNavigateToAiChat = onNavigateToAiChat,
                    onNavigateToReadingPractice = onNavigateToReadingPractice,
                    onNavigateToDashboard = onNavigateToDashboard,
                    onNavigateToTranslation = onNavigateToTranslation,
                    onNavigateToObjectScan = {
                        navController.navigate(AuthScreen.ObjectScan.route)
                    },
                    onNavigateToPractice = {
                        navController.navigate(AuthScreen.PracticeSelection.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                    onSignOut = onSignOut,
                    completedLessonsCount = completedLessonsCount,
                    totalLessonsCount = totalLessonsCount,
                    onNavigateToCurriculum = onNavigateToCurriculum
                )
            }
            composable(AuthScreen.DictionarySelection.route) {
                DictionarySelectionScreen(
                    onNavigateBack = {
                        navController.navigate(AuthScreen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAlphabet = onNavigateToAlphabet,
                    onNavigateToDictionary = { onNavigateToDictionary(null) },
                    onNavigateToKanji = { onNavigateToKanjiList(null) },
                    onNavigateToRadicals = onNavigateToRadicals,
                    onNavigateToCounters = onNavigateToCounters,
                    onNavigateToExpressions = onNavigateToExpressions,
                    onNavigateToAteji = onNavigateToAteji
                )
            }
            composable(AuthScreen.GrammarList.route) {
                GrammarListScreen(
                    viewModel = grammarViewModel,
                    onNavigateBack = { 
                        navController.navigate(AuthScreen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                    onNavigateToLevel = onNavigateToGrammarLevel
                )
            }
            composable(AuthScreen.PracticeSelection.route) {
                val authState by authViewModel.uiState.collectAsState()
                val userLevel = authState.userProfile?.studyLevel ?: "N5"
                PracticeSelectionScreen(
                    initialLevel = userLevel,
                    onNavigateBack = {
                        navController.navigate(AuthScreen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSmartPractice = onNavigateToSmartPractice,
                    onNavigateToCustomPractice = onNavigateToCustomPractice,
                    onNavigateToReadingPractice = onNavigateToReadingPractice,
                    onNavigateToKanjiPractice = onNavigateToKanjiPractice
                )
            }
            composable(AuthScreen.Translation.route) {
                TranslationScreen(
                    onNavigateBack = {
                        navController.navigate(AuthScreen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(AuthScreen.ObjectScan.route) {
                ObjectScanScreen(
                    onNavigateBack = {
                        navController.navigate(AuthScreen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
