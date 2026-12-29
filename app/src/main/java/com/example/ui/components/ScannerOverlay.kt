package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ScannerOverlay(
    isFlashOn: Boolean,
    onToggleFlash: () -> Unit,
    zoomRatio: Float,
    onZoomChange: (Float) -> Unit,
    onOpenGallery: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_laser")
    val laserPosition by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_pos"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val scanBoxSize = 270.dp
        val cornerLength = 32.dp
        val cornerRadius = 16.dp
        val cornerThickness = 4.dp

        // Dark Camera Scrim with Cutout Window
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val boxWidthPx = scanBoxSize.toPx()
            val left = (canvasWidth - boxWidthPx) / 2f
            val top = (canvasHeight - boxWidthPx) / 2f - 40.dp.toPx()
            val right = left + boxWidthPx
            val bottom = top + boxWidthPx
            val radiusPx = cornerRadius.toPx()

            // Draw dark backdrop
            drawRect(color = Color.Black.copy(alpha = 0.65f))

            // Cutout
            val path = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(left, top, right, bottom),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                )
            }
            drawPath(path = path, color = Color.Transparent, blendMode = BlendMode.Clear)

            // Inner subtle border
            drawRoundRect(
                color = Color.White.copy(alpha = 0.15f),
                topLeft = Offset(left, top),
                size = Size(boxWidthPx, boxWidthPx),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.dp.toPx())
            )

            // Fizzo Blue Corner Accents
            val cLengthPx = cornerLength.toPx()
            val cThicknessPx = cornerThickness.toPx()
            val blue = FizzoBlue

            // Top-Left Corner
            drawPath(
                path = Path().apply {
                    moveTo(left, top + cLengthPx)
                    lineTo(left, top + radiusPx)
                    arcTo(Rect(left, top, left + radiusPx * 2, top + radiusPx * 2), 180f, 90f, false)
                    lineTo(left + cLengthPx, top)
                },
                color = blue,
                style = Stroke(width = cThicknessPx)
            )

            // Top-Right Corner
            drawPath(
                path = Path().apply {
                    moveTo(right - cLengthPx, top)
                    lineTo(right - radiusPx, top)
                    arcTo(Rect(right - radiusPx * 2, top, right, top + radiusPx * 2), 270f, 90f, false)
                    lineTo(right, top + cLengthPx)
                },
                color = blue,
                style = Stroke(width = cThicknessPx)
            )

            // Bottom-Left Corner
            drawPath(
                path = Path().apply {
                    moveTo(left, bottom - cLengthPx)
                    lineTo(left, bottom - radiusPx)
                    arcTo(Rect(left, bottom - radiusPx * 2, left + radiusPx * 2, bottom), 180f, -90f, false)
                    lineTo(left + cLengthPx, bottom)
                },
                color = blue,
                style = Stroke(width = cThicknessPx)
            )

            // Bottom-Right Corner
            drawPath(
                path = Path().apply {
                    moveTo(right - cLengthPx, bottom)
                    lineTo(right - radiusPx, bottom)
                    arcTo(Rect(right - radiusPx * 2, bottom - radiusPx * 2, right, bottom), 90f, -90f, false)
                    lineTo(right, bottom - cLengthPx)
                },
                color = blue,
                style = Stroke(width = cThicknessPx)
            )

            // Futuristic Luminous Scan Laser Beam
            val currentLaserY = top + (boxWidthPx * laserPosition)
            val beamHeight = 24.dp.toPx()
            val beamBrush = Brush.verticalGradient(
                colors = listOf(
                    blue.copy(alpha = 0f),
                    blue.copy(alpha = 0.35f),
                    blue.copy(alpha = 0.9f),
                    blue.copy(alpha = 0.35f),
                    blue.copy(alpha = 0f)
                ),
                startY = currentLaserY - beamHeight / 2,
                endY = currentLaserY + beamHeight / 2
            )
            drawRect(
                brush = beamBrush,
                topLeft = Offset(left + 6.dp.toPx(), currentLaserY - beamHeight / 2),
                size = Size(boxWidthPx - 12.dp.toPx(), beamHeight)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(left + 10.dp.toPx(), currentLaserY),
                end = Offset(right - 10.dp.toPx(), currentLaserY),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Top App Bar Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.5f),
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("scanner_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }

            Text(
                text = "Scan QR or Barcode",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.5f),
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = onOpenGallery,
                    modifier = Modifier.testTag("scanner_gallery_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = "Gallery",
                        tint = Color.White
                    )
                }
            }
        }

        // Guidance Label & Controls at Bottom
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            // Hint badge
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.6f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Text(
                    text = "Align the code inside the frame",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE2E8F0),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Zoom Controller Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = { onZoomChange((zoomRatio - 0.2f).coerceAtLeast(0f)) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Zoom out",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Slider(
                    value = zoomRatio,
                    onValueChange = onZoomChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = FizzoBlue,
                        activeTrackColor = FizzoBlue,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                IconButton(
                    onClick = { onZoomChange((zoomRatio + 0.2f).coerceAtMost(1f)) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Zoom in",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Bottom Action Controls (Flash)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Flash button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = if (isFlashOn) FizzoBlue else Color.Black.copy(alpha = 0.6f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isFlashOn) FizzoBlue else Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.size(54.dp)
                    ) {
                        IconButton(
                            onClick = onToggleFlash,
                            modifier = Modifier.testTag("scanner_flash_toggle")
                        ) {
                            Icon(
                                imageVector = if (isFlashOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = if (isFlashOn) "Flash ON" else "Flash OFF",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isFlashOn) "Flash ON" else "Flash OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }
    }
}
