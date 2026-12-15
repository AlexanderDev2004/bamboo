package com.bamboo.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.bamboo.app.AppContainer
import com.bamboo.app.assist.AssistContract.LensRequest
import com.bamboo.app.assist.AssistContract.OpenScanRequest
import com.bamboo.app.ui.character.CharacterScreen
import com.bamboo.app.ui.character.CharacterViewModel
import com.bamboo.app.ui.components.TopDestination
import com.bamboo.app.ui.home.HomeScreen
import com.bamboo.app.ui.history.HistoryScreen
import com.bamboo.app.ui.history.HistoryViewModel
import com.bamboo.app.ui.home.HomeViewModel
import com.bamboo.app.ui.lens.LensScreen
import com.bamboo.app.ui.nav.CameraRoute
import com.bamboo.app.ui.nav.CharacterRoute
import com.bamboo.app.ui.nav.HistoryRoute
import com.bamboo.app.ui.nav.HomeRoute
import com.bamboo.app.ui.nav.LensRoute
import com.bamboo.app.ui.nav.RadicalsRoute
import com.bamboo.app.ui.nav.ReaderRoute
import com.bamboo.app.ui.nav.ReviewRoute
import com.bamboo.app.ui.nav.SearchRoute
import com.bamboo.app.ui.nav.SettingsRoute
import com.bamboo.app.ui.nav.WordRoute
import com.bamboo.app.ui.radicals.RadicalsScreen
import com.bamboo.app.ui.radicals.RadicalsViewModel
import com.bamboo.app.ui.reader.ReaderScreen
import com.bamboo.app.ui.reader.ReaderViewModel
import com.bamboo.app.ui.review.ReviewScreen
import com.bamboo.app.ui.review.ReviewViewModel
import com.bamboo.app.ui.scan.CameraScreen
import com.bamboo.app.ui.search.SearchScreen
import com.bamboo.app.ui.search.SearchViewModel
import com.bamboo.app.ui.settings.SettingsScreen
import com.bamboo.app.ui.settings.SettingsViewModel
import com.bamboo.app.ui.word.WordScreen
import com.bamboo.app.ui.word.WordViewModel
import kotlinx.coroutines.flow.StateFlow

