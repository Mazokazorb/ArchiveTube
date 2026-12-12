package com.mazokazorb.archivetube.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mazokazorb.archivetube.model.AppSettings
import com.mazokazorb.archivetube.model.ArchiveItem
import com.mazokazorb.archivetube.model.CustomList
import com.mazokazorb.archivetube.model.FollowedProfile
import com.mazokazorb.archivetube.model.WatchHistoryEntry
import com.mazokazorb.archivetube.ui.components.ThumbnailImage
import com.mazokazorb.archivetube.ui.components.VideoCard
import com.mazokazorb.archivetube.ui.components.TvIconButton
import com.mazokazorb.archivetube.ui.components.tvFocusHighlight
import com.mazokazorb.archivetube.ui.theme.AppColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    settings: AppSettings,
    favorites: List<ArchiveItem>,
    history: List<WatchHistoryEntry>,
    followedProfiles: List<FollowedProfile>,
    customLists: List<CustomList>,
    favoriteIds: Set<String>,
    onPlayItem: (ArchiveItem) -> Unit,
    onToggleFavorite: (ArchiveItem) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onOpenProfile: (FollowedProfile) -> Unit,
    onUnfollowProfile: (FollowedProfile) -> Unit,
    onCreateList: (String) -> Unit,
    onRenameList: (String, String) -> Unit,
    onDeleteList: (String) -> Unit,
    onRemoveItemFromList: (String, ArchiveItem) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var selectedListId by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<CustomList?>(null) }
    var renameText by remember { mutableStateOf("") }

    if (tab == 3 && selectedListId != null) {
        BackHandler { selectedListId = null }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = AppColors.AccentBlue)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Biblioteca",
                    color = AppColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Favoritos (${favorites.size})") },
                    colors = chipColors(),
                    border = null,
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Histórico (${history.size})") },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = chipColors(),
                    border = null,
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                )
                FilterChip(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    label = { Text("Perfis (${followedProfiles.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = chipColors(),
                    border = null,
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                )
                FilterChip(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    label = { Text("Listas (${customLists.size})") },
                    leadingIcon = { Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = chipColors(),
                    border = null,
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                )
            }
        }

        when (tab) {
            0 -> {
                if (favorites.isEmpty()) {
                    EmptyMsg("Nenhum identificador favoritado ainda.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = settings.cardSize.minDp.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(favorites, key = { it.identifier }) { item ->
                            VideoCard(
                                item = item,
                                isFavorite = item.identifier in favoriteIds,
                                showBadges = settings.showCardBadges,
                                focusZoom = settings.tvFocusZoom,
                                onClick = { onPlayItem(item) },
                                onToggleFavorite = { onToggleFavorite(item) }
                            )
                        }
                    }
                }
            }
            1 -> {
                if (history.isEmpty()) {
                    EmptyMsg("Seu histórico de visualização está vazio.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(history, key = { it.identifier }) { entry ->
                            val item = ArchiveItem(
                                identifier = entry.identifier,
                                title = entry.title,
                                creator = entry.creator,
                                year = entry.year,
                                downloads = 0L
                            )
                            var focused by remember { mutableStateOf(false) }
                            Surface(
                                color = if (focused) AppColors.CardElevated else AppColors.Card,
                                shape = RoundedCornerShape(10.dp),
                                border = if (focused) BorderStroke(2.dp, AppColors.AccentBlue) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focused = it.isFocused }
                                    .clickable { onPlayItem(item) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(132.dp)
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        ThumbnailImage(
                                            url = item.thumbnailUrl,
                                            contentDescription = entry.title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (entry.durationMs > 0L) {
                                            val progress = (entry.positionMs.toFloat() / entry.durationMs.toFloat())
                                                .coerceIn(0f, 1f)
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                color = AppColors.AccentRed,
                                                trackColor = AppColors.Divider,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            color = AppColors.TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = entry.creator,
                                            color = AppColors.TextSecondary,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.positionMs > 0L) {
                                            Text(
                                                text = "Parou em ${formatDurationShort(entry.positionMs)}" +
                                                    if (entry.durationMs > 0L) " / ${formatDurationShort(entry.durationMs)}" else "",
                                                color = AppColors.AccentBlue,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    TvIconButton(onClick = { onRemoveHistoryItem(entry.identifier) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remover do histórico",
                                            tint = AppColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (followedProfiles.isEmpty()) {
                    EmptyMsg("Nenhum perfil salvo ainda. Abra um item e toque em \"Seguir\".")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(followedProfiles, key = { it.key }) { prof ->
                            var focused by remember { mutableStateOf(false) }
                            Surface(
                                color = if (focused) AppColors.CardElevated else AppColors.Card,
                                shape = RoundedCornerShape(10.dp),
                                border = if (focused) BorderStroke(2.dp, AppColors.AccentBlue) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focused = it.isFocused }
                                    .clickable { onOpenProfile(prof) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = AppColors.AccentBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prof.displayName,
                                            color = AppColors.TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (prof.uploader.isNotBlank()) {
                                            Text(
                                                text = prof.uploader,
                                                color = AppColors.TextSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    TvIconButton(onClick = { onUnfollowProfile(prof) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remover perfil",
                                            tint = AppColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                val openList = customLists.firstOrNull { it.id == selectedListId }
                if (openList != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.Sidebar)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TvIconButton(onClick = { selectedListId = null }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Voltar às listas",
                                    tint = AppColors.TextPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = AppColors.AccentBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${openList.name} (${openList.items.size})",
                                color = AppColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (openList.items.isEmpty()) {
                            EmptyMsg("Esta pasta está vazia. Abra qualquer vídeo e toque em \"+ Lista\" para adicionar.")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = settings.cardSize.minDp.dp),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(openList.items, key = { it.identifier }) { item ->
                                    Column {
                                        VideoCard(
                                            item = item,
                                            isFavorite = item.identifier in favoriteIds,
                                            showBadges = settings.showCardBadges,
                                            focusZoom = settings.tvFocusZoom,
                                            onClick = { onPlayItem(item) },
                                            onToggleFavorite = { onToggleFavorite(item) }
                                        )
                                        TextButton(
                                            onClick = { onRemoveItemFromList(openList.id, item) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = AppColors.TextSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Remover da pasta", color = AppColors.TextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Organize seus itens em pastas locais",
                                color = AppColors.TextSecondary,
                                fontSize = 12.sp
                            )
                            Button(
                                onClick = {
                                    newListName = ""
                                    showCreateDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = AppColors.Background, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Nova Lista", color = AppColors.Background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (customLists.isEmpty()) {
                            EmptyMsg("Nenhuma lista personalizada criada ainda. Toque em \"Nova Lista\" para começar.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(customLists, key = { it.id }) { list ->
                                    var focused by remember { mutableStateOf(false) }
                                    Surface(
                                        color = if (focused) AppColors.CardElevated else AppColors.Card,
                                        shape = RoundedCornerShape(10.dp),
                                        border = if (focused) BorderStroke(2.dp, AppColors.AccentBlue) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focused = it.isFocused }
                                            .clickable { selectedListId = list.id }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = AppColors.AccentBlue,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = list.name,
                                                    color = AppColors.TextPrimary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${list.items.size} " + if (list.items.size == 1) "item" else "itens",
                                                    color = AppColors.TextSecondary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            TvIconButton(onClick = {
                                                renameTarget = list
                                                renameText = list.name
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Renomear", tint = AppColors.TextSecondary)
                                            }
                                            TvIconButton(onClick = { onDeleteList(list.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir lista", tint = AppColors.TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Nova Lista / Pasta", color = AppColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    placeholder = { Text("Ex: Desenhos, Filmes Clássicos...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.AccentBlue,
                        unfocusedBorderColor = AppColors.Divider,
                        focusedTextColor = AppColors.TextPrimary,
                        unfocusedTextColor = AppColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newListName.isNotBlank()) {
                            onCreateList(newListName.trim())
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                ) {
                    Text("Criar", color = AppColors.Background, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancelar", color = AppColors.TextSecondary)
                }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = AppColors.Sidebar,
            title = { Text("Renomear Lista", color = AppColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.AccentBlue,
                        unfocusedBorderColor = AppColors.Divider,
                        focusedTextColor = AppColors.TextPrimary,
                        unfocusedTextColor = AppColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenameList(target.id, renameText.trim())
                            renameTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                ) {
                    Text("Salvar", color = AppColors.Background, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancelar", color = AppColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EmptyMsg(text: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = AppColors.TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = AppColors.Card,
    labelColor = AppColors.TextSecondary,
    selectedContainerColor = AppColors.AccentBlue,
    selectedLabelColor = AppColors.Background
)

private fun formatDurationShort(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
