package com.mazokazorb.archivetube.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mazokazorb.archivetube.data.ArchiveApi
import com.mazokazorb.archivetube.model.AppSettings
import com.mazokazorb.archivetube.model.ArchiveItem
import com.mazokazorb.archivetube.model.CollectionOption
import com.mazokazorb.archivetube.model.FormatFilter
import com.mazokazorb.archivetube.model.LanguageFilter
import com.mazokazorb.archivetube.model.MediaTypeFilter
import com.mazokazorb.archivetube.model.SearchFilters
import com.mazokazorb.archivetube.model.SortOption
import com.mazokazorb.archivetube.model.YearFilter
import com.mazokazorb.archivetube.ui.components.VideoCard
import com.mazokazorb.archivetube.ui.components.VideoListRow
import com.mazokazorb.archivetube.ui.components.TvIconButton
import com.mazokazorb.archivetube.ui.components.tvFocusHighlight
import com.mazokazorb.archivetube.ui.theme.AppColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    settings: AppSettings,
    favoriteIds: Set<String>,
    searchHistory: List<String>,
    onToggleListView: () -> Unit,
    onSaveSearchQuery: (String) -> Unit,
    onRemoveSearchQuery: (String) -> Unit,
    onPlayItem: (ArchiveItem) -> Unit,
    onToggleFavorite: (ArchiveItem) -> Unit
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(SortOption.POPULAR) }
    var collection by remember { mutableStateOf(CollectionOption.ALL) }
    var mediaType by remember { mutableStateOf(MediaTypeFilter.MOVIES_AND_DATA) }
    var formatFilter by remember { mutableStateOf(FormatFilter.ANY) }
    var yearFilter by remember { mutableStateOf(YearFilter.ANY) }
    var language by remember { mutableStateOf(LanguageFilter.ANY) }
    var showFilters by remember { mutableStateOf(true) }

    var results by remember { mutableStateOf<List<ArchiveItem>>(emptyList()) }
    var hasSearched by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun executeSearch(reset: Boolean, customQuery: String = query, collapseFilters: Boolean = false) {
        if (collapseFilters) showFilters = false
        keyboard?.hide()
        if (reset && customQuery.isNotBlank()) {
            onSaveSearchQuery(customQuery)
        }
        scope.launch {
            if (reset) {
                loading = true
                page = 1
                errorMsg = null
                hasSearched = true
            } else {
                loadingMore = true
            }
            val targetPage = if (reset) 1 else page + 1
            val filters = SearchFilters(
                query = customQuery,
                sort = sort,
                collection = collection,
                mediaType = mediaType,
                formatFilter = formatFilter,
                yearFilter = yearFilter,
                language = language
            )
            ArchiveApi.search(filters, page = targetPage, rows = settings.itemsPerPage)
                .onSuccess { list ->
                    results = if (reset) list else (results + list).distinctBy { it.identifier }
                    page = targetPage
                }
                .onFailure {
                    if (reset) errorMsg = it.message ?: "Erro na busca"
                }
            loading = false
            loadingMore = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Título, @usuário, autor ou palavra-chave...") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.TextSecondary)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        TvIconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar", tint = AppColors.TextSecondary)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { executeSearch(reset = true, collapseFilters = true) }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.AccentBlue,
                    unfocusedBorderColor = AppColors.Divider,
                    focusedContainerColor = AppColors.Card,
                    unfocusedContainerColor = AppColors.Card,
                    focusedTextColor = AppColors.TextPrimary,
                    unfocusedTextColor = AppColors.TextPrimary
                ),
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showFilters) AppColors.AccentBlue.copy(alpha = 0.2f) else AppColors.Card,
                modifier = Modifier
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    .clickable { showFilters = !showFilters }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Filtros",
                    tint = if (showFilters) AppColors.AccentBlue else AppColors.TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }

            TvIconButton(onClick = onToggleListView) {
                Icon(
                    imageVector = if (settings.useListView) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                    contentDescription = "Alternar Grade/Lista",
                    tint = AppColors.TextSecondary
                )
            }

            Button(
                onClick = { executeSearch(reset = true, collapseFilters = true) },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
            ) {
                Text("Buscar", color = AppColors.Background, fontWeight = FontWeight.SemiBold)
            }
        }

        if (searchHistory.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(searchHistory) { item ->
                    InputChip(
                        selected = false,
                        onClick = {
                            query = item
                            executeSearch(reset = true, customQuery = item, collapseFilters = true)
                        },
                        label = { Text(item, fontSize = 12.sp) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remover",
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { onRemoveSearchQuery(item) }
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            containerColor = AppColors.Card,
                            labelColor = AppColors.TextSecondary
                        ),
                        border = null
                    )
                }
            }
        }

        AnimatedVisibility(visible = showFilters) {
            Surface(
                color = AppColors.Sidebar,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterLabel("Ordenar por")
                        TextButton(
                            onClick = {
                                sort = SortOption.POPULAR
                                collection = CollectionOption.ALL
                                mediaType = MediaTypeFilter.MOVIES_AND_DATA
                                formatFilter = FormatFilter.ANY
                                yearFilter = YearFilter.ANY
                                language = LanguageFilter.ANY
                                if (hasSearched) executeSearch(reset = true)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Rounded.FilterAltOff, contentDescription = null, tint = AppColors.AccentBlue, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Resetar filtros", color = AppColors.AccentBlue, fontSize = 11.sp)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        SortOption.entries.forEach { option ->
                            SearchFilterChip(
                                selected = sort == option,
                                label = option.label,
                                onClick = {
                                    sort = option
                                    if (hasSearched) executeSearch(reset = true)
                                }
                            )
                        }
                    }

                    FilterLabel("Coleção")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        CollectionOption.entries.forEach { option ->
                            SearchFilterChip(
                                selected = collection == option,
                                label = option.label,
                                onClick = {
                                    collection = option
                                    if (hasSearched) executeSearch(reset = true)
                                }
                            )
                        }
                    }

                    FilterLabel("Tipo de Mídia (inclui tag 'data')")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        MediaTypeFilter.entries.forEach { option ->
                            SearchFilterChip(
                                selected = mediaType == option,
                                label = option.label,
                                onClick = {
                                    mediaType = option
                                    if (hasSearched) executeSearch(reset = true)
                                }
                            )
                        }
                    }

                    FilterLabel("Formato do arquivo")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        FormatFilter.entries.forEach { option ->
                            SearchFilterChip(
                                selected = formatFilter == option,
                                label = option.label,
                                onClick = {
                                    formatFilter = option
                                    if (hasSearched) executeSearch(reset = true)
                                }
                            )
                        }
                    }

                    FilterLabel("Ano")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        YearFilter.entries.forEach { option ->
                            SearchFilterChip(
                                selected = yearFilter == option,
                                label = option.label,
                                onClick = {
                                    yearFilter = option
                                    if (hasSearched) executeSearch(reset = true)
                                }
                            )
                        }
                    }

                    FilterLabel("Idioma")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LanguageFilter.entries.forEach { option ->
                            SearchFilterChip(
                                selected = language == option,
                                label = option.label,
                                onClick = {
                                    language = option
                                    if (hasSearched) executeSearch(reset = true)
                                }
                            )
                        }
                    }
                }
            }
        }

        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.AccentBlue)
                }
            }
            errorMsg != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(errorMsg ?: "Erro", color = AppColors.TextSecondary)
                }
            }
            !hasSearched -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Digite um termo, @usuário ou escolha filtros acima para buscar",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
            results.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Nenhum vídeo encontrado com esses filtros.",
                        color = AppColors.TextSecondary
                    )
                }
            }
            settings.useListView -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(results, key = { it.identifier }) { item ->
                        VideoListRow(
                            item = item,
                            isFavorite = item.identifier in favoriteIds,
                            onClick = { onPlayItem(item) },
                            onToggleFavorite = { onToggleFavorite(item) }
                        )
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (loadingMore) {
                                CircularProgressIndicator(
                                    color = AppColors.AccentBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            } else {
                                Button(
                                    onClick = { executeSearch(reset = false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                                ) {
                                    Text("Carregar mais", color = AppColors.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = settings.cardSize.minDp.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(results, key = { it.identifier }) { item ->
                        VideoCard(
                            item = item,
                            isFavorite = item.identifier in favoriteIds,
                            showBadges = settings.showCardBadges,
                            focusZoom = settings.tvFocusZoom,
                            onClick = { onPlayItem(item) },
                            onToggleFavorite = { onToggleFavorite(item) }
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (loadingMore) {
                                CircularProgressIndicator(
                                    color = AppColors.AccentBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            } else {
                                Button(
                                    onClick = { executeSearch(reset = false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                                ) {
                                    Text("Carregar mais", color = AppColors.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterLabel(text: String) {
    Text(
        text = text,
        color = AppColors.TextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 3.dp)
    )
}

@Composable
private fun SearchFilterChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp),
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = AppColors.Card,
            labelColor = AppColors.TextSecondary,
            selectedContainerColor = AppColors.AccentBlue,
            selectedLabelColor = AppColors.Background
        ),
        border = null
    )
}
