package com.example.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.media.MediaUiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CarbonObsidian
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassBorderBottom
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassSpecularEdge
import com.example.ui.theme.GlassSpecularTop
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.SilverSecondary

/**
 * Glassmorphism Media Deck inspired by high-craft frosted glass players:
 * - Full-bleed blurred album-art backdrop under smoked translucent glass & 1dp specular bevel
 * - Animated emerald equalizer + pure-white glowing circular Play/Pause control
 * - Responsive seekbar (with elapsed/duration) and frosted-pill volume slider that automatically
 *   hide when screen height is tight so small landscape phones never clip or crowd.
 */
@Composable
fun MediaControlCard(
    media: MediaUiState,
    elapsedMs: Long,
    preferredMusicAppName: String?,
    onOpenMusicApp: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    showSeekBar: Boolean = true,
    showVolumeSlider: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val artworkBitmap = remember(media.artwork) {
        media.artwork?.asImageBitmap()
    }
    val sampledColors = remember(media.artwork) {
        extractAmbientPalette(media.artwork)
    }
    val primaryAmbient by animateColorAsState(
        targetValue = sampledColors.first,
        animationSpec = tween(durationMillis = 600),
        label = "media_ambient_1"
    )
    val secondaryAmbient by animateColorAsState(
        targetValue = sampledColors.second,
        animationSpec = tween(durationMillis = 600),
        label = "media_ambient_2"
    )

    val corner = if (compact) 20.dp else 24.dp
    val shape = RoundedCornerShape(corner)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        GlassSpecularTop,
                        GlassSpecularEdge,
                        GlassBorderBottom,
                        GlassBorderMid
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(700f, 500f)
                ),
                shape = shape
            )
            .testTag("media_control_card")
    ) {
        val useSplitArtworkLayout = !compact && maxWidth >= 330.dp && (showSeekBar || showVolumeSlider)

        // 1. Blurred full-bleed album artwork backdrop (real blur on API 31+, ambient mesh everywhere)
        Box(modifier = Modifier.matchParentSize()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val blurModifier = Modifier
                    .matchParentSize()
                    .blur(radius = 36.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                if (artworkBitmap != null) {
                    Image(
                        bitmap = artworkBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = blurModifier
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.media_fallback_art_1796879517822),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = blurModifier
                    )
                }
            }

            // Rich multi-stop ambient color wash (acts as smooth fallback on API <31 & enhances API 31+)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                primaryAmbient.copy(alpha = 0.42f),
                                CarbonObsidian.copy(alpha = 0.80f),
                                secondaryAmbient.copy(alpha = 0.36f)
                            )
                        )
                    )
            )

            // Smoked translucent glass scrim guaranteeing crisp white-text contrast
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x880B1018),
                                Color(0xBF090D14)
                            )
                        )
                    )
            )

            // Delicate top specular glass reflection
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // 2. Foreground Interactive Content
        if (useSplitArtworkLayout) {
            SplitGlassMediaLayout(
                media = media,
                artworkBitmap = artworkBitmap,
                elapsedMs = elapsedMs,
                preferredMusicAppName = preferredMusicAppName,
                showSeekBar = showSeekBar,
                showVolumeSlider = showVolumeSlider,
                corner = corner,
                onOpenMusicApp = onOpenMusicApp,
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onSeekTo = onSeekTo,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings
            )
        } else {
            CompactGlassMediaLayout(
                media = media,
                artworkBitmap = artworkBitmap,
                elapsedMs = elapsedMs,
                preferredMusicAppName = preferredMusicAppName,
                showSeekBar = showSeekBar && !compact,
                showVolumeSlider = showVolumeSlider && !compact,
                compact = compact,
                onOpenMusicApp = onOpenMusicApp,
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onSeekTo = onSeekTo,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings
            )
        }
    }
}

