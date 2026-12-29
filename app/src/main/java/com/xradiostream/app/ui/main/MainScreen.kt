package com.xradiostream.app.ui.main

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.xradiostream.app.R
import com.xradiostream.app.theme.Amber500
import com.xradiostream.app.theme.Emerald500
import com.xradiostream.app.theme.Indigo400
import com.xradiostream.app.theme.Indigo500
import com.xradiostream.app.theme.Indigo600
import com.xradiostream.app.theme.Indigo950
import com.xradiostream.app.theme.Red500
import com.xradiostream.app.theme.Slate400
import com.xradiostream.app.theme.Slate600
import com.xradiostream.app.theme.Slate800
import com.xradiostream.app.theme.Slate900
import com.xradiostream.app.theme.Slate950
import com.xradiostream.app.theme.XRadioStreamTheme
import kotlin.random.Random

/**
 * The primary playback screen for the application.
 *
 * Displays the current stream status, metadata (title/artist), and playback controls. Includes
 * an animated logo and equalizer that run only while audio is actively playing.
 *
 * The title and artist come from the player's [MediaMetadata]. They start as the default
 * strings set by [com.xradiostream.app.PlaybackService] and update when the stream sends
 * ICY metadata. When [mediaController] is `null` the screen shows "Disconnected" and the play
 * button is disabled.
 *
 * @param mediaController The controller used to interact with the playback service.
 * @param onOpenSetup Callback to navigate to the setup/configuration screen.
 * @param modifier Modifier to be applied to the root layout.
 */
