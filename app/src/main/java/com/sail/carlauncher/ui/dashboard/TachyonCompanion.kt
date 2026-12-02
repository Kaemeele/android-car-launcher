package com.sail.carlauncher.ui.dashboard

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun TachyonCompanion(
    onDisable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current

    var idleBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var patBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isPatting by remember { mutableStateOf(false) }
    var frameIndex by remember { mutableIntStateOf(0) }

    if (!isInPreview) {
        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = 2
                }
                val idle = BitmapFactory.decodeResource(context.resources, R.drawable.tachyon_idle, options)
                val pat = BitmapFactory.decodeResource(context.resources, R.drawable.tachyon_pat, options)
                idleBitmap = idle?.asImageBitmap()
                patBitmap = pat?.asImageBitmap()
            }
        }

        LaunchedEffect(isPatting, idleBitmap, patBitmap) {
            val totalFrames = if (isPatting) 35 else 44
            frameIndex = 0
            while (true) {
                delay(42L)
                if (frameIndex + 1 >= totalFrames) {
                    if (isPatting) {
                        isPatting = false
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
        modifier = modifier
            .size(128.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!isPatting) {
                    isPatting = true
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
            val activeSheet = if (isPatting) patBitmap ?: idleBitmap else idleBitmap
            if (activeSheet != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val columns = 10
                    val frameW = activeSheet.width / columns
                    val rows = if (isPatting) 4 else 5
                    val frameH = activeSheet.height / rows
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
