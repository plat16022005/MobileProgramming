package com.group02.mobile.navigation

sealed class AuthScreen(val route: String) {
    object Splash : AuthScreen("splash")
    object Login : AuthScreen("login")
    object Register : AuthScreen("register")
    object ForgotPassword : AuthScreen("forgot_password")
    object Home : AuthScreen("home")
    object Main : AuthScreen("main")
    object DictionarySelection : AuthScreen("dictionary_selection")
    object PracticeSelection : AuthScreen("practice_selection")
    object SetupProfile : AuthScreen("setup_profile")
    object PlacementTest : AuthScreen("placement_test?retake={retake}") {
        fun createRoute(retake: Boolean = false) = "placement_test?retake=$retake"
    }
    object Profile : AuthScreen("profile")
    object Settings : AuthScreen("settings")
    object ChangePassword : AuthScreen("change_password")
    object KanjiList : AuthScreen("kanji_list?level={level}") {
        fun createRoute(level: String? = null) = "kanji_list?level=${level ?: ""}"
    }
    object KanjiDetail : AuthScreen("kanji_detail/{kanji}") {
        fun createRoute(kanji: String) = "kanji_detail/$kanji"
    }
    object KanjiPractice : AuthScreen("kanji_practice?level={level}&mode={mode}&focus={focus}") {
        fun createRoute(level: String? = null, mode: String = "SRS_FLASHCARD", focus: String? = null) =
            "kanji_practice?level=${level ?: ""}&mode=$mode&focus=${focus ?: ""}"
    }
    object KanjiWriting : AuthScreen("kanji_writing?kanji={kanji}&level={level}") {
        fun createRoute(kanji: String? = null, level: String? = null) =
            "kanji_writing?kanji=${kanji ?: ""}&level=${level ?: ""}"
    }
    object Dictionary : AuthScreen("dictionary?level={level}") {
        fun createRoute(level: String? = null) = "dictionary?level=${level ?: ""}"
    }
    object WordDetail : AuthScreen("word_detail/{wordId}") {
        fun createRoute(wordId: String) = "word_detail/${java.net.URLEncoder.encode(wordId, "UTF-8")}"
    }
    object Curriculum : AuthScreen("curriculum")
    object LessonDetail : AuthScreen("lesson_detail/{lessonId}") {
        fun createRoute(lessonId: String) = "lesson_detail/$lessonId"
    }
    object UnitTest : AuthScreen("unit_test/{unitId}") {
        fun createRoute(unitId: String) = "unit_test/$unitId"
    }
    object RadicalExplorer : AuthScreen("radical_explorer")
    object CounterWords : AuthScreen("counter_words")
    object Expressions : AuthScreen("expressions")
    object Ateji : AuthScreen("ateji")
    object Review : AuthScreen("review")
    object DailyLesson : AuthScreen("daily_lesson")
    object DailyQuests : AuthScreen("daily_quests")
    object Omikuji : AuthScreen("omikuji")
    object Shop : AuthScreen("shop")
    object Friends : AuthScreen("friends?tab={tab}") {
        fun createRoute(tab: Int = 0) = "friends?tab=$tab"
    }
    object PublicProfile : AuthScreen("public_profile/{uid}") {
        fun createRoute(uid: String) = "public_profile/${java.net.URLEncoder.encode(uid, "UTF-8")}"
    }
    object GrammarList : AuthScreen("grammar_list")
    object GrammarLevel : AuthScreen("grammar_level/{level}") {
        fun createRoute(level: String) = "grammar_level/$level"
    }
    object GrammarDetail : AuthScreen("grammar_detail/{title}") {
        fun createRoute(title: String) = "grammar_detail/${java.net.URLEncoder.encode(title, "UTF-8")}"
    }

    object MyVocabulary : AuthScreen("my_vocabulary")
    object AddEditVocabulary : AuthScreen("add_edit_vocabulary?vocabularyId={vocabularyId}") {
        fun createRoute(vocabularyId: String?) = "add_edit_vocabulary?vocabularyId=${vocabularyId ?: ""}"
    }
    object CustomPracticeSetup : AuthScreen("custom_practice_setup")
    object SmartPractice : AuthScreen("smart_practice/{mode}/{level}/{count}") {
        fun createRoute(mode: String, level: String, count: Int) = "smart_practice/$mode/$level/$count"
    }
    object ReadingPractice : AuthScreen("reading_practice")
    object Dashboard : AuthScreen("dashboard")
    object Translation : AuthScreen("translation")
    object ObjectScan : AuthScreen("object_scan")
}
