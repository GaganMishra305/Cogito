package com.cogito.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cogito.app.ui.theme.ClimberFlagColor
import com.cogito.app.ui.theme.MountainPeakSnow
import kotlin.math.roundToInt

@Composable
fun MountainVisual(
    coveragePercent: Float,
    modifier: Modifier = Modifier,
    height: Dp = 100.dp,
    width: Dp = 120.dp,
    showLabel: Boolean = true
) {
    val animatedCoverage by animateFloatAsState(
        targetValue = coveragePercent.coerceIn(0f, 100f),
        animationSpec = tween(durationMillis = 800),
        label = "coverageAnimation"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier
            .width(width)
            .height(height),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            // Mountain peak coordinates
            val peakX = canvasWidth * 0.52f
            val peakY = canvasHeight * 0.12f

            // Left base, shoulder, peak, right base
            val leftBaseX = canvasWidth * 0.05f
            val leftBaseY = canvasHeight * 0.95f

            val shoulderX = canvasWidth * 0.28f
            val shoulderY = canvasHeight * 0.45f

            val rightShoulderX = canvasWidth * 0.76f
            val rightShoulderY = canvasHeight * 0.55f

            val rightBaseX = canvasWidth * 0.95f
            val rightBaseY = canvasHeight * 0.95f

            // Complete mountain silhouette path
            val mountainPath = Path().apply {
                moveTo(leftBaseX, leftBaseY)
                lineTo(shoulderX, shoulderY)
                lineTo(peakX, peakY)
                lineTo(rightShoulderX, rightShoulderY)
                lineTo(rightBaseX, rightBaseY)
                close()
            }

            // Draw mountain background base (unclimbed area)
            drawPath(
                path = mountainPath,
                color = surfaceVariant.copy(alpha = 0.5f)
            )

            // Draw elevation progress fill (clipped to mountain silhouette)
            val fillHeightFraction = (animatedCoverage / 100f)
            val fillTopY = leftBaseY - (fillHeightFraction * (leftBaseY - peakY))

            clipPath(mountainPath) {
                // Gradient fill from mountain bottom up to fillTopY
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.9f),
                            primaryColor.copy(alpha = 0.5f)
                        ),
                        startY = fillTopY,
                        endY = leftBaseY
                    ),
                    topLeft = Offset(0f, fillTopY),
                    size = androidx.compose.ui.geometry.Size(canvasWidth, canvasHeight - fillTopY)
                )

                // Snow cap at the summit (always visible when coverage > 0 or as mountain peak)
                val snowCapPath = Path().apply {
                    moveTo(peakX - (canvasWidth * 0.14f), peakY + (canvasHeight * 0.18f))
                    lineTo(peakX, peakY)
                    lineTo(peakX + (canvasWidth * 0.14f), peakY + (canvasHeight * 0.20f))
                    lineTo(peakX + (canvasWidth * 0.06f), peakY + (canvasHeight * 0.25f))
                    lineTo(peakX, peakY + (canvasHeight * 0.22f))
                    lineTo(peakX - (canvasWidth * 0.07f), peakY + (canvasHeight * 0.26f))
                    close()
                }
                drawPath(snowCapPath, color = MountainPeakSnow.copy(alpha = 0.85f))
            }

            // Draw outline of mountain
            drawPath(
                path = mountainPath,
                color = outlineColor.copy(alpha = 0.6f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )

            // Draw climbing path ridge
            val ridgePath = Path().apply {
                moveTo(shoulderX, shoulderY)
                lineTo(peakX, peakY)
            }
            drawPath(
                path = ridgePath,
                color = outlineColor.copy(alpha = 0.4f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
            )

            // Calculate climber marker position along the left-to-peak ridge
            val climberProgress = (animatedCoverage / 100f).coerceIn(0f, 1f)
            val climberX = leftBaseX + (peakX - leftBaseX) * climberProgress
            val climberY = leftBaseY - (leftBaseY - peakY) * climberProgress

            // Climber dot marker
            drawCircle(
                color = ClimberFlagColor,
                radius = 4.dp.toPx(),
                center = Offset(climberX, climberY)
            )
            drawCircle(
                color = Color.White,
                radius = 2.dp.toPx(),
                center = Offset(climberX, climberY)
            )

            // If 100% summit reached, draw summit flag
            if (animatedCoverage >= 99f) {
                drawLine(
                    color = ClimberFlagColor,
                    start = Offset(peakX, peakY),
                    end = Offset(peakX, peakY - 14.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val flagPath = Path().apply {
                    moveTo(peakX, peakY - 14.dp.toPx())
                    lineTo(peakX + 10.dp.toPx(), peakY - 10.dp.toPx())
                    lineTo(peakX, peakY - 6.dp.toPx())
                    close()
                }
                drawPath(flagPath, color = ClimberFlagColor)
            }
        }

        if (showLabel) {
            Text(
                text = "${animatedCoverage.roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}
