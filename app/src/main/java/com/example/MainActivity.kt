package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.Course
import com.example.data.Lesson
import com.example.ui.screens.*
import com.example.ui.theme.ForexAcademyTheme
import com.example.ui.theme.PrimaryGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.ForexViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

enum class AppCheckBootstrapStatus {
    DEBUG_PROVIDER_INSTALLED,
    RELEASE_PROVIDER_INSTALLED,
    MISSING_RELEASE_SITE_KEY,
    INIT_FAILED
}

@VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
internal fun shouldAcceptDebugToken(isDebugBuild: Boolean, token: String?): Boolean =
    // SECURITY: MainActivity is exported (launcher). Never accept an
    // attacker-supplied App Check debug token in release builds; in debug
    // builds only accept well-formed tokens from adb-driven test intents.
    isDebugBuild && !token.isNullOrEmpty() && DEBUG_TOKEN_REGEX.matches(token)

private val DEBUG_TOKEN_REGEX = Regex("^[A-Za-z0-9_-]{8,64}$")

/**
 * Initializes Firebase App Check. Returns the bootstrap status so callers/tests
 * can detect misconfiguration. Release builds MUST have a reCAPTCHA site key
 * configured (RECAPTCHA_SITE_KEY in .env / build config); missing config is
 * treated as an error (never silently "unprotected").
 */
