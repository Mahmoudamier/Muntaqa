package com.muntaqa.app.ui.feed

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.muntaqa.app.R
import com.muntaqa.app.domain.FeedMode
import com.muntaqa.app.domain.PlaybackPlanner
import com.muntaqa.app.domain.Video
import com.muntaqa.app.ui.LocalAppLanguage
import com.muntaqa.app.ui.ShowSnackbar
import com.muntaqa.app.ui.chipLabel
import com.muntaqa.app.ui.components.VideoActionsSheet
import com.muntaqa.app.ui.components.VideoThumbnail
import com.muntaqa.app.ui.description
import com.muntaqa.app.ui.label
import com.muntaqa.app.ui.stringRes
import com.muntaqa.app.ui.theme.FeedPalette
import com.muntaqa.app.ui.theme.MuntaqaFontFamily
import com.muntaqa.app.util.formatCount
import com.muntaqa.app.util.formatDuration
import com.muntaqa.app.util.formatSpeed
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val SEEK_STEP_MS = 10_000L

private data class SeekFeedback(val forward: Boolean, val nonce: Int)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VideoFeedScreen(
    controller: FeedController,
    isDirect: Boolean,
    onBack: (() -> Unit)?,
    onOpenManage: () -> Unit,
    onNavigateLibrary: (() -> Unit)?,
    onRefreshLibrary: () -> Unit,
    onShowSnackbar: ShowSnackbar,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current

    val player = remember {
        ExoPlayer.Builder(appContext).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            repeatMode = Player.REPEAT_MODE_OFF
            playWhenReady = false
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var hasEnded by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf(false) }
    var readyVideoId by remember { mutableStateOf<Long?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var userPaused by remember { mutableStateOf(false) }
    var pausedByLifecycle by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var sheetVideoId by remember { mutableStateOf<Long?>(null) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showLimitSheet by remember { mutableStateOf(false) }
    var pendingPage by remember { mutableStateOf<Int?>(null) }
    var pagerStateRef by remember { mutableStateOf<PagerState?>(null) }
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    var resumeAfterScrub by remember { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<SeekFeedback?>(null) }
    var progressSnapNonce by remember { mutableIntStateOf(0) }

    val currentVideo = state.currentVideo
    val currentId = currentVideo?.id
    val showLimitWall = state.pages.isNotEmpty() && (state.isLimitBlocked || (hasEnded && state.limitReached))
    val showFeedChrome = state.pages.isNotEmpty() && !showLimitWall

    val playPauseLabel = stringResource(R.string.cd_play_pause)

    fun togglePlayPause() {
        val video = controller.state.value.currentVideo ?: return
        if (controller.state.value.isLimitBlocked || playbackError) return
        if (hasEnded) {
            if (controller.state.value.limitReached) return
            player.seekTo(0L)
            player.play()
            hasEnded = false
            userPaused = false
            controller.resetProgress(video.id)
            return
        }
        if (player.isPlaying) {
            player.pause()
            userPaused = true
            controller.flushProgress(video.id, player.currentPosition.coerceAtLeast(0L))
        } else {
            player.play()
            userPaused = false
        }
    }

    fun currentDurationMs(): Long =
        durationMs.takeIf { it > 0L } ?: controller.state.value.currentVideo?.durationMs ?: 0L

    fun commitSeek(targetMs: Long, playAfter: Boolean) {
        val latest = controller.state.value
        if (latest.isLimitBlocked || playbackError) return
        val dur = currentDurationMs()
        val target = if (dur > 0L) targetMs.coerceIn(0L, dur) else targetMs.coerceAtLeast(0L)
        val wasEnded = hasEnded
        player.seekTo(target)
        positionMs = target
        progressSnapNonce += 1
        if (wasEnded && (dur <= 0L || target < dur)) {
            hasEnded = false
        }
        val shouldPlay = (playAfter || wasEnded) && !userPaused && target < dur - 100L
        if (shouldPlay) {
            player.play()
            userPaused = false
        }
    }

    fun startScrub(fraction: Float) {
        val latest = controller.state.value
        if (latest.isLimitBlocked || playbackError) return
        if (scrubFraction == null) {
            // playWhenReady stays true while buffering, unlike isPlaying.
            resumeAfterScrub = player.playWhenReady || hasEnded
            if (player.playWhenReady) player.pause()
        }
        scrubFraction = fraction.coerceIn(0f, 1f)
    }

    fun updateScrub(fraction: Float) {
        if (scrubFraction != null) {
            scrubFraction = fraction.coerceIn(0f, 1f)
        }
    }

    fun endScrub() {
        val fraction = scrubFraction ?: return
        scrubFraction = null
        val resume = resumeAfterScrub
        resumeAfterScrub = false
        val dur = currentDurationMs()
        if (dur <= 0L) return
        commitSeek((fraction * dur).toLong(), playAfter = resume)
    }

    fun seekBy(deltaMs: Long) {
        val latest = controller.state.value
        if (latest.isLimitBlocked || playbackError) return
        val dur = currentDurationMs()
        if (dur <= 0L) return
        val base = scrubFraction?.let { (it * dur).toLong() } ?: if (hasEnded) dur else positionMs
        val target = (base + deltaMs).coerceIn(0L, dur)
        if (target == base) return
        seekFeedback = SeekFeedback(forward = deltaMs > 0L, nonce = (seekFeedback?.nonce ?: 0) + 1)
        commitSeek(target, playAfter = player.playWhenReady)
    }

    // Player listeners and guaranteed release.
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) hasEnded = false
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                when (playbackState) {
                    Player.STATE_READY -> {
                        readyVideoId = player.currentMediaItem?.mediaId?.toLongOrNull()
                        val d = player.duration
                        if (d != C.TIME_UNSET && d > 0L) durationMs = d
                    }
                    Player.STATE_ENDED -> {
                        hasEnded = true
                        player.currentMediaItem?.mediaId?.toLongOrNull()?.let { controller.onVideoCompleted(it) }
                    }
                    Player.STATE_IDLE -> isBuffering = false
                    else -> Unit
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = true
                isBuffering = false
                hasEnded = false
            }
        }
        player.addListener(listener)
        onDispose {
            controller.state.value.currentVideo?.let { video ->
                controller.flushProgress(video.id, player.currentPosition.coerceAtLeast(0L))
            }
            player.removeListener(listener)
            player.release()
        }
    }

    // Load the current page into the single player, or stop when blocked/empty.
    LaunchedEffect(currentId, state.generation, state.isLimitBlocked, reloadNonce) {
        hasEnded = false
        playbackError = false
        readyVideoId = null
        isBuffering = false
        userPaused = false
        pausedByLifecycle = false
        scrubFraction = null
        resumeAfterScrub = false
        positionMs = 0L
        durationMs = currentVideo?.durationMs ?: 0L
        val video = currentVideo
        if (video == null || state.isLimitBlocked) {
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }
        val item = MediaItem.Builder()
            .setUri(Uri.parse(video.uri))
            .setMediaId(video.id.toString())
            .setMediaMetadata(MediaMetadata.Builder().setTitle(video.title).build())
            .build()
        val startPosition = if (video.hasResumePoint) video.watchProgressMs else 0L
        player.setMediaItem(item, startPosition)
        player.setPlaybackSpeed(state.playbackSpeed)
        player.volume = state.volume.coerceIn(0f, 1f)
        player.prepare()
        player.playWhenReady = true
    }

    LaunchedEffect(state.playbackSpeed) {
        player.setPlaybackSpeed(state.playbackSpeed)
    }

    LaunchedEffect(state.volume) {
        player.volume = state.volume.coerceIn(0f, 1f)
    }

    // Pause in the background; resume only when playback was not paused by the user.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (player.isPlaying) {
                        player.pause()
                        pausedByLifecycle = true
                    }
                    controller.state.value.currentVideo?.let { video ->
                        controller.flushProgress(video.id, player.currentPosition.coerceAtLeast(0L))
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (pausedByLifecycle) {
                        pausedByLifecycle = false
                        val latest = controller.state.value
                        if (!userPaused && !hasEnded && !latest.isLimitBlocked && !playbackError) {
                            player.play()
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Progress sampling, resume-point persistence, and the 90% watched threshold.
    LaunchedEffect(currentId, readyVideoId, state.isLimitBlocked, reloadNonce) {
        val video = controller.state.value.currentVideo ?: return@LaunchedEffect
        if (controller.state.value.isLimitBlocked) return@LaunchedEffect
        var completedSent = false
        while (isActive) {
            if (player.currentMediaItem?.mediaId == video.id.toString()) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: video.durationMs
                positionMs = pos
                if (dur > 0L) {
                    durationMs = dur
                    if (!completedSent && !hasEnded && pos.toFloat() / dur.toFloat() >= 0.9f) {
                        completedSent = true
                        controller.onVideoCompleted(video.id)
                    }
                    if (pos > 0L) controller.onProgress(video.id, pos)
                }
            }
            delay(500)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FeedPalette.Background),
    ) {
        if (state.pages.isNotEmpty()) {
            key(state.generation) {
                val initialPage = state.currentIndex.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0))
                val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { state.pages.size })
                pagerStateRef = pagerState

                // Keep the pager aligned if pages before the current one were filtered out.
                LaunchedEffect(state.currentIndex, state.pages.size) {
                    if (state.currentIndex in state.pages.indices && pagerState.currentPage != state.currentIndex) {
                        pagerState.scrollToPage(state.currentIndex)
                    }
                }

                // Tell the controller when the viewer settles on a new page.
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.settledPage }
                        .distinctUntilChanged()
                        .collect { page ->
                            val latest = controller.state.value
                            if (page != latest.currentIndex && page in latest.pages.indices) {
                                controller.onPageChanged(page)
                            }
                        }
                }

                // Pause while dragging; resume if the swipe was cancelled.
                LaunchedEffect(pagerState.isScrollInProgress) {
                    if (pagerState.isScrollInProgress) {
                        player.pause()
                    } else {
                        val latest = controller.state.value
                        if (pagerState.settledPage == latest.currentIndex &&
                            !userPaused && !hasEnded && !latest.isLimitBlocked && !playbackError
                        ) {
                            player.play()
                        }
                    }
                }

                LaunchedEffect(pendingPage) {
                    val target = pendingPage ?: return@LaunchedEffect
                    if (target in state.pages.indices) {
                        pagerState.animateScrollToPage(target)
                    }
                    pendingPage = null
                }

                val exoPlayer = player
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.BLACK)
                            setPlayer(exoPlayer)
                        }
                    },
                    update = { view -> view.player = exoPlayer },
                    modifier = Modifier.fillMaxSize(),
                )

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    key = { index -> state.pages.getOrNull(index)?.uid ?: index.toLong() },
                ) { pageIndex ->
                    val page = state.pages.getOrNull(pageIndex)
                    val video = page?.let { state.videosById[it.videoId] }
                    if (video != null) {
                        val isActive = pageIndex == pagerState.settledPage
                        val posterTarget = if (isActive && readyVideoId == video.id && !playbackError && !state.isLimitBlocked) 0f else 1f
                        val posterAlpha by animateFloatAsState(
                            targetValue = posterTarget,
                            animationSpec = tween(durationMillis = 220),
                            label = "posterAlpha",
                        )
                        val pageDurationMs = durationMs.takeIf { it > 0L } ?: video.durationMs
                        val activeScrub = if (isActive) scrubFraction else null
                        val scrubbing = activeScrub != null
                        val liveProgress = if (isActive) {
                            when {
                                activeScrub != null -> activeScrub
                                hasEnded -> 1f
                                durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                else -> 0f
                            }
                        } else {
                            0f
                        }
                        val displayPosition = if (isActive) {
                            when {
                                activeScrub != null && pageDurationMs > 0L ->
                                    (activeScrub * pageDurationMs).toLong().coerceIn(0L, pageDurationMs)
                                hasEnded -> pageDurationMs
                                else -> positionMs
                            }
                        } else {
                            0L
                        }
                        val displayDuration = pageDurationMs
                        val seekEnabled = isActive && !state.isLimitBlocked && !playbackError && !showLimitWall
                        FeedPageContent(
                            video = video,
                            isActive = isActive,
                            isDirect = isDirect,
                            posterAlpha = posterAlpha,
                            progress = liveProgress,
                            positionMs = displayPosition,
                            durationMs = displayDuration,
                            snapNonce = progressSnapNonce,
                            scrubbing = scrubbing,
                            seekEnabled = seekEnabled,
                            playPauseLabel = playPauseLabel,
                            onTogglePlay = { if (isActive) togglePlayPause() },
                            onScrubStart = { if (isActive) startScrub(it) },
                            onScrub = { if (isActive) updateScrub(it) },
                            onScrubEnd = { if (isActive) endScrub() },
                            onSeekBy = { delta -> if (isActive) seekBy(delta) },
                            onFavorite = { controller.toggleFavorite(video.id) },
                            onSave = { controller.setSaved(video.id, !video.isSaved) },
                            onWatch = { controller.setWatched(video.id, !video.isWatched) },
                            onMore = { sheetVideoId = video.id },
                        )
                    }
                }
            }
        }

        // Top gradient and controls
        if (showFeedChrome) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.74f), Color.Transparent),
                        ),
                    ),
            )
            FeedTopBar(
                state = state,
                isDirect = isDirect,
                onBack = onBack,
                onModeClick = { showModeSheet = true },
                onSpeedSelected = { controller.setPlaybackSpeed(it) },
                onVolumeChange = { controller.setVolume(it) },
                onToggleMute = { controller.toggleMute() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }

        // Centered playback feedback
        if (showFeedChrome && currentVideo != null && !playbackError) {
            if (isBuffering) {
                Box(modifier = Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = FeedPalette.Gold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            if (userPaused && !isBuffering && !hasEnded && readyVideoId == currentId) {
                Surface(
                    onClick = { togglePlayPause() },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, FeedPalette.GlassBorder),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(68.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.play),
                            tint = FeedPalette.TextPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }
            if (hasEnded && scrubFraction == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        onClick = { togglePlayPause() },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, FeedPalette.GlassBorder),
                        modifier = Modifier.size(68.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = stringResource(R.string.replay),
                                tint = FeedPalette.TextPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.replay),
                        style = MaterialTheme.typography.labelLarge,
                        color = FeedPalette.TextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.42f))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                    if (state.isHome && state.mode == FeedMode.UNWATCHED && state.atQueueEnd) {
                        Spacer(Modifier.height(18.dp))
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, FeedPalette.GlassBorder),
                            modifier = Modifier.widthIn(max = 320.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(R.string.feed_end_unwatched_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FeedPalette.TextPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.feed_end_unwatched_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FeedPalette.TextSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { controller.setMode(FeedMode.RANDOM) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FeedPalette.Gold,
                                        contentColor = Color(0xFF2B1B00),
                                    ),
                                    modifier = Modifier.height(44.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.feed_switch_random),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Double-tap quick seek feedback (physical left/right, independent of layout direction)
        seekFeedback?.let { feedback ->
            LaunchedEffect(feedback.nonce) {
                delay(650)
                if (seekFeedback?.nonce == feedback.nonce) seekFeedback = null
            }
            // The action rail sits on the physical right in LTR and on the physical left in RTL.
            val railOnRight = layoutDirection == LayoutDirection.Ltr
            val edgePadding = if (feedback.forward == railOnRight) 80.dp else 26.dp
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, FeedPalette.GlassBorder),
                        modifier = Modifier
                            .align(if (feedback.forward) Alignment.CenterEnd else Alignment.CenterStart)
                            .padding(horizontal = edgePadding)
                            .size(78.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (feedback.forward) {
                                    Icons.Rounded.FastForward
                                } else {
                                    Icons.Rounded.FastRewind
                                },
                                contentDescription = null,
                                tint = FeedPalette.Gold,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.seek_step_short),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = FeedPalette.TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Playback error
        if (playbackError && showFeedChrome) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(FeedPalette.Background.copy(alpha = 0.88f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = FeedPalette.Gold.copy(alpha = 0.12f),
                        modifier = Modifier.size(76.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = FeedPalette.Gold,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.error_playback_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = FeedPalette.TextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.error_playback_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FeedPalette.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { reloadNonce += 1 },
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FeedPalette.Gold,
                                contentColor = Color(0xFF2B1B00),
                            ),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(stringResource(R.string.error_retry), style = MaterialTheme.typography.labelLarge)
                        }
                        val hasNext = state.currentIndex + 1 in state.pages.indices
                        if (hasNext) {
                            OutlinedButton(
                                onClick = { pendingPage = state.currentIndex + 1 },
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FeedPalette.TextPrimary),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(stringResource(R.string.error_next), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Empty / loading states
        if (state.pages.isEmpty()) {
            if (state.loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FeedPalette.Gold, strokeWidth = 2.5.dp)
                }
            } else if (isDirect) {
                FeedEmptyState(
                    icon = Icons.Rounded.Movie,
                    title = stringResource(R.string.feed_unavailable_title),
                    body = stringResource(R.string.feed_unavailable_body),
                    ctaLabel = stringResource(R.string.limit_wall_back),
                    onCta = { onBack?.invoke() },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val empty = when {
                    state.libraryCount == 0 -> HomeEmpty(
                        icon = Icons.Rounded.Movie,
                        titleRes = R.string.feed_empty_library_title,
                        bodyRes = R.string.feed_empty_library_body,
                        ctaRes = R.string.feed_empty_library_cta,
                        onCta = onRefreshLibrary,
                    )
                    state.eligibleCount == 0 -> HomeEmpty(
                        icon = Icons.Rounded.Folder,
                        titleRes = R.string.feed_all_excluded_title,
                        bodyRes = R.string.feed_all_excluded_body,
                        ctaRes = R.string.feed_all_excluded_cta,
                        onCta = onOpenManage,
                    )
                    state.mode == FeedMode.UNWATCHED -> HomeEmpty(
                        icon = Icons.Rounded.Visibility,
                        titleRes = R.string.feed_no_unwatched_title,
                        bodyRes = R.string.feed_no_unwatched_body,
                        ctaRes = R.string.feed_switch_random,
                        onCta = { controller.setMode(FeedMode.RANDOM) },
                    )
                    state.mode == FeedMode.RECENTLY_WATCHED -> HomeEmpty(
                        icon = Icons.Rounded.History,
                        titleRes = R.string.feed_no_recent_title,
                        bodyRes = R.string.feed_no_recent_body,
                        ctaRes = R.string.feed_switch_random,
                        onCta = { controller.setMode(FeedMode.RANDOM) },
                    )
                    else -> HomeEmpty(
                        icon = Icons.Rounded.Movie,
                        titleRes = R.string.feed_empty_library_title,
                        bodyRes = R.string.feed_empty_library_body,
                        ctaRes = R.string.feed_empty_library_cta,
                        onCta = onRefreshLibrary,
                    )
                }
                FeedEmptyState(
                    icon = empty.icon,
                    title = stringResource(empty.titleRes),
                    body = stringResource(empty.bodyRes),
                    ctaLabel = stringResource(empty.ctaRes),
                    onCta = empty.onCta,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Daily limit wall
        if (showLimitWall) {
            LimitWall(
                state = state,
                isDirect = isDirect,
                onChangeLimit = { showLimitSheet = true },
                onSecondary = {
                    if (isDirect) onBack?.invoke()
                    else onNavigateLibrary?.invoke() ?: onBack?.invoke()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    // Sheets are dialogs and can live above the feed box.
    val sheetVideo = sheetVideoId?.let { state.videosById[it] }
    if (sheetVideo != null) {
        VideoActionsSheet(
            video = sheetVideo,
            onDismiss = { sheetVideoId = null },
            onToggleFavorite = { controller.toggleFavorite(it.id) },
            onToggleSaved = { controller.setSaved(it.id, !it.isSaved) },
            onSetWatched = { video, watched -> controller.setWatched(video.id, watched) },
            onRestart = { video ->
                player.seekTo(0L)
                player.play()
                hasEnded = false
                userPaused = false
                controller.resetProgress(video.id)
            },
            onToggleExcluded = { video, excluded -> controller.setExcluded(video.id, excluded) },
            onManageFolders = {
                sheetVideoId = null
                onOpenManage()
            },
            onShowSnackbar = onShowSnackbar,
        )
    }

    if (showModeSheet) {
        FeedModeSheet(
            currentMode = state.mode,
            onSelect = { mode ->
                showModeSheet = false
                controller.setMode(mode)
            },
            onDismiss = { showModeSheet = false },
        )
    }

    if (showLimitSheet) {
        DailyLimitSheet(
            enabled = state.dailyLimitEnabled,
            limit = state.dailyLimit,
            onSelect = { enabled, limit ->
                showLimitSheet = false
                controller.setDailyLimit(enabled, limit)
            },
            onDismiss = { showLimitSheet = false },
        )
    }
}

// -------------------------------------------------------------------------
// Page content
// -------------------------------------------------------------------------

@Composable
private fun FeedPageContent(
    video: Video,
    isActive: Boolean,
    isDirect: Boolean,
    posterAlpha: Float,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    snapNonce: Int,
    scrubbing: Boolean,
    seekEnabled: Boolean,
    playPauseLabel: String,
    onTogglePlay: () -> Unit,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onFavorite: () -> Unit,
    onSave: () -> Unit,
    onWatch: () -> Unit,
    onMore: () -> Unit,
) {
    val rewindLabel = stringResource(R.string.cd_seek_backward)
    val forwardLabel = stringResource(R.string.cd_seek_forward)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isActive) Color.Transparent else FeedPalette.Background)
            // Single tap toggles playback; double tap on the physical left/right half seeks 10 s.
            // Pointer coordinates are physical (not mirrored), so left = rewind in LTR and RTL.
            .pointerInput(isActive) {
                if (!isActive) return@pointerInput
                detectTapGestures(
                    onTap = { onTogglePlay() },
                    onDoubleTap = { offset ->
                        if (offset.x < size.width / 2f) onSeekBy(-SEEK_STEP_MS) else onSeekBy(SEEK_STEP_MS)
                    },
                )
            }
            .semantics {
                role = Role.Button
                onClick(label = playPauseLabel) {
                    onTogglePlay()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(rewindLabel) {
                        onSeekBy(-SEEK_STEP_MS)
                        true
                    },
                    CustomAccessibilityAction(forwardLabel) {
                        onSeekBy(SEEK_STEP_MS)
                        true
                    },
                )
            },
    ) {
        val compact = maxHeight < 560.dp
        // Follow the finger exactly while scrubbing; jump on seeks; glide between 500 ms samples otherwise.
        val progressAnim = remember { Animatable(0f) }
        var lastSnapNonce by remember { mutableIntStateOf(snapNonce) }
        LaunchedEffect(progress, scrubbing, snapNonce) {
            val target = progress.coerceIn(0f, 1f)
            if (scrubbing || snapNonce != lastSnapNonce) {
                lastSnapNonce = snapNonce
                progressAnim.snapTo(target)
            } else {
                progressAnim.animateTo(target, tween(durationMillis = 500, easing = LinearEasing))
            }
        }
        val animatedProgress = progressAnim.value

        VideoThumbnail(
            video = video,
            modifier = Modifier
                .fillMaxSize()
                .alpha(posterAlpha),
            contentScale = ContentScale.Fit,
            width = 720,
            height = 1280,
            placeholderColor = FeedPalette.Background,
            fallbackIconTint = Color.White.copy(alpha = 0.10f),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f)),
                    ),
                ),
        )

        FeedActionRail(
            video = video,
            compact = compact,
            onFavorite = onFavorite,
            onSave = onSave,
            onWatch = onWatch,
            onMore = onMore,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = if (compact) 4.dp else 6.dp)
                .offset(y = (-6).dp),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(bottom = 14.dp)
                .then(if (isDirect) Modifier.navigationBarsPadding() else Modifier),
        ) {
            FeedMetadata(
                video = video,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = if (compact) 66.dp else 82.dp,
                    ),
            )
            Spacer(Modifier.height(10.dp))
            FeedTimeline(
                progress = animatedProgress,
                positionMs = positionMs,
                durationMs = durationMs,
                scrubbing = scrubbing,
                enabled = seekEnabled,
                onScrubStart = onScrubStart,
                onScrub = onScrub,
                onScrubEnd = onScrubEnd,
                onSeekBy = onSeekBy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun FeedActionRail(
    video: Video,
    compact: Boolean,
    onFavorite: () -> Unit,
    onSave: () -> Unit,
    onWatch: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 7.dp),
    ) {
        RailButton(
            icon = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            label = stringRes(R.string.action_favorite),
            active = video.isFavorite,
            showLabel = !compact,
            onClick = onFavorite,
        )
        RailButton(
            icon = if (video.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            label = stringRes(if (video.isSaved) R.string.action_saved else R.string.action_save_short),
            active = video.isSaved,
            showLabel = !compact,
            onClick = onSave,
        )
        RailButton(
            icon = if (video.isWatched) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            label = stringRes(if (video.isWatched) R.string.action_watched_short else R.string.action_watch_short),
            active = video.isWatched,
            showLabel = !compact,
            onClick = onWatch,
        )
        RailButton(
            icon = Icons.Rounded.MoreHoriz,
            label = stringRes(R.string.action_more),
            active = false,
            showLabel = !compact,
            onClick = onMore,
        )
    }
}

@Composable
private fun RailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = FeedPalette.Glass,
            border = BorderStroke(1.dp, FeedPalette.GlassBorder),
            modifier = Modifier.size(44.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) FeedPalette.Gold else FeedPalette.TextPrimary,
                    modifier = Modifier.size(23.dp),
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = FeedPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 74.dp),
            )
        }
    }
}

