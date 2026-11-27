package com.example.verdantacre.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun SiloBuildingIcon(
    level: Int = 1,
    modifier: Modifier = Modifier,
) {
    val domeColor = when {
        level >= 3 -> Color(0xFFFFB300) // Gold dome at Lv 3
        level == 2 -> Color(0xFF78909C) // Steel-blue dome at Lv 2
        else -> Color(0xFF90A4AE)       // Classic galvanized silver dome at Lv 1
    }
    val domeHighlight = when {
        level >= 3 -> Color(0xFFFFE082)
        level == 2 -> Color(0xFFB0BEC5)
        else -> Color(0xFFCFD8DC)
    }
    val bodyMain = Color(0xFFC62828)      // Barn-red silo cylinder
    val bodyHighlight = Color(0xFFE53935) // Left cylindrical highlight
    val bodyShadow = Color(0xFF8E0000)    // Right cylindrical shadow
    val bandColor = if (level >= 3) Color(0xFFFFD54F) else Color(0xFFECEFF1)
    val chuteColor = Color(0xFFB0BEC5)
    val foundationColor = Color(0xFF546E7A)
    val doorColor = Color(0xFF3E2723)
    val outlineColor = Color(0xFF37474F)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.045f).coerceAtLeast(1f)

        val towerLeft = w * 0.22f
        val towerWidth = w * 0.48f
        val towerRight = towerLeft + towerWidth
        val domeTop = h * 0.12f
        val domeHeight = h * 0.26f
        val bodyTop = domeTop + domeHeight * 0.5f
        val baseBottom = h * 0.90f
        val bodyHeight = baseBottom - bodyTop

        // Roof finial / cap nub on top of dome
        drawCircle(
            color = domeColor,
            radius = w * 0.055f,
            center = Offset(towerLeft + towerWidth / 2f, domeTop)
        )

        // Domed metallic roof (half-ellipse / arc)
        drawArc(
            color = domeColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(towerLeft, domeTop),
            size = Size(towerWidth, domeHeight)
        )
        // Subtle specular highlight on left side of dome
        drawArc(
            color = domeHighlight,
            startAngle = 195f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(towerLeft + towerWidth * 0.12f, domeTop + domeHeight * 0.14f),
            size = Size(towerWidth * 0.76f, domeHeight * 0.72f),
            style = Stroke(width = strokeW * 1.1f)
        )

        // Side grain chute attached to right edge of silo
        val chuteLeft = towerRight - w * 0.02f
        val chuteWidth = w * 0.14f
        drawRoundRect(
            color = chuteColor,
            topLeft = Offset(chuteLeft, bodyTop + bodyHeight * 0.08f),
            size = Size(chuteWidth, bodyHeight * 0.84f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(chuteLeft, bodyTop + bodyHeight * 0.08f),
            size = Size(chuteWidth, bodyHeight * 0.84f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
            style = Stroke(width = strokeW * 0.8f)
        )

        // Main cylindrical silo body
        drawRect(
            color = bodyMain,
            topLeft = Offset(towerLeft, bodyTop),
            size = Size(towerWidth, bodyHeight)
        )
        // Left cylindrical highlight strip
        drawRect(
            color = bodyHighlight,
            topLeft = Offset(towerLeft + towerWidth * 0.08f, bodyTop),
            size = Size(towerWidth * 0.22f, bodyHeight)
        )
        // Right cylindrical shadow strip
        drawRect(
            color = bodyShadow,
            topLeft = Offset(towerRight - towerWidth * 0.18f, bodyTop),
            size = Size(towerWidth * 0.18f, bodyHeight)
        )

        // Horizontal metal reinforcement hoop bands
        val bandYs = listOf(0.02f, 0.28f, 0.54f, 0.78f)
        for (frac in bandYs) {
            val y = bodyTop + bodyHeight * frac
            drawLine(
                color = bandColor,
                start = Offset(towerLeft, y),
                end = Offset(towerRight, y),
                strokeWidth = (h * 0.04f).coerceAtLeast(1.2f)
            )
        }

        // Upper ventilation hatch / window
        val windowW = towerWidth * 0.30f
        val windowH = bodyHeight * 0.16f
        val windowLeft = towerLeft + (towerWidth - windowW) / 2f
        val windowTop = bodyTop + bodyHeight * 0.10f
        drawRoundRect(
            color = Color(0xFF263238),
            topLeft = Offset(windowLeft, windowTop),
            size = Size(windowW, windowH),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = bandColor,
            topLeft = Offset(windowLeft, windowTop),
            size = Size(windowW, windowH),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = Stroke(width = strokeW * 0.75f)
        )

        // Lower arched loading door
        val doorW = towerWidth * 0.36f
        val doorH = bodyHeight * 0.24f
        val doorLeft = towerLeft + (towerWidth - doorW) / 2f
        val doorTop = baseBottom - doorH
        drawRoundRect(
            color = doorColor,
            topLeft = Offset(doorLeft, doorTop),
            size = Size(doorW, doorH),
            cornerRadius = CornerRadius(doorW * 0.45f, doorW * 0.45f)
        )

        // Tower & dome crisp outline
        drawRect(
            color = outlineColor,
            topLeft = Offset(towerLeft, bodyTop),
            size = Size(towerWidth, bodyHeight),
            style = Stroke(width = strokeW * 0.9f)
        )
        drawArc(
            color = outlineColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(towerLeft, domeTop),
            size = Size(towerWidth, domeHeight),
            style = Stroke(width = strokeW * 0.9f)
        )

        // Concrete foundation slab at the bottom
        drawRoundRect(
            color = foundationColor,
            topLeft = Offset(w * 0.14f, baseBottom - h * 0.02f),
            size = Size(w * 0.72f, h * 0.09f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    }
}
