package com.starrycamping.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starrycamping.app.ui.theme.*

@Composable
fun StarGauge(
    score: Int,
    grade: String,
    size: Dp = 200.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = score / 100f,
        animationSpec = tween(durationMillis = 1200, easing = { t ->
            // EaseOutCubic
            1f - (1f - t) * (1f - t) * (1f - t)
        }),
        label = "gaugeProgress"
    )

    val arcColor = when {
        score >= 80 -> ScoreExcellent
        score >= 60 -> ScoreGood
        score >= 40 -> ScoreFair
        else -> ScorePoor
    }

    val gradeColor = arcColor

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 18.dp.toPx()
            val padding = strokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - padding * 2, this.size.height - padding * 2)
            val topLeft = Offset(padding, padding)

            // Background track
            drawArc(
                color = NavyBorder,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeWidth, cap = StrokeCap.Round)
            )

            // Glow effect
            drawArc(
                color = arcColor.copy(alpha = 0.25f),
                startAngle = 150f,
                sweepAngle = 240f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeWidth * 2.2f, cap = StrokeCap.Round)
            )

            // Score arc
            drawArc(
                color = arcColor,
                startAngle = 150f,
                sweepAngle = 240f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeWidth, cap = StrokeCap.Round)
            )

            // Tip dot at the end of the arc
            if (animatedProgress > 0.02f) {
                val angleRad = Math.toRadians((150.0 + 240.0 * animatedProgress)).toFloat()
                val cx = center.x + (arcSize.width / 2f) * cos(angleRad)
                val cy = center.y + (arcSize.height / 2f) * sin(angleRad)
                drawCircle(color = arcColor, radius = strokeWidth / 2f + 2.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(cx, cy))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = 12.dp)
        ) {
            Text(
                text = "${score}점",
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = grade,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = gradeColor
            )
        }
    }
}