@Composable
private fun FeedMetadata(
    video: Video,
    modifier: Modifier = Modifier,
) {
    val folderLabel = video.folderName.ifBlank { stringRes(R.string.folder_other) }
    Column(modifier = modifier) {
        Text(
            text = video.title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = MuntaqaFontFamily,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.6f),
                    offset = Offset(0f, 1f),
                    blurRadius = 6f,
                ),
            ),
            color = FeedPalette.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = FeedPalette.Gold,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "$folderLabel • ${formatDuration(video.durationMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = FeedPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun FeedTimeline(
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    scrubbing: Boolean,
    enabled: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSeekBy: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = progress.coerceIn(0f, 1f)
    val seekDescription = stringResource(R.string.cd_seek_bar)
    val rewindLabel = stringResource(R.string.cd_seek_backward)
    val forwardLabel = stringResource(R.string.cd_seek_forward)
    val thumbRadius by animateDpAsState(
        targetValue = if (scrubbing) 8.dp else 6.dp,
        animationSpec = tween(durationMillis = 120),
        label = "seekThumb",
    )
    val timeStyle = MaterialTheme.typography.labelSmall.copy(
        fontFeatureSettings = "tnum",
        fontSize = 11.5.sp,
        fontWeight = if (scrubbing) FontWeight.SemiBold else FontWeight.Normal,
    )
    // Media timelines read left-to-right in both languages.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .semantics {
                        contentDescription = seekDescription
                        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                        if (enabled) {
                            setProgress { target ->
                                val clamped = target.coerceIn(0f, 1f)
                                onScrubStart(clamped)
                                onScrubEnd()
                                true
                            }
                            customActions = listOf(
                                CustomAccessibilityAction(rewindLabel) {
                                    onSeekBy(-SEEK_STEP_MS)
                                    true
                                },
                                CustomAccessibilityAction(forwardLabel) {
                                    onSeekBy(SEEK_STEP_MS)
                                    true
                                },
                            )
                        }
                    }
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        val inset = 6.dp.toPx()
                        fun fractionAt(x: Float): Float {
                            val usable = (size.width - inset * 2f).coerceAtLeast(1f)
                            return ((x - inset) / usable).coerceIn(0f, 1f)
                        }
                        awaitEachGesture {
                            // Claim the gesture from the page tap detector and the vertical pager.
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            try {
                                onScrubStart(fractionAt(down.position.x))
                                var pressed = true
                                while (pressed) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null) {
                                        pressed = false
                                    } else {
                                        change.consume()
                                        if (!change.pressed) {
                                            pressed = false
                                        } else {
                                            onScrub(fractionAt(change.position.x))
                                        }
                                    }
                                }
                            } finally {
                                // Always commit and clear the scrub state, even if the gesture is cancelled.
                                onScrubEnd()
                            }
                        }
                    },
            ) {
                val centerY = size.height / 2f
                val trackHeight = 4.dp.toPx()
                val radius = thumbRadius.toPx()
                val usable = (size.width - radius * 2f).coerceAtLeast(1f)
                val thumbX = radius + usable * fraction
                drawRoundRect(
                    color = FeedPalette.Track,
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(size.width, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
                )
                if (thumbX > 0f) {
                    drawRoundRect(
                        color = FeedPalette.Gold,
                        topLeft = Offset(0f, centerY - trackHeight / 2f),
                        size = Size(thumbX, trackHeight),
                        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
                    )
                }
                if (scrubbing) {
                    drawCircle(
                        color = FeedPalette.Gold.copy(alpha = 0.24f),
                        radius = radius + 7.dp.toPx(),
                        center = Offset(thumbX, centerY),
                    )
                }
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = radius + 1.5.dp.toPx(),
                    center = Offset(thumbX, centerY),
                )
                drawCircle(
                    color = Color.White,
                    radius = radius,
                    center = Offset(thumbX, centerY),
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration(positionMs),
                    style = timeStyle,
                    color = if (scrubbing) FeedPalette.TextPrimary else FeedPalette.TextSecondary,
                )
                Text(
                    text = formatDuration(durationMs),
                    style = timeStyle,
                    color = FeedPalette.TextSecondary,
                )
            }
        }
    }
}

