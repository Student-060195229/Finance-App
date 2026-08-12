package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.WarningAmber

@Composable
fun ScoreMeter(
    score: Int,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.toFloat(),
        animationSpec = tween(durationMillis = 800)
    )

    val color = when {
        score >= 80 -> EmeraldGreen
        score >= 50 -> WarningAmber
        else -> CoralRed
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val canvasWidth = size.width
            val canvasHeight = size.height
            val center = Offset(canvasWidth / 2f, canvasHeight / 2f)
            val radius = (canvasWidth.coerceAtMost(canvasHeight) / 2f) - strokeWidth

            // Draw Background track (Arc of 270 degrees from 135 to 45)
            drawArc(
                color = Color.LightGray.copy(alpha = 0.2f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                size = Size(radius * 2, radius * 2),
                topLeft = Offset(center.x - radius, center.y - radius)
            )

            // Draw Active track
            val sweepAngle = (animatedScore / 100f) * 270f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(CoralRed, WarningAmber, EmeraldGreen),
                    center = center
                ),
                startAngle = 135f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                size = Size(radius * 2, radius * 2),
                topLeft = Offset(center.x - radius, center.y - radius)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = when {
                    score >= 80 -> "SEHAT/PRIMA"
                    score >= 50 -> "SENSITIF/MEDIUM"
                    else -> "KRITIS"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.secondary,
                    letterSpacing = 2.sp
                )
            )
        }
    }
}

@Composable
fun SimplePieChart(
    data: Map<String, Double>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    val total = data.values.sum().coerceAtLeast(1.0)
    val entries = data.toList()

    Row(
        modifier = modifier.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(110.dp)) {
            var startAngle = 0f
            entries.forEachIndexed { idx, entry ->
                val sweepAngle = ((entry.second / total) * 360f).toFloat()
                drawArc(
                    color = colors.getOrElse(idx) { Color.Gray },
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = true,
                    size = Size(size.width, size.height)
                )
                startAngle += sweepAngle
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(verticalArrangement = Arrangement.Center) {
            entries.forEachIndexed { idx, entry ->
                val slicePercentage = (entry.second / total) * 100.0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(colors.getOrElse(idx) { Color.Gray }, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${entry.first}: ${String.format("%.1f%%", slicePercentage)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun SimpleBarChart(
    data: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val maxVal = data.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0

    Column(modifier = modifier) {
        Canvas(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)) {
            val width = size.width
            val height = size.height
            val paddingRatio = 0.3f
            
            val itemWidth = width / data.size
            val barWidth = itemWidth * (1f - paddingRatio)

            data.forEachIndexed { idx, valAmount ->
                val barHeight = ((valAmount / maxVal) * height).toFloat()
                val left = (idx * itemWidth) + (itemWidth * paddingRatio / 2f)
                val top = height - barHeight
                
                // Draw rounded bar with gradient
                val rect = Size(barWidth, barHeight)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(EmeraldGreen, EmeraldGreen.copy(alpha = 0.5f))
                    ),
                    topLeft = Offset(left, top),
                    size = rect,
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.width(55.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SimpleLineChart(
    points: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val maxVal = points.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val minVal = points.minOrNull() ?: 0.0
    val diff = (maxVal - minVal).coerceAtLeast(1.0)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val stepX = width / (points.size - 1).coerceAtLeast(1)

        val path = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, pt ->
            val ratio = ((pt - minVal) / diff).toFloat()
            val x = idx * stepX
            val y = height - (ratio * height)

            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.size - 1) {
                fillPath.lineTo(x, height)
                fillPath.close()
            }
        }

        // Draw Area Fill gradient
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(EmeraldGreen.copy(alpha = 0.35f), Color.Transparent)
            )
        )

        // Draw Line
        drawPath(
            path = path,
            color = EmeraldGreen,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Draw points
        points.forEachIndexed { idx, pt ->
            val ratio = ((pt - minVal) / diff).toFloat()
            val x = idx * stepX
            val y = height - (ratio * height)
            drawCircle(
                color = EmeraldGreen,
                radius = 4.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