@Composable
fun MainScreen(mediaController: MediaController?, modifier: Modifier = Modifier, onOpenSetup: () -> Unit = {}) {
    var isPlaying by remember { mutableStateOf(mediaController?.isPlaying ?: false) }
    var playbackState by remember { mutableIntStateOf(mediaController?.playbackState ?: Player.STATE_IDLE) }
    var mediaMetadata by remember { mutableStateOf(mediaController?.mediaMetadata ?: MediaMetadata.EMPTY) }
    var hasError by remember { mutableStateOf(mediaController?.playerError != null) }

    DisposableEffect(mediaController) {
        val controller = mediaController
        if (controller == null) {
            isPlaying = false
            playbackState = Player.STATE_IDLE
            mediaMetadata = MediaMetadata.EMPTY
            hasError = false
            return@DisposableEffect onDispose {}
        }

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
            }

            override fun onMediaMetadataChanged(metadata: MediaMetadata) {
                mediaMetadata = metadata
            }

            override fun onPlayerErrorChanged(error: PlaybackException?) {
                hasError = error != null
            }
        }
        controller.addListener(listener)
        isPlaying = controller.isPlaying
        playbackState = controller.playbackState
        mediaMetadata = controller.mediaMetadata
        hasError = controller.playerError != null
        onDispose {
            controller.removeListener(listener)
        }
    }

    val isConnected = mediaController != null
    val streamStatus = resolveStreamStatus(
        isConnected = isConnected,
        isPlaying = isPlaying,
        playbackState = playbackState,
        hasError = hasError,
    )
    val isActivelyPlaying = streamStatus == StreamStatus.PLAYING

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Slate900,
                        Indigo950,
                        Slate950,
                    ),
                ),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = onOpenSetup,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(id = R.string.cd_change_server),
                    tint = Slate600,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(bottom = 32.dp),
                )

                val logoMotion = if (isActivelyPlaying) {
                    rememberPlayingLogoMotion()
                } else {
                    null
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(240.dp)
                        .graphicsLayer {
                            val scale = logoMotion?.second?.value ?: 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .shadow(
                            elevation = if (isActivelyPlaying) 24.dp else 8.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Indigo500,
                            spotColor = Indigo500,
                        )
                        .background(Slate800, CircleShape)
                        .padding(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(2.dp, Slate600, CircleShape)
                            .background(Color.Black),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo),
                            contentDescription = stringResource(id = R.string.cd_app_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .graphicsLayer {
                                    rotationZ = logoMotion?.first?.value ?: 0f
                                },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                val statusText = when (streamStatus) {
                    StreamStatus.DISCONNECTED -> stringResource(id = R.string.status_disconnected)
                    StreamStatus.ERROR -> stringResource(id = R.string.status_error)
                    StreamStatus.BUFFERING -> stringResource(id = R.string.status_buffering)
                    StreamStatus.PLAYING -> stringResource(id = R.string.status_playing)
                    StreamStatus.PAUSED -> stringResource(id = R.string.status_paused)
                    StreamStatus.ENDED -> stringResource(id = R.string.status_ended)
                    StreamStatus.READY -> stringResource(id = R.string.status_ready)
                }

                val statusColor = when (streamStatus) {
                    StreamStatus.ERROR -> Red500
                    StreamStatus.BUFFERING -> Amber500
                    StreamStatus.PLAYING -> Emerald500
                    else -> Slate400
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 16.dp),
                ) {
                    val title = mediaMetadata.title?.toString()
                    val artist = mediaMetadata.artist?.toString()

                    if (!title.isNullOrBlank()) {
                        Text(
                            text = title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!artist.isNullOrBlank()) {
                        Text(
                            text = artist,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = Slate400,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 24.dp),
                ) {
                    if (streamStatus == StreamStatus.PLAYING || streamStatus == StreamStatus.ERROR) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(statusColor, CircleShape)
                                .shadow(8.dp, CircleShape, spotColor = statusColor, ambientColor = statusColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else if (streamStatus == StreamStatus.BUFFERING) {
                        CircularProgressIndicator(
                            color = statusColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Text(
                        text = statusText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (streamStatus == StreamStatus.ERROR) Red500 else Color.White,
                        textAlign = TextAlign.Center,
                    )
                }

                AnimatedEqualizer(
                    isPlaying = isActivelyPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 48.dp),
                )

                Spacer(modifier = Modifier.height(40.dp))

                val playPauseDescription = stringResource(
                    id = if (isActivelyPlaying) R.string.cd_pause else R.string.cd_play,
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(80.dp)
                        .graphicsLayer { alpha = if (isConnected) 1f else 0.4f }
                        .shadow(16.dp, CircleShape, spotColor = Indigo500, ambientColor = Indigo500)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Indigo400, Indigo600),
                                radius = 120f,
                            ),
                        )
                        .semantics {
                            contentDescription = playPauseDescription
                            role = Role.Button
                        }
                        .clickable(enabled = isConnected) {
                            mediaController?.let { controller ->
                                if (controller.isPlaying) {
                                    controller.pause()
                                } else {
                                    if (controller.playbackState == Player.STATE_ENDED) {
                                        controller.seekToDefaultPosition()
                                    }
                                    if (controller.playbackState == Player.STATE_IDLE ||
                                        controller.playbackState == Player.STATE_ENDED ||
                                        controller.playerError != null
                                    ) {
                                        controller.prepare()
                                    }
                                    controller.play()
                                }
                            }
                        },
                ) {
                    if (isActivelyPlaying) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.wrapContentSize(),
                        ) {
                            Box(modifier = Modifier.size(6.dp, 24.dp).background(Color.White, RoundedCornerShape(2.dp)))
                            Box(modifier = Modifier.size(6.dp, 24.dp).background(Color.White, RoundedCornerShape(2.dp)))
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberPlayingLogoMotion(): Pair<State<Float>, State<Float>> {
    val transition = rememberInfiniteTransition(label = "logo_motion")
    val rotationAngle = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rotation",
    )

    val pulseScale = transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    return rotationAngle to pulseScale
}

/**
 * A visual equalizer animation that reacts to whether audio is currently playing.
 *
 * Only runs frame animations while [isPlaying] is `true`, reading animated heights in the draw
 * phase and caching the bar gradient via [drawWithCache] to avoid per-frame allocations.
 *
 * @param isPlaying Whether the animation should be active.
 * @param modifier Modifier for the equalizer layout.
 */
@Composable
fun AnimatedEqualizer(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val barCount = 15
    val barScales = if (isPlaying) {
        rememberActiveEqualizerScales(barCount)
    } else {
        null
    }

    Box(
        modifier = modifier.drawWithCache {
            val barBrush = Brush.verticalGradient(colors = listOf(Indigo400, Indigo600))
            val barWidth = (size.width / barCount) * 0.6f
            val gap = (size.width / barCount) * 0.4f
            val cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)

            onDrawBehind {
                val height = size.height
                for (i in 0 until barCount) {
                    val scale = barScales?.get(i)?.value ?: 0.1f
                    val barHeight = height * scale
                    val x = i * (barWidth + gap) + (gap / 2)
                    val y = height - barHeight

                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius,
                    )
                }
            }
        },
    )
}

@Composable
private fun rememberActiveEqualizerScales(barCount: Int): List<State<Float>> {
    val barTimings = remember {
        IntArray(barCount * 2) { index ->
            if (index % 2 == 0) Random.nextInt(400, 700) else Random.nextInt(0, 200)
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")
    return List(barCount) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = barTimings[index * 2],
                    delayMillis = barTimings[index * 2 + 1],
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar_$index",
        )
    }
}

/** Android Studio preview of [MainScreen] in its disconnected state. */
@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    XRadioStreamTheme {
        MainScreen(mediaController = null)
    }
}
