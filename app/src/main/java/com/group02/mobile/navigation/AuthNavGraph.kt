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
import com.group02.mobile.viewmodel.DashboardViewModel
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
            reviewViewModel.startLearnedWordsSync()
            userVocabularyRepository.syncFromFirestore()
        } else {
            dictionaryViewModel.clearUserSession()
            kanjiViewModel.clearUserSession()
            reviewViewModel.clearUserSession()
        }
    }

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
                onNavigateToLogin = {
                    navController.navigate(AuthScreen.Login.route) {
                        popUpTo(AuthScreen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(AuthScreen.Main.route) {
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
            MainScreen(
                authViewModel = authViewModel,
                reviewViewModel = reviewViewModel,
                grammarViewModel = grammarViewModel,
                onNavigateToSetupProfile = {
                    navController.navigate(AuthScreen.SetupProfile.route) {
                        popUpTo(AuthScreen.Main.route) { inclusive = true }
                    }
                },
                onNavigateToProfile = {
                    navController.navigate(AuthScreen.Profile.route)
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
                    reviewViewModel.clearUserSession()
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
                    navController.navigate(AuthScreen.GrammarDetail.createRoute(grammar.title))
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
            val title = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("title") ?: "", "UTF-8")
            val grammarList by grammarViewModel.grammarList.collectAsState()
            val grammar = grammarList.find { it.title == title }

            if (grammar != null) {
                GrammarDetailScreen(
                    grammar = grammar,
                    onNavigateBack = { navController.popBackStack() }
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
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSignOut = {
                    dictionaryViewModel.clearUserSession()
                    reviewViewModel.clearUserSession()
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
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToEdit = {
                    navController.navigate(AuthScreen.SetupProfile.route)
                },
                onNavigateToChangePassword = {
                    navController.navigate(AuthScreen.ChangePassword.route)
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
                onRowSelected = { row ->
                    navController.navigate("kana_row_detail/${row.rowId}/$kanaTypeStr")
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