@Composable
fun BambooApp(
    container: AppContainer,
    lensRequests: StateFlow<LensRequest?>,
    openScanRequests: StateFlow<OpenScanRequest?>,
) {
    val navController = rememberNavController()
    val lensRequest by lensRequests.collectAsStateWithLifecycle()
    val openScanRequest by openScanRequests.collectAsStateWithLifecycle()
    var handledToken by rememberSaveable { mutableStateOf<String?>(null) }
    var handledScanToken by rememberSaveable { mutableStateOf<String?>(null) }

    val navigateTop: (TopDestination) -> Unit = remember(navController) {
        { destination ->
            val route: Any = when (destination) {
                TopDestination.Read -> HomeRoute
                TopDestination.Review -> ReviewRoute
                TopDestination.Browse -> SearchRoute()
                TopDestination.Radicals -> RadicalsRoute
                TopDestination.Settings -> SettingsRoute
            }
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(lensRequest?.token) {
        val request = lensRequest ?: return@LaunchedEffect
        if (handledToken == request.token) return@LaunchedEffect
        handledToken = request.token
        navController.navigate(LensRoute(request.imagePath, request.text)) {
            launchSingleTop = true
        }
    }

    LaunchedEffect(openScanRequest?.token) {
        val request = openScanRequest ?: return@LaunchedEffect
        if (handledScanToken == request.token) return@LaunchedEffect
        handledScanToken = request.token
        navController.navigate(ReaderRoute(request.scanId)) {
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
    ) {
        composable<HomeRoute> {
            val viewModel: HomeViewModel = bambooViewModel { HomeViewModel(it) }
            val state by viewModel.state.collectAsStateWithLifecycle()
            HomeScreen(
                state = state,
                onScan = { navController.navigate(CameraRoute) },
                onSearch = { navigateTop(TopDestination.Browse) },
                onOpenSettings = { navigateTop(TopDestination.Settings) },
                onOpenScan = { scanId -> navController.navigate(ReaderRoute(scanId)) },
                onHistory = { navController.navigate(HistoryRoute) },
                onWord = { word -> navController.navigate(WordRoute(word)) },
                onRetryDictionary = viewModel::retryDictionary,
                onDestinationSelected = navigateTop,
            )
        }

        composable<SearchRoute> { entry ->
            val route = entry.toRoute<SearchRoute>()
            val viewModel: SearchViewModel = bambooViewModel { SearchViewModel(it, route.query) }
            val state by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(route.query) {
                val initial = route.query ?: return@LaunchedEffect
                if (initial.isNotBlank() && initial != state.query) {
                    viewModel.onQueryChange(initial)
                    viewModel.searchNow()
                }
            }
            SearchScreen(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onSearchNow = viewModel::searchNow,
                onQuickQuery = { query ->
                    viewModel.onQueryChange(query)
                    viewModel.searchNow()
                },
                onWord = { word -> navController.navigate(WordRoute(word)) },
                onDestinationSelected = navigateTop,
            )
        }

        composable<SettingsRoute> {
            val viewModel: SettingsViewModel = bambooViewModel { SettingsViewModel(it) }
            val state by viewModel.state.collectAsStateWithLifecycle()
            SettingsScreen(
                state = state,
                onThemeChange = viewModel::setTheme,
                onSpeechRatePreview = viewModel::previewSpeechRate,
                onSpeechRateCommit = viewModel::saveSpeechRate,
                onShowPinyinChange = viewModel::setShowPinyin,
                onTestVoice = { viewModel.testVoice() },
                onRetryDictionary = viewModel::retryDictionary,
                onClearLocalData = viewModel::clearLocalData,
                onDestinationSelected = navigateTop,
            )
        }

        composable<ReviewRoute> {
            val viewModel: ReviewViewModel = bambooViewModel { ReviewViewModel(it) }
            val state by viewModel.state.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/octet-stream"),
            ) { uri ->
                if (uri != null) viewModel.exportToAnki(uri, context.contentResolver)
            }
            ReviewScreen(
                state = state,
                onRefresh = viewModel::refreshIfIdle,
                onReveal = viewModel::reveal,
                onRate = viewModel::rate,
                onSpeak = viewModel::speak,
                onBrowse = { navigateTop(TopDestination.Browse) },
                onExport = {
                    exportLauncher.launch(container.ankiExport.fileName())
                },
                onExportMessageShown = viewModel::clearExportMessage,
                onHskFilterChange = viewModel::setHskFilter,
                onDestinationSelected = navigateTop,
            )
        }

        composable<HistoryRoute> {
            val viewModel: HistoryViewModel = bambooViewModel { HistoryViewModel(it) }
            val state by viewModel.state.collectAsStateWithLifecycle()
            HistoryScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onOpenScan = { scanId -> navController.navigate(ReaderRoute(scanId)) },
                onDeleteScan = viewModel::delete,
                onScan = { navController.navigate(CameraRoute) },
                onFilterChange = viewModel::selectFilter,
                onQueryChange = viewModel::onQueryChange,
            )
        }

        composable<RadicalsRoute> {
            val viewModel: RadicalsViewModel = bambooViewModel { RadicalsViewModel() }
            val state by viewModel.state.collectAsStateWithLifecycle()
            RadicalsScreen(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onCharacter = { character -> navController.navigate(CharacterRoute(character)) },
                onDestinationSelected = navigateTop,
            )
        }

        composable<CameraRoute> {
            CameraScreen(
                onClose = { navController.popBackStack() },
                onScanReady = { scanId ->
                    navController.navigate(ReaderRoute(scanId)) {
                        popUpTo<CameraRoute> { inclusive = true }
                    }
                },
            )
        }

        composable<ReaderRoute> { entry ->
            val route = entry.toRoute<ReaderRoute>()
            val viewModel: ReaderViewModel = bambooViewModel { ReaderViewModel(it, route.scanId) }
            val state by viewModel.state.collectAsStateWithLifecycle()
            ReaderScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onWord = { word -> navController.navigate(WordRoute(word)) },
                onSearch = { navController.navigate(SearchRoute()) },
                onDelete = viewModel::delete,
                onToggleStudyMode = viewModel::toggleStudyMode,
                onSaveScrollPosition = viewModel::saveScrollPosition,
            )
        }

        composable<WordRoute> { entry ->
            val route = entry.toRoute<WordRoute>()
            val viewModel: WordViewModel = bambooViewModel { WordViewModel(it, route.word) }
            val state by viewModel.state.collectAsStateWithLifecycle()
            val note by viewModel.note.collectAsStateWithLifecycle()
            val noteSaved by viewModel.noteSaved.collectAsStateWithLifecycle()
            val inReview by viewModel.inReview.collectAsStateWithLifecycle()
            val known by viewModel.known.collectAsStateWithLifecycle()
            WordScreen(
                state = state,
                note = note,
                noteSaved = noteSaved,
                inReview = inReview,
                known = known,
                onBack = { navController.popBackStack() },
                onSpeak = viewModel::speak,
                onNoteChange = viewModel::onNoteChange,
                onCharacter = { character -> navController.navigate(CharacterRoute(character)) },
                onSearchWord = { query -> navController.navigate(SearchRoute(query)) },
                onOpenSettings = { navigateTop(TopDestination.Settings) },
                onAddToReview = viewModel::addToReview,
                onToggleKnown = viewModel::toggleKnown,
            )
        }

        composable<CharacterRoute> { entry ->
            val route = entry.toRoute<CharacterRoute>()
            val viewModel: CharacterViewModel = bambooViewModel {
                CharacterViewModel(it, route.character)
            }
            val state by viewModel.state.collectAsStateWithLifecycle()
            CharacterScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onWord = { word -> navController.navigate(WordRoute(word)) },
            )
        }

        composable<LensRoute> { entry ->
            val route = entry.toRoute<LensRoute>()
            LensScreen(
                imagePath = route.imagePath,
                text = route.text,
                onClose = { navController.popBackStack() },
                onScanReady = { scanId ->
                    navController.navigate(ReaderRoute(scanId)) {
                        popUpTo<LensRoute> { inclusive = true }
                    }
                },
            )
        }
    }
}
