package com.group02.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GTranslate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.CustomUnityActivity
import com.group02.mobile.navigation.AuthScreen
import com.group02.mobile.ui.screens.grammar.GrammarListScreen
import com.group02.mobile.ui.screens.vocabulary.DictionarySelectionScreen
import com.group02.mobile.ui.screens.vocabulary.PracticeSelectionScreen
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.*

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Home : BottomNavItem(AuthScreen.Home.route, Icons.Default.Home, "Trang chủ")
    object Search : BottomNavItem(AuthScreen.DictionarySelection.route, Icons.AutoMirrored.Filled.MenuBook, "Tra cứu")
    object Scan : BottomNavItem(AuthScreen.ObjectScan.route, Icons.Default.CameraAlt, "Quét")
    object Grammar : BottomNavItem(AuthScreen.GrammarList.route, Icons.Default.Translate, "Ngữ pháp")
    object Practice : BottomNavItem(AuthScreen.PracticeSelection.route, Icons.Default.School, "Luyện tập")
    object Entertainment : BottomNavItem("entertainment", Icons.Default.SportsEsports, "Giải trí")
    object Profile : BottomNavItem("profile", Icons.Default.Person, "Hồ sơ")
    object Translation : BottomNavItem(AuthScreen.Translation.route, Icons.Default.GTranslate, "Dịch thuật")
}

@Composable
fun MainScreen(
    authViewModel: AuthViewModel,
    reviewViewModel: ReviewViewModel,
    grammarViewModel: GrammarViewModel,
    onNavigateToSetupProfile: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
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
    currentUnitOrder: Int = 1,
    currentUnitTitle: String = "",
    nextLessonTitle: String = "",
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

    val launchEntertainment: () -> Unit = {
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
    }

    val navItems = remember {
        listOf(
            BottomNavItem.Home,
            BottomNavItem.Search,
            BottomNavItem.Scan,
            BottomNavItem.Entertainment,
            BottomNavItem.Profile
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NihonStyleBottomBar(
                navItems = navItems,
                currentDestination = currentDestination,
                onItemClick = { item ->
                    when (item) {
                        BottomNavItem.Scan -> onNavigateToObjectScan()
                        BottomNavItem.Entertainment -> launchEntertainment()
                        BottomNavItem.Profile -> onNavigateToProfile()
                        else -> {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AuthScreen.Home.route,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(AuthScreen.Home.route) {
                HomeScreen(
                    viewModel = authViewModel,
                    reviewViewModel = reviewViewModel,
                    onNavigateToSetupProfile = onNavigateToSetupProfile,
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToSettings = onNavigateToSettings,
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
                    currentUnitOrder = currentUnitOrder,
                    currentUnitTitle = currentUnitTitle,
                    nextLessonTitle = nextLessonTitle,
                    onNavigateToCurriculum = onNavigateToCurriculum,
                    onLaunchEntertainment = launchEntertainment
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
                    onNavigateToAteji = onNavigateToAteji,
                    onNavigateToGrammarList = {
                        navController.navigate(AuthScreen.GrammarList.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToTranslation = onNavigateToTranslation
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

@Composable
private fun NihonStyleBottomBar(
    navItems: List<BottomNavItem>,
    currentDestination: androidx.navigation.NavDestination?,
    onItemClick: (BottomNavItem) -> Unit
) {
    val hasWp = NihonlishThemeState.hasActiveWallpaper
    val barColor = if (hasWp) InkDarkSolid.copy(alpha = 0.94f) else InkDark
    when (NihonlishThemeState.uiStyle) {
        NihonlishUiStyle.CLASSIC -> {
            Surface(
                color = barColor,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = CardBorder, thickness = 0.8.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(70.dp)
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navItems.forEach { item ->
                            val isScan = item == BottomNavItem.Scan
                            val selected = !isScan && currentDestination?.hierarchy?.any {
                                it.route == item.route
                            } == true

                            if (isScan) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onItemClick(item) }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .shadow(6.dp, CircleShape)
                                            .border(2.5.dp, InkDark, CircleShape)
                                            .background(NihonRed, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(25.dp)
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onItemClick(item) }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) NihonRedLight.copy(alpha = 0.12f) else Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = if (selected) NihonRedLight else TextSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = item.label,
                                        fontFamily = NotoSansJP,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) NihonRedLight else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            val dockShape = RoundedCornerShape(28.dp)
            val dockLedge = if (NihonlishThemeState.isDarkMode) Color(0xFF0A0C10) else Color(0xFFC9BEA8)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InkBlack)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(dockShape)
                        .background(dockLedge, dockShape)
                        .padding(bottom = 4.dp)
                ) {
                    Surface(
                        shape = dockShape,
                        color = barColor,
                        border = BorderStroke(2.dp, CardBorder),
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navItems.forEach { item ->
                                val isScan = item == BottomNavItem.Scan
                                val selected = !isScan && currentDestination?.hierarchy?.any {
                                    it.route == item.route
                                } == true

                                if (isScan) {
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val pressed by interactionSource.collectIsPressedAsState()
                                    val scanShape = RoundedCornerShape(16.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(
                                                interactionSource = interactionSource,
                                                indication = null,
                                                onClick = { onItemClick(item) }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(scanShape)
                                                .background(NihonRedDark, scanShape)
                                                .padding(
                                                    top = if (pressed) 3.dp else 0.dp,
                                                    bottom = if (pressed) 1.dp else 4.dp
                                                )
                                                .clip(scanShape)
                                                .background(NihonRedLight, scanShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onItemClick(item) }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(44.dp)
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (selected) NihonRedLight.copy(alpha = 0.16f) else Color.Transparent
                                                )
                                                .then(
                                                    if (selected) Modifier.border(
                                                        1.4.dp,
                                                        NihonRedLight.copy(alpha = 0.45f),
                                                        RoundedCornerShape(12.dp)
                                                    ) else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.label,
                                                tint = if (selected) NihonRedLight else TextSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = item.label,
                                            fontFamily = NotoSansJP,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (selected) NihonRedLight else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            Surface(
                color = barColor,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = CardBorder, thickness = 0.8.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navItems.forEach { item ->
                            val isScan = item == BottomNavItem.Scan
                            val selected = !isScan && currentDestination?.hierarchy?.any {
                                it.route == item.route
                            } == true

                            if (isScan) {
                                val sealShape = RoundedCornerShape(8.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onItemClick(item) }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(sealShape)
                                            .background(NihonRed, sealShape)
                                            .border(1.2.dp, darkenFor3DLedge(NihonRed, 0.72f), sealShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { onItemClick(item) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(2.5.dp)
                                            .background(if (selected) NihonRedLight else Color.Transparent)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = if (selected) NihonRedLight else TextSecondary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.label,
                                            fontFamily = NotoSansJP,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) NihonRedLight else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
