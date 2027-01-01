package com.group02.mobile.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.local.AppDatabase
import com.group02.mobile.data.model.alphabet.KanjiPracticeMode
import com.group02.mobile.data.repository.UserVocabularyRepository
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.group02.mobile.ui.screens.*
import com.group02.mobile.ui.screens.alphabet.*
import com.group02.mobile.ui.screens.grammar.*
import com.group02.mobile.viewmodel.AuthViewModel
import com.group02.mobile.viewmodel.KanaViewModel
import com.group02.mobile.viewmodel.KanjiViewModel
import com.group02.mobile.viewmodel.DictionaryViewModel
import com.group02.mobile.viewmodel.ReviewViewModel
import com.group02.mobile.viewmodel.GrammarViewModel
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StreakCelebrationBus
import com.group02.mobile.ui.components.StreakCelebrationHost
import com.group02.mobile.ui.theme.NihonlishShopState
import com.group02.mobile.viewmodel.NotificationViewModel
import com.group02.mobile.viewmodel.AiChatViewModel // 1. NHỚ IMPORT VIEWMODEL CỦA AI VÀO ĐÂY!
import com.group02.mobile.ui.screens.vocabulary.*
import com.group02.mobile.ui.screens.reading.ReadingPracticeScreen
import com.group02.mobile.viewmodel.ReadingPracticeViewModel
import com.group02.mobile.viewmodel.UserVocabularyViewModel
import com.group02.mobile.viewmodel.UserVocabularyViewModelFactory
import com.group02.mobile.viewmodel.CustomPracticeViewModel
import com.group02.mobile.viewmodel.CustomPracticeViewModelFactory
import com.group02.mobile.viewmodel.SharedPracticeViewModel
import com.group02.mobile.ui.screens.curriculum.CurriculumScreen
import com.group02.mobile.ui.screens.curriculum.LessonDetailScreen
import com.group02.mobile.ui.screens.curriculum.UnitTestScreen
import com.group02.mobile.ui.screens.reference.AtejiScreen
import com.group02.mobile.ui.screens.reference.CounterWordsScreen
import com.group02.mobile.ui.screens.reference.ExpressionsScreen
import com.group02.mobile.ui.screens.reference.RadicalExplorerScreen
import com.group02.mobile.ui.screens.practice.SmartPracticeScreen
import com.group02.mobile.viewmodel.CurriculumViewModel
import com.group02.mobile.viewmodel.DashboardViewModel
import com.group02.mobile.viewmodel.ReferenceViewModel
import android.app.Application
import androidx.compose.ui.platform.LocalContext

object AlphabetRoutes {
    const val ALPHABET_HOME = "alphabet_home"
    const val KANA_ROW_LIST = "kana_row_list/{kanaType}"
    const val KANA_ROW_DETAIL = "kana_row_detail/{rowId}/{kanaType}"
    const val STUDY = "kana_study/{rowId}/{kanaType}"
    const val WRITING = "kana_writing/{rowId}/{kanaType}"
    const val FLASHCARD = "kana_flashcard/{rowId}/{kanaType}"
    const val QUIZ = "kana_quiz/{rowId}/{kanaType}"
    const val CHALLENGE = "kana_challenge/{rowId}/{kanaType}"

    const val NOTIFICATION_SETTING = "notification_setting"

    const val AI_CHAT = "ai_chat_setting"
}

object CustomPracticeRoutes {
    const val STUDY = "custom_study"
    const val FLASHCARD = "custom_flashcard"
    const val QUIZ = "custom_quiz"
    const val CHALLENGE = "custom_challenge"
}