fun configureAppCheck(context: Context, intent: Intent?): AppCheckBootstrapStatus {
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.takeIf {
                shouldAcceptDebugToken(BuildConfig.DEBUG, it)
            }
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                val stored = prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                if (!stored) {
                    Log.w(TAG, "Failed to persist App Check debug token.")
                } else {
                    Log.d(TAG, "App Check debug secret configured successfully.")
                }
            }
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            AppCheckBootstrapStatus.DEBUG_PROVIDER_INSTALLED
        } else {
            val siteKey = BuildConfig.RECAPTCHA_SITE_KEY.trim()
            if (siteKey.isEmpty()) {
                Log.e(
                    TAG,
                    "Firebase App Check NOT installed: RECAPTCHA_SITE_KEY is missing. " +
                        "Configure RECAPTCHA_SITE_KEY for release builds; requests may be rejected by protected backends."
                )
                AppCheckBootstrapStatus.MISSING_RELEASE_SITE_KEY
            } else {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.i(TAG, "RecaptchaAppCheckProviderFactory installed for release build.")
                AppCheckBootstrapStatus.RELEASE_PROVIDER_INSTALLED
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        AppCheckBootstrapStatus.INIT_FAILED
    }
}

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Courses : Screen("courses", "Courses", Icons.Default.MenuBook)
    object Tutor : Screen("tutor", "AI Tutor", Icons.Default.SmartToy)
    object Practice : Screen("practice", "Practice", Icons.Default.Quiz)
    object PaperTrading : Screen("paper_trading", "Trade", Icons.Default.CandlestickChart)
    object Subscription : Screen("subscription", "Subscribe", Icons.Default.WorkspacePremium)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
    object AdminCms : Screen("admin_cms", "Admin CMS", Icons.Default.AdminPanelSettings)
    object CourseDetail : Screen("course_detail", "Course Detail", Icons.Default.Info)
    object LessonViewer : Screen("lesson_viewer", "Lesson Viewer", Icons.Default.PlayLesson)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            ForexAcademyTheme {
                val navController = rememberNavController()
                val viewModel: ForexViewModel = viewModel()

                val courses by viewModel.courses.collectAsState()
                val modules by viewModel.modules.collectAsState()
                val quizQuestions by viewModel.quizQuestions.collectAsState()
                val mediaAssets by viewModel.mediaAssets.collectAsState()
                val subscriptions by viewModel.subscriptions.collectAsState()
                val activeSubscription by viewModel.activeSubscription.collectAsState()
                val chatMessages by viewModel.chatMessages.collectAsState()
                val aiState by viewModel.aiUiState.collectAsState()
                val session by viewModel.session.collectAsState()
                val authStatus by viewModel.authStatus.collectAsState()
                val isAuthBusy by viewModel.isAuthBusy.collectAsState()

                var selectedCourse by remember { mutableStateOf<Course?>(null) }
                var selectedLesson by remember { mutableStateOf<Lesson?>(null) }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val bottomNavItems = listOf(
                    Screen.Home,
                    Screen.Courses,
                    Screen.PaperTrading,
                    Screen.Practice,
                    Screen.Profile
                )

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Scaffold(
                        bottomBar = {
                            if (currentRoute in bottomNavItems.map { it.route }) {
                                NavigationBar(
                                    containerColor = SurfaceNavy,
                                    contentColor = PrimaryGold
                                ) {
                                    bottomNavItems.forEach { screen ->
                                        NavigationBarItem(
                                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                                            label = { Text(screen.title, fontSize = 11.sp) },
                                            selected = currentRoute == screen.route,
                                            onClick = {
                                                navController.navigate(screen.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = PrimaryGold,
                                                selectedTextColor = PrimaryGold,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted,
                                                indicatorColor = PrimaryGold.copy(alpha = 0.2f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Home.route,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable(Screen.Home.route) {
                                HomeScreen(
                                    courses = courses,
                                    onCourseClick = { course ->
                                        selectedCourse = course
                                        navController.navigate(Screen.CourseDetail.route)
                                    },
                                    onNavigateToTutor = { navController.navigate(Screen.Tutor.route) },
                                    onNavigateToPractice = { navController.navigate(Screen.Practice.route) },
                                    onNavigateToTrading = { navController.navigate(Screen.PaperTrading.route) }
                                )
                            }
                            composable(Screen.Courses.route) {
                                CourseCatalogScreen(
                                    courses = courses,
                                    onCourseClick = { course ->
                                        selectedCourse = course
                                        navController.navigate(Screen.CourseDetail.route)
                                    }
                                )
                            }
                            composable(Screen.Tutor.route) {
                                AiTutorScreen(
                                    messages = chatMessages,
                                    aiState = aiState,
                                    onSendMessage = { prompt -> viewModel.sendChatMessage(prompt) }
                                )
                            }
                            composable(Screen.Practice.route) {
                                PracticeCentreScreen(questions = quizQuestions)
                            }
                            composable(Screen.PaperTrading.route) {
                                PaperTradingScreen()
                            }
                            composable(Screen.Subscription.route) {
                                SubscriptionScreen(
                                    plans = subscriptions,
                                    activePlan = activeSubscription,
                                    onSubscribe = { plan -> viewModel.subscribe(plan) }
                                )
                            }
                            composable(Screen.Profile.route) {
                                val totalLessons = modules.sumOf { it.lessons.size }
                                val completedLessons = modules.sumOf { module -> module.lessons.count { it.isCompleted } }
                                ProfileScreen(
                                    session = session,
                                    completedLessons = completedLessons,
                                    totalLessons = totalLessons,
                                    isAuthConfigured = viewModel.isAuthConfigured,
                                    isAuthBusy = isAuthBusy,
                                    authStatus = authStatus,
                                    onSignIn = { email, password -> viewModel.signIn(email, password) },
                                    onSignUp = { email, password -> viewModel.signUp(email, password) },
                                    onSignOut = { viewModel.signOut() },
                                    onNavigateToAdmin = {
                                        if (session.role.canAccessAdminCms) {
                                            navController.navigate(Screen.AdminCms.route)
                                        }
                                    },
                                    onNavigateToSubscription = { navController.navigate(Screen.Subscription.route) },
                                    onNavigateToTutor = { navController.navigate(Screen.Tutor.route) }
                                )
                            }
                            composable(Screen.AdminCms.route) {
                                if (session.role.canAccessAdminCms) {
                                    AdminCmsScreen(
                                        mediaAssets = mediaAssets,
                                        remoteEnabled = viewModel.isBackendConfigured,
                                        onUploadFile = { name, type, size, sourceUri ->
                                            viewModel.processUploadedMedia(name, type, size, sourceUri)
                                        },
                                        onApproveAsset = { id ->
                                            viewModel.approveMediaAsset(id)
                                        }
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Access denied",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "Administrator access required",
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 12.dp)
                                        )
                                        Text(
                                            text = "Sign in with an authorized admin account to manage media and AI content.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                        Button(
                                            onClick = { navController.popBackStack() },
                                            modifier = Modifier.padding(top = 16.dp)
                                        ) {
                                            Text("Go back")
                                        }
                                    }
                                }
                            }
                            composable(Screen.CourseDetail.route) {
                                selectedCourse?.let { course ->
                                    CourseDetailScreen(
                                        course = course,
                                        modules = modules.filter { it.courseId == course.id },
                                        onBack = { navController.popBackStack() },
                                        onLessonClick = { lesson ->
                                            selectedLesson = lesson
                                            navController.navigate(Screen.LessonViewer.route)
                                        }
                                    )
                                }
                            }
                            composable(Screen.LessonViewer.route) {
                                selectedLesson?.let { lesson ->
                                    LessonViewerScreen(
                                        lesson = lesson,
                                        onBack = { navController.popBackStack() },
                                        onComplete = { id -> viewModel.markLessonCompleted(id) }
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