@Composable
private fun SplitGlassMediaLayout(
    media: MediaUiState,
    artworkBitmap: ImageBitmap?,
    elapsedMs: Long,
    preferredMusicAppName: String?,
    showSeekBar: Boolean,
    showVolumeSlider: Boolean,
    corner: Dp,
    onOpenMusicApp: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Crisp full-framed artwork card (tappable to open music app)
        Box(
            modifier = Modifier
                .size(if (showVolumeSlider) 136.dp else 108.dp)
                .clip(RoundedCornerShape(corner - 6.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(GlassSpecularTop, GlassBorderBottom)
                    ),
                    shape = RoundedCornerShape(corner - 6.dp)
                )
                .clickable(onClick = onOpenMusicApp)
                .testTag("media_artwork_launch_box")
        ) {
            AlbumArtworkImage(
                artworkBitmap = artworkBitmap,
                contentDescription = media.title ?: stringResource(R.string.media_no_track)
            )
        }

        // Right: Header + Track Info + Seekbar + White Glow Controls + Frosted Volume Pill
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (showVolumeSlider) 10.dp else 8.dp)
        ) {
            MediaHeaderAndTitleRow(
                media = media,
                preferredMusicAppName = preferredMusicAppName,
                compact = false,
                onOpenMusicApp = onOpenMusicApp
            )

            if (showSeekBar) {
                GlowingSeekBar(
                    elapsedMs = elapsedMs,
                    durationMs = media.durationMs,
                    enabled = media.durationMs > 0L,
                    onSeekTo = onSeekTo
                )
            }

            // Minimalist transport row with pure white glowing Play/Pause button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MinimalTransportIcon(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.media_prev),
                    size = 48.dp,
                    iconSize = 28.dp,
                    onClick = onPrevious,
                    testTag = "media_prev_button"
                )

                WhiteGlowPlayPauseButton(
                    isPlaying = media.isPlaying,
                    size = 54.dp,
                    onClick = onPlayPause
                )

                MinimalTransportIcon(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.media_next),
                    size = 48.dp,
                    iconSize = 28.dp,
                    onClick = onNext,
                    testTag = "media_next_button"
                )
            }

            if (showVolumeSlider) {
                FrostedVolumePill(
                    volumeFraction = media.volumeFraction,
                    isMuted = media.isMuted,
                    onVolumeChange = onVolumeChange,
                    onToggleMute = onToggleMute
                )
            }

            if (!media.hasNotificationAccess) {
                NotificationAccessBanner(onClick = onOpenNotificationAccessSettings)
            }
        }
    }
}

@Composable
private fun CompactGlassMediaLayout(
    media: MediaUiState,
    artworkBitmap: ImageBitmap?,
    elapsedMs: Long,
    preferredMusicAppName: String?,
    showSeekBar: Boolean,
    showVolumeSlider: Boolean,
    compact: Boolean,
    onOpenMusicApp: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit
) {
    val padH = if (compact) 12.dp else 14.dp
    val padV = if (compact) 9.dp else 12.dp
    val spacing = if (compact) 8.dp else 10.dp
    val artworkSize = if (compact) 46.dp else 56.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = padH, vertical = padV),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenMusicApp)
                .testTag("media_open_app_area"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(artworkSize)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 1.dp,
                        color = GlassSpecularEdge,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                AlbumArtworkImage(
                    artworkBitmap = artworkBitmap,
                    contentDescription = media.title ?: stringResource(R.string.media_no_track)
                )
            }

            MediaHeaderAndTitleRow(
                media = media,
                preferredMusicAppName = preferredMusicAppName,
                compact = compact,
                onOpenMusicApp = onOpenMusicApp,
                modifier = Modifier.weight(1f)
            )
        }

        if (showSeekBar) {
            GlowingSeekBar(
                elapsedMs = elapsedMs,
                durationMs = media.durationMs,
                enabled = media.durationMs > 0L,
                onSeekTo = onSeekTo
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinimalTransportIcon(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.media_prev),
                size = 48.dp,
                iconSize = if (compact) 25.dp else 28.dp,
                onClick = onPrevious,
                testTag = "media_prev_button"
            )

            WhiteGlowPlayPauseButton(
                isPlaying = media.isPlaying,
                size = if (compact) 48.dp else 54.dp,
                onClick = onPlayPause
            )

            MinimalTransportIcon(
                icon = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.media_next),
                size = 48.dp,
                iconSize = if (compact) 25.dp else 28.dp,
                onClick = onNext,
                testTag = "media_next_button"
            )
        }

        if (showVolumeSlider) {
            FrostedVolumePill(
                volumeFraction = media.volumeFraction,
                isMuted = media.isMuted,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute
            )
        }

        if (!media.hasNotificationAccess) {
            NotificationAccessBanner(onClick = onOpenNotificationAccessSettings)
        }
    }
}

