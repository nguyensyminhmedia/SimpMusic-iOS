@file:OptIn(ExperimentalFoundationApi::class)

package com.maxrave.simpmusic.ui.screen.player.content.applemusic

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.ui.component.AppleMusicLyricPaddingX
import com.maxrave.simpmusic.ui.component.DraggableItem
import com.maxrave.simpmusic.ui.component.ExplicitBadge
import com.maxrave.simpmusic.ui.component.LyricsOffsetFloatingControl
import com.maxrave.simpmusic.ui.component.LyricsView
import com.maxrave.simpmusic.ui.component.SongFullWidthItems
import com.maxrave.simpmusic.ui.component.hasTiming
import com.maxrave.simpmusic.ui.component.heartBurst
import com.maxrave.simpmusic.ui.component.rememberDragDropState
import com.maxrave.simpmusic.ui.component.rememberHeartBurstState
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.AvTimer
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.Star
import com.maxrave.simpmusic.ui.icon.StarBorder
import com.maxrave.simpmusic.ui.screen.player.content.AppleMusicArtworkBackdrop
import com.maxrave.simpmusic.ui.screen.player.content.CrossfadeLabel
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentActions
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentState
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LyricsProvider
import com.maxrave.simpmusic.viewModel.NowPlayingScreenData
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.ai_translated
import simpmusic.composeapp.generated.resources.kugou
import simpmusic.composeapp.generated.resources.line_synced
import simpmusic.composeapp.generated.resources.lrc_red
import simpmusic.composeapp.generated.resources.lyrics_provided_by
import simpmusic.composeapp.generated.resources.lyrics_provider_betterlyrics
import simpmusic.composeapp.generated.resources.lyrics_provider_lrc
import simpmusic.composeapp.generated.resources.lyrics_provider_simpmusic
import simpmusic.composeapp.generated.resources.lyrics_provider_youtube
import simpmusic.composeapp.generated.resources.netease
import simpmusic.composeapp.generated.resources.offline_mode
import simpmusic.composeapp.generated.resources.rich_synced
import simpmusic.composeapp.generated.resources.spotify_lyrics_provider
import simpmusic.composeapp.generated.resources.unavailable
import simpmusic.composeapp.generated.resources.unsynced

private enum class DesktopSplitRightTab { QUEUE, LYRICS }

/**
 * Full-panel Desktop split player layout (Image 2):
 *  - Warm frosted static album-cover backdrop (no video / motion canvas).
 *  - Left half: large static song artwork with 4-edge soft feather dissolve into the backdrop,
 *    top-left `>` collapse button, and bottom-left song title / artist / `☆` / `⋮`.
 *  - Right half: `QUEUE` | `LYRICS` underline tab bar (default `LYRICS`), full Apple Music
 *    lyrics list with bottom-right `⏱` timing offset button, or interactive upcoming queue.
 *  - Transport & seek bar live exclusively in the floating bottom MiniPlayer capsule.
 */