// -------------------------------------------------------------------------
// Top bar
// -------------------------------------------------------------------------

@Composable
private fun FeedTopBar(
    state: FeedUiState,
    isDirect: Boolean,
    onBack: (() -> Unit)?,
    onModeClick: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isDirect) {
            GlassCircleButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                onClick = { onBack?.invoke() },
            )
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = FeedPalette.Glass,
                border = BorderStroke(1.dp, FeedPalette.GlassBorder),
            ) {
                Text(
                    text = stringResource(R.string.feed_direct_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = FeedPalette.TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        } else {
            ModeChip(mode = state.mode, onClick = onModeClick)
        }
        Spacer(Modifier.weight(1f))
        if (!isDirect) {
            SpeedPill(currentSpeed = state.playbackSpeed, onSpeedSelected = onSpeedSelected)
            Spacer(Modifier.width(7.dp))
            VolumePill(
                volume = state.volume,
                isMuted = state.isMuted,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
            )
        }
    }
}

@Composable
private fun ModeChip(
    mode: FeedMode,
    onClick: () -> Unit,
) {
    val icon = when (mode) {
        FeedMode.RANDOM -> Icons.Rounded.Shuffle
        FeedMode.UNWATCHED -> Icons.Rounded.Visibility
        FeedMode.RECENTLY_WATCHED -> Icons.Rounded.History
    }
    val description = stringResource(R.string.cd_mode_selector)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = FeedPalette.Glass,
        border = BorderStroke(1.dp, FeedPalette.GlassBorder),
        modifier = Modifier
            .height(44.dp)
            .semantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FeedPalette.Gold,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = mode.chipLabel(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = FeedPalette.TextPrimary,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = FeedPalette.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SpeedPill(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = FeedPalette.Glass,
            border = BorderStroke(1.dp, FeedPalette.GlassBorder),
            modifier = Modifier.height(44.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 12.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatSpeed(currentSpeed),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = FeedPalette.TextPrimary,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = stringResource(R.string.cd_speed_selector),
                    tint = FeedPalette.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            PlaybackPlanner.supportedSpeeds.forEach { speed ->
                val selected = kotlin.math.abs(speed - currentSpeed) < 0.001f
                DropdownMenuItem(
                    text = {
                        Text(
                            text = formatSpeed(speed),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSpeedSelected(speed)
                    },
                )
            }
        }
    }
}

@Composable
private fun VolumePill(
    volume: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
) {
    val icon = when {
        isMuted || volume <= 0.01f -> Icons.Rounded.VolumeOff
        volume < 0.5f -> Icons.Rounded.VolumeDown
        else -> Icons.Rounded.VolumeUp
    }
    val muteDescription = stringResource(if (isMuted) R.string.unmute else R.string.mute)
    val sliderDescription = stringResource(R.string.cd_volume_slider)
    Surface(
        shape = RoundedCornerShape(50),
        color = FeedPalette.Glass,
        border = BorderStroke(1.dp, FeedPalette.GlassBorder),
        modifier = Modifier.height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 2.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = muteDescription,
                    tint = FeedPalette.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Slider(
                value = volume.coerceIn(0f, 1f),
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                modifier = Modifier
                    .width(58.dp)
                    .height(32.dp)
                    .semantics { contentDescription = sliderDescription },
                colors = SliderDefaults.colors(
                    thumbColor = FeedPalette.Gold,
                    activeTrackColor = FeedPalette.Gold,
                    inactiveTrackColor = FeedPalette.Track,
                ),
            )
        }
    }
}

@Composable
private fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = FeedPalette.Glass,
        border = BorderStroke(1.dp, FeedPalette.GlassBorder),
        modifier = Modifier.size(44.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = FeedPalette.TextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

// -------------------------------------------------------------------------
// Empty, limit, and sheet states
// -------------------------------------------------------------------------

private data class HomeEmpty(
    val icon: ImageVector,
    val titleRes: Int,
    val bodyRes: Int,
    val ctaRes: Int,
    val onCta: () -> Unit,
)

@Composable
private fun FeedEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    ctaLabel: String,
    onCta: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(FeedPalette.Background)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_muntaqa),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(22.dp)),
        )
        Spacer(Modifier.height(24.dp))
        Surface(
            shape = CircleShape,
            color = FeedPalette.Gold.copy(alpha = 0.12f),
            modifier = Modifier.size(76.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FeedPalette.Gold,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = FeedPalette.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = FeedPalette.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 330.dp),
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onCta,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FeedPalette.Gold,
                contentColor = Color(0xFF2B1B00),
            ),
            modifier = Modifier
                .height(48.dp)
                .widthIn(min = 190.dp),
        ) {
            Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun LimitWall(
    state: FeedUiState,
    isDirect: Boolean,
    onChangeLimit: () -> Unit,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(FeedPalette.Background)
            .background(
                Brush.radialGradient(
                    colors = listOf(FeedPalette.Gold.copy(alpha = 0.13f), Color.Transparent),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = FeedPalette.Gold.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, FeedPalette.Gold.copy(alpha = 0.22f)),
                modifier = Modifier.size(88.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = FeedPalette.Gold,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.limit_wall_title),
                style = MaterialTheme.typography.headlineSmall,
                color = FeedPalette.TextPrimary,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(
                    R.string.limit_wall_body,
                    formatCount(state.todayCount),
                    formatCount(state.dailyLimit),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = FeedPalette.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = FeedPalette.Gold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.limit_wall_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = FeedPalette.TextSecondary,
                )
            }
            Spacer(Modifier.height(26.dp))
            Button(
                onClick = onChangeLimit,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FeedPalette.Gold,
                    contentColor = Color(0xFF2B1B00),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = stringResource(R.string.limit_wall_change),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSecondary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FeedPalette.TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = stringResource(if (isDirect) R.string.limit_wall_back else R.string.limit_wall_library),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedModeSheet(
    currentMode: FeedMode,
    onSelect: (FeedMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.feed_mode_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.feed_mode_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            FeedMode.entries.forEach { mode ->
                val selected = mode == currentMode
                Surface(
                    onClick = { onSelect(mode) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (selected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = modeIcon(mode),
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label(),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = mode.description(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun modeIcon(mode: FeedMode): ImageVector = when (mode) {
    FeedMode.RANDOM -> Icons.Rounded.Shuffle
    FeedMode.UNWATCHED -> Icons.Rounded.Visibility
    FeedMode.RECENTLY_WATCHED -> Icons.Rounded.History
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyLimitSheet(
    enabled: Boolean,
    limit: Int,
    onSelect: (enabled: Boolean, limit: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val noLimit = !enabled || limit <= 0
    val numericLimit = if (limit > 0) limit else 10
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.limit_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.limit_sheet_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LimitOption(
                    label = stringResource(R.string.limit_option_5),
                    selected = !noLimit && numericLimit == 5,
                    onClick = { onSelect(true, 5) },
                    modifier = Modifier.weight(1f),
                )
                LimitOption(
                    label = stringResource(R.string.limit_option_10),
                    selected = !noLimit && numericLimit == 10,
                    onClick = { onSelect(true, 10) },
                    modifier = Modifier.weight(1f),
                )
                LimitOption(
                    label = stringResource(R.string.limit_option_15),
                    selected = !noLimit && numericLimit == 15,
                    onClick = { onSelect(true, 15) },
                    modifier = Modifier.weight(1f),
                )
                LimitOption(
                    label = stringResource(R.string.limit_option_none),
                    selected = noLimit,
                    onClick = { onSelect(false, numericLimit) },
                    modifier = Modifier.weight(1.25f),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.limit_sheet_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LimitOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}
