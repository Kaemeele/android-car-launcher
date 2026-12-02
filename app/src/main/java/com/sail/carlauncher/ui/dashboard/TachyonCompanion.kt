package com.sail.carlauncher.ui.dashboard

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.R
import com.sail.carlauncher.ui.theme.OemColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class TachyonState {
    IDLE,
    WALK,
    ACTION
}

@Composable
fun TachyonCompanion(
    onDisable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val density = LocalDensity.current

    var idleBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var walkBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var patBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var emoteBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    var currentState by remember { mutableStateOf(TachyonState.IDLE) }
    var useEmoteAction by remember { mutableStateOf(false) }
    var movingRight by remember { mutableStateOf(true) }
    var offsetX by remember { mutableFloatStateOf(16f) }
    var frameIndex by remember { mutableIntStateOf(0) }

    if (!isInPreview) {
        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = 2
                }
                idleBitmap = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.tachyon_idle,
                    options
                )?.asImageBitmap()
                walkBitmap = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.tachyon_walk,
                    options
                )?.asImageBitmap()
                patBitmap = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.tachyon_pat,
                    options
                )?.asImageBitmap()
                emoteBitmap = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.tachyon_emote,
                    options
                )?.asImageBitmap()
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp)
    ) {
        val spriteSizePx = with(density) { 128.dp.toPx() }
        val maxOffsetPx = (constraints.maxWidth.toFloat() - spriteSizePx).coerceAtLeast(0f)

        if (!isInPreview) {
            LaunchedEffect(currentState) {
                when (currentState) {
                    TachyonState.IDLE -> {
                        delay(Random.nextLong(4000L, 8000L))
                        if (currentState == TachyonState.IDLE) {
                            currentState = TachyonState.WALK
                        }
                    }

                    TachyonState.WALK -> {
                        delay(Random.nextLong(4000L, 7500L))
                        if (currentState == TachyonState.WALK) {
                            currentState = TachyonState.IDLE
                        }
                    }

                    TachyonState.ACTION -> Unit
                }
            }

            LaunchedEffect(
                currentState,
                useEmoteAction,
                idleBitmap,
                walkBitmap,
                patBitmap,
                emoteBitmap,
                maxOffsetPx
            ) {
                val totalFrames = when (currentState) {
                    TachyonState.IDLE -> 44
                    TachyonState.WALK -> 18
                    TachyonState.ACTION -> if (useEmoteAction) 24 else 35
                }
                frameIndex = 0
                while (true) {
                    delay(42L)
                    if (currentState == TachyonState.WALK && maxOffsetPx > 0f) {
                        val nextX = offsetX + if (movingRight) 3.2f else -3.2f
                        if (nextX >= maxOffsetPx) {
                            offsetX = maxOffsetPx
                            movingRight = false
                        } else if (nextX <= 0f) {
                            offsetX = 0f
                            movingRight = true
                        } else {
                            offsetX = nextX
                        }
                    }

                    if (frameIndex + 1 >= totalFrames) {
                        if (currentState == TachyonState.ACTION) {
                            useEmoteAction = !useEmoteAction
                            currentState = TachyonState.IDLE
                            break
                        } else {
                            frameIndex = 0
                        }
                    } else {
                        frameIndex++
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .size(128.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (currentState != TachyonState.ACTION) {
                        currentState = TachyonState.ACTION
                    }
                }
        ) {
            if (isInPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tachyon",
                        color = OemColors.RoyalGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                val activeSheet = when (currentState) {
                    TachyonState.IDLE -> idleBitmap
                    TachyonState.WALK -> walkBitmap ?: idleBitmap
                    TachyonState.ACTION -> if (useEmoteAction) emoteBitmap ?: idleBitmap else patBitmap ?: idleBitmap
                }
                val activeRows = when (currentState) {
                    TachyonState.IDLE -> 5
                    TachyonState.WALK -> if (walkBitmap != null) 2 else 5
                    TachyonState.ACTION -> if (useEmoteAction) {
                        if (emoteBitmap != null) 3 else 5
                    } else {
                        if (patBitmap != null) 4 else 5
                    }
                }

                if (activeSheet != null) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = if (currentState == TachyonState.WALK && !movingRight) -1f else 1f
                            }
                    ) {
                        val columns = 10
                        val frameW = activeSheet.width / columns
                        val frameH = activeSheet.height / activeRows
                        val col = frameIndex % columns
                        val row = frameIndex / columns
                        drawImage(
                            image = activeSheet,
                            srcOffset = IntOffset(col * frameW, row * frameH),
                            srcSize = IntSize(frameW, frameH),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt())
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(OemColors.Surface.copy(alpha = 0.85f))
                    .clickable(onClick = onDisable),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
