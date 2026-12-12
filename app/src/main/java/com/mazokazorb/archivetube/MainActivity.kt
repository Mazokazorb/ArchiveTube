package com.mazokazorb.archivetube

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mazokazorb.archivetube.data.PreferencesStore
import com.mazokazorb.archivetube.model.AppSettings
import com.mazokazorb.archivetube.model.ArchiveItem
import com.mazokazorb.archivetube.model.CustomList
import com.mazokazorb.archivetube.model.FollowedProfile
import com.mazokazorb.archivetube.model.ItemMetadata
import com.mazokazorb.archivetube.model.StartTabOption
import com.mazokazorb.archivetube.model.VideoFile
import com.mazokazorb.archivetube.ui.screens.HomeScreen
import com.mazokazorb.archivetube.ui.screens.ItemDetailScreen
import com.mazokazorb.archivetube.ui.screens.LibraryScreen
import com.mazokazorb.archivetube.ui.screens.PlayerScreen
import com.mazokazorb.archivetube.ui.screens.SearchScreen
import com.mazokazorb.archivetube.ui.screens.SettingsScreen
import com.mazokazorb.archivetube.ui.screens.SubscriptionsScreen
import com.mazokazorb.archivetube.ui.screens.UploaderProfileScreen
import com.mazokazorb.archivetube.ui.theme.AppColors
import com.mazokazorb.archivetube.ui.theme.ArchiveTubeTheme
import kotlinx.coroutines.launch

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Início", Icons.Rounded.Home),
    SUBSCRIPTIONS("Seguidos", Icons.Rounded.Subscriptions),
    SEARCH("Buscar", Icons.Rounded.Search),
    PROFILES("Perfis", Icons.Rounded.PersonSearch),
    LIBRARY("Biblioteca", Icons.Rounded.Bookmarks),
    SETTINGS("Ajustes", Icons.Rounded.Settings)
}

private data class PlaybackSession(
    val metadata: ItemMetadata,
    val playlist: List<VideoFile>,
    val initialIndex: Int
)

private data class ProfileTarget(
    val creator: String,
    val uploader: String,
    val collections: List<String>,
    val collectionId: String? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = PreferencesStore(applicationContext)
        setContent {
            var settings by remember { mutableStateOf(store.getSettings()) }
            ArchiveTubeTheme(
                themeMode = settings.themeMode,
                accentColor = settings.accentColor
            ) {
                ArchiveTubeApp(
                    store = store,
                    settings = settings,
                    onUpdateSettings = {
                        store.saveSettings(it)
                        settings = it
                    }
                )
            }
        }
    }
}

