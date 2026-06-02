package com.group02.mobile.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Home : BottomNavItem(AuthScreen.Home.route, Icons.Default.Home, "Trang chủ")
    object Search : BottomNavItem(AuthScreen.DictionarySelection.route, Icons.Default.Search, "Tra cứu")
    object Grammar : BottomNavItem(AuthScreen.GrammarList.route, Icons.Default.Translate, "Ngữ pháp")
    object Practice : BottomNavItem(AuthScreen.PracticeSelection.route, Icons.Default.School, "Luyện tập")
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
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val items = listOf(
        BottomNavItem.Search,
        BottomNavItem.Grammar,
        BottomNavItem.Practice,
        BottomNavItem.Translation
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = InkDark,
                contentColor = TextSecondary,
                tonalElevation = 8.dp
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        icon = { 
                            Icon(
                                item.icon, 
                                contentDescription = item.label,
                                tint = if (selected) SakuraPink else TextSecondary
                            ) 
                        },
                        label = { 
                            Text(
                                item.label, 
                                fontFamily = NotoSansJP,
                                color = if (selected) SakuraPink else TextSecondary
                            ) 
                        },
                        selected = selected,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = InkLight.copy(alpha = 0.5f)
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
                    onSignOut = onSignOut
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
                    onNavigateToKanji = { onNavigateToKanjiList(null) }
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
                PracticeSelectionScreen(
                    onNavigateBack = {
                        navController.navigate(AuthScreen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                    onNavigateToCustomPractice = onNavigateToCustomPractice,
                    onNavigateToReadingPractice = onNavigateToReadingPractice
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
        }
    }
}
