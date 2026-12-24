package altera.edu.app.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.ui.AlteraBackground
import altera.edu.app.feature.flashcards.FlashcardReviewScreen
import altera.edu.app.feature.flashcards.StudyScreen
import altera.edu.app.feature.home.HomeScreen
import altera.edu.app.feature.importer.CreateScreen
import altera.edu.app.feature.notes.DocumentDetailScreen
import altera.edu.app.feature.notes.NoteEditorScreen
import altera.edu.app.feature.notes.NotesScreen
import altera.edu.app.feature.profile.AboutScreen
import altera.edu.app.feature.profile.ProfileScreen
import altera.edu.app.feature.quiz.QuizScreen
import altera.edu.app.feature.summary.SummaryScreen
import altera.edu.app.feature.tutor.TutorScreen
import altera.edu.app.feature.dailylearning.ui.DailyLibraryScreen
import altera.edu.app.feature.dailylearning.ui.DailySubtestDetailScreen
import altera.edu.app.feature.dailylearning.ui.DailyMaterialDetailScreen
import altera.edu.app.feature.dailylearning.ui.LiteracyDetailScreen
import altera.edu.app.feature.habits.ui.HabitAttemptScreen
import altera.edu.app.feature.habits.ui.HabitResultScreen
import altera.edu.app.feature.habits.ui.HabitsHistoryScreen
import altera.edu.app.feature.habits.ui.HabitsScreen
import altera.edu.app.feature.tryout.ui.TryoutExamScreen
import altera.edu.app.feature.tryout.ui.TryoutResultScreen
import altera.edu.app.feature.tryout.ui.TryoutScreen

