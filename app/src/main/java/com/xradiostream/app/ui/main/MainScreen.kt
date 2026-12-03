package com.xradiostream.app.ui.main

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.xradiostream.app.R
import com.xradiostream.app.theme.XRadioStreamTheme
import kotlin.random.Random

/**
 * The primary playback screen for the application.
 * Displays the current stream status, metadata (title/artist), and playback controls.
 * Includes an animated logo and equalizer that react to the playback state.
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
fun MainScreen(mediaController: MediaController?, onOpenSetup: () -> Unit = {}, modifier: Modifier = Modifier) {
    var isPlaying by remember { mutableStateOf(mediaController?.isPlaying ?: false) }
    var playbackState by remember { mutableStateOf(mediaController?.playbackState ?: Player.STATE_IDLE) }
    var mediaMetadata by remember { mutableStateOf(mediaController?.mediaMetadata ?: MediaMetadata.EMPTY) }

    DisposableEffect(mediaController) {
        val controller = mediaController ?: return@DisposableEffect onDispose {}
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
        }
        controller.addListener(listener)
        isPlaying = controller.isPlaying
        playbackState = controller.playbackState
        mediaMetadata = controller.mediaMetadata
        onDispose {
            controller.removeListener(listener)
        }
    }

    val isConnected = mediaController != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E1B4B),
                        Color(0xFF020617),
                    ),
                ),
            ),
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
                contentDescription = "Change Server",
                tint = Color(0xFF475569),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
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

            val rotationTransition = rememberInfiniteTransition(label = "logo_rotation")
            val rotationAngle by rotationTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 10000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "rotation",
            )

            val pulseTransition = rememberInfiniteTransition(label = "logo_pulse")
            val pulseScale by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "pulse",
            )

            val currentRotation = if (isPlaying) rotationAngle else 0f
            val currentScale = if (isPlaying && playbackState == Player.STATE_READY) pulseScale else 1f

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(240.dp)
                    .graphicsLayer(
                        scaleX = currentScale,
                        scaleY = currentScale,
                    )
                    .shadow(
                        elevation = if (isPlaying) 24.dp else 8.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = Color(0xFF6366F1),
                        spotColor = Color(0xFF6366F1),
                    )
                    .background(Color(0xFF1E293B), CircleShape)
                    .padding(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFF475569), CircleShape)
                        .background(Color.Black),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "App Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .rotate(currentRotation),
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            val statusText = when {
                !isConnected -> stringResource(id = R.string.status_disconnected)
                playbackState == Player.STATE_BUFFERING -> stringResource(id = R.string.status_buffering)
                playbackState == Player.STATE_READY && isPlaying -> stringResource(id = R.string.status_playing)
                playbackState == Player.STATE_READY -> stringResource(id = R.string.status_paused)
                playbackState == Player.STATE_ENDED -> stringResource(id = R.string.status_ended)
                else -> stringResource(id = R.string.status_ready)
            }

            val statusColor = when {
                !isConnected -> Color(0xFF94A3B8)
                playbackState == Player.STATE_BUFFERING -> Color(0xFFF59E0B)
                playbackState == Player.STATE_READY && isPlaying -> Color(0xFF10B981)
                else -> Color(0xFF94A3B8)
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
                    )
                }
                if (!artist.isNullOrBlank()) {
                    Text(
                        text = artist,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(bottom = 24.dp),
            ) {
                if (isConnected && isPlaying && playbackState == Player.STATE_READY) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(statusColor, CircleShape)
                            .shadow(8.dp, CircleShape, spotColor = statusColor, ambientColor = statusColor),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (isConnected && playbackState == Player.STATE_BUFFERING) {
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
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            AnimatedEqualizer(
                isPlaying = isConnected && isPlaying && playbackState == Player.STATE_READY,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 48.dp),
            )

            Spacer(modifier = Modifier.height(40.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(80.dp)
                    .graphicsLayer { alpha = if (isConnected) 1f else 0.4f }
                    .shadow(16.dp, CircleShape, spotColor = Color(0xFF6366F1), ambientColor = Color(0xFF6366F1))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF818CF8), Color(0xFF4F46E5)),
                            radius = 120f,
                        ),
                    )
                    .clickable(enabled = isConnected) {
                        mediaController?.let { controller ->
                            if (controller.isPlaying) {
                                controller.pause()
                            } else {
                                if (controller.playbackState == Player.STATE_IDLE) {
                                    controller.prepare()
                                }
                                controller.play()
                            }
                        }
                    },
            ) {
                if (isPlaying && playbackState == Player.STATE_READY) {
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
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
    }
}

/**
 * A visual equalizer animation that reacts to whether audio is currently playing.
 *
 * @param isPlaying Whether the animation should be active.
 * @param modifier Modifier for the canvas layout.
 */
@Composable
fun AnimatedEqualizer(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val barCount = 15
    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")

    val animations = (0 until barCount).map { index ->
        val duration = remember { Random.nextInt(400, 700) }
        val delay = remember { Random.nextInt(0, 200) }
        infiniteTransition.animateFloat(
            initialValue = 0.1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, delayMillis = delay, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar_$index",
        )
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val barWidth = (width / barCount) * 0.6f
        val gap = (width / barCount) * 0.4f

        for (i in 0 until barCount) {
            val scale = if (isPlaying) animations[i].value else 0.1f
            val barHeight = height * scale
            val x = i * (barWidth + gap) + (gap / 2)
            val y = height - barHeight

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF818CF8),
                        Color(0xFF4F46E5),
                    ),
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2),
            )
        }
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
