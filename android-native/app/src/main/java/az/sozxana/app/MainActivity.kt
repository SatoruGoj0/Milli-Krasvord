package az.sozxana.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.ThemePreference
import az.sozxana.app.ui.components.AuroraBackdrop
import az.sozxana.app.ui.screens.AchievementsScreen
import az.sozxana.app.ui.screens.CategoriesScreen
import az.sozxana.app.ui.screens.ConstructorScreen
import az.sozxana.app.ui.screens.DailyScreen
import az.sozxana.app.ui.screens.HomeScreen
import az.sozxana.app.ui.screens.LeaderboardScreen
import az.sozxana.app.ui.screens.LevelsScreen
import az.sozxana.app.ui.screens.PlayScreen
import az.sozxana.app.ui.screens.ProfileScreen
import az.sozxana.app.ui.screens.SettingsScreen
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val appViewModel: AppViewModel = viewModel()
            val uiState by appViewModel.uiState.collectAsState()
            val settings = uiState.snapshot.settings

            val isDark = when (settings.theme) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect {
                val style = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            SoxzanaTheme(
                preference = settings.theme,
                largeFont = settings.largeFont
            ) {
                SoxzanaRootNav(appViewModel = appViewModel)
            }
        }
    }
}

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

private val MAIN_TABS = listOf(
    NavTab("home", "Ana səhifə", Icons.Rounded.Home),
    NavTab("levels", "Səviyyələr", Icons.Rounded.GridView),
    NavTab("leaderboard", "Liderlər", Icons.Rounded.EmojiEvents),
    NavTab("profile", "Profil", Icons.Rounded.Person)
)

@Composable
private fun SoxzanaRootNav(appViewModel: AppViewModel) {
    val c = SoxzanaTheme.colors
    val uiState by appViewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val showBottomBar = currentRoute in MAIN_TABS.map { it.route }

    fun navigatePlay(puzzleId: String, mode: GameMode) {
        if (mode != GameMode.DAILY && !uiState.isPuzzleIdUnlocked(puzzleId)) return
        navController.navigate("play/$puzzleId/${mode.name}")
    }

    fun toggleTheme() {
        val next = if (c.isDark) ThemePreference.LIGHT else ThemePreference.DARK
        appViewModel.updateSettings { it.copy(theme = next) }
    }

    AuroraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (currentRoute.startsWith("play/")) Modifier else Modifier.statusBarsPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        HomeScreen(
                            uiState = uiState,
                            onPlay = ::navigatePlay,
                            onToggleTheme = ::toggleTheme,
                            onOpenLevels = { navController.navigate("levels") },
                            onOpenCategories = { navController.navigate("categories") },
                            onOpenDaily = { navController.navigate("daily") },
                            onOpenAchievements = { navController.navigate("achievements") },
                            onOpenProfile = { navController.navigate("profile") },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenConstructor = { navController.navigate("constructor") }
                        )
                    }
                    composable("levels") {
                        LevelsScreen(
                            uiState = uiState,
                            onPlay = ::navigatePlay,
                            onDeleteCustom = appViewModel::deleteCustomPuzzle
                        )
                    }
                    composable("leaderboard") {
                        LeaderboardScreen(uiState = uiState)
                    }
                    composable("profile") {
                        ProfileScreen(
                            uiState = uiState,
                            appViewModel = appViewModel,
                            onOpenAchievements = { navController.navigate("achievements") }
                        )
                    }
                    composable("categories") {
                        CategoriesScreen(
                            uiState = uiState,
                            appViewModel = appViewModel,
                            onBack = { navController.popBackStack() },
                            onPlay = ::navigatePlay
                        )
                    }
                    composable("daily") {
                        DailyScreen(
                            uiState = uiState,
                            appViewModel = appViewModel,
                            onBack = { navController.popBackStack() },
                            onPlay = ::navigatePlay
                        )
                    }
                    composable("achievements") {
                        AchievementsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            uiState = uiState,
                            appViewModel = appViewModel,
                            onBack = { navController.popBackStack() },
                            onResetDone = {
                                navController.navigate("home") {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("constructor") {
                        ConstructorScreen(
                            uiState = uiState,
                            appViewModel = appViewModel,
                            onBack = { navController.popBackStack() },
                            onPlay = ::navigatePlay
                        )
                    }
                    composable(
                        route = "play/{puzzleId}/{mode}",
                        arguments = listOf(
                            navArgument("puzzleId") { type = NavType.StringType },
                            navArgument("mode") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val pid = entry.arguments?.getString("puzzleId") ?: "lvl_001"
                        val modeName = entry.arguments?.getString("mode") ?: GameMode.CLASSIC.name
                        val mode = runCatching { GameMode.valueOf(modeName) }.getOrDefault(GameMode.CLASSIC)
                        PlayScreen(
                            appViewModel = appViewModel,
                            puzzleId = pid,
                            mode = mode,
                            onToggleTheme = ::toggleTheme,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenHome = {
                                navController.navigate("home") {
                                    popUpTo("home") { inclusive = true }
                                }
                            },
                            onNavigateNextLevel = { nextId ->
                                navController.navigate("play/$nextId/${GameMode.CLASSIC.name}") {
                                    popUpTo("play/{puzzleId}/{mode}") { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }

            if (showBottomBar) {
                HorizontalDivider(thickness = 0.8.dp, color = c.navBorder)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.navBg)
                        .navigationBarsPadding()
                        .height(64.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val active = currentRoute == tab.route
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (!active) {
                                            navController.navigate(tab.route) {
                                                popUpTo("home") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 28.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (active) Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd))
                                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                        )
                                        .border(
                                            width = if (active) 1.dp else 0.dp,
                                            color = if (active) c.activeClueBorder else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (active) (if (c.isDark) c.accentCyan else c.accentViolet) else c.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = tab.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) (if (c.isDark) c.accentCyan else c.accentViolet) else c.textSecondary,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
