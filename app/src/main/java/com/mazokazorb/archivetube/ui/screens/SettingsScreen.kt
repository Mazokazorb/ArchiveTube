package com.mazokazorb.archivetube.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mazokazorb.archivetube.model.AccentColorOption
import com.mazokazorb.archivetube.model.AppSettings
import com.mazokazorb.archivetube.model.AppThemeMode
import com.mazokazorb.archivetube.model.BufferPreset
import com.mazokazorb.archivetube.model.CardSizeOption
import com.mazokazorb.archivetube.model.PreferredQuality
import com.mazokazorb.archivetube.model.ResizeModeOption
import com.mazokazorb.archivetube.model.RotationOption
import com.mazokazorb.archivetube.model.StartTabOption
import com.mazokazorb.archivetube.ui.components.TvIconButton
import com.mazokazorb.archivetube.ui.components.tvFocusHighlight
import com.mazokazorb.archivetube.ui.theme.AppColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    favoritesCount: Int,
    followedProfilesCount: Int,
    onUpdateSettings: (AppSettings) -> Unit,
    onGenerateBackupJson: () -> String,
    onExportBackupToFile: () -> Unit,
    onImportBackupFromFile: () -> Unit,
    onImportBackupFromText: (jsonText: String, replaceExisting: Boolean) -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearWatchHistory: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var exportedJsonPreview by remember { mutableStateOf("") }
    var importInput by remember { mutableStateOf("") }
    var replaceOnImport by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Configurações",
            color = AppColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        // 0. Backup & Sync (Exportar / Importar)
        SettingSection(title = "Backup & Transferência (Curtidas e Perfis)", icon = Icons.Rounded.Backup) {
            Text(
                text = "Atual: $favoritesCount curtidas/favoritos e $followedProfilesCount perfis salvos.",
                color = AppColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        exportedJsonPreview = onGenerateBackupJson()
                        copiedFeedback = false
                        showExportDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = AppColors.Background, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar curtidas e perfis", color = AppColors.Background, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        importInput = ""
                        replaceOnImport = false
                        showImportDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = AppColors.TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Importar de outro dispositivo", color = AppColors.TextPrimary, fontSize = 13.sp)
                }
            }
        }

        // 1. Theme & Accent Color
        SettingSection(title = "Tema do aplicativo", icon = Icons.Rounded.Palette) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { theme ->
                    FilterChip(
                        selected = settings.themeMode == theme,
                        onClick = { onUpdateSettings(settings.copy(themeMode = theme)) },
                        label = { Text(theme.label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Cor de destaque", icon = Icons.Rounded.ColorLens) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentColorOption.entries.forEach { colorOpt ->
                    val selected = settings.accentColor == colorOpt
                    Surface(
                        color = AppColors.CardElevated,
                        shape = RoundedCornerShape(20.dp),
                        border = if (selected) BorderStroke(2.dp, Color(colorOpt.hex)) else null,
                        modifier = Modifier
                            .tvFocusHighlight(shape = RoundedCornerShape(20.dp))
                            .clickable {
                                onUpdateSettings(settings.copy(accentColor = colorOpt))
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(Color(colorOpt.hex), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = colorOpt.label,
                                color = AppColors.TextPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 1.5 Start Tab
        SettingSection(title = "Aba inicial ao abrir o app", icon = Icons.Rounded.Home) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StartTabOption.entries.forEach { tab ->
                    FilterChip(
                        selected = settings.startTab == tab,
                        onClick = { onUpdateSettings(settings.copy(startTab = tab)) },
                        label = { Text(tab.label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        // 2. TV & Visualization
        SettingSection(title = "Visualização & TV", icon = Icons.Rounded.Tv) {
            Text("Tamanho dos cards", color = AppColors.TextSecondary, fontSize = 12.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            ) {
                CardSizeOption.entries.forEach { size ->
                    FilterChip(
                        selected = settings.cardSize == size,
                        onClick = { onUpdateSettings(settings.copy(cardSize = size)) },
                        label = { Text(size.label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }

            Text("Itens por página", color = AppColors.TextSecondary, fontSize = 12.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            ) {
                listOf(16, 24, 36, 48).forEach { count ->
                    FilterChip(
                        selected = settings.itemsPerPage == count,
                        onClick = { onUpdateSettings(settings.copy(itemsPerPage = count)) },
                        label = { Text("$count itens") },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }

            SettingSwitchRow(
                title = "Exibir em Lista por padrão",
                subtitle = "Troca a grade de miniaturas por lista detalhada",
                checked = settings.useListView,
                onCheckedChange = { onUpdateSettings(settings.copy(useListView = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Zoom ao focar cards na TV",
                subtitle = "Destaca com leve aumento o card selecionado pelo controle",
                checked = settings.tvFocusZoom,
                onCheckedChange = { onUpdateSettings(settings.copy(tvFocusZoom = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Mostrar selos nos cards",
                subtitle = "Exibe ano e visualizações sobre as capas",
                checked = settings.showCardBadges,
                onCheckedChange = { onUpdateSettings(settings.copy(showCardBadges = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Incluir arquivos com tag 'data' na Tela Inicial",
                subtitle = "Mostra também vídeos enviados sem categoria de filme",
                checked = settings.includeDataInHome,
                onCheckedChange = { onUpdateSettings(settings.copy(includeDataInHome = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Ocultar extensões secundárias",
                subtitle = "Nos detalhes do item, prioriza apenas MP4, MKV e WebM",
                checked = settings.hideSecondaryExtensions,
                onCheckedChange = { onUpdateSettings(settings.copy(hideSecondaryExtensions = it)) }
            )
        }

        // 3. Buffer Control
        SettingSection(title = "Controle de Buffer (ExoPlayer)", icon = Icons.Rounded.Memory) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BufferPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.bufferPreset == preset,
                        onClick = { onUpdateSettings(settings.copy(bufferPreset = preset)) },
                        label = { Text(preset.label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
            Text(
                text = settings.bufferPreset.description,
                color = AppColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 4. Streaming & Playback Toggles
        SettingSection(title = "Reprodução & Player", icon = Icons.Rounded.PlayCircle) {
            SettingSwitchRow(
                title = "Reprodução contínua (próximo vídeo)",
                subtitle = "Avançar automaticamente para o próximo vídeo ao terminar",
                checked = settings.autoPlayNext,
                onCheckedChange = { onUpdateSettings(settings.copy(autoPlayNext = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Retomar de onde parou",
                subtitle = "Continuar vídeos automaticamente do último ponto",
                checked = settings.autoResume,
                onCheckedChange = { onUpdateSettings(settings.copy(autoResume = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Confirmar ao sair do player",
                subtitle = "Evita fechar o vídeo sem querer ao apertar Voltar na TV",
                checked = settings.confirmOnPlayerExit,
                onCheckedChange = { onUpdateSettings(settings.copy(confirmOnPlayerExit = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Repetir vídeo atual (Loop)",
                subtitle = "Reiniciar o mesmo vídeo ao chegar ao fim",
                checked = settings.loopSingleVideo,
                onCheckedChange = { onUpdateSettings(settings.copy(loopSingleVideo = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Manter tela ligada",
                subtitle = "Evitar que a tela apague durante o vídeo",
                checked = settings.keepScreenOn,
                onCheckedChange = { onUpdateSettings(settings.copy(keepScreenOn = it)) }
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "Relógio no player",
                subtitle = "Exibir hora atual no topo da tela durante a reprodução",
                checked = settings.showClockInPlayer,
                onCheckedChange = { onUpdateSettings(settings.copy(showClockInPlayer = it)) }
            )
        }

        SettingSection(title = "Brilho padrão do Player (Modo Noturno)", icon = Icons.Rounded.BrightnessMedium) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1.0f to "100% (Normal)", 0.75f to "75%", 0.5f to "50% (Suave)", 0.3f to "30% (Noturno)").forEach { (valFloat, label) ->
                    FilterChip(
                        selected = kotlin.math.abs(settings.playerBrightness - valFloat) < 0.05f,
                        onClick = { onUpdateSettings(settings.copy(playerBrightness = valFloat)) },
                        label = { Text(label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Pular início automático (intro / vinheta)") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Desligado", 5 to "5s", 15 to "15s", 30 to "30s").forEach { (sec, label) ->
                    FilterChip(
                        selected = settings.skipIntroSeconds == sec,
                        onClick = { onUpdateSettings(settings.copy(skipIntroSeconds = sec)) },
                        label = { Text(label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Contagem para próximo vídeo") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Imediato", 3 to "3s", 5 to "5s").forEach { (sec, label) ->
                    FilterChip(
                        selected = settings.nextCountdownSeconds == sec,
                        onClick = { onUpdateSettings(settings.copy(nextCountdownSeconds = sec)) },
                        label = { Text(label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Ajuste de tela do player") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResizeModeOption.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.resizeMode == mode,
                        onClick = { onUpdateSettings(settings.copy(resizeMode = mode)) },
                        label = { Text(mode.label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Orientação no player") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RotationOption.entries.forEach { rot ->
                    FilterChip(
                        selected = settings.screenRotation == rot,
                        onClick = { onUpdateSettings(settings.copy(screenRotation = rot)) },
                        label = { Text(rot.label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Intervalo de avanço / retrocesso") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30).forEach { sec ->
                    FilterChip(
                        selected = settings.skipSeconds == sec,
                        onClick = { onUpdateSettings(settings.copy(skipSeconds = sec)) },
                        label = { Text("${sec}s") },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Tempo para ocultar controles (HUD)") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 4, 6, 10).forEach { sec ->
                    FilterChip(
                        selected = settings.hudTimeoutSeconds == sec,
                        onClick = { onUpdateSettings(settings.copy(hudTimeoutSeconds = sec)) },
                        label = { Text("${sec}s") },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Velocidade padrão do player") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                    FilterChip(
                        selected = settings.defaultSpeed == spd,
                        onClick = { onUpdateSettings(settings.copy(defaultSpeed = spd)) },
                        label = { Text("${spd}x") },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        SettingSection(title = "Qualidade preferida") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PreferredQuality.entries.forEach { q ->
                    FilterChip(
                        selected = settings.preferredQuality == q,
                        onClick = { onUpdateSettings(settings.copy(preferredQuality = q)) },
                        label = { Text(q.label) },
                        colors = chipColors(),
                        border = null,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                    )
                }
            }
        }

        Surface(
            color = AppColors.Card,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Dados locais",
                    color = AppColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onClearSearchHistory,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                    ) {
                        Text("Limpar buscas", color = AppColors.TextPrimary, fontSize = 13.sp)
                    }
                    Button(
                        onClick = onClearWatchHistory,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                    ) {
                        Text("Limpar histórico", color = AppColors.TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }

        Text(
            text = "ArchiveTube v1.5.7 • Otimizado para Android TV & Celular",
            color = AppColors.TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(16.dp))
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Exportar Curtidas e Perfis", color = AppColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Salve o arquivo .json ou copie o código abaixo para importar em outro celular ou TV:",
                        color = AppColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Surface(
                        color = AppColors.Card,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = exportedJsonPreview,
                            color = AppColors.TextPrimary,
                            fontSize = 11.sp,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(exportedJsonPreview))
                                copiedFeedback = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = AppColors.TextPrimary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (copiedFeedback) "Copiado!" else "Copiar código", color = AppColors.TextPrimary, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                showExportDialog = false
                                onExportBackupToFile()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                        ) {
                            Text("Salvar .json", color = AppColors.Background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Importar Curtidas e Perfis", color = AppColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showImportDialog = false
                            onImportBackupFromFile()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = AppColors.AccentBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Escolher arquivo .json", color = AppColors.TextPrimary, fontSize = 13.sp)
                    }

                    Text(
                        text = "Ou cole o código JSON exportado:",
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = importInput,
                        onValueChange = { importInput = it },
                        placeholder = { Text("{\"app\": \"ArchiveTube\", ...}") },
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.AccentBlue,
                            unfocusedBorderColor = AppColors.Divider,
                            focusedTextColor = AppColors.TextPrimary,
                            unfocusedTextColor = AppColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Substituir lista atual",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Switch(
                            checked = replaceOnImport,
                            onCheckedChange = { replaceOnImport = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AppColors.Background,
                                checkedTrackColor = AppColors.AccentBlue
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (importInput.isNotBlank()) {
                            onImportBackupFromText(importInput, replaceOnImport)
                            showImportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), borderWidth = 2.dp)
                ) {
                    Text("Importar código", color = AppColors.Background, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancelar", color = AppColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = AppColors.CardElevated,
    labelColor = AppColors.TextSecondary,
    selectedContainerColor = AppColors.AccentBlue,
    selectedLabelColor = AppColors.Background
)

@Composable
private fun SettingSection(
    title: String,
    icon: ImageVector? = null,
    content: @Composable () -> Unit
) {
    Surface(
        color = AppColors.Card,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = AppColors.AccentBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    color = AppColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.02f)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = AppColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = AppColors.TextSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppColors.Background,
                checkedTrackColor = AppColors.AccentBlue
            )
        )
    }
}
