package com.mazokazorb.archivetube.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.id3.ChapterFrame
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mazokazorb.archivetube.data.MkvChapterParser
import com.mazokazorb.archivetube.data.VideoChapter
import com.mazokazorb.archivetube.model.AppSettings
import com.mazokazorb.archivetube.model.ItemMetadata
import com.mazokazorb.archivetube.model.ResizeModeOption
import com.mazokazorb.archivetube.model.RotationOption
import com.mazokazorb.archivetube.model.VideoFile
import com.mazokazorb.archivetube.model.WatchHistoryEntry
import com.mazokazorb.archivetube.ui.components.TvIconButton
import com.mazokazorb.archivetube.ui.components.tvFocusHighlight
import com.mazokazorb.archivetube.ui.theme.AppColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    metadata: ItemMetadata,
    playlist: List<VideoFile>,
    initialIndex: Int,
    settings: AppSettings,
    savedPositionMs: Long,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSaveProgress: (WatchHistoryEntry) -> Unit,
    onOpenProfile: (creator: String, uploader: String, collections: List<String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var currentIndex by remember(playlist, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, (playlist.size - 1).coerceAtLeast(0)))
    }
    val currentFile = playlist.getOrNull(currentIndex)

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showHud by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPos by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var bufferedPct by remember { mutableIntStateOf(0) }
    var currentSpeed by remember { mutableFloatStateOf(settings.defaultSpeed) }
    var resizeMode by remember { mutableStateOf(settings.resizeMode) }
    var loopEnabled by remember { mutableStateOf(settings.loopSingleVideo) }
    var clockText by remember { mutableStateOf("") }

    var nextCountdown by remember { mutableStateOf<Int?>(null) }
    var usedInitialResume by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    var showQualityDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showChaptersDialog by remember { mutableStateOf(false) }
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var chapters by remember { mutableStateOf<List<VideoChapter>>(emptyList()) }
    val playFocusRequester = remember { FocusRequester() }
    val rootFocusRequester = remember { FocusRequester() }
    var sleepRemainingSec by remember { mutableStateOf<Int?>(null) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var playerBrightness by remember(settings.playerBrightness) { mutableFloatStateOf(settings.playerBrightness) }

    val exoPlayer = remember(settings.bufferPreset) {
        val bp = settings.bufferPreset
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bp.minBufferMs,
                bp.maxBufferMs,
                bp.bufferForPlaybackMs,
                bp.bufferForPlaybackAfterRebufferMs
            )
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build()
            .apply {
                playWhenReady = true
                setPlaybackSpeed(settings.defaultSpeed)
            }
    }

    DisposableEffect(settings.screenRotation) {
        val activity = context as? Activity
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = when (settings.screenRotation) {
            RotationOption.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            RotationOption.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            RotationOption.SENSOR -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity?.requestedOrientation = prevOrientation
            controller?.show(WindowInsetsCompat.Type.systemBars())
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (pos > 0L || dur > 0L) {
                onSaveProgress(
                    WatchHistoryEntry(
                        identifier = metadata.identifier,
                        title = metadata.title,
                        creator = metadata.creator,
                        year = metadata.year,
                        positionMs = pos,
                        durationMs = dur,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            exoPlayer.release()
        }
    }

    fun requestExit() {
        if (controlsLocked) {
            controlsLocked = false
            showHud = true
        } else if (settings.confirmOnPlayerExit) {
            showExitConfirm = true
        } else {
            onBack()
        }
    }

    BackHandler { requestExit() }

    LaunchedEffect(currentIndex, currentFile?.url) {
        val file = currentFile ?: return@LaunchedEffect
        errorMsg = null
        nextCountdown = null
        chapters = emptyList()
        audioTracks = emptyList()
        subtitleTracks = emptyList()
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        val resumePos = if (!usedInitialResume && settings.autoResume && savedPositionMs > 3000L && currentIndex == initialIndex) {
            usedInitialResume = true
            savedPositionMs
        } else {
            usedInitialResume = true
            settings.skipIntroSeconds * 1000L
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(file.url))
        exoPlayer.prepare()
        if (resumePos > 0L) {
            exoPlayer.seekTo(resumePos)
        }
        exoPlayer.playWhenReady = true

        if (file.extension.equals("MKV", ignoreCase = true) || file.name.lowercase().endsWith(".mkv")) {
            val mkvChapters = MkvChapterParser.fetchChapters(file.url)
            if (mkvChapters.isNotEmpty()) {
                chapters = mkvChapters
            }
        }
    }

    DisposableEffect(exoPlayer, currentIndex, playlist.size, loopEnabled, settings.autoPlayNext) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    duration = exoPlayer.duration.coerceAtLeast(0L)
                }
                if (state == Player.STATE_ENDED) {
                    if (loopEnabled) {
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    } else if (settings.autoPlayNext && currentIndex + 1 < playlist.size) {
                        val sec = settings.nextCountdownSeconds
                        if (sec <= 0) {
                            currentIndex += 1
                        } else {
                            nextCountdown = sec
                        }
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val (aud, sub) = extractTracks(tracks)
                audioTracks = aud
                subtitleTracks = sub
            }

            override fun onMetadata(metadata: Metadata) {
                if (chapters.isNotEmpty()) return
                val id3Chapters = mutableListOf<VideoChapter>()
                for (i in 0 until metadata.length()) {
                    val entry = metadata[i]
                    if (entry is ChapterFrame) {
                        id3Chapters += VideoChapter(
                            title = entry.chapterId.ifBlank { "Capítulo ${id3Chapters.size + 1}" },
                            startMs = entry.startTimeMs.toLong().coerceAtLeast(0L)
                        )
                    }
                }
                if (id3Chapters.isNotEmpty()) {
                    chapters = id3Chapters.sortedBy { it.startMs }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMsg = "Erro ao reproduzir: ${error.localizedMessage ?: "formato não suportado"}"
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(nextCountdown) {
        val sec = nextCountdown ?: return@LaunchedEffect
        if (sec <= 0) {
            nextCountdown = null
            if (currentIndex + 1 < playlist.size) currentIndex += 1
        } else {
            delay(1000L)
            if (nextCountdown != null) nextCountdown = sec - 1
        }
    }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val d = exoPlayer.duration
            if (d > 0L) duration = d
            bufferedPct = exoPlayer.bufferedPercentage
            clockText = fmt.format(Date())
            delay(500L)
        }
    }

    LaunchedEffect(sleepRemainingSec) {
        val rem = sleepRemainingSec ?: return@LaunchedEffect
        if (rem <= 0) {
            sleepRemainingSec = null
            exoPlayer.pause()
            showHud = true
        } else {
            delay(1000L)
            if (sleepRemainingSec != null) sleepRemainingSec = rem - 1
        }
    }

    LaunchedEffect(showHud, controlsLocked) {
        if (showHud && !controlsLocked) {
            runCatching { playFocusRequester.requestFocus() }
        } else if (!showHud) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(
        showHud,
        isPlaying,
        settings.hudTimeoutSeconds,
        controlsLocked,
        hudInteractionTick,
        showQualityDialog,
        showSpeedDialog,
        showInfoDialog,
        showSleepDialog,
        showAudioDialog,
        showSubtitleDialog,
        showChaptersDialog,
        showExitConfirm,
        nextCountdown
    ) {
        if (showHud && isPlaying && !showQualityDialog && !showSpeedDialog && !showInfoDialog && !showSleepDialog && !showAudioDialog && !showSubtitleDialog && !showChaptersDialog && !showExitConfirm && nextCountdown == null) {
            delay(settings.hudTimeoutSeconds * 1000L)
            showHud = false
        }
    }

    val playerResizeMode = when (resizeMode) {
        ResizeModeOption.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        ResizeModeOption.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        ResizeModeOption.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable(enabled = !showHud)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                if (showHud) hudInteractionTick++
                if (controlsLocked) {
                    showHud = true
                    return@onPreviewKeyEvent true
                }
                when (native.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        showHud = true
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        exoPlayer.seekTo((exoPlayer.currentPosition - settings.skipSeconds * 1000L).coerceAtLeast(0L))
                        showHud = true
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        exoPlayer.seekTo((exoPlayer.currentPosition + settings.skipSeconds * 1000L))
                        showHud = true
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!showHud) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - settings.skipSeconds * 1000L).coerceAtLeast(0L))
                            showHud = true
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!showHud) {
                            exoPlayer.seekTo((exoPlayer.currentPosition + settings.skipSeconds * 1000L))
                            showHud = true
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (!showHud) {
                            showHud = true
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { showHud = !showHud }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = settings.keepScreenOn
                    this.resizeMode = playerResizeMode
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.keepScreenOn = settings.keepScreenOn
                view.resizeMode = playerResizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        if (playerBrightness < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1f - playerBrightness).coerceIn(0f, 0.75f)))
            )
        }

        if (isBuffering && nextCountdown == null) {
            CircularProgressIndicator(
                color = AppColors.AccentBlue,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (errorMsg != null) {
            Surface(
                color = AppColors.Card,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(errorMsg!!, color = AppColors.TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onBack) {
                        Text("Voltar", color = AppColors.AccentBlue)
                    }
                }
            }
        }

        if (nextCountdown != null && currentIndex + 1 < playlist.size) {
            val nextFile = playlist[currentIndex + 1]
            Surface(
                color = AppColors.Sidebar.copy(alpha = 0.94f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Próximo vídeo em ${nextCountdown}s",
                        color = AppColors.AccentBlue,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = nextFile.name.substringAfterLast('/'),
                        color = AppColors.TextPrimary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = { nextCountdown = null }, modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))) {
                            Text("Cancelar", color = AppColors.TextSecondary)
                        }
                        Button(
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(20.dp), focusedBorder = Color.White),
                            onClick = {
                                nextCountdown = null
                                currentIndex += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue)
                        ) {
                            Text("Reproduzir agora", color = AppColors.Background)
                        }
                    }
                }
            }
        }

        if (controlsLocked && showHud) {
            Surface(
                color = Color.Black.copy(alpha = 0.75f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .clickable { controlsLocked = false }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Desbloquear", tint = AppColors.AccentBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("Controles bloqueados — toque para desbloquear", color = Color.White, fontSize = 13.sp)
                }
            }
        }

        AnimatedVisibility(
            visible = showHud && !controlsLocked && nextCountdown == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.82f),
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.90f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvIconButton(onClick = { requestExit() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(
                            text = currentFile?.name?.substringAfterLast('/') ?: metadata.title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    onOpenProfile(metadata.creator, metadata.uploader, metadata.collections)
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Perfil",
                                tint = AppColors.AccentBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${metadata.creator} (ver perfil)",
                                color = AppColors.AccentBlue,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TvIconButton(onClick = {
                        isMuted = !isMuted
                        exoPlayer.volume = if (isMuted) 0f else 1f
                    }) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Mudo",
                            tint = if (isMuted) AppColors.AccentRed else Color.White
                        )
                    }

                    TvIconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (isFavorite) AppColors.AccentRed else Color.White
                        )
                    }

                    if (settings.showClockInPlayer && clockText.isNotBlank()) {
                        Text(
                            text = clockText,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 8.dp, end = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (playlist.size > 1) {
                        TvIconButton(
                            onClick = { if (currentIndex > 0) currentIndex -= 1 },
                            enabled = currentIndex > 0,
                            baseBg = Color.Black.copy(alpha = 0.55f),
                            focusedBg = AppColors.AccentBlue.copy(alpha = 0.55f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Anterior",
                                tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TvIconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition - settings.skipSeconds * 1000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                            },
                            baseBg = Color.Black.copy(alpha = 0.55f),
                            focusedBg = AppColors.AccentBlue.copy(alpha = 0.55f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "Voltar ${settings.skipSeconds}s",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text("-${settings.skipSeconds}s", color = Color.White, fontSize = 11.sp)
                    }

                    TvIconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        baseBg = AppColors.AccentBlue,
                        focusedBg = Color.White,
                        focusedBorder = AppColors.AccentBlue,
                        modifier = Modifier
                            .size(68.dp)
                            .focusRequester(playFocusRequester)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                            tint = AppColors.Background,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TvIconButton(
                            onClick = {
                                val maxPos = if (duration > 0L) duration else Long.MAX_VALUE
                                val target = (exoPlayer.currentPosition + settings.skipSeconds * 1000L)
                                    .coerceAtMost(maxPos)
                                exoPlayer.seekTo(target)
                            },
                            baseBg = Color.Black.copy(alpha = 0.55f),
                            focusedBg = AppColors.AccentBlue.copy(alpha = 0.55f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "Avançar ${settings.skipSeconds}s",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text("+${settings.skipSeconds}s", color = Color.White, fontSize = 11.sp)
                    }

                    if (playlist.size > 1) {
                        TvIconButton(
                            onClick = { if (currentIndex + 1 < playlist.size) currentIndex += 1 },
                            enabled = currentIndex + 1 < playlist.size,
                            baseBg = Color.Black.copy(alpha = 0.55f),
                            focusedBg = AppColors.AccentBlue.copy(alpha = 0.55f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Próximo",
                                tint = if (currentIndex + 1 < playlist.size) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    val currentChapterIdx = remember(chapters, currentPos) {
                        if (chapters.isEmpty()) -1
                        else chapters.indexOfLast { it.startMs <= currentPos + 500L }.coerceAtLeast(0)
                    }
                    val safeDuration = duration.coerceAtLeast(1L)
                    Slider(
                        value = (currentPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            val target = (frac * safeDuration).toLong()
                            currentPos = target
                            exoPlayer.seekTo(target)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.AccentRed,
                            activeTrackColor = AppColors.AccentRed,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val chapterSuffix = if (currentChapterIdx in chapters.indices) {
                            "  •  ${chapters[currentChapterIdx].title}"
                        } else ""
                        Text(
                            text = "${formatTime(currentPos)} / ${formatTime(duration)}  •  Buf $bufferedPct%" +
                                (if (playlist.size > 1) "  •  ${currentIndex + 1}/${playlist.size}" else "") +
                                chapterSuffix,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HudPill(
                                icon = Icons.Rounded.HighQuality,
                                label = currentFile?.extension ?: "Arquivo",
                                onClick = { showQualityDialog = true }
                            )
                            if (audioTracks.isNotEmpty()) {
                                val activeAud = audioTracks.firstOrNull { it.isSelected }
                                HudPill(
                                    icon = Icons.Rounded.Audiotrack,
                                    label = activeAud?.shortLabel ?: "Áudio",
                                    active = audioTracks.size > 1,
                                    onClick = { showAudioDialog = true }
                                )
                            }
                            if (subtitleTracks.isNotEmpty()) {
                                val activeSub = subtitleTracks.firstOrNull { it.isSelected }
                                HudPill(
                                    icon = Icons.Rounded.Subtitles,
                                    label = activeSub?.shortLabel ?: "Legendas",
                                    active = activeSub != null,
                                    onClick = { showSubtitleDialog = true }
                                )
                            }
                            if (chapters.isNotEmpty()) {
                                HudPill(
                                    icon = Icons.Rounded.Bookmarks,
                                    label = "Cap. ${currentChapterIdx + 1}/${chapters.size}",
                                    active = true,
                                    onClick = { showChaptersDialog = true }
                                )
                            }
                            HudPill(
                                icon = Icons.Rounded.Speed,
                                label = "${currentSpeed}x",
                                onClick = { showSpeedDialog = true }
                            )
                            HudPill(
                                icon = Icons.Rounded.AspectRatio,
                                label = when (resizeMode) {
                                    ResizeModeOption.FIT -> "Ajustar"
                                    ResizeModeOption.ZOOM -> "Zoom"
                                    ResizeModeOption.FILL -> "Esticar"
                                },
                                onClick = {
                                    val entries = ResizeModeOption.entries
                                    resizeMode = entries[(entries.indexOf(resizeMode) + 1) % entries.size]
                                }
                            )
                            HudPill(
                                icon = Icons.Rounded.Repeat,
                                label = if (loopEnabled) "Loop ON" else "Loop",
                                active = loopEnabled,
                                onClick = { loopEnabled = !loopEnabled }
                            )
                            HudPill(
                                icon = Icons.Rounded.BrightnessMedium,
                                label = "${(playerBrightness * 100).toInt()}%",
                                active = playerBrightness < 0.99f,
                                onClick = {
                                    val levels = listOf(1.0f, 0.75f, 0.5f, 0.3f)
                                    val idx = levels.indexOfFirst { kotlin.math.abs(it - playerBrightness) < 0.05f }
                                    playerBrightness = levels[(idx + 1) % levels.size]
                                }
                            )
                            HudPill(
                                icon = Icons.Rounded.Bedtime,
                                label = sleepRemainingSec?.let { "${(it + 59) / 60}m" } ?: "Sono",
                                active = sleepRemainingSec != null,
                                onClick = { showSleepDialog = true }
                            )
                            HudPill(
                                icon = Icons.Rounded.RestartAlt,
                                label = "Início",
                                onClick = {
                                    exoPlayer.seekTo(0L)
                                    currentPos = 0L
                                }
                            )
                            HudPill(
                                icon = Icons.Rounded.LockOpen,
                                label = "Travar",
                                onClick = { controlsLocked = true }
                            )
                            HudPill(
                                icon = Icons.Rounded.Info,
                                label = "Info",
                                onClick = { showInfoDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Sair do player?", color = AppColors.TextPrimary) },
            text = { Text("Deseja encerrar a reprodução e voltar?", color = AppColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false; onBack() }) {
                    Text("Sair", color = AppColors.AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Continuar assistindo", color = AppColors.AccentBlue)
                }
            }
        )
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Vídeos / arquivos na fila", color = AppColors.TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    playlist.forEachIndexed { idx, f ->
                        val selected = idx == currentIndex
                        Surface(
                            color = if (selected) AppColors.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    currentIndex = idx
                                    showQualityDialog = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    text = f.name.substringAfterLast('/'),
                                    color = if (selected) AppColors.AccentBlue else AppColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(f.label, color = AppColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Velocidade de reprodução", color = AppColors.TextPrimary) },
            text = {
                Column {
                    listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f).forEach { spd ->
                        val selected = spd == currentSpeed
                        Surface(
                            color = if (selected) AppColors.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    currentSpeed = spd
                                    exoPlayer.setPlaybackSpeed(spd)
                                    showSpeedDialog = false
                                }
                        ) {
                            Text(
                                text = "${spd}x",
                                color = if (selected) AppColors.AccentBlue else AppColors.TextPrimary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }


    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Temporizador de Sono", color = AppColors.TextPrimary) },
            text = {
                Column {
                    listOf(0 to "Desligado", 15 to "15 minutos", 30 to "30 minutos", 45 to "45 minutos", 60 to "60 minutos").forEach { (min, label) ->
                        val selected = if (min == 0) sleepRemainingSec == null else sleepRemainingSec != null && ((sleepRemainingSec!! + 59) / 60) in (min - 1)..min
                        Surface(
                            color = if (selected) AppColors.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    sleepRemainingSec = if (min == 0) null else min * 60
                                    showSleepDialog = false
                                }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) AppColors.AccentBlue else AppColors.TextPrimary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }

    if (showAudioDialog) {
        AlertDialog(
            onDismissRequest = { showAudioDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Faixas de Áudio", color = AppColors.TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    audioTracks.forEach { opt ->
                        Surface(
                            color = if (opt.isSelected) AppColors.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setOverrideForType(TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex))
                                        .build()
                                    showAudioDialog = false
                                }
                        ) {
                            Text(
                                text = opt.label,
                                color = if (opt.isSelected) AppColors.AccentBlue else AppColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (opt.isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }

    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Legendas", color = AppColors.TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val noneSelected = subtitleTracks.none { it.isSelected }
                    Surface(
                        color = if (noneSelected) AppColors.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            .clickable {
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                    .build()
                                showSubtitleDialog = false
                            }
                    ) {
                        Text(
                            text = "Desligado",
                            color = if (noneSelected) AppColors.AccentBlue else AppColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (noneSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    subtitleTracks.forEach { opt ->
                        Surface(
                            color = if (opt.isSelected) AppColors.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex))
                                        .build()
                                    showSubtitleDialog = false
                                }
                        ) {
                            Text(
                                text = opt.label,
                                color = if (opt.isSelected) AppColors.AccentBlue else AppColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (opt.isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubtitleDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }

    if (showChaptersDialog) {
        val activeChapIdx = if (chapters.isEmpty()) -1 else chapters.indexOfLast { it.startMs <= currentPos + 500L }.coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showChaptersDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text("Capítulos (${chapters.size})", color = AppColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val prev = (activeChapIdx - 1).coerceAtLeast(0)
                                chapters.getOrNull(prev)?.let {
                                    exoPlayer.seekTo(it.startMs)
                                    currentPos = it.startMs
                                }
                                showChaptersDialog = false
                            },
                            enabled = activeChapIdx > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardElevated),
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                        ) {
                            Text("◀ Anterior", color = AppColors.TextPrimary, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                val next = (activeChapIdx + 1).coerceAtMost(chapters.lastIndex)
                                chapters.getOrNull(next)?.let {
                                    exoPlayer.seekTo(it.startMs)
                                    currentPos = it.startMs
                                }
                                showChaptersDialog = false
                            },
                            enabled = activeChapIdx in 0 until chapters.lastIndex,
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue),
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), borderWidth = 2.dp)
                        ) {
                            Text("Próximo ▶", color = AppColors.Background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        chapters.forEachIndexed { idx, ch ->
                            val selected = idx == activeChapIdx
                            Surface(
                                color = if (selected) AppColors.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                    .clickable {
                                        exoPlayer.seekTo(ch.startMs)
                                        currentPos = ch.startMs
                                        showChaptersDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatTime(ch.startMs),
                                        color = AppColors.AccentBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                    Text(
                                        text = ch.title,
                                        color = if (selected) AppColors.AccentBlue else AppColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChaptersDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = AppColors.Sidebar,
            title = { Text(metadata.title, color = AppColors.TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Criador: ${metadata.creator}", color = AppColors.AccentBlue, fontSize = 13.sp)
                    if (metadata.uploader.isNotBlank()) {
                        Text("Uploader: ${metadata.uploader}", color = AppColors.TextSecondary, fontSize = 12.sp)
                    }
                    if (metadata.year.isNotBlank()) {
                        Text("Ano: ${metadata.year}", color = AppColors.TextSecondary, fontSize = 12.sp)
                    }
                    Text("Buffer: ${settings.bufferPreset.label} (${bufferedPct}%)", color = AppColors.TextSecondary, fontSize = 12.sp)
                    val vSize = exoPlayer.videoSize
                    if (vSize.width > 0 && vSize.height > 0) {
                        Text("Resolução: ${vSize.width}x${vSize.height}", color = AppColors.TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = metadata.description.ifBlank { "Sem descrição disponível." },
                        color = AppColors.TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Fechar", color = AppColors.AccentBlue)
                }
            }
        )
    }
}

@Composable
private fun HudPill(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bgColor = when {
        focused && active -> Color.White
        focused -> AppColors.AccentBlue
        active -> AppColors.AccentBlue
        else -> AppColors.Card.copy(alpha = 0.88f)
    }
    val fgColor = if (focused || active) AppColors.Background else Color.White

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = if (focused) BorderStroke(2.dp, Color.White) else null,
        modifier = Modifier
            .graphicsLayer {
                val s = if (focused) 1.08f else 1f
                scaleX = s
                scaleY = s
            }
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                label,
                color = fgColor,
                fontSize = 11.sp,
                fontWeight = if (focused || active) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

private data class TrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val shortLabel: String,
    val isSelected: Boolean
)

@OptIn(UnstableApi::class)
private fun extractTracks(tracks: Tracks): Pair<List<TrackOption>, List<TrackOption>> {
    val audioList = mutableListOf<TrackOption>()
    val subList = mutableListOf<TrackOption>()
    var audioIdx = 1
    var subIdx = 1

    for (group in tracks.groups) {
        when (group.type) {
            C.TRACK_TYPE_AUDIO -> {
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    val fmt = group.mediaTrackGroup.getFormat(i)
                    val lang = fmt.language?.takeIf { it.isNotBlank() && it != "und" }?.uppercase()
                    val title = fmt.label?.takeIf { it.isNotBlank() }
                    val ch = if (fmt.channelCount > 0) "${fmt.channelCount}ch" else null
                    val full = listOfNotNull(
                        title ?: lang ?: "Áudio $audioIdx",
                        if (title != null && lang != null && !title.contains(lang, true)) lang else null,
                        ch
                    ).joinToString(" • ")
                    val short = lang ?: title?.take(10) ?: "Áudio $audioIdx"
                    audioList += TrackOption(group, i, full, short, group.isTrackSelected(i))
                    audioIdx++
                }
            }
            C.TRACK_TYPE_TEXT -> {
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    val fmt = group.mediaTrackGroup.getFormat(i)
                    val lang = fmt.language?.takeIf { it.isNotBlank() && it != "und" }?.uppercase()
                    val title = fmt.label?.takeIf { it.isNotBlank() }
                    val mime = fmt.sampleMimeType?.substringAfterLast('/')?.uppercase()
                    val full = listOfNotNull(
                        title ?: lang ?: "Legenda $subIdx",
                        if (title != null && lang != null && !title.contains(lang, true)) lang else null,
                        mime
                    ).joinToString(" • ")
                    val short = lang ?: title?.take(10) ?: "Leg $subIdx"
                    subList += TrackOption(group, i, full, short, group.isTrackSelected(i))
                    subIdx++
                }
            }
        }
    }
    return audioList to subList
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format("%d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
}