@Composable
private fun MediaHeaderAndTitleRow(
    media: MediaUiState,
    preferredMusicAppName: String?,
    compact: Boolean,
    onOpenMusicApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sourceLabel = when {
        !media.appName.isNullOrBlank() -> media.appName
        !preferredMusicAppName.isNullOrBlank() -> stringResource(
            R.string.media_tap_to_open_format,
            preferredMusicAppName
        )
        else -> stringResource(R.string.media_tap_to_select)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenMusicApp)
            .testTag("media_header_launch_area"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LiveEqualizerBars(
                    color = EmeraldAccent,
                    animated = media.isPlaying
                )
                Text(
                    text = sourceLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp
                    ),
                    color = SilverSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = media.title ?: stringResource(R.string.media_no_track),
                style = if (compact) {
                    MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
                },
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("media_title_text")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = media.artist ?: stringResource(R.string.media_no_artist),
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (media.hasActiveSession) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        // Subtle circular frosted glass launch indicator button
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.75.dp, GlassSpecularEdge, CircleShape)
                .clickable(onClick = onOpenMusicApp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = stringResource(R.string.media_open_app_cd),
                tint = SilverPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun GlowingSeekBar(
    elapsedMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onSeekTo: (Long) -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val baseFraction = if (durationMs > 0L) {
        (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayFraction = if (isDragging) dragFraction else baseFraction
    val displayElapsedMs = if (isDragging && durationMs > 0L) {
        (dragFraction * durationMs).toLong()
    } else {
        elapsedMs
    }

    val seekCd = stringResource(R.string.media_seek_cd)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .semantics { contentDescription = seekCd }
                .pointerInput(enabled, durationMs) {
                    if (!enabled || durationMs <= 0L) return@pointerInput
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekTo((frac * durationMs).toLong())
                    }
                }
                .pointerInput(enabled, durationMs) {
                    if (!enabled || durationMs <= 0L) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            if (isDragging) {
                                onSeekTo((dragFraction * durationMs).toLong())
                            }
                            isDragging = false
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    )
                }
                .testTag("media_seek_bar"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val trackH = 4.dp.toPx()
                val cy = size.height / 2f
                val cornerR = CornerRadius(trackH / 2f, trackH / 2f)

                // Translucent frosted track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.18f),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = cornerR
                )

                val fillW = (size.width * displayFraction).coerceIn(0f, size.width)
                if (fillW > 1f) {
                    // Reference-style cyan -> emerald gradient progress bar
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(CyanAccent, EmeraldAccent)
                        ),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = cornerR
                    )
                }

                // Luminous emerald knob
                if (enabled || displayFraction > 0f) {
                    val knobX = fillW.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
                    drawCircle(
                        color = EmeraldAccent.copy(alpha = 0.34f),
                        radius = if (isDragging) 9.dp.toPx() else 7.dp.toPx(),
                        center = Offset(knobX, cy)
                    )
                    drawCircle(
                        color = EmeraldAccent,
                        radius = if (isDragging) 5.5.dp.toPx() else 4.5.dp.toPx(),
                        center = Offset(knobX, cy)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTrackTime(displayElapsedMs),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = SilverSecondary
            )
            Text(
                text = if (durationMs > 0L) formatTrackTime(durationMs) else "--:--",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = SilverSecondary
            )
        }
    }
}