@Composable
internal fun AppleMusicDesktopSplitView(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    typography: AppleMusicTypography,
    seedColor: Color,
    activePillContainer: Color,
    activePillContent: Color,
    onCollapse: () -> Unit,
    dataStoreManager: DataStoreManager = koinInject(),
    musicServiceHandler: MediaPlayerHandler = koinInject(),
) {
    var activeTab by rememberSaveable { mutableStateOf(DesktopSplitRightTab.LYRICS) }
    val lyricsStyle by dataStoreManager.lyricsStyle.collectAsStateWithLifecycle(DataStoreManager.LYRICS_STYLE_APPLE_MUSIC)
    val rendererOwnsGutter = lyricsStyle == DataStoreManager.LYRICS_STYLE_APPLE_MUSIC && isLyricsBlurSupported()

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Static frosted cover wash + 3-stop artwork-derived warm tint (no video, no animated blobs).
        AppleMusicArtworkBackdrop(
            state = state,
            actions = actions,
            seedColor = seedColor,
            animate = false,
        )

        Row(modifier = Modifier.fillMaxSize()) {
            // ── Left half: Soft-feathered static photo visual + bottom track metadata ──────────
            Box(
                modifier =
                    Modifier
                        .weight(0.48f)
                        .fillMaxHeight(),
            ) {
                var artworkUrl by remember(state.screenData.thumbnailURL) {
                    mutableStateOf(state.screenData.thumbnailURL)
                }
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalPlatformContext.current)
                            .data(artworkUrl)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .diskCacheKey(artworkUrl + "_SPLIT")
                            .crossfade(450)
                            .build(),
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = state.screenData.nowPlayingTitle,
                    contentScale = ContentScale.Crop,
                    onSuccess = {
                        actions.onArtworkBitmap(it.result.image.toImageBitmap())
                    },
                    onError = {
                        val fallback = artworkUrl?.replace("maxresdefault", "hqdefault")
                        if (fallback != null && fallback != artworkUrl) artworkUrl = fallback
                    },
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(start = 16.dp, top = 8.dp, end = 8.dp)
                            .fillMaxWidth()
                            .fillMaxHeight(0.83f)
                            .appleMusicFourEdgeFeather(
                                topFade = 44.dp,
                                bottomFade = 84.dp,
                                horizontalFade = 44.dp,
                            ),
                )

                // Top-left `>` collapse button
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 16.dp, top = 14.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f))
                            .clickable(onClick = onCollapse),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = state.dismissIcon,
                        contentDescription = "Collapse expanded player",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Bottom-left Title / Artist + Crossfade badge + ☆ / ⋮ actions (above MiniPlayer clearance)
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 32.dp, end = 20.dp, bottom = 84.dp),
                ) {
                    CrossfadeLabel(
                        crossfading = state.timelineState.isCrossfading,
                        outgoingCover = state.outgoingCover,
                        incomingCover = state.incomingCover,
                        style = typography.times,
                        light = state.crossfadeLight,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.screenData.nowPlayingTitle,
                                style =
                                    typo().headlineSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (state.screenData.isExplicit) {
                                    ExplicitBadge(modifier = Modifier.size(18.dp).padding(end = 4.dp))
                                }
                                Text(
                                    text = state.screenData.artistName,
                                    style = typography.mainArtist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { actions.onNavigateToArtist() },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val likeBurst = rememberHeartBurstState()
                            Box(
                                modifier =
                                    Modifier
                                        .appleMusicPressInflate()
                                        .size(32.dp)
                                        .heartBurst(likeBurst)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (!state.controllerState.isLiked) likeBurst.fire()
                                            actions.onUIEvent(UIEvent.ToggleLike)
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                Crossfade(targetState = state.controllerState.isLiked, label = "splitFavorite") { liked ->
                                    Icon(
                                        imageVector = if (liked) SimpIcons.Star else SimpIcons.StarBorder,
                                        contentDescription = "Favorite",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            AppleMusicGlyphButton(
                                icon = SimpIcons.MoreVert,
                                onClick = { actions.onShowMoreSheet() },
                            )
                        }
                    }
                }
            }

            // ── Right half: `QUEUE` | `LYRICS` tabs + scrolling content ────────────────────────
            Column(
                modifier =
                    Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .padding(top = 12.dp, end = 16.dp, bottom = 76.dp),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                ) {
                    DesktopSplitTabHeader(
                        label = "QUEUE",
                        selected = activeTab == DesktopSplitRightTab.QUEUE,
                        onClick = { activeTab = DesktopSplitRightTab.QUEUE },
                        modifier = Modifier.weight(1f),
                    )
                    DesktopSplitTabHeader(
                        label = "LYRICS",
                        selected = activeTab == DesktopSplitRightTab.LYRICS,
                        onClick = { activeTab = DesktopSplitRightTab.LYRICS },
                        modifier = Modifier.weight(1f),
                    )
                }

                Crossfade(
                    targetState = activeTab,
                    animationSpec = tween(220),
                    label = "desktopSplitRightBody",
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp),
                ) { tab ->
                    when (tab) {
                        DesktopSplitRightTab.LYRICS ->
                            DesktopSplitLyricsPane(
                                state = state,
                                actions = actions,
                                typography = typography,
                                rendererOwnsGutter = rendererOwnsGutter,
                            )

                        DesktopSplitRightTab.QUEUE ->
                            DesktopSplitQueuePane(
                                state = state,
                                actions = actions,
                                typography = typography,
                                activePillContainer = activePillContainer,
                                activePillContent = activePillContent,
                                dataStoreManager = dataStoreManager,
                                musicServiceHandler = musicServiceHandler,
                            )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopSplitTabHeader(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onClick,
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style =
                typo().labelSmall.copy(
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.50f),
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            modifier = Modifier.padding(vertical = 10.dp),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(if (selected) 2.dp else 1.dp)
                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.14f)),
        )
    }
}

