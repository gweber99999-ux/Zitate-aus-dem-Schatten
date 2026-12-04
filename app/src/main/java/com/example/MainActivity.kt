package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.LocalArchiveRepository
import com.example.data.ShadowGateRepository
import com.example.data.ShadowGateSession
import com.example.model.QuoteCategory
import com.example.ui.ShadowViewModel
import com.example.ui.screens.AiOracleScreen
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeCodexScreen
import com.example.ui.screens.QuoteStageScreen
import com.example.ui.screens.ShadowGateScreen
import com.example.ui.theme.SchattenkodexTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

const val ROUTE_CODEX = "codex"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_AI_ORACLE = "ai_oracle"
const val ROUTE_ARCHIVE = "archive"
const val ROUTE_CATEGORY = "category/{categoryId}"
const val ROUTE_STAGE = "stage/{quoteId}"

private sealed interface GateUiState {
    data object Loading : GateUiState
    data class Locked(val hasAnyAccount: Boolean) : GateUiState
    data class Unlocked(val session: ShadowGateSession) : GateUiState
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelTabs = listOf(
    TopLevelTab(
        route = ROUTE_CODEX,
        label = "Kodex",
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "nav_codex"
    ),
    TopLevelTab(
        route = ROUTE_DISCOVER,
        label = "Entdecken",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_discover"
    ),
    TopLevelTab(
        route = ROUTE_AI_ORACLE,
        label = "KI-Orakel",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_ai_oracle"
    ),
    TopLevelTab(
        route = ROUTE_ARCHIVE,
        label = "Archiv",
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_archive"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)
        setContent {
            AppContent()
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gateRepository = remember(context) { ShadowGateRepository(context.applicationContext) }

    val gateState by remember(gateRepository) {
        combine(
            gateRepository.activeSessionFlow,
            gateRepository.hasAnyAccountFlow
        ) { session, hasAccount ->
            if (session != null) GateUiState.Unlocked(session)
            else GateUiState.Locked(hasAccount)
        }
    }.collectAsStateWithLifecycle(initialValue = GateUiState.Loading)

    when (val state = gateState) {
        GateUiState.Loading -> {
            SchattenkodexTheme(darkTheme = true) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }

        is GateUiState.Locked -> {
            SchattenkodexTheme(darkTheme = true) {
                ShadowGateScreen(
                    gateRepository = gateRepository,
                    hasAnyAccount = state.hasAnyAccount
                )
            }
        }

        is GateUiState.Unlocked -> {
            val session = state.session
            key(session.username) {
                val viewModel: ShadowViewModel = viewModel(
                    key = session.username,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            ShadowViewModel(
                                repository = LocalArchiveRepository(app, session.username),
                                initialAlias = session.username
                            )
                        }
                    }
                )

                val darkThemeEnabled by viewModel.darkThemeEnabled.collectAsStateWithLifecycle()

                SchattenkodexTheme(darkTheme = darkThemeEnabled) {
                    SchattenkodexApp(
                        session = session,
                        viewModel = viewModel,
                        darkThemeEnabled = darkThemeEnabled,
                        onLogout = {
                            scope.launch { gateRepository.logout() }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SchattenkodexApp(
    session: ShadowGateSession,
    viewModel: ShadowViewModel,
    darkThemeEnabled: Boolean,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val oracleQuote by viewModel.oracleQuote.collectAsStateWithLifecycle()
    val oracleCategory by viewModel.oracleCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val selectedPersona by viewModel.selectedPersonaFilter.collectAsStateWithLifecycle()
    val filteredQuotes by viewModel.filteredQuotes.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favoriteNotes by viewModel.favoriteNotes.collectAsStateWithLifecycle()
    val shadowAlias by viewModel.shadowAlias.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val aiOracleState by viewModel.aiOracleState.collectAsStateWithLifecycle()
    val generatedAiQuotes by viewModel.generatedAiQuotes.collectAsStateWithLifecycle()

    var copiedCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeActionMessage()
    }

    LaunchedEffect(copiedCounter) {
        if (copiedCounter > 0) {
            snackbarHostState.showSnackbar("Spruch in die Zwischenablage kopiert")
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelBar = currentRoute in topLevelTabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelBar && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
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
                if (showTopLevelBar && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_CODEX,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_CODEX) {
                        HomeCodexScreen(
                            dailyQuote = viewModel.dailyQuote,
                            oracleQuote = oracleQuote,
                            oracleCategory = oracleCategory,
                            favoriteIds = favoriteIds,
                            shadowAlias = shadowAlias,
                            onSelectOracleCategory = viewModel::selectOracleCategory,
                            onRollOracle = { viewModel.rollOracleQuote() },
                            onOpenCategory = { category ->
                                navController.navigate("category/${category.id}")
                            },
                            onOpenStage = { quote ->
                                navController.navigate("stage/${quote.id}")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCopiedFeedback = { copiedCounter++ }
                        )
                    }

                    composable(ROUTE_DISCOVER) {
                        DiscoverScreen(
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            selectedPersona = selectedPersona,
                            filteredQuotes = filteredQuotes,
                            favoriteIds = favoriteIds,
                            onSearchQueryChanged = viewModel::onSearchQueryChanged,
                            onCategorySelected = viewModel::onCategoryFilterSelected,
                            onPersonaSelected = viewModel::onPersonaFilterSelected,
                            onResetFilters = viewModel::resetFilters,
                            onOpenStage = { quote ->
                                navController.navigate("stage/${quote.id}")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCopiedFeedback = { copiedCounter++ }
                        )
                    }

                    composable(ROUTE_AI_ORACLE) {
                        AiOracleScreen(
                            aiState = aiOracleState,
                            generatedQuotes = generatedAiQuotes,
                            favoriteIds = favoriteIds,
                            onGenerateQuote = viewModel::generateAiQuote,
                            onOpenStage = { quote ->
                                navController.navigate("stage/${quote.id}")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCopiedFeedback = { copiedCounter++ }
                        )
                    }

                    composable(ROUTE_ARCHIVE) {
                        ArchiveScreen(
                            accountUsername = session.username,
                            remainingKeyDays = session.remainingDays(),
                            shadowAlias = shadowAlias,
                            favoriteIds = favoriteIds,
                            favoriteNotes = favoriteNotes,
                            darkThemeEnabled = darkThemeEnabled,
                            onToggleTheme = viewModel::toggleTheme,
                            onUpdateAlias = viewModel::updateShadowAlias,
                            onUpdateNote = viewModel::updateFavoriteNote,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onOpenStage = { quote ->
                                navController.navigate("stage/${quote.id}")
                            },
                            onExploreClick = {
                                navController.navigate(ROUTE_DISCOVER) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onLogoutClick = onLogout,
                            onCopiedFeedback = { copiedCounter++ }
                        )
                    }

                    composable(
                        route = ROUTE_CATEGORY,
                        arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val catId = backStackEntry.arguments?.getString("categoryId")
                        val category = QuoteCategory.entries.firstOrNull { it.id == catId }
                            ?: QuoteCategory.ALLTAG_CID
                        CategoryDetailScreen(
                            category = category,
                            favoriteIds = favoriteIds,
                            onBack = { navController.popBackStack() },
                            onOpenStage = { quote ->
                                navController.navigate("stage/${quote.id}")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCopiedFeedback = { copiedCounter++ }
                        )
                    }

                    composable(
                        route = ROUTE_STAGE,
                        arguments = listOf(navArgument("quoteId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val quoteId = backStackEntry.arguments?.getString("quoteId")
                        val quote = quoteId?.let { viewModel.getQuoteById(it) } ?: viewModel.dailyQuote
                        QuoteStageScreen(
                            initialQuote = quote,
                            favoriteIds = favoriteIds,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCopiedFeedback = { copiedCounter++ }
                        )
                    }
                }
            }
        }
    }
}
