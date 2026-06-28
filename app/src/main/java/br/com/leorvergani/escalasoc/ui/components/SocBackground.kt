package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun SocPremiumBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060B14))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF123E93).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(180f, 0f),
                    radius = 720f
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF6D28D9).copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(920f, 620f),
                    radius = 840f
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dotColor = Color.White.copy(alpha = 0.055f)
            val lineColor = Color(0xFF60A5FA).copy(alpha = 0.07f)

            for (x in 24 until size.width.toInt() step 52) {
                for (y in 32 until size.height.toInt() step 72) {
                    val offset = ((x + y) % 19).toFloat()
                    drawCircle(dotColor, radius = 1.15f, center = Offset(x + offset, y.toFloat()))
                }
            }

            drawLine(lineColor, Offset(size.width * 0.10f, size.height * 0.18f), Offset(size.width * 0.86f, size.height * 0.08f), 1f)
            drawLine(lineColor, Offset(size.width * 0.20f, size.height * 0.72f), Offset(size.width * 0.92f, size.height * 0.58f), 1f)
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.08f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.90f, size.height * 0.08f),
                style = Stroke(width = 1.3f)
            )
        }
        content()
    }
}