@Composable
fun AuthNavGraph() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val kanaViewModel: KanaViewModel = viewModel()
    val kanjiViewModel: KanjiViewModel = viewModel()
    val dictionaryViewModel: DictionaryViewModel = viewModel()
    val reviewViewModel: ReviewViewModel = viewModel()
    val notificationViewModel : NotificationViewModel = viewModel()
    val grammarViewModel: GrammarViewModel = viewModel()
    val aiChatViewModel: AiChatViewModel = viewModel()
    val curriculumViewModel: CurriculumViewModel = viewModel()
    val referenceViewModel: ReferenceViewModel = viewModel()
    
    // Shared Practice ViewModel at NavGraph scope
    val sharedPracticeViewModel: SharedPracticeViewModel = viewModel()

    val context = LocalContext.current
    val userVocabularyRepository = remember {
        UserVocabularyRepository(
            AppDatabase.getDatabase(context.applicationContext).userVocabularyDao()
        )
    }
    val authUiState by authViewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(authUiState.isLoggedIn, FirebaseAuth.getInstance().currentUser?.uid) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (authUiState.isLoggedIn && uid != null) {
            dictionaryViewModel.bindToUser(uid)
            kanjiViewModel.bindToUser(uid)
            curriculumViewModel.bindToUser(uid)
            reviewViewModel.startLearnedWordsSync()
            userVocabularyRepository.syncFromFirestore()
        } else {
            dictionaryViewModel.clearUserSession()
            kanjiViewModel.clearUserSession()
            curriculumViewModel.clearUserSession()
            reviewViewModel.clearUserSession()
            NihonlishBackendClient.clearSessionCache()
            StreakCelebrationBus.resetSession()
        }
    }

    StreakCelebrationHost()

    NavHost(
        navController = navController,
        startDestination = AuthScreen.Splash.route
    ) {
        // ── Splash ──────────────────────────────────────────────
        composable(
            route = AuthScreen.Splash.route,
            enterTransition = { fadeIn(animationSpec = tween(400)) },
            exitTransition = { fadeOut(animationSpec = tween(400)) }
        ) {
            val authUiState by authViewModel.uiState.collectAsState()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                authViewModel.checkAndAutoSignIn(context)
            }

            SplashScreen(
                isLoggedIn = authUiState.isLoggedIn,
                isAuthReady = authUiState.isAuthReady,
                isProfileLoaded = authUiState.isProfileLoaded,
                isProfileCompleted = authUiState.userAccount?.profileCompleted == true,
                onEnsureProfileLoaded = {
                    if (!authUiState.isLoading) {
                        authViewModel.fetchUserProfile()
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(AuthScreen.Login.route) {
                        popUpTo(AuthScreen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(AuthScreen.Main.route) {
                        popUpTo(AuthScreen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToSetupProfile = {
                    navController.navigate(AuthScreen.SetupProfile.route) {
                        popUpTo(AuthScreen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // Notification
        composable(
            route = AlphabetRoutes.NOTIFICATION_SETTING,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            NotificationSettingScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = notificationViewModel
            )
        }

        // ── Login ───────────────────────────────────────────────
        composable(
            route = AuthScreen.Login.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            }
        ) {
            val authUiState by authViewModel.uiState.collectAsState()
            LoginScreen(
                viewModel = authViewModel,
                isAuthReady = authUiState.isAuthReady,
                isRestoringSession = authUiState.isRestoringSession,
                onNavigateToRegister = {
                    navController.navigate(AuthScreen.Register.route)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(AuthScreen.ForgotPassword.route)
                },
                onNavigateToHome = {
                    navController.navigate(AuthScreen.Main.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToSetupProfile = {
                    navController.navigate(AuthScreen.SetupProfile.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }


        // ── Register ────────────────────────────────────────────
        composable(
            route = AuthScreen.Register.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            }
        ) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onNavigateToHome = {
                    navController.navigate(AuthScreen.Main.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToSetupProfile = {
                    navController.navigate(AuthScreen.SetupProfile.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // ── Forgot Password ─────────────────────────────────────
        composable(
            route = AuthScreen.ForgotPassword.route,
            enterTransition = {
                slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            ForgotPasswordScreen(
                viewModel = authViewModel,
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        // ── Main (With Bottom Nav) ──────────────────────────────────
        composable(
            route = AuthScreen.Main.route,
            enterTransition = { fadeIn(animationSpec = tween(500)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            val completedLessonIds by curriculumViewModel.completedLessonIds.collectAsState()
            val completedUnitIds by curriculumViewModel.completedUnitIds.collectAsState()
            val curriculumUnits by curriculumViewModel.units.collectAsState()
            val totalLessonsCount = curriculumUnits.sumOf { it.lessons.size }.takeIf { it > 0 } ?: 79
            val activeUnit = curriculumUnits.firstOrNull { unit ->
                unit.id !in completedUnitIds || unit.lessons.any { it.id !in completedLessonIds }
            } ?: curriculumUnits.lastOrNull()
            val currentUnitOrder = activeUnit?.unitOrder ?: 1
            val currentUnitTitle = activeUnit?.titleVi.orEmpty()
            val nextLessonTitle = activeUnit?.lessons?.firstOrNull { it.id !in completedLessonIds }?.titleVi.orEmpty()

            MainScreen(
                authViewModel = authViewModel,
                reviewViewModel = reviewViewModel,
                grammarViewModel = grammarViewModel,
                kanjiViewModel = kanjiViewModel,
                onNavigateToSetupProfile = {
                    navController.navigate(AuthScreen.SetupProfile.route) {
                        popUpTo(AuthScreen.Main.route) { inclusive = true }
                    }
                },
                onNavigateToProfile = {
                    navController.navigate(AuthScreen.Profile.route)
                },
                onNavigateToSettings = {
                    navController.navigate(AuthScreen.Settings.route)
                },
                onNavigateToAlphabet = {
                    navController.navigate(AlphabetRoutes.ALPHABET_HOME)
                },
                onNavigateToKanjiList = { level ->
                    navController.navigate(AuthScreen.KanjiList.createRoute(level))
                },
                onNavigateToDictionary = { level ->
                    navController.navigate(AuthScreen.Dictionary.createRoute(level))
                },
                onNavigateToNotificationSetting = {
                    navController.navigate(AlphabetRoutes.NOTIFICATION_SETTING)
                },
                onNavigateToReview = {
                    navController.navigate(AuthScreen.Review.route)
                },
                onNavigateToDailyLesson = {
                    navController.navigate(AuthScreen.DailyLesson.route)
                },
                onNavigateToOmikuji = {
                    navController.navigate(AuthScreen.Omikuji.route)
                },
                onNavigateToShop = {
                    navController.navigate(AuthScreen.Shop.route)
                },
                onNavigateToDailyQuests = {
                    navController.navigate(AuthScreen.DailyQuests.route)
                },
                onNavigateToFriends = { tab ->
                    navController.navigate(AuthScreen.Friends.createRoute(tab))
                },
                onNavigateToGrammarLevel = { level ->
                    navController.navigate(AuthScreen.GrammarLevel.createRoute(level))
                },
                onNavigateToAiChat = {
                    navController.navigate(AlphabetRoutes.AI_CHAT)
                },
                onNavigateToReadingPractice = {
                    navController.navigate(AuthScreen.ReadingPractice.route)
                },
                onNavigateToDashboard = {
                    navController.navigate(AuthScreen.Dashboard.route)
                },
                onNavigateToCustomPractice = {
                    navController.navigate(AuthScreen.CustomPracticeSetup.route)
                },
                onNavigateToTranslation = {
                    navController.navigate(AuthScreen.Translation.route)
                },
                onNavigateToObjectScan = {
                    navController.navigate(AuthScreen.ObjectScan.route)
                },
                onSignOut = {
                    dictionaryViewModel.clearUserSession()
                    kanjiViewModel.clearUserSession()
                    curriculumViewModel.clearUserSession()
                    reviewViewModel.clearUserSession()
                    NihonlishBackendClient.clearSessionCache()
                    NihonlishShopState.clearSession()
                    scope.launch {
                        userVocabularyRepository.clearLocalData()
                        authViewModel.signOut()
                        navController.navigate(AuthScreen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                completedLessonsCount = completedLessonIds.size,
                totalLessonsCount = totalLessonsCount,
                currentUnitOrder = currentUnitOrder,
                currentUnitTitle = currentUnitTitle,
                nextLessonTitle = nextLessonTitle,
                onNavigateToCurriculum = {
                    navController.navigate(AuthScreen.Curriculum.route)
                },
                onNavigateToRadicals = {
                    navController.navigate(AuthScreen.RadicalExplorer.route)
                },
                onNavigateToCounters = {
                    navController.navigate(AuthScreen.CounterWords.route)
                },
                onNavigateToExpressions = {
                    navController.navigate(AuthScreen.Expressions.route)
                },
                onNavigateToAteji = {
                    navController.navigate(AuthScreen.Ateji.route)
                },
                onNavigateToSmartPractice = { mode, level, count ->
                    navController.navigate(AuthScreen.SmartPractice.createRoute(mode, level, count))
                },
                onNavigateToKanjiPractice = {
                    navController.navigate(AuthScreen.KanjiPractice.createRoute(null, KanjiPracticeMode.SRS_FLASHCARD.name))
                }
            )
        }

        // ── Home ──────────────────────────────────
        // Keeping this route for backward compatibility if needed, 
        // but it's now primarily inside MainScreen's NavHost
        /*
        composable(
            route = AuthScreen.Home.route,
            ...
        ) { ... }
        */


        // ── Grammar List (Level Picker) ───────────────────────────
        composable(
            route = AuthScreen.GrammarList.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            GrammarListScreen(
                viewModel = grammarViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLevel = { level ->
                    navController.navigate(AuthScreen.GrammarLevel.createRoute(level))
                }
            )
        }

        // ── Grammar Level (list of grammar for one level) ─────────
        composable(
            route = AuthScreen.GrammarLevel.route,
            arguments = listOf(navArgument("level") { type = NavType.StringType }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val level = backStackEntry.arguments?.getString("level") ?: "N5"
            GrammarLevelScreen(
                level = level,
                viewModel = grammarViewModel,
                onNavigateBack = { navController.popBackStack() },
                onGrammarClick = { grammar ->
                    navController.navigate(AuthScreen.GrammarDetail.createRoute(grammar.id.ifBlank { grammar.title }))
                }
            )
        }

        // ── Grammar Detail ────────────────────────────────────────
        composable(
            route = AuthScreen.GrammarDetail.route,
            arguments = listOf(navArgument("title") { type = NavType.StringType }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val key = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("title") ?: "", "UTF-8")
            LaunchedEffect(key) {
                grammarViewModel.loadGrammarDetail(key)
            }
            val grammar by grammarViewModel.selectedGrammar.collectAsState()
            val relatedGrammar by grammarViewModel.relatedGrammar.collectAsState()
            val relatedWords by grammarViewModel.relatedWords.collectAsState()
            val corpusSentences by grammarViewModel.corpusSentences.collectAsState()
            val grammarExercises by grammarViewModel.grammarExercises.collectAsState()

            if (grammar != null) {
                GrammarDetailScreen(
                    grammar = grammar!!,
                    relatedGrammar = relatedGrammar,
                    relatedWords = relatedWords,
                    corpusSentences = corpusSentences,
                    exercises = grammarExercises,
                    onExerciseCompleted = { score, total ->
                        grammarViewModel.recordGrammarExerciseResult(score, total)
                    },
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToGrammar = { rel ->
                        navController.navigate(AuthScreen.GrammarDetail.createRoute(rel.id.ifBlank { rel.title }))
                    },
                    onNavigateToWord = { wordId ->
                        navController.navigate(AuthScreen.WordDetail.createRoute(wordId))
                    }
                )
            }
        }

        // ── Setup Profile ───────────────────────────────────────
        composable(
            route = AuthScreen.SetupProfile.route,
            enterTransition = {
                slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            val authUiState by authViewModel.uiState.collectAsState()
            val isEditMode = authUiState.userAccount?.profileCompleted == true
            SetupProfileScreen(
                viewModel = authViewModel,
                onNavigateToHome = {
                    navController.navigate(AuthScreen.Main.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToPlacementTest = {
                    navController.navigate(AuthScreen.PlacementTest.createRoute(retake = false)) {
                        popUpTo(AuthScreen.SetupProfile.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSignOut = {
                    dictionaryViewModel.clearUserSession()
                    reviewViewModel.clearUserSession()
                    NihonlishBackendClient.clearSessionCache()
                    NihonlishShopState.clearSession()
                    scope.launch {
                        userVocabularyRepository.clearLocalData()
                        authViewModel.signOut()
                        navController.navigate(AuthScreen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                isEditMode = isEditMode
            )
        }

        // ── Placement Test (N5 → N1) ─────────────────────────────
        composable(
            route = AuthScreen.PlacementTest.route,
            arguments = listOf(navArgument("retake") {
                type = NavType.BoolType
                defaultValue = false
            }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val isRetake = backStackEntry.arguments?.getBoolean("retake") ?: false
            val authUiState by authViewModel.uiState.collectAsState()
            PlacementTestScreen(
                isRetake = isRetake,
                isSaving = authUiState.isLoading,
                saveError = authUiState.errorMessage,
                onConfirmLevel = { level ->
                    authViewModel.completePlacementTest(
                        assignedLevel = level,
                        isRetake = isRetake,
                        onSuccess = {
                            if (isRetake) {
                                navController.popBackStack()
                            } else {
                                navController.navigate(AuthScreen.Main.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    )
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ── Profile ─────────────────────────────────────────────
        composable(
            route = AuthScreen.Profile.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            ProfileScreen(
                viewModel = authViewModel,
                kanjiViewModel = kanjiViewModel,
                curriculumViewModel = curriculumViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToEdit = {
                    navController.navigate(AuthScreen.SetupProfile.route)
                },
                onNavigateToChangePassword = {
                    navController.navigate(AuthScreen.ChangePassword.route)
                },
                onNavigateToPlacementTest = {
                    navController.navigate(AuthScreen.PlacementTest.createRoute(retake = true))
                },
                onNavigateToDashboard = {
                    navController.navigate(AuthScreen.Dashboard.route)
                },
                onNavigateToNotificationSetting = {
                    navController.navigate(AlphabetRoutes.NOTIFICATION_SETTING)
                },
                onNavigateToSettings = {
                    navController.navigate(AuthScreen.Settings.route)
                },
                onNavigateToShop = {
                    navController.navigate(AuthScreen.Shop.route)
                },
                onNavigateToFriends = { tab ->
                    navController.navigate(AuthScreen.Friends.createRoute(tab))
                },
                onSignOut = {
                    dictionaryViewModel.clearUserSession()
                    kanjiViewModel.clearUserSession()
                    curriculumViewModel.clearUserSession()
                    reviewViewModel.clearUserSession()
                    NihonlishBackendClient.clearSessionCache()
                    NihonlishShopState.clearSession()
                    scope.launch {
                        userVocabularyRepository.clearLocalData()
                        authViewModel.signOut()
                        navController.navigate(AuthScreen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        // ── Settings ────────────────────────────────────────────
        composable(
            route = AuthScreen.Settings.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            val authState by authViewModel.uiState.collectAsState()
            SettingsScreen(
                hasPasswordProvider = authState.hasPasswordProvider,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToEditProfile = {
                    navController.navigate(AuthScreen.SetupProfile.route)
                },
                onNavigateToChangePassword = {
                    navController.navigate(AuthScreen.ChangePassword.route)
                },
                onNavigateToShop = {
                    navController.navigate(AuthScreen.Shop.route)
                },
                onSignOut = {
                    dictionaryViewModel.clearUserSession()
                    kanjiViewModel.clearUserSession()
                    curriculumViewModel.clearUserSession()
                    reviewViewModel.clearUserSession()
                    NihonlishBackendClient.clearSessionCache()
                    NihonlishShopState.clearSession()
                    scope.launch {
                        userVocabularyRepository.clearLocalData()
                        authViewModel.signOut()
                        navController.navigate(AuthScreen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        // ── Change Password ──────────────────────────────────────
        composable(
            route = AuthScreen.ChangePassword.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            ChangePasswordScreen(
                viewModel = authViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        // ── Alphabet Module ──────────────────────────────────────
        composable(
            route = AlphabetRoutes.ALPHABET_HOME,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            AlphabetHomeScreen(
                onNavigateBack = { navController.popBackStack() },
                onSelectKanaType = { type ->
                    val typeStr = type.name
                    navController.navigate("kana_row_list/$typeStr")
                }
            )
        }

        composable(
            route = AlphabetRoutes.KANA_ROW_LIST,
            arguments = listOf(navArgument("kanaType") { type = NavType.StringType }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val kanaTypeStr = backStackEntry.arguments?.getString("kanaType") ?: KanaType.HIRAGANA.name
            val kanaType = KanaType.valueOf(kanaTypeStr)

            KanaRowListScreen(
                kanaType = kanaType,
                onNavigateBack = { navController.popBackStack() },
                onRowSelected = { row, type ->
                    navController.navigate("kana_row_detail/${row.rowId}/${type.name}")
                },
                onNavigateToWriting = { row, type ->
                    navController.navigate("kana_writing/${row.rowId}/${type.name}")
                }
            )
        }

        composable(
            route = AlphabetRoutes.KANA_ROW_DETAIL,
            arguments = listOf(
                navArgument("rowId") { type = NavType.StringType },
                navArgument("kanaType") { type = NavType.StringType }
            ),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val rowId = backStackEntry.arguments?.getString("rowId") ?: ""
            val kanaTypeStr = backStackEntry.arguments?.getString("kanaType") ?: KanaType.HIRAGANA.name
            val kanaType = KanaType.valueOf(kanaTypeStr)

            KanaRowDetailScreen(
                rowId = rowId,
                kanaType = kanaType,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToStudy = { navController.navigate("kana_study/$rowId/$kanaTypeStr") },
                onNavigateToWriting = { navController.navigate("kana_writing/$rowId/$kanaTypeStr") },
                onNavigateToFlashCard = { navController.navigate("kana_flashcard/$rowId/$kanaTypeStr") },
                onNavigateToQuiz = { navController.navigate("kana_quiz/$rowId/$kanaTypeStr") },
                onNavigateToChallenge = { navController.navigate("kana_challenge/$rowId/$kanaTypeStr") }
            )
        }

        composable(
            route = AlphabetRoutes.STUDY,
            arguments = listOf(
                navArgument("rowId") { type = NavType.StringType },
                navArgument("kanaType") { type = NavType.StringType }
            ),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() }
        ) { backStackEntry ->
            val rowId = backStackEntry.arguments?.getString("rowId") ?: ""
            val kanaTypeStr = backStackEntry.arguments?.getString("kanaType") ?: KanaType.HIRAGANA.name
            val kanaType = KanaType.valueOf(kanaTypeStr)

            KanaStudyRoute(
                rowId = rowId,
                kanaType = kanaType,
                viewModel = kanaViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = AlphabetRoutes.WRITING,
            arguments = listOf(
                navArgument("rowId") { type = NavType.StringType },
                navArgument("kanaType") { type = NavType.StringType }
            ),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() }
        ) { backStackEntry ->
            val rowId = backStackEntry.arguments?.getString("rowId") ?: ""
            val kanaTypeStr = backStackEntry.arguments?.getString("kanaType") ?: KanaType.HIRAGANA.name
            val kanaType = KanaType.valueOf(kanaTypeStr)

            WritingPracticeScreen(
                rowId = rowId,
                kanaType = kanaType,
                viewModel = kanaViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = AlphabetRoutes.FLASHCARD,
            arguments = listOf(
                navArgument("rowId") { type = NavType.StringType },
                navArgument("kanaType") { type = NavType.StringType }
            ),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() }
        ) { backStackEntry ->
            val rowId = backStackEntry.arguments?.getString("rowId") ?: ""
            val kanaTypeStr = backStackEntry.arguments?.getString("kanaType") ?: KanaType.HIRAGANA.name
            val kanaType = KanaType.valueOf(kanaTypeStr)

            KanaFlashCardRoute(
                rowId = rowId,
                kanaType = kanaType,
                viewModel = kanaViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = AlphabetRoutes.QUIZ,
            arguments = listOf(
                navArgument("rowId") { type = NavType.StringType },
                navArgument("kanaType") { type = NavType.StringType }
            ),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() }
        ) { backStackEntry ->
            val rowId = backStackEntry.arguments?.getString("rowId") ?: ""
            val kanaTypeStr = backStackEntry.arguments?.getString("kanaType") ?: KanaType.HIRAGANA.name
            val kanaType = KanaType.valueOf(kanaTypeStr)

            KanaQuizRoute(
                rowId = rowId,
                kanaType = kanaType,
                viewModel = kanaViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = AlphabetRoutes.CHALLENGE,
            arguments = listOf(
                navArgument("rowId") { type = NavType.StringType },
                navArgument("kanaType") { type = NavType.StringType }
            ),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() }
        ) { backStackEntry ->
            val rowId = backStackEntry.arguments?.getString("rowId") ?: ""
            val kanaTypeStr = backStackEntry.arguments?.getString("kanaType") ?: KanaType.HIRAGANA.name
            val kanaType = KanaType.valueOf(kanaTypeStr)

            KanaChallengeRoute(
                rowId = rowId,
                kanaType = kanaType,
                viewModel = kanaViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Kanji List ──────────────────────────────────────────
        composable(
            route = AuthScreen.KanjiList.route,
            arguments = listOf(navArgument("level") { 
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) { backStackEntry ->
            val level = backStackEntry.arguments?.getString("level")?.takeIf { it.isNotBlank() }
            KanjiListScreen(
                jlptLevel = level,
                viewModel = kanjiViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onKanjiClick = { kanji ->
                    navController.navigate(AuthScreen.KanjiDetail.createRoute(kanji))
                },
                onNavigateToPractice = { lvl, mode ->
                    navController.navigate(AuthScreen.KanjiPractice.createRoute(lvl, mode.name))
                },
                onNavigateToWriting = { lvl ->
                    navController.navigate(AuthScreen.KanjiWriting.createRoute(null, lvl))
                }
            )
        }

        // ── Kanji Detail ──────────────────────────────────────────
        composable(
            route = AuthScreen.KanjiDetail.route,
            arguments = listOf(navArgument("kanji") { type = NavType.StringType }),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) { backStackEntry ->
            val kanji = backStackEntry.arguments?.getString("kanji") ?: ""
            KanjiDetailScreen(
                kanji = kanji,
                viewModel = kanjiViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToKanji = { nextKanji ->
                    navController.navigate(AuthScreen.KanjiDetail.createRoute(nextKanji))
                },
                onNavigateToWriting = { k, lvl ->
                    navController.navigate(AuthScreen.KanjiWriting.createRoute(k, lvl))
                },
                onNavigateToConfusableDrill = { focus, lvl ->
                    navController.navigate(
                        AuthScreen.KanjiPractice.createRoute(lvl, KanjiPracticeMode.CONFUSABLE_DRILL.name, focus)
                    )
                },
                onNavigateToWord = { wordId ->
                    navController.navigate(AuthScreen.WordDetail.createRoute(wordId))
                }
            )
        }

        // ── Kanji Practice (SRS / Hán-Việt / Từ ghép / Dễ nhầm) ───
        composable(
            route = AuthScreen.KanjiPractice.route,
            arguments = listOf(
                navArgument("level") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("mode") { type = NavType.StringType; defaultValue = "SRS_FLASHCARD" },
                navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null }
            ),
            enterTransition = {
                slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(350)) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(350)) + fadeOut(animationSpec = tween(350))
            }
        ) { backStackEntry ->
            val lvl = backStackEntry.arguments?.getString("level")?.takeIf { it.isNotBlank() }
            val modeName = backStackEntry.arguments?.getString("mode") ?: "SRS_FLASHCARD"
            val mode = runCatching { KanjiPracticeMode.valueOf(modeName) }.getOrDefault(KanjiPracticeMode.SRS_FLASHCARD)
            val focus = backStackEntry.arguments?.getString("focus")?.takeIf { it.isNotBlank() }
            KanjiPracticeScreen(
                initialLevel = lvl,
                initialMode = mode,
                focusKanji = focus,
                viewModel = kanjiViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDetail = { k -> navController.navigate(AuthScreen.KanjiDetail.createRoute(k)) }
            )
        }

        // ── Kanji Writing (ML Kit Digital Ink) ────────────────────
        composable(
            route = AuthScreen.KanjiWriting.route,
            arguments = listOf(
                navArgument("kanji") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("level") { type = NavType.StringType; nullable = true; defaultValue = null }
            ),
            enterTransition = {
                slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(350)) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(350)) + fadeOut(animationSpec = tween(350))
            }
        ) { backStackEntry ->
            val k = backStackEntry.arguments?.getString("kanji")?.takeIf { it.isNotBlank() }
            val lvl = backStackEntry.arguments?.getString("level")?.takeIf { it.isNotBlank() }
            KanjiWritingScreen(
                initialKanji = k,
                level = lvl,
                viewModel = kanjiViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Dictionary ────────────────────────────────────────────
        composable(
            route = AuthScreen.Dictionary.route,
            arguments = listOf(navArgument("level") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) { backStackEntry ->
            val level = backStackEntry.arguments?.getString("level")?.takeIf { it.isNotBlank() }
            
            // Set level if provided
            LaunchedEffect(level) {
                if (level != null) {
                    dictionaryViewModel.setLevel(level)
                }
            }

            DictionaryScreen(
                viewModel = dictionaryViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToMyVocabulary = {
                    navController.navigate(AuthScreen.MyVocabulary.route)
                },
                onWordClick = { wordId ->
                    navController.navigate(AuthScreen.WordDetail.createRoute(wordId))
                }
            )
        }

        // ── Word Detail (Rich Offline) ────────────────────────────
        composable(
            route = AuthScreen.WordDetail.route,
            arguments = listOf(navArgument("wordId") { type = NavType.StringType }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val wordId = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("wordId") ?: "", "UTF-8")
            WordDetailScreen(
                wordId = wordId,
                viewModel = dictionaryViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToKanji = { k ->
                    navController.navigate(AuthScreen.KanjiDetail.createRoute(k))
                },
                onNavigateToWord = { nextWordId ->
                    navController.navigate(AuthScreen.WordDetail.createRoute(nextWordId))
                },
                onNavigateToGrammar = { gid ->
                    navController.navigate(AuthScreen.GrammarDetail.createRoute(gid))
                }
            )
        }

        // ── N5 Curriculum ─────────────────────────────────────────
        composable(
            route = AuthScreen.Curriculum.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            CurriculumScreen(
                viewModel = curriculumViewModel,
                onNavigateBack = { navController.popBackStack() },
                onLessonClick = { lessonId ->
                    navController.navigate(AuthScreen.LessonDetail.createRoute(lessonId))
                },
                onUnitTestClick = { unitId ->
                    navController.navigate(AuthScreen.UnitTest.createRoute(unitId))
                }
            )
        }

        // ── Unit Mastery Test ─────────────────────────────────────
        composable(
            route = AuthScreen.UnitTest.route,
            arguments = listOf(navArgument("unitId") { type = NavType.StringType }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val unitId = backStackEntry.arguments?.getString("unitId") ?: ""
            val authUiState by authViewModel.uiState.collectAsState()
            UnitTestScreen(
                unitId = unitId,
                viewModel = curriculumViewModel,
                playerName = authUiState.userProfile?.displayName.orEmpty(),
                playerAvatarUrl = authUiState.userProfile?.avatarUrl.orEmpty(),
                playerLevel = authUiState.userProfile?.studyLevel.orEmpty().ifBlank { "N5" },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Lesson Detail ─────────────────────────────────────────
        composable(
            route = AuthScreen.LessonDetail.route,
            arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString("lessonId") ?: ""
            LessonDetailScreen(
                lessonId = lessonId,
                viewModel = curriculumViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToWord = { wordId ->
                    navController.navigate(AuthScreen.WordDetail.createRoute(wordId))
                },
                onNavigateToKanji = { k ->
                    navController.navigate(AuthScreen.KanjiDetail.createRoute(k))
                },
                onNavigateToGrammar = { gid ->
                    navController.navigate(AuthScreen.GrammarDetail.createRoute(gid))
                },
                onNavigateToKanaHub = { type ->
                    navController.navigate("kana_row_list/${type.name}")
                }
            )
        }

        // ── Reference Hub Screens ─────────────────────────────────
        composable(
            route = AuthScreen.RadicalExplorer.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            RadicalExplorerScreen(
                viewModel = referenceViewModel,
                onNavigateBack = { navController.popBackStack() },
                onKanjiClick = { k ->
                    navController.navigate(AuthScreen.KanjiDetail.createRoute(k))
                }
            )
        }

        composable(
            route = AuthScreen.CounterWords.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            CounterWordsScreen(
                viewModel = referenceViewModel,
                onNavigateBack = { navController.popBackStack() },
                onWordClick = { wordId ->
                    navController.navigate(AuthScreen.WordDetail.createRoute(wordId))
                }
            )
        }

        composable(
            route = AuthScreen.Expressions.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            ExpressionsScreen(
                viewModel = referenceViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = AuthScreen.Ateji.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            AtejiScreen(
                viewModel = referenceViewModel,
                onNavigateBack = { navController.popBackStack() },
                onWordClick = { wordId ->
                    navController.navigate(AuthScreen.WordDetail.createRoute(wordId))
                }
            )
        }

        // ── Review SRS ────────────────────────────────────────────
        composable(
            route = AuthScreen.Review.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            ReviewScreen(
                viewModel = reviewViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ── Daily Lesson ──────────────────────────────────────────
        composable(
            route = AuthScreen.DailyLesson.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            DailyLessonScreen(
                viewModel = reviewViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ── Daily Omikuji Fortune ──────────────────────────────────
        composable(
            route = AuthScreen.Omikuji.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            OmikujiScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToKanji = { kanji ->
                    navController.navigate(AuthScreen.KanjiDetail.createRoute(kanji))
                },
                onNavigateToShop = {
                    navController.navigate(AuthScreen.Shop.route)
                },
                onNavigateToPublicProfile = { uid ->
                    navController.navigate(AuthScreen.PublicProfile.createRoute(uid))
                }
            )
        }

        // ── Friends & Japanese Postcards Inbox ────────────────────
        composable(
            route = AuthScreen.Friends.route,
            arguments = listOf(
                navArgument("tab") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            ),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) { backStackEntry ->
            val tab = backStackEntry.arguments?.getInt("tab") ?: 0
            FriendsScreen(
                initialTab = tab,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToPublicProfile = { uid ->
                    navController.navigate(AuthScreen.PublicProfile.createRoute(uid))
                }
            )
        }

        // ── Public Learner Profile ────────────────────────────────
        composable(
            route = AuthScreen.PublicProfile.route,
            arguments = listOf(
                navArgument("uid") { type = NavType.StringType }
            ),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) { backStackEntry ->
            val encodedUid = backStackEntry.arguments?.getString("uid").orEmpty()
            val targetUid = runCatching {
                java.net.URLDecoder.decode(encodedUid, "UTF-8")
            }.getOrDefault(encodedUid)
            PublicProfileScreen(
                targetUid = targetUid,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ── Shop (Omamori, UI Styles, Art Wallpapers) ─────────────
        composable(
            route = AuthScreen.Shop.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            ShopScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ── Daily Quests & Milestone Chests ───────────────────────
        composable(
            route = AuthScreen.DailyQuests.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            DailyQuestsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToOmikuji = {
                    navController.navigate(AuthScreen.Omikuji.route)
                },
                onNavigateToCurriculum = {
                    navController.navigate(AuthScreen.Curriculum.route)
                },
                onNavigateToReview = {
                    navController.navigate(AuthScreen.Review.route)
                }
            )
        }

        // ── Smart Active-Recall Practice ─────────────────────────
        composable(
            route = AuthScreen.SmartPractice.route,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("level") { type = NavType.StringType },
                navArgument("count") { type = NavType.IntType }
            ),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) { backStackEntry ->
            val mode = backStackEntry.arguments?.getString("mode") ?: "MIXED"
            val level = backStackEntry.arguments?.getString("level") ?: "N5"
            val count = backStackEntry.arguments?.getInt("count") ?: 10
            SmartPracticeScreen(
                modeName = mode,
                level = level,
                count = count,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Reading Practice ──────────────────────────────────────
        composable(
            route = AuthScreen.ReadingPractice.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            ReadingPracticeScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = viewModel<ReadingPracticeViewModel>()
            )
        }

        // ── AI Chat ───────────────────────────────────────────────
        composable(
            route = AlphabetRoutes.AI_CHAT,
            enterTransition = {
                slideInHorizontally(initialOffsetX = { it }) + fadeIn()
            },
            exitTransition = {
                slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
            }
        ) {
            AiChatScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = aiChatViewModel
            )
        }

        // ── My Vocabulary ────────────────────────────────────────
        composable(
            route = AuthScreen.MyVocabulary.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            val context = LocalContext.current
            val factory =
                UserVocabularyViewModelFactory(context.applicationContext as Application)

            val userVocabViewModel: UserVocabularyViewModel =
                viewModel(factory = factory)

            MyVocabularyScreen(
                viewModel = userVocabViewModel,
                onNavigateToAddEdit = { id ->
                    navController.navigate(
                        AuthScreen.AddEditVocabulary.createRoute(id)
                    )
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ── Add/Edit Vocabulary ──────────────────────────────────
        composable(
            route = AuthScreen.AddEditVocabulary.route,
            arguments = listOf(
                navArgument("vocabularyId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) { backStackEntry ->

            val vocabularyId =
                backStackEntry.arguments
                    ?.getString("vocabularyId")
                    ?.takeIf { it.isNotBlank() }

            val context = LocalContext.current
            val factory =
                UserVocabularyViewModelFactory(context.applicationContext as Application)

            val userVocabViewModel: UserVocabularyViewModel =
                viewModel(factory = factory)

            AddEditVocabularyScreen(
                vocabularyId = vocabularyId,
                viewModel = userVocabViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ── Custom Practice Setup ────────────────────────────────
        composable(
            route = AuthScreen.CustomPracticeSetup.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            val context = LocalContext.current
            val factory =
                CustomPracticeViewModelFactory(context.applicationContext as Application)

            val customPracticeViewModel: CustomPracticeViewModel =
                viewModel(factory = factory)

            CustomPracticeSetupScreen(
                viewModel = customPracticeViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onStartPractice = { session ->
                    sharedPracticeViewModel.loadSession(session)

                    when (session.mode) {
                        com.group02.mobile.data.model.vocabulary.PracticeMode.STUDY ->
                            navController.navigate(CustomPracticeRoutes.STUDY)

                        com.group02.mobile.data.model.vocabulary.PracticeMode.FLASHCARD ->
                            navController.navigate(CustomPracticeRoutes.FLASHCARD)

                        com.group02.mobile.data.model.vocabulary.PracticeMode.QUIZ ->
                            navController.navigate(CustomPracticeRoutes.QUIZ)

                        com.group02.mobile.data.model.vocabulary.PracticeMode.CHALLENGE ->
                            navController.navigate(CustomPracticeRoutes.CHALLENGE)
                    }
                }
            )
        }

        // ── Custom Practice Routes ───────────────────────────────
        composable(CustomPracticeRoutes.STUDY) {
            CustomStudyRoute(
                viewModel = sharedPracticeViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(CustomPracticeRoutes.FLASHCARD) {
            CustomFlashCardRoute(
                viewModel = sharedPracticeViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(CustomPracticeRoutes.QUIZ) {
            CustomQuizRoute(
                viewModel = sharedPracticeViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(CustomPracticeRoutes.CHALLENGE) {
            CustomChallengeRoute(
                viewModel = sharedPracticeViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Dashboard & Stats ────────────────────────────────────
        composable(
            route = AuthScreen.Dashboard.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            val dashboardViewModel: DashboardViewModel = viewModel()
            DashboardScreen(
                viewModel = dashboardViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Translation ──────────────────────────────────────────
        composable(
            route = AuthScreen.Translation.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            TranslationScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Object Scan ──────────────────────────────────────────
        composable(
            route = AuthScreen.ObjectScan.route,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() }
        ) {
            ObjectScanScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
