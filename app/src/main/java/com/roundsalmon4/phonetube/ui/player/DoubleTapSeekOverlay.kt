package com.roundsalmon4.phonetube.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val SEEK_STEP_MS = 10_000L
private const val FEEDBACK_DURATION_MS = 700L

/**
 * Hit target for the video surface. A double tap on the right half jumps
 * forward, a double tap on the left half jumps back. A plain tap is passed
 * through to [onTap] so the controls still show and hide the same way.
 */
@Composable
fun DoubleTapSeekOverlay(
    onTap: () -> Unit,
    onSeekBy: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var seekForward by remember { mutableStateOf<Boolean?>(null) }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnSeekBy by rememberUpdatedState(onSeekBy)

    LaunchedEffect(seekForward) {
        if (seekForward != null) {
            delay(FEEDBACK_DURATION_MS)
            seekForward = null
        }
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onTap = { currentOnTap() },
                onDoubleTap = { offset ->
                    val forward = offset.x > size.width / 2
                    currentOnSeekBy(if (forward) SEEK_STEP_MS else -SEEK_STEP_MS)
                    seekForward = forward
                }
            )
        }
    ) {
        AnimatedVisibility(
            visible = seekForward != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (seekForward == true) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 48.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (seekForward == true) {
                        Icon(
                            Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = "10s",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}
