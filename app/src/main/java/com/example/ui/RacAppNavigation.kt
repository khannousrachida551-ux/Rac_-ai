package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.GeminiAiService
import com.example.data.FirestoreRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.EducationQuizScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaStudioScreen
import com.example.ui.screens.PdfAnalyzerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudiosHubScreen
import com.example.ui.screens.VoiceTranslateScreen
import com.example.ui.screens.WritingCodingScreen
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.DataState
import com.example.viewmodel.StudiosViewModel
import com.example.viewmodel.WorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object RacRoutes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val STUDIOS = "studios"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    const val STUDIO_MEDIA = "media"
    const val STUDIO_VOICE = "voice"
    const val STUDIO_WRITING = "writing"
    const val STUDIO_PDF = "pdf"
    const val STUDIO_EDUCATION = "education"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun RacAiRoot() {
    if (LocalInspectionMode.current) {
        AuthScreen(onAuthSuccess = {})
        return
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            MainWorkspaceScaffold(
                currentUserId = user.uid,
                onSignedOut = { currentUser = Firebase.auth.currentUser }
            )
        }
    }
}

@Composable
private fun MainWorkspaceScaffold(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val workspaceVm: WorkspaceViewModel = viewModel(
        key = "workspace_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                WorkspaceViewModel(
                    repository = FirestoreRepository(db),
                    aiService = GeminiAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val studiosVm: StudiosViewModel = viewModel(
        key = "studios_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                StudiosViewModel(
                    repository = FirestoreRepository(db),
                    aiService = GeminiAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val workspaceMsg by workspaceVm.actionMessage.collectAsStateWithLifecycle()
    val studioMsg by studiosVm.saveBanner.collectAsStateWithLifecycle()

    LaunchedEffect(workspaceMsg) {
        workspaceMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            workspaceVm.clearActionMessage()
        }
    }

    LaunchedEffect(studioMsg) {
        studioMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studiosVm.clearSaveBanner()
        }
    }

    fun showToastMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openStudio(id: String) {
        when (id) {
            RacRoutes.CHAT -> {
                workspaceVm.startNewSession()
                navigateTopTab(RacRoutes.CHAT)
            }
            RacRoutes.STUDIO_MEDIA,
            RacRoutes.STUDIO_VOICE,
            RacRoutes.STUDIO_WRITING,
            RacRoutes.STUDIO_PDF,
            RacRoutes.STUDIO_EDUCATION -> {
                navController.navigate(id) { launchSingleTop = true }
            }
        }
    }

    val tabs = listOf(
        BottomNavTab(RacRoutes.HOME, "الرئيسية", Icons.Rounded.Home),
        BottomNavTab(RacRoutes.CHAT, "المحادثة", Icons.AutoMirrored.Rounded.Chat),
        BottomNavTab(RacRoutes.STUDIOS, "الاستوديوهات", Icons.Rounded.AutoAwesomeMosaic),
        BottomNavTab(RacRoutes.HISTORY, "السجل", Icons.Rounded.History),
        BottomNavTab(RacRoutes.PROFILE, "الحساب", Icons.Rounded.Person)
    )

    val topRoutes = setOf(
        RacRoutes.HOME,
        RacRoutes.CHAT,
        RacRoutes.STUDIOS,
        RacRoutes.HISTORY,
        RacRoutes.PROFILE
    )
    val showBottomBar = currentRoute in topRoutes

    val profileState by workspaceVm.userProfileState.collectAsStateWithLifecycle()
    val sessionsState by workspaceVm.sessionsState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataState.Success)?.data
    val sessions = (sessionsState as? DataState.Success)?.data.orEmpty()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianElevated,
                        contentColor = BrightGold,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            bottomBar = {
                if (!useRail && showBottomBar) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrightGold,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && showBottomBar) {
                    NavigationRail(
                        containerColor = ObsidianSurface
                    ) {
                        tabs.forEach { tab ->
                            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BrightGold,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = RacRoutes.HOME
                    ) {
                        composable(RacRoutes.HOME) {
                            HomeScreen(
                                profile = profile,
                                recentSessions = sessions,
                                onStartChat = {
                                    workspaceVm.startNewSession()
                                    navigateTopTab(RacRoutes.CHAT)
                                },
                                onOpenStudio = { id -> openStudio(id) },
                                onOpenSession = { session ->
                                    workspaceVm.selectSession(session.id)
                                    navigateTopTab(RacRoutes.CHAT)
                                }
                            )
                        }
                        composable(RacRoutes.CHAT) {
                            ChatScreen(
                                viewModel = workspaceVm,
                                onShowMessage = ::showToastMessage
                            )
                        }
                        composable(RacRoutes.STUDIOS) {
                            StudiosHubScreen(onOpenStudio = ::openStudio)
                        }
                        composable(RacRoutes.HISTORY) {
                            HistoryScreen(
                                viewModel = workspaceVm,
                                onOpenSession = { session ->
                                    workspaceVm.selectSession(session.id)
                                    navigateTopTab(RacRoutes.CHAT)
                                }
                            )
                        }
                        composable(RacRoutes.PROFILE) {
                            ProfileScreen(
                                viewModel = workspaceVm,
                                onSignedOut = onSignedOut
                            )
                        }
                        composable(RacRoutes.STUDIO_MEDIA) {
                            MediaStudioScreen(
                                viewModel = studiosVm,
                                onBack = { navController.popBackStack() },
                                onShowMessage = ::showToastMessage
                            )
                        }
                        composable(RacRoutes.STUDIO_VOICE) {
                            VoiceTranslateScreen(
                                viewModel = studiosVm,
                                onBack = { navController.popBackStack() },
                                onShowMessage = ::showToastMessage
                            )
                        }
                        composable(RacRoutes.STUDIO_WRITING) {
                            WritingCodingScreen(
                                viewModel = studiosVm,
                                onBack = { navController.popBackStack() },
                                onShowMessage = ::showToastMessage
                            )
                        }
                        composable(RacRoutes.STUDIO_PDF) {
                            PdfAnalyzerScreen(
                                viewModel = studiosVm,
                                onBack = { navController.popBackStack() },
                                onShowMessage = ::showToastMessage
                            )
                        }
                        composable(RacRoutes.STUDIO_EDUCATION) {
                            EducationQuizScreen(
                                viewModel = studiosVm,
                                onBack = { navController.popBackStack() },
                                onShowMessage = ::showToastMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