@Composable
private fun FrostedVolumePill(
    volumeFraction: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(volumeFraction) }
    val displayVolume = if (isDragging) dragFraction else volumeFraction
    val volCd = stringResource(R.string.media_volume_cd)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(0.75.dp, GlassSpecularEdge, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp)
            .testTag("media_volume_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleMute)
                .testTag("media_mute_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isMuted || displayVolume <= 0.01f) {
                    Icons.AutoMirrored.Rounded.VolumeOff
                } else {
                    Icons.AutoMirrored.Rounded.VolumeUp
                },
                contentDescription = stringResource(
                    if (isMuted) R.string.media_unmute_cd else R.string.media_mute_cd
                ),
                tint = SilverPrimary.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .semantics { contentDescription = volCd }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onVolumeChange(frac)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragFraction = frac
                            onVolumeChange(frac)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragFraction = frac
                            onVolumeChange(frac)
                        }
                    )
                }
                .testTag("media_volume_slider"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val trackH = 3.5.dp.toPx()
                val cy = size.height / 2f
                val cornerR = CornerRadius(trackH / 2f, trackH / 2f)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = cornerR
                )

                val fillW = (size.width * displayVolume.coerceIn(0f, 1f))
                if (fillW > 1f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(CyanAccent, PureWhite)
                        ),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = cornerR
                    )
                }

                val knobX = fillW.coerceIn(5.dp.toPx(), size.width - 5.dp.toPx())
                drawCircle(
                    color = PureWhite,
                    radius = if (isDragging) 5.5.dp.toPx() else 4.5.dp.toPx(),
                    center = Offset(knobX, cy)
                )
            }
        }
    }
}

@Composable
private fun WhiteGlowPlayPauseButton(
    isPlaying: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "play_press"
    )

    Box(
        modifier = Modifier
            .size(size + 12.dp)
            .scale(scale),
        contentAlignment = Alignment.Center
    ) {
        // Soft pure-white / emerald halo glow like the reference glass player
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isPlaying) EmeraldGlow.copy(alpha = 0.30f) else PureWhite.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(PureWhite)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .testTag("media_play_pause_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.media_pause else R.string.media_play
                ),
                tint = CarbonObsidian,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
private fun MinimalTransportIcon(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "transport_press"
    )

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(if (pressed) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PureWhite,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun AlbumArtworkImage(
    artworkBitmap: ImageBitmap?,
    contentDescription: String
) {
    if (artworkBitmap != null) {
        Image(
            bitmap = artworkBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.media_fallback_art_1796879517822),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun NotificationAccessBanner(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AmberContainer.copy(alpha = 0.72f))
            .border(
                width = 0.75.dp,
                color = AmberSignal.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("media_notification_access_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = AmberSignal,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.media_enable_access_hint),
                style = MaterialTheme.typography.labelSmall,
                color = SilverPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.media_enable_access_action),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = AmberSignal
        )
    }
}

@Composable
private fun LiveEqualizerBars(color: Color, animated: Boolean) {
    if (!animated) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.height(10.dp)
        ) {
            listOf(0.4f, 0.75f, 0.5f).forEach { frac ->
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(10.dp * frac)
                        .clip(RoundedCornerShape(1.dp))
                        .background(color.copy(alpha = 0.65f))
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "eq")
    val h1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(490, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq3"
    )

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(10.dp)
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height((10.dp * frac).coerceAtLeast(3.dp))
                    .clip(RoundedCornerShape(1.dp))
                    .background(color)
            )
        }
    }
}

private fun formatTrackTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%d:%02d", min, sec)
}

private fun extractAmbientPalette(bitmap: Bitmap?): Pair<Color, Color> {
    val fallback = Color(0xFF143442) to Color(0xFF1A1E38)
    if (bitmap == null || bitmap.width < 4 || bitmap.height < 4) return fallback
    return runCatching {
        val c1 = sampleRegionColor(bitmap, bitmap.width / 4, bitmap.height / 3) ?: fallback.first
        val c2 = sampleRegionColor(bitmap, (bitmap.width * 3) / 4, (bitmap.height * 2) / 3) ?: fallback.second
        c1 to c2
    }.getOrDefault(fallback)
}

private fun sampleRegionColor(bitmap: Bitmap, x: Int, y: Int): Color? {
    val px = bitmap.getPixel(x.coerceIn(0, bitmap.width - 1), y.coerceIn(0, bitmap.height - 1))
    val r = android.graphics.Color.red(px)
    val g = android.graphics.Color.green(px)
    val b = android.graphics.Color.blue(px)
    if (r + g + b < 45) return null
    return Color(r, g, b)
}