enum class AlteraDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val targetRoute: String = route,
) {
    HOME("home", "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    NOTES("notes", "Catatan", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    STUDY("study", "Belajar", Icons.Rounded.School, Icons.Outlined.School),
    PROFILE("profile", "Profil", Icons.Rounded.Person, Icons.Outlined.PersonOutline),
}

private fun NavHostController.navigateToTopLevel(destination: AlteraDestination) {
    val currentDestination = currentDestination ?: return
    if (currentDestination.hierarchy.any { it.route == destination.route }) return
    navigate(destination.targetRoute) {
        popUpTo(AlteraDestination.HOME.route) { saveState = true }
        launchSingleTop = true
        restoreState = destination != AlteraDestination.HOME
    }
}

private const val ROUTE_NOTE_EDITOR = "note_editor?docId={docId}"
private const val ROUTE_DOC_DETAIL = "document/{docId}"
private const val ROUTE_SUMMARY = "summary/{summaryId}"
private const val ROUTE_QUIZ = "quiz/{setId}"
private const val ROUTE_FLASHCARD = "flashcards/review/{deckId}"
private const val ROUTE_TUTOR = "tutor?docId={docId}&sessionId={sessionId}"
private const val ROUTE_TUTOR_LEARNING = "tutor_learning?subtestId={subtestId}&title={title}&context={context}"
private const val ROUTE_HABITS = "habits"
private const val ROUTE_HABITS_HISTORY = "habits/history"
private const val ROUTE_HABIT_ATTEMPT = "habits/attempt/{packageId}"
private const val ROUTE_HABIT_RESULT = "habits/result/{packageId}"
private const val ROUTE_TRYOUT = "tryout"
private const val ROUTE_TRYOUT_EXAM = "tryout/exam/{sessionId}"
private const val ROUTE_TRYOUT_RESULT = "tryout/result/{sessionId}"
private const val ROUTE_LITERACY_DETAIL = "literacy/{subtestId}"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_CREATE = "create"

@Composable
fun AlteraRoot() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val destinations = AlteraDestination.entries
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentTopLevel = destinations.firstOrNull { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = currentTopLevel == AlteraDestination.HOME) {
        showExitConfirm = true
    }

    AlteraBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
            if (currentTopLevel != null) {
                Surface(
                    color = AlteraPalette.Surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, AlteraPalette.Border),
                ) {
                    NavigationBar(
                        containerColor = AlteraPalette.Surface,
                        tonalElevation = 0.dp,
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentTopLevel == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navController.navigateToTopLevel(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = AlteraPalette.HeaderBlue,
                                    selectedIconColor = AlteraPalette.Primary,
                                    selectedTextColor = AlteraPalette.Primary,
                                    unselectedIconColor = Color(0xFF7B8CA5),
                                    unselectedTextColor = Color(0xFF7B8CA5),
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AlteraDestination.HOME.route,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = { fadeIn(tween(180)) },
            popExitTransition = { fadeOut(tween(140)) },
        ) {
            composable(AlteraDestination.HOME.route) {
                HomeScreen(
                    onOpenTutor = { navController.navigate("tutor") },
                    onOpenNotes = { navController.navigateToTopLevel(AlteraDestination.NOTES) },
                    onOpenStudy = { navController.navigateToTopLevel(AlteraDestination.STUDY) },
                    onOpenTryout = { navController.navigate(ROUTE_TRYOUT) },
                    onOpenHabits = { navController.navigate(ROUTE_HABITS) },
                    onOpenProfile = { navController.navigateToTopLevel(AlteraDestination.PROFILE) },
                    onOpenLiteracy = { subtestId -> navController.navigate("literacy/$subtestId") },
                )
            }
            composable(
                route = ROUTE_LITERACY_DETAIL,
                arguments = listOf(navArgument("subtestId") { type = NavType.StringType })
            ) {
                LiteracyDetailScreen(
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(AlteraDestination.HOME.route) { launchSingleTop = true }
                        }
                    },
                )
            }
            composable(ROUTE_TRYOUT) {
                TryoutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenExam = { sessionId -> navController.navigate("tryout/exam/$sessionId") },
                    onOpenResult = { sessionId -> navController.navigate("tryout/result/$sessionId") },
                )
            }
            composable(
                route = ROUTE_TRYOUT_EXAM,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) {
                TryoutExamScreen(
                    onBack = { navController.popBackStack() },
                    onFinished = { sessionId ->
                        navController.navigate("tryout/result/$sessionId") {
                            popUpTo(ROUTE_TRYOUT) { inclusive = false }
                        }
                    },
                )
            }
            composable(
                route = ROUTE_TRYOUT_RESULT,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) {
                TryoutResultScreen(
                    onBack = {
                        val popped = navController.popBackStack(ROUTE_TRYOUT, inclusive = false)
                        if (!popped) {
                            navController.navigate(ROUTE_TRYOUT) { launchSingleTop = true }
                        }
                    },
                )
            }
            composable(ROUTE_HABITS) {
                HabitsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAttempt = { packageId -> navController.navigate("habits/attempt/$packageId") },
                    onOpenResult = { packageId -> navController.navigate("habits/result/$packageId") },
                    onOpenHistory = { navController.navigate(ROUTE_HABITS_HISTORY) },
                )
            }
            composable(
                route = ROUTE_HABIT_ATTEMPT,
                arguments = listOf(navArgument("packageId") { type = NavType.StringType })
            ) {
                HabitAttemptScreen(
                    onBack = { navController.popBackStack() },
                    onFinished = { packageId ->
                        navController.navigate("habits/result/$packageId") {
                            popUpTo(ROUTE_HABITS) { inclusive = false }
                        }
                    },
                )
            }
            composable(
                route = ROUTE_HABIT_RESULT,
                arguments = listOf(navArgument("packageId") { type = NavType.StringType })
            ) {
                HabitResultScreen(
                    onBack = { navController.popBackStack() },
                    onBackToHabits = {
                        val popped = navController.popBackStack(ROUTE_HABITS, inclusive = false)
                        if (!popped) {
                            navController.navigate(ROUTE_HABITS) { launchSingleTop = true }
                        }
                    },
                )
            }
            composable(ROUTE_HABITS_HISTORY) {
                HabitsHistoryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenResult = { packageId -> navController.navigate("habits/result/$packageId") },
                )
            }
            composable(AlteraDestination.NOTES.route) {
            NotesScreen(onOpenCreate = { navController.navigate(ROUTE_CREATE) })
        }
        composable(ROUTE_CREATE) {
                CreateScreen(
                    onBack = { navController.popBackStack() },
                    onCreateManualNote = { navController.navigate("note_editor") },
                    onOpenDocument = { id -> navController.navigate("document/$id") }
                )
            }
            composable(AlteraDestination.STUDY.route) {
                DailyLibraryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSubtest = { subtestId -> navController.navigate("daily/$subtestId") }
                )
            }
            composable(
                route = "daily/{subtestId}",
                arguments = listOf(navArgument("subtestId") { type = NavType.StringType })
            ) {
                DailySubtestDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTodayMaterial = { subtestId -> navController.navigate("daily/$subtestId/material") },
                    onOpenTutorWithContext = { stId, title, context ->
                        val encTitle = android.net.Uri.encode(title)
                        val encCtx = android.net.Uri.encode(context)
                        navController.navigate("tutor_learning?subtestId=$stId&title=$encTitle&context=$encCtx")
                    }
                )
            }
            composable(
                route = "daily/{subtestId}/material",
                arguments = listOf(navArgument("subtestId") { type = NavType.StringType })
            ) { backStackEntry ->
                val subtestId = backStackEntry.arguments?.getString("subtestId") ?: ""
                DailyMaterialDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAdditional = { },
                    onOpenTutorWithContext = { stId, title, context ->
                        val encTitle = android.net.Uri.encode(title)
                        val encCtx = android.net.Uri.encode(context)
                        navController.navigate("tutor_learning?subtestId=$stId&title=$encTitle&context=$encCtx")
                    }
                )
            }
            composable(
                route = "learning/{subjectId}",
                arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
            ) { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: "PU"
                altera.edu.app.feature.learning.LearningModeScreen(
                    onBack = { navController.popBackStack() },
                    onOpenMaterial = { sid, mode -> navController.navigate("learning/$sid/material/${mode.name}") }
                )
            }
            composable(
                route = "learning/{subjectId}/material/{mode}",
                arguments = listOf(
                    navArgument("subjectId") { type = NavType.StringType },
                    navArgument("mode") { type = NavType.StringType },
                )
            ) { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: "PU"
                val mode = backStackEntry.arguments?.getString("mode") ?: "FUNDAMENTAL"
                altera.edu.app.feature.learning.LearningMaterialScreen(
                    onBack = { navController.popBackStack() },
                    onStartQuiz = { sid, m -> navController.navigate("learning/$sid/quiz/${m.name}") }
                )
            }
            composable(
                route = "learning/{subjectId}/quiz/{mode}",
                arguments = listOf(
                    navArgument("subjectId") { type = NavType.StringType },
                    navArgument("mode") { type = NavType.StringType },
                )
            ) { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: "PU"
                val mode = backStackEntry.arguments?.getString("mode") ?: "FUNDAMENTAL"
                altera.edu.app.feature.learning.LearningQuizScreen(
                    onBack = { navController.popBackStack() },
                    onFinished = { sid, m ->
                        navController.navigate("learning/$sid/result/${m.name}") {
                            popUpTo("learning/$sid") { inclusive = false }
                        }
                    }
                )
            }
            composable(
                route = "learning/{subjectId}/result/{mode}",
                arguments = listOf(
                    navArgument("subjectId") { type = NavType.StringType },
                    navArgument("mode") { type = NavType.StringType },
                )
            ) { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: "PU"
                val mode = backStackEntry.arguments?.getString("mode") ?: "FUNDAMENTAL"
                altera.edu.app.feature.learning.LearningResultScreen(
                    onBack = { navController.popBackStack("learning/$subjectId", inclusive = false) },
                    onRetry = { sid, m -> navController.navigate("learning/$sid/quiz/${m.name}") { popUpTo("learning/$sid") { inclusive = false } } }
                )
            }
            composable(AlteraDestination.PROFILE.route) {
                ProfileScreen(onOpenAbout = { navController.navigate(ROUTE_ABOUT) })
            }
            composable(ROUTE_ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = ROUTE_NOTE_EDITOR,
                arguments = listOf(navArgument("docId") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) {
                NoteEditorScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = ROUTE_DOC_DETAIL,
                arguments = listOf(navArgument("docId") { type = NavType.StringType })
            ) {
                DocumentDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEditManual = { id -> navController.navigate("note_editor?docId=$id") },
                    onOpenSummary = { id -> navController.navigate("summary/$id") },
                    onOpenQuiz = { id -> navController.navigate("quiz/$id") },
                    onOpenFlashcards = { id -> navController.navigate("flashcards/review/$id") },
                    onOpenTutor = { docId -> navController.navigate("tutor?docId=$docId") },
                )
            }
            composable(
                route = ROUTE_SUMMARY,
                arguments = listOf(navArgument("summaryId") { type = NavType.StringType })
            ) {
                SummaryScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = ROUTE_QUIZ,
                arguments = listOf(navArgument("setId") { type = NavType.StringType })
            ) {
                QuizScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = ROUTE_FLASHCARD,
                arguments = listOf(navArgument("deckId") { type = NavType.StringType })
            ) {
                FlashcardReviewScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = ROUTE_TUTOR,
                arguments = listOf(
                    navArgument("docId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("sessionId") { type = NavType.StringType; nullable = true; defaultValue = null },
                )
            ) {
                TutorScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = "tutor_learning?subtestId={subtestId}&title={title}&context={context}",
                arguments = listOf(
                    navArgument("subtestId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                    navArgument("context") { type = NavType.StringType; defaultValue = "" },
                )
            ) {
                TutorScreen(
                    onBack = { navController.popBackStack() },
                    onClearLearningContext = { }
                )
            }
        }
    }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Keluar dari ALTERA?") },
            text = { Text("Kamu sedang berada di halaman utama. Tutup aplikasi sekarang?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        activity?.finish()
                    },
                ) { Text("Keluar") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Tetap di sini") }
            },
        )
    }
}