@Composable
private fun DesktopSplitLyricsPane(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    typography: AppleMusicTypography,
    rendererOwnsGutter: Boolean,
) {
    val lyricsData = state.screenData.lyricsData
    Box(modifier = Modifier.fillMaxSize()) {
        if (lyricsData != null) {
            LyricsView(
                lyricsData = lyricsData,
                timeLine = state.timelineFlow,
                onLineClick = { f -> actions.onUIEvent(UIEvent.UpdateProgress(f)) },
                modifier =
                    Modifier
                        .fillMaxSize()
                        .appleMusicVerticalFadeEdges(topFade = 24.dp, bottomFade = 28.dp)
                        .padding(horizontal = if (rendererOwnsGutter) 0.dp else AppleMusicLyricPaddingX),
                backgroundColor = Color.Transparent,
                footerContent = {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
                    ) {
                        if (lyricsData.translatedLyrics?.second == LyricsProvider.AI) {
                            Text(
                                text = stringResource(Res.string.ai_translated),
                                style = typography.footer,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            text = splitLyricsSyncText(lyricsData),
                            style = typography.footer,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val provider = splitLyricsProviderText(lyricsData)
                        if (provider.isNotBlank()) {
                            Text(
                                text = provider,
                                style = typography.footer,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                },
            )
            if (lyricsData.hasTiming()) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 6.dp),
                ) {
                    LyricsOffsetFloatingControl(
                        offsetMs = state.lyricsOffsetMs.toInt(),
                        onOffsetChange = actions.onLyricsOffsetChange,
                        backdrop = null,
                    ) { onClick ->
                        AppleMusicFloatingCircleButton(icon = SimpIcons.AvTimer, onClick = onClick)
                    }
                }
            }
        } else if (state.screenData.lyricsNotFound) {
            Text(
                text = stringResource(Res.string.unavailable),
                style = typography.times,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun DesktopSplitQueuePane(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    typography: AppleMusicTypography,
    activePillContainer: Color,
    activePillContent: Color,
    dataStoreManager: DataStoreManager,
    musicServiceHandler: MediaPlayerHandler,
) {
    val coroutineScope = rememberCoroutineScope()
    val offset = state.currentOrderIndex + 1
    val upcoming =
        remember(state.artworkQueue, state.currentOrderIndex) {
            if (state.currentOrderIndex < 0) emptyList() else state.artworkQueue.withIndex().drop(offset)
        }
    val rowKeys =
        remember(state.artworkQueue) {
            val seen = HashMap<String, Int>(state.artworkQueue.size)
            state.artworkQueue.map { track ->
                val occurrence = seen.getOrElse(track.videoId) { 0 }
                seen[track.videoId] = occurrence + 1
                "${track.videoId}#$occurrence"
            }
        }

    Column(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
        AppleMusicQueuePillsRow(
            state = state,
            actions = actions,
            activePillContainer = activePillContainer,
            activePillContent = activePillContent,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        AppleMusicContinuePlayingHeader(
            state = state,
            dataStoreManager = dataStoreManager,
            typography = typography,
            activePillContainer = activePillContainer,
            activePillContent = activePillContent,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        val lazyListState = rememberLazyListState()
        val currentOffset by rememberUpdatedState(offset)
        val dragDropState =
            rememberDragDropState(lazyListState) { from, to ->
                actions.onMoveQueueItem(from + currentOffset, to + currentOffset)
            }

        LaunchedEffect(state.currentOrderIndex) {
            if (state.currentOrderIndex >= 0) {
                lazyListState.animateScrollToItem(0)
            }
        }

        val loadMoreState by remember {
            derivedStateOf { musicServiceHandler.queueData.value?.queueState ?: QueueData.StateSource.STATE_CREATED }
        }
        val shouldLoadMore by remember {
            derivedStateOf {
                val layoutInfo = lazyListState.layoutInfo
                val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
                lastVisibleItem.index >= layoutInfo.totalItemsCount - 3 && layoutInfo.totalItemsCount > 0
            }
        }
        LaunchedEffect(Unit) {
            snapshotFlow { shouldLoadMore }
                .collect { if (it && loadMoreState == QueueData.StateSource.STATE_INITIALIZED) musicServiceHandler.loadMore() }
        }
        var overscrollJob by remember { mutableStateOf<Job?>(null) }

        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .appleMusicVerticalFadeEdges(topFade = 20.dp, bottomFade = 28.dp),
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(top = 20.dp, bottom = 28.dp),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDrag = { change, dragOffset ->
                                    change.consume()
                                    dragDropState.onDrag(offset = dragOffset)
                                    if (overscrollJob?.isActive == true) return@detectDragGesturesAfterLongPress
                                    dragDropState
                                        .checkForOverScroll()
                                        .takeIf { it != 0f }
                                        ?.let { delta ->
                                            overscrollJob =
                                                coroutineScope.launch {
                                                    dragDropState.state.animateScrollBy(
                                                        delta * 1.3f,
                                                        tween(easing = FastOutLinearInEasing),
                                                    )
                                                }
                                        } ?: run { overscrollJob?.cancel() }
                                },
                                onDragStart = { dragStartOffset -> dragDropState.onDragStart(dragStartOffset) },
                                onDragEnd = {
                                    dragDropState.onDragInterrupted(true)
                                    overscrollJob?.cancel()
                                },
                                onDragCancel = {
                                    dragDropState.onDragInterrupted()
                                    overscrollJob?.cancel()
                                },
                            )
                        },
            ) {
                itemsIndexed(
                    upcoming,
                    key = { _, item -> rowKeys.getOrElse(item.index) { item.value.videoId } },
                ) { localIndex, item ->
                    val track = item.value
                    val queueIndex = item.index
                    DraggableItem(
                        dragDropState = dragDropState,
                        index = localIndex,
                        modifier = Modifier,
                    ) { _ ->
                        SongFullWidthItems(
                            track = track,
                            isPlaying = false,
                            modifier = Modifier.fillMaxWidth(),
                            onClickListener = { videoId ->
                                if (videoId == track.videoId) actions.onSeekToQueueIndex(queueIndex)
                            },
                            onMoreClickListener = {
                                actions.onQueueItemMore(queueIndex, track)
                            },
                        )
                    }
                }
            }
            VerticalScrollBar(
                scrollState = lazyListState,
                modifier = Modifier.padding(top = 20.dp, bottom = 28.dp),
            )
        }
    }
}

private const val FEATHER_STEPS = 24

private fun featherSmoothstep(t: Float): Float = t * t * (3f - 2f * t)

private fun featherEdgeStops(
    startStop: Float,
    endStop: Float,
): Array<Pair<Float, Color>> =
    buildList {
        if (startStop > 0f) {
            for (i in 0..FEATHER_STEPS) {
                val t = i / FEATHER_STEPS.toFloat()
                add(startStop * t to Color.Black.copy(alpha = featherSmoothstep(t)))
            }
        } else {
            add(0f to Color.Black)
        }
        if (endStop < 1f) {
            for (i in 0..FEATHER_STEPS) {
                val t = i / FEATHER_STEPS.toFloat()
                add(endStop + (1f - endStop) * t to Color.Black.copy(alpha = 1f - featherSmoothstep(t)))
            }
        } else {
            add(1f to Color.Black)
        }
    }.toTypedArray()

/**
 * Soft 4-edge alpha vignette (top, bottom, left, right) on smoothstep ramps so the static album
 * photo melts naturally into the frosted artwork-tinted backdrop with zero hard borders (Image 2).
 */
private fun Modifier.appleMusicFourEdgeFeather(
    topFade: Dp,
    bottomFade: Dp,
    horizontalFade: Dp,
): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (size.width <= 0f || size.height <= 0f) return@drawWithContent
            val topStop = (topFade.toPx().coerceAtMost(size.height * 0.45f)) / size.height
            val bottomStop = 1f - (bottomFade.toPx().coerceAtMost(size.height * 0.48f)) / size.height
            val sideStop = (horizontalFade.toPx().coerceAtMost(size.width * 0.45f)) / size.width
            drawRect(
                brush = Brush.verticalGradient(colorStops = featherEdgeStops(topStop, bottomStop)),
                blendMode = BlendMode.DstIn,
            )
            drawRect(
                brush = Brush.horizontalGradient(colorStops = featherEdgeStops(sideStop, 1f - sideStop)),
                blendMode = BlendMode.DstIn,
            )
        }

@Composable
private fun splitLyricsSyncText(lyricsData: NowPlayingScreenData.LyricsData): String =
    when (lyricsData.lyrics.syncType) {
        "LINE_SYNCED" -> stringResource(Res.string.line_synced)
        "RICH_SYNCED" -> stringResource(Res.string.rich_synced)
        else -> stringResource(Res.string.unsynced)
    }

@Composable
private fun splitLyricsProviderText(lyricsData: NowPlayingScreenData.LyricsData): String =
    when (lyricsData.lyricsProvider) {
        LyricsProvider.SIMPMUSIC -> stringResource(Res.string.lyrics_provider_simpmusic)
        LyricsProvider.LRCLIB -> stringResource(Res.string.lyrics_provider_lrc)
        LyricsProvider.YOUTUBE -> stringResource(Res.string.lyrics_provider_youtube)
        LyricsProvider.SPOTIFY -> stringResource(Res.string.spotify_lyrics_provider)
        LyricsProvider.OFFLINE -> stringResource(Res.string.offline_mode)
        LyricsProvider.BETTER_LYRICS -> stringResource(Res.string.lyrics_provider_betterlyrics)
        LyricsProvider.LRC_RED -> stringResource(Res.string.lyrics_provided_by, stringResource(Res.string.lrc_red))
        LyricsProvider.KUGOU -> stringResource(Res.string.lyrics_provided_by, stringResource(Res.string.kugou))
        LyricsProvider.NETEASE -> stringResource(Res.string.lyrics_provided_by, stringResource(Res.string.netease))
        LyricsProvider.AI -> ""
    }
