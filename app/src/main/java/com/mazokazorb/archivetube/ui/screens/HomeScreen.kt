package com.mazokazorb.archivetube.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mazokazorb.archivetube.data.ArchiveApi
import com.mazokazorb.archivetube.model.AppSettings
import com.mazokazorb.archivetube.model.ArchiveItem
import com.mazokazorb.archivetube.model.CollectionOption
import com.mazokazorb.archivetube.model.MediaTypeFilter
import com.mazokazorb.archivetube.model.SearchFilters
import com.mazokazorb.archivetube.model.SortOption
import com.mazokazorb.archivetube.ui.components.VideoCard
import com.mazokazorb.archivetube.ui.components.VideoListRow
import com.mazokazorb.archivetube.ui.components.TvIconButton
import com.mazokazorb.archivetube.ui.components.tvFocusHighlight
import com.mazokazorb.archivetube.ui.theme.AppColors
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    settings: AppSettings,
    favoriteIds: Set<String>,
    onToggleListView: () -> Unit,
    onOpenSearch: () -> Unit,
    onPlayItem: (ArchiveItem) -> Unit,
    onToggleFavorite: (ArchiveItem) -> Unit
) {
    val scope = rememberCoroutineScope()
    val homeCategories = remember {
        CollectionOption.entries.filter { it != CollectionOption.ALL }
    }
    var selectedCollection by remember { mutableStateOf(CollectionOption.FEATURE_FILMS) }
    var sortByRecent by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<ArchiveItem>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun load(reset: Boolean) {
        scope.launch {
            if (reset) {
                loading = true
                page = 1
                errorMsg = null
            } else {
                loadingMore = true
            }
            val targetPage = if (reset) 1 else page + 1
            val filters = SearchFilters(
                sort = if (sortByRecent) SortOption.RECENT else SortOption.POPULAR,
                collection = selectedCollection,
                mediaType = if (settings.includeDataInHome) MediaTypeFilter.MOVIES_AND_DATA else MediaTypeFilter.MOVIES
            )
            ArchiveApi.search(filters, page = targetPage, rows = settings.itemsPerPage)
                .onSuccess { list ->
                    items = if (reset) list else (items + list).distinctBy { it.identifier }
                    page = targetPage
                }
                .onFailure {
                    if (reset) errorMsg = it.message ?: "Erro ao carregar vídeos"
                }
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(selectedCollection, sortByRecent, settings.itemsPerPage, settings.includeDataInHome) {
        load(reset = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ArchiveTube",
                color = AppColors.TextPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clickable(onClick = onOpenSearch),
                shape = RoundedCornerShape(22.dp),
                color = AppColors.Card
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Buscar",
                        tint = AppColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Buscar no Internet Archive...",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            TvIconButton(onClick = onToggleListView) {
                Icon(
                    imageVector = if (settings.useListView) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                    contentDescription = "Alternar Grade/Lista",
                    tint = AppColors.TextSecondary
                )
            }

            TvIconButton(onClick = { load(reset = true) }) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Atualizar",
                    tint = AppColors.TextSecondary
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            items(homeCategories) { col ->
                val selected = col == selectedCollection && !sortByRecent
                FilterChip(
                    selected = selected,
                    onClick = {
                        sortByRecent = false
                        selectedCollection = col
                    },
                    label = {
                        Text(
                            text = col.label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = AppColors.Card,
                        labelColor = AppColors.TextSecondary,
                        selectedContainerColor = AppColors.AccentBlue,
                        selectedLabelColor = AppColors.Background
                    ),
                    border = null,
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                )
            }
            item {
                FilterChip(
                    selected = sortByRecent,
                    onClick = { sortByRecent = !sortByRecent },
                    label = { Text("Mais Recentes", fontSize = 13.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = AppColors.Card,
                        labelColor = AppColors.TextSecondary,
                        selectedContainerColor = AppColors.AccentBlue,
                        selectedLabelColor = AppColors.Background
                    ),
                    border = null,
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                )
            }
        }

        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.AccentBlue)
                }
            }
            errorMsg != null && items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMsg ?: "Erro de conexão", color = AppColors.TextSecondary)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { load(reset = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                        ) {
                            Text("Tentar novamente", color = AppColors.Background)
                        }
                    }
                }
            }
            settings.useListView -> {
                LazyColumn(
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.identifier }) { item ->
                        VideoListRow(
                            item = item,
                            isFavorite = item.identifier in favoriteIds,
                            onClick = { onPlayItem(item) },
                            onToggleFavorite = { onToggleFavorite(item) }
                        )
                    }
                    if (items.isNotEmpty()) {
                        item {
                            LoadMoreButton(loadingMore = loadingMore, onClick = { load(reset = false) })
                        }
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = settings.cardSize.minDp.dp),
                    contentPadding = PaddingValues(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.identifier }) { item ->
                        VideoCard(
                            item = item,
                            isFavorite = item.identifier in favoriteIds,
                            showBadges = settings.showCardBadges,
                            focusZoom = settings.tvFocusZoom,
                            onClick = { onPlayItem(item) },
                            onToggleFavorite = { onToggleFavorite(item) }
                        )
                    }
                    if (items.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LoadMoreButton(loadingMore = loadingMore, onClick = { load(reset = false) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadMoreButton(loadingMore: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loadingMore) {
            CircularProgressIndicator(
                color = AppColors.AccentBlue,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
            ) {
                Text("Carregar mais", color = AppColors.TextPrimary)
            }
        }
    }
}