@Composable
private fun ArchiveTubeApp(
    store: PreferencesStore,
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val initialTab = remember {
        when (settings.startTab) {
            StartTabOption.HOME -> NavTab.HOME
            StartTabOption.SUBSCRIPTIONS -> NavTab.SUBSCRIPTIONS
            StartTabOption.SEARCH -> NavTab.SEARCH
            StartTabOption.PROFILES -> NavTab.PROFILES
            StartTabOption.LIBRARY -> NavTab.LIBRARY
        }
    }

    var currentTab by remember { mutableStateOf(initialTab) }
    var selectedItem by remember { mutableStateOf<ArchiveItem?>(null) }
    var profileTarget by remember { mutableStateOf<ProfileTarget?>(null) }
    var playbackSession by remember { mutableStateOf<PlaybackSession?>(null) }

    var favorites by remember { mutableStateOf(store.getFavorites()) }
    var followedProfiles by remember { mutableStateOf(store.getFollowedProfiles()) }
    var customLists by remember { mutableStateOf(store.getCustomLists()) }
    var searchHistory by remember { mutableStateOf(store.getSearchHistory()) }
    var watchHistory by remember { mutableStateOf(store.getWatchHistory()) }

    val favoriteIds = remember(favorites) { favorites.map { it.identifier }.toSet() }
    val followedKeys = remember(followedProfiles) { followedProfiles.map { it.key.lowercase() }.toSet() }

    fun importJsonString(jsonText: String, replaceExisting: Boolean) {
        store.importBackupJson(jsonText, replaceExisting)
            .onSuccess { (favCount, profCount) ->
                favorites = store.getFavorites()
                followedProfiles = store.getFollowedProfiles()
                customLists = store.getCustomLists()
                scope.launch {
                    snackbarHostState.showSnackbar("Importados $favCount favoritos e $profCount perfis!")
                }
            }
            .onFailure {
                scope.launch {
                    snackbarHostState.showSnackbar("Código ou arquivo de backup inválido.")
                }
            }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(store.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("Backup salvo com sucesso!") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Erro ao salvar arquivo.") }
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    inp.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
            }.onSuccess { text ->
                importJsonString(text, replaceExisting = false)
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Erro ao ler arquivo.") }
            }
        }
    }

    fun createListAndAdd(name: String, item: ArchiveItem? = null) {
        val created = store.createCustomList(name)
        if (item != null) {
            store.toggleItemInCustomList(created.id, item)
        }
        customLists = store.getCustomLists()
        scope.launch { snackbarHostState.showSnackbar("Lista '${created.name}' criada!") }
    }

    fun toggleItemInList(listId: String, item: ArchiveItem) {
        val added = store.toggleItemInCustomList(listId, item)
        customLists = store.getCustomLists()
        scope.launch {
            snackbarHostState.showSnackbar(if (added) "Adicionado à lista" else "Removido da lista")
        }
    }

    fun toggleFav(item: ArchiveItem) {
        store.toggleFavorite(item)
        favorites = store.getFavorites()
    }

    fun toggleFollow(profile: FollowedProfile) {
        val nowFollowed = store.toggleFollowProfile(profile)
        followedProfiles = store.getFollowedProfiles()
        scope.launch {
            snackbarHostState.showSnackbar(
                if (nowFollowed) "Seguindo ${profile.displayName}" else "Removido dos seguidos"
            )
        }
    }

    val session = playbackSession
    if (session != null) {
        val meta = session.metadata
        val itemForFav = ArchiveItem(
            identifier = meta.identifier,
            title = meta.title,
            creator = meta.creator,
            uploader = meta.uploader,
            year = meta.year
        )
        PlayerScreen(
            metadata = meta,
            playlist = session.playlist,
            initialIndex = session.initialIndex,
            settings = settings,
            savedPositionMs = store.getSavedPosition(meta.identifier),
            isFavorite = meta.identifier in favoriteIds,
            onToggleFavorite = { toggleFav(itemForFav) },
            onSaveProgress = { entry ->
                store.saveWatchProgress(entry)
                watchHistory = store.getWatchHistory()
            },
            onOpenProfile = { creator, uploader, cols ->
                playbackSession = null
                selectedItem = null
                profileTarget = ProfileTarget(creator, uploader, cols)
            },
            onBack = { playbackSession = null }
        )
        return
    }

    val detailItem = selectedItem
    if (detailItem != null) {
        ItemDetailScreen(
            settings = settings,
            item = detailItem,
            isFavorite = detailItem.identifier in favoriteIds,
            followedKeys = followedKeys,
            customLists = customLists,
            onCreateListAndAdd = { name, itm -> createListAndAdd(name, itm) },
            onToggleItemInList = ::toggleItemInList,
            onToggleFavorite = { toggleFav(detailItem) },
            onToggleFollowProfile = ::toggleFollow,
            onPlayFile = { meta, filesInExt, idx ->
                playbackSession = PlaybackSession(meta, filesInExt, idx)
            },
            onOpenProfile = { creator, uploader, cols ->
                selectedItem = null
                profileTarget = ProfileTarget(creator, uploader, cols)
            },
            onOpenCollection = { colId ->
                selectedItem = null
                profileTarget = ProfileTarget(
                    creator = "",
                    uploader = "",
                    collections = emptyList(),
                    collectionId = colId
                )
            },
            onBack = { selectedItem = null }
        )
        return
    }

    val profile = profileTarget
    if (profile != null) {
        UploaderProfileScreen(
            settings = settings,
            initialCreator = profile.creator,
            initialUploader = profile.uploader,
            initialCollections = profile.collections,
            initialCollectionId = profile.collectionId,
            favoriteIds = favoriteIds,
            followedKeys = followedKeys,
            showBackButton = true,
            onToggleFollowProfile = ::toggleFollow,
            onSelectItem = { item -> selectedItem = item },
            onToggleFavorite = ::toggleFav,
            onBack = { profileTarget = null }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = AppColors.Sidebar,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    NavTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AppColors.AccentBlue,
                                selectedTextColor = AppColors.AccentBlue,
                                unselectedIconColor = AppColors.TextSecondary,
                                unselectedTextColor = AppColors.TextSecondary,
                                indicatorColor = AppColors.CardElevated
                            )
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    TabContent(
                        currentTab = currentTab,
                        favoriteIds = favoriteIds,
                        followedKeys = followedKeys,
                        favorites = favorites,
                        followedProfiles = followedProfiles,
                        customLists = customLists,
                        onCreateList = { name -> createListAndAdd(name, null) },
                        onRenameList = { id, newName ->
                            store.renameCustomList(id, newName)
                            customLists = store.getCustomLists()
                        },
                        onDeleteList = { id ->
                            store.deleteCustomList(id)
                            customLists = store.getCustomLists()
                        },
                        onRemoveItemFromList = ::toggleItemInList,
                        searchHistory = searchHistory,
                        watchHistory = watchHistory,
                        settings = settings,
                        onToggleListView = { onUpdateSettings(settings.copy(useListView = !settings.useListView)) },
                        onOpenSearch = { currentTab = NavTab.SEARCH },
                        onExploreProfiles = { currentTab = NavTab.PROFILES },
                        onSelectItem = { selectedItem = it },
                        onToggleFavorite = ::toggleFav,
                        onToggleFollowProfile = ::toggleFollow,
                        onOpenProfile = { prof ->
                            profileTarget = ProfileTarget(prof.creator, prof.uploader, prof.collections)
                        },
                        onSaveSearchQuery = {
                            store.addSearchQuery(it)
                            searchHistory = store.getSearchHistory()
                        },
                        onRemoveSearchQuery = {
                            store.removeSearchQuery(it)
                            searchHistory = store.getSearchHistory()
                        },
                        onRemoveHistoryItem = { id ->
                            store.removeWatchHistoryItem(id)
                            watchHistory = store.getWatchHistory()
                        },
                        onUpdateSettings = onUpdateSettings,
                        onGenerateBackupJson = { store.exportBackupJson() },
                        onExportBackupToFile = {
                            runCatching { exportFileLauncher.launch("archivetube-backup.json") }
                                .onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("Seletor de arquivos indisponível. Use Copiar código.") }
                                }
                        },
                        onImportBackupFromFile = {
                            runCatching { importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                                .onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("Seletor de arquivos indisponível. Cole o código JSON.") }
                                }
                        },
                        onImportBackupFromText = ::importJsonString,
                        onClearSearchHistory = {
                            store.clearSearchHistory()
                            searchHistory = emptyList()
                            scope.launch { snackbarHostState.showSnackbar("Histórico de buscas limpo") }
                        },
                        onClearWatchHistory = {
                            store.clearWatchHistory()
                            watchHistory = emptyList()
                            scope.launch { snackbarHostState.showSnackbar("Histórico de visualização limpo") }
                        }
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = AppColors.Background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(containerColor = AppColors.Sidebar) {
                        NavTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AppColors.AccentBlue,
                                    selectedTextColor = AppColors.AccentBlue,
                                    unselectedIconColor = AppColors.TextSecondary,
                                    unselectedTextColor = AppColors.TextSecondary,
                                    indicatorColor = AppColors.CardElevated
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    TabContent(
                        currentTab = currentTab,
                        favoriteIds = favoriteIds,
                        followedKeys = followedKeys,
                        favorites = favorites,
                        followedProfiles = followedProfiles,
                        customLists = customLists,
                        onCreateList = { name -> createListAndAdd(name, null) },
                        onRenameList = { id, newName ->
                            store.renameCustomList(id, newName)
                            customLists = store.getCustomLists()
                        },
                        onDeleteList = { id ->
                            store.deleteCustomList(id)
                            customLists = store.getCustomLists()
                        },
                        onRemoveItemFromList = ::toggleItemInList,
                        searchHistory = searchHistory,
                        watchHistory = watchHistory,
                        settings = settings,
                        onToggleListView = { onUpdateSettings(settings.copy(useListView = !settings.useListView)) },
                        onOpenSearch = { currentTab = NavTab.SEARCH },
                        onExploreProfiles = { currentTab = NavTab.PROFILES },
                        onSelectItem = { selectedItem = it },
                        onToggleFavorite = ::toggleFav,
                        onToggleFollowProfile = ::toggleFollow,
                        onOpenProfile = { prof ->
                            profileTarget = ProfileTarget(prof.creator, prof.uploader, prof.collections)
                        },
                        onSaveSearchQuery = {
                            store.addSearchQuery(it)
                            searchHistory = store.getSearchHistory()
                        },
                        onRemoveSearchQuery = {
                            store.removeSearchQuery(it)
                            searchHistory = store.getSearchHistory()
                        },
                        onRemoveHistoryItem = { id ->
                            store.removeWatchHistoryItem(id)
                            watchHistory = store.getWatchHistory()
                        },
                        onUpdateSettings = onUpdateSettings,
                        onGenerateBackupJson = { store.exportBackupJson() },
                        onExportBackupToFile = {
                            runCatching { exportFileLauncher.launch("archivetube-backup.json") }
                                .onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("Seletor de arquivos indisponível. Use Copiar código.") }
                                }
                        },
                        onImportBackupFromFile = {
                            runCatching { importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                                .onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("Seletor de arquivos indisponível. Cole o código JSON.") }
                                }
                        },
                        onImportBackupFromText = ::importJsonString,
                        onClearSearchHistory = {
                            store.clearSearchHistory()
                            searchHistory = emptyList()
                            scope.launch { snackbarHostState.showSnackbar("Histórico de buscas limpo") }
                        },
                        onClearWatchHistory = {
                            store.clearWatchHistory()
                            watchHistory = emptyList()
                            scope.launch { snackbarHostState.showSnackbar("Histórico de visualização limpo") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    currentTab: NavTab,
    favoriteIds: Set<String>,
    followedKeys: Set<String>,
    favorites: List<ArchiveItem>,
    followedProfiles: List<FollowedProfile>,
    customLists: List<CustomList>,
    onCreateList: (String) -> Unit,
    onRenameList: (String, String) -> Unit,
    onDeleteList: (String) -> Unit,
    onRemoveItemFromList: (String, ArchiveItem) -> Unit,
    searchHistory: List<String>,
    watchHistory: List<com.mazokazorb.archivetube.model.WatchHistoryEntry>,
    settings: AppSettings,
    onToggleListView: () -> Unit,
    onOpenSearch: () -> Unit,
    onExploreProfiles: () -> Unit,
    onSelectItem: (ArchiveItem) -> Unit,
    onToggleFavorite: (ArchiveItem) -> Unit,
    onToggleFollowProfile: (FollowedProfile) -> Unit,
    onOpenProfile: (FollowedProfile) -> Unit,
    onSaveSearchQuery: (String) -> Unit,
    onRemoveSearchQuery: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onGenerateBackupJson: () -> String,
    onExportBackupToFile: () -> Unit,
    onImportBackupFromFile: () -> Unit,
    onImportBackupFromText: (String, Boolean) -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearWatchHistory: () -> Unit
) {
    when (currentTab) {
        NavTab.HOME -> HomeScreen(
            settings = settings,
            favoriteIds = favoriteIds,
            onToggleListView = onToggleListView,
            onOpenSearch = onOpenSearch,
            onPlayItem = onSelectItem,
            onToggleFavorite = onToggleFavorite
        )
        NavTab.SUBSCRIPTIONS -> SubscriptionsScreen(
            settings = settings,
            followedProfiles = followedProfiles,
            favoriteIds = favoriteIds,
            onSelectItem = onSelectItem,
            onToggleFavorite = onToggleFavorite,
            onOpenProfile = onOpenProfile,
            onUnfollow = onToggleFollowProfile,
            onExploreProfiles = onExploreProfiles
        )
        NavTab.SEARCH -> SearchScreen(
            settings = settings,
            favoriteIds = favoriteIds,
            searchHistory = searchHistory,
            onToggleListView = onToggleListView,
            onSaveSearchQuery = onSaveSearchQuery,
            onRemoveSearchQuery = onRemoveSearchQuery,
            onPlayItem = onSelectItem,
            onToggleFavorite = onToggleFavorite
        )
        NavTab.PROFILES -> UploaderProfileScreen(
            settings = settings,
            initialCreator = "Internet Archive",
            initialUploader = "",
            initialCollections = listOf("feature_films", "classic_tv", "prelinger", "animationandcartoons"),
            favoriteIds = favoriteIds,
            followedKeys = followedKeys,
            showBackButton = false,
            onToggleFollowProfile = onToggleFollowProfile,
            onSelectItem = onSelectItem,
            onToggleFavorite = onToggleFavorite,
            onBack = {}
        )
        NavTab.LIBRARY -> LibraryScreen(
            settings = settings,
            favorites = favorites,
            history = watchHistory,
            followedProfiles = followedProfiles,
            customLists = customLists,
            favoriteIds = favoriteIds,
            onPlayItem = onSelectItem,
            onToggleFavorite = onToggleFavorite,
            onRemoveHistoryItem = onRemoveHistoryItem,
            onOpenProfile = onOpenProfile,
            onUnfollowProfile = onToggleFollowProfile,
            onCreateList = onCreateList,
            onRenameList = onRenameList,
            onDeleteList = onDeleteList,
            onRemoveItemFromList = onRemoveItemFromList
        )
        NavTab.SETTINGS -> SettingsScreen(
            settings = settings,
            favoritesCount = favorites.size,
            followedProfilesCount = followedProfiles.size,
            onUpdateSettings = onUpdateSettings,
            onGenerateBackupJson = onGenerateBackupJson,
            onExportBackupToFile = onExportBackupToFile,
            onImportBackupFromFile = onImportBackupFromFile,
            onImportBackupFromText = onImportBackupFromText,
            onClearSearchHistory = onClearSearchHistory,
            onClearWatchHistory = onClearWatchHistory
        )
    }
}
