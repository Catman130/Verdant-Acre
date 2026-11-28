package com.example.verdantacre.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CropArtType {
    WHEAT,
    CARROT,
    POTATO,
    TOMATO,
    CORN,
    PUMPKIN,
    STRAWBERRY,
    ONION,
    BROCCOLI,
    BELL_PEPPER,
    EGGPLANT,
    WATERMELON,
    SUNFLOWER,
    GRAPE,
    PINEAPPLE,
    SUGARCANE,
    COTTON,
    COFFEE,
    DRAGONFRUIT,
    CACAO,
    MUSHROOM,
    GOLDEN_APPLE,
    STARFRUIT,
    ANCIENT_SEED
}

data class CropVisualSpec(
    val artType: CropArtType,
    val growingColor: Color,
    val ripeColor: Color,
    val accentColor: Color,
    val leafColor: Color = Color(0xFF43A047)
)

object CropVisualRegistry {
    private val specs: Map<String, CropVisualSpec> = mapOf(
        // Tier 0
        "wheat" to CropVisualSpec(CropArtType.WHEAT, Color(0xFF8BC34A), Color(0xFFFBC02D), Color(0xFFFFF59D), Color(0xFF558B2F)),
        "carrot" to CropVisualSpec(CropArtType.CARROT, Color(0xFFFFB74D), Color(0xFFFF6D00), Color(0xFFE65100), Color(0xFF43A047)),
        "potato" to CropVisualSpec(CropArtType.POTATO, Color(0xFFD7CCC8), Color(0xFFC89B5B), Color(0xFF8D6E63), Color(0xFF558B2F)),
        "tomato" to CropVisualSpec(CropArtType.TOMATO, Color(0xFF9CCC65), Color(0xFFE53935), Color(0xFFFFCDD2), Color(0xFF2E7D32)),
        "corn" to CropVisualSpec(CropArtType.CORN, Color(0xFFAED581), Color(0xFFFFD600), Color(0xFFFFF59D), Color(0xFF43A047)),
        "pumpkin" to CropVisualSpec(CropArtType.PUMPKIN, Color(0xFF7CB342), Color(0xFFFB8C00), Color(0xFFEF6C00), Color(0xFF2E7D32)),

        // Tier 1
        "strawberry" to CropVisualSpec(CropArtType.STRAWBERRY, Color(0xFFC5E1A5), Color(0xFFD81B60), Color(0xFFFFEB3B), Color(0xFF388E3C)),
        "onion" to CropVisualSpec(CropArtType.ONION, Color(0xFFE1BEE7), Color(0xFF8E24AA), Color(0xFFCE93D8), Color(0xFF66BB6A)),
        "broccoli" to CropVisualSpec(CropArtType.BROCCOLI, Color(0xFF81C784), Color(0xFF2E7D32), Color(0xFF66BB6A), Color(0xFF8BC34A)),
        "bell_pepper" to CropVisualSpec(CropArtType.BELL_PEPPER, Color(0xFF9CCC65), Color(0xFFF4511E), Color(0xFFFFAB91), Color(0xFF388E3C)),
        "eggplant" to CropVisualSpec(CropArtType.EGGPLANT, Color(0xFFB39DDB), Color(0xFF5E35B1), Color(0xFF9575CD), Color(0xFF43A047)),
        "watermelon" to CropVisualSpec(CropArtType.WATERMELON, Color(0xFF81C784), Color(0xFF2E7D32), Color(0xFF1B5E20), Color(0xFF4CAF50)),

        // Tier 2
        "sunflower" to CropVisualSpec(CropArtType.SUNFLOWER, Color(0xFF8BC34A), Color(0xFFFFCA28), Color(0xFF5D4037), Color(0xFF388E3C)),
        "grape" to CropVisualSpec(CropArtType.GRAPE, Color(0xFFA5D6A7), Color(0xFF7B1FA2), Color(0xFFCE93D8), Color(0xFF43A047)),
        "pineapple" to CropVisualSpec(CropArtType.PINEAPPLE, Color(0xFF9CCC65), Color(0xFFFFB300), Color(0xFFEF6C00), Color(0xFF2E7D32)),
        "sugarcane" to CropVisualSpec(CropArtType.SUGARCANE, Color(0xFF81C784), Color(0xFF26A69A), Color(0xFFB2DFDB), Color(0xFF66BB6A)),
        "cotton" to CropVisualSpec(CropArtType.COTTON, Color(0xFF81C784), Color(0xFFFAFAFA), Color(0xFFE0E0E0), Color(0xFF5D4037)),
        "coffee" to CropVisualSpec(CropArtType.COFFEE, Color(0xFF8BC34A), Color(0xFF6D4C41), Color(0xFFD32F2F), Color(0xFF2E7D32)),

        // Tier 3
        "dragonfruit" to CropVisualSpec(CropArtType.DRAGONFRUIT, Color(0xFF81C784), Color(0xFFEC407A), Color(0xFF76FF03), Color(0xFF43A047)),
        "cacao" to CropVisualSpec(CropArtType.CACAO, Color(0xFFAED581), Color(0xFF8D4E23), Color(0xFFFFB74D), Color(0xFF2E7D32)),
        "truffle_mushroom" to CropVisualSpec(CropArtType.MUSHROOM, Color(0xFFA1887F), Color(0xFF5D4037), Color(0xFFFFE082), Color(0xFFD7CCC8)),
        "golden_apple" to CropVisualSpec(CropArtType.GOLDEN_APPLE, Color(0xFFA5D6A7), Color(0xFFFFC107), Color(0xFFFFF9C4), Color(0xFF43A047)),
        "starfruit" to CropVisualSpec(CropArtType.STARFRUIT, Color(0xFFC5E1A5), Color(0xFFFFD54F), Color(0xFFFFF59D), Color(0xFF558B2F)),
        "ancient_seed" to CropVisualSpec(CropArtType.ANCIENT_SEED, Color(0xFF7E57C2), Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFF512DA8))
    )

    fun getSpec(cropId: String): CropVisualSpec? = specs[cropId]
    fun hasVisual(cropId: String): Boolean = specs.containsKey(cropId)
}

@Composable
fun CropGraphic(
    cropId: String,
    isReady: Boolean,
    growthRatio: Float = if (isReady) 1f else 0.5f,
    modifier: Modifier = Modifier,
) {
    val spec = CropVisualRegistry.getSpec(cropId) ?: CropVisualSpec(
        artType = CropArtType.WHEAT,
        growingColor = Color(0xFF8BC34A),
        ripeColor = Color(0xFFFBC02D),
        accentColor = Color(0xFFFFF59D)
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val clampedRatio = growthRatio.coerceIn(0f, 1f)
        val stageScale = if (isReady) 1f else (0.76f + 0.18f * clampedRatio)

        // Subtle dark soil mound while growing so the crop visibly emerges from the plot
        if (!isReady) {
            drawOval(
                color = Color(0xFF4E342E),
                topLeft = Offset(w * 0.14f, h * 0.76f),
                size = Size(w * 0.72f, h * 0.20f)
            )
        } else {
            // Soft warm halo behind fully grown crop so ready plots stand out cleanly without a star badge
            drawCircle(
                color = Color(0x33FFF59D),
                radius = minOf(w, h) * 0.48f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
        }

        scale(
            scaleX = stageScale,
            scaleY = stageScale,
            pivot = Offset(w * 0.5f, h * 0.88f)
        ) {
            when (spec.artType) {
                CropArtType.WHEAT -> drawWheat(spec, isReady)
                CropArtType.CARROT -> drawCarrot(spec, isReady)
                CropArtType.POTATO -> drawPotato(spec, isReady)
                CropArtType.TOMATO -> drawTomato(spec, isReady)
                CropArtType.CORN -> drawCorn(spec, isReady)
                CropArtType.PUMPKIN -> drawPumpkin(spec, isReady)
                CropArtType.STRAWBERRY -> drawStrawberry(spec, isReady)
                CropArtType.ONION -> drawOnion(spec, isReady)
                CropArtType.BROCCOLI -> drawBroccoli(spec, isReady)
                CropArtType.BELL_PEPPER -> drawBellPepper(spec, isReady)
                CropArtType.EGGPLANT -> drawEggplant(spec, isReady)
                CropArtType.WATERMELON -> drawWatermelon(spec, isReady)
                CropArtType.SUNFLOWER -> drawSunflower(spec, isReady)
                CropArtType.GRAPE -> drawGrape(spec, isReady)
                CropArtType.PINEAPPLE -> drawPineapple(spec, isReady)
                CropArtType.SUGARCANE -> drawSugarcane(spec, isReady)
                CropArtType.COTTON -> drawCotton(spec, isReady)
                CropArtType.COFFEE -> drawCoffee(spec, isReady)
                CropArtType.DRAGONFRUIT -> drawDragonfruit(spec, isReady)
                CropArtType.CACAO -> drawCacao(spec, isReady)
                CropArtType.MUSHROOM -> drawMushroom(spec, isReady)
                CropArtType.GOLDEN_APPLE -> drawGoldenApple(spec, isReady)
                CropArtType.STARFRUIT -> drawStarfruit(spec, isReady)
                CropArtType.ANCIENT_SEED -> drawAncientSeed(spec, isReady)
            }
        }
    }
}

private fun DrawScope.drawWheat(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val headColor = if (isReady) spec.ripeColor else spec.growingColor
    val stalkColor = if (isReady) Color(0xFFD4A017) else spec.leafColor
    val stalks = listOf(0.28f to -0.10f, 0.50f to 0f, 0.72f to 0.10f)

    for ((baseXFrac, lean) in stalks) {
        val baseX = w * baseXFrac
        val topX = w * (baseXFrac + lean)
        val topY = if (isReady) h * 0.16f else h * 0.34f
        drawLine(
            color = stalkColor,
            start = Offset(baseX, h * 0.88f),
            end = Offset(topX, topY),
            strokeWidth = (w * 0.06f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round
        )
        val kernelCount = if (isReady) 4 else 2
        val kernelR = if (isReady) w * 0.075f else w * 0.055f
        for (i in 0 until kernelCount) {
            val t = i * 0.16f
            val kx = topX + (baseX - topX) * t
            val ky = topY + (h * 0.88f - topY) * t
            drawOval(
                color = headColor,
                topLeft = Offset(kx - kernelR, ky - kernelR * 0.6f),
                size = Size(kernelR * 2f, kernelR * 1.4f)
            )
            if (isReady && i == 0) {
                drawCircle(color = spec.accentColor, radius = kernelR * 0.45f, center = Offset(kx, ky))
            }
        }
    }
}

private fun DrawScope.drawCarrot(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val leafTopY = if (isReady) h * 0.10f else h * 0.24f
    val shoulderY = if (isReady) h * 0.34f else h * 0.66f

    // Feathery green carrot tops
    val fronds = listOf(0.30f, 0.50f, 0.70f)
    for (fx in fronds) {
        drawLine(
            color = spec.leafColor,
            start = Offset(w * 0.50f, shoulderY + h * 0.04f),
            end = Offset(w * fx, leafTopY),
            strokeWidth = (w * 0.08f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
    }

    if (isReady) {
        // Full plump orange tapered carrot
        val carrotPath = Path().apply {
            moveTo(w * 0.28f, shoulderY)
            quadraticTo(w * 0.50f, shoulderY - h * 0.08f, w * 0.72f, shoulderY)
            lineTo(w * 0.54f, h * 0.90f)
            quadraticTo(w * 0.50f, h * 0.94f, w * 0.46f, h * 0.90f)
            close()
        }
        drawPath(carrotPath, color = spec.ripeColor)
        // Horizontal carrot ridges
        for (ry in listOf(0.48f, 0.62f, 0.75f)) {
            drawLine(
                color = spec.accentColor,
                start = Offset(w * 0.39f, h * ry),
                end = Offset(w * 0.56f, h * ry),
                strokeWidth = (w * 0.04f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
        }
    } else {
        // Small orange shoulder peeking out of soil mound
        drawArc(
            color = spec.growingColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.32f, shoulderY - h * 0.02f),
            size = Size(w * 0.36f, h * 0.26f)
        )
    }
}

private fun DrawScope.drawPotato(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Green foliage shoots
    drawLine(spec.leafColor, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.30f, h * 0.26f), (w * 0.08f).coerceAtLeast(2f), StrokeCap.Round)
    drawLine(spec.leafColor, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.70f, h * 0.28f), (w * 0.08f).coerceAtLeast(2f), StrokeCap.Round)
    drawCircle(spec.leafColor, radius = w * 0.12f, center = Offset(w * 0.30f, h * 0.26f))
    drawCircle(spec.leafColor, radius = w * 0.12f, center = Offset(w * 0.70f, h * 0.28f))

    if (isReady) {
        // Plump golden-brown potatoes
        drawOval(spec.ripeColor, Offset(w * 0.16f, h * 0.44f), Size(w * 0.46f, h * 0.36f))
        drawOval(Color(0xFFD7A86E), Offset(w * 0.42f, h * 0.52f), Size(w * 0.44f, h * 0.34f))
        // Potato eyes
        drawCircle(spec.accentColor, w * 0.035f, Offset(w * 0.32f, h * 0.58f))
        drawCircle(spec.accentColor, w * 0.035f, Offset(w * 0.46f, h * 0.64f))
        drawCircle(spec.accentColor, w * 0.035f, Offset(w * 0.66f, h * 0.68f))
    } else {
        // Small pale tuber peeking from soil
        drawOval(spec.growingColor, Offset(w * 0.34f, h * 0.62f), Size(w * 0.32f, h * 0.22f))
    }
}

private fun DrawScope.drawTomato(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Bushy tomato plant backdrop
    drawCircle(spec.leafColor, w * 0.26f, Offset(w * 0.50f, h * 0.52f))
    drawCircle(spec.leafColor, w * 0.20f, Offset(w * 0.28f, h * 0.58f))
    drawCircle(spec.leafColor, w * 0.20f, Offset(w * 0.72f, h * 0.58f))
    drawLine(Color(0xFF1B5E20), Offset(w * 0.50f, h * 0.86f), Offset(w * 0.50f, h * 0.36f), (w * 0.07f).coerceAtLeast(1.8f))

    val fruitColor = if (isReady) spec.ripeColor else spec.growingColor
    val r = if (isReady) w * 0.17f else w * 0.10f
    val centers = listOf(Offset(w * 0.34f, h * 0.52f), Offset(w * 0.66f, h * 0.54f), Offset(w * 0.50f, h * 0.34f))
    for (c in centers) {
        drawCircle(fruitColor, r, c)
        if (isReady) {
            drawCircle(spec.accentColor, r * 0.28f, Offset(c.x - r * 0.32f, c.y - r * 0.32f))
        }
        drawCircle(Color(0xFF1B5E20), r * 0.22f, Offset(c.x, c.y - r * 0.85f))
    }
}

private fun DrawScope.drawCorn(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val topY = if (isReady) h * 0.14f else h * 0.34f
    // Corn stalk
    drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.88f), Offset(w * 0.50f, topY), (w * 0.09f).coerceAtLeast(2f), StrokeCap.Round)
    // Arching leaves
    drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.18f, h * 0.44f), (w * 0.09f).coerceAtLeast(2f), StrokeCap.Round)
    drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.82f, h * 0.44f), (w * 0.09f).coerceAtLeast(2f), StrokeCap.Round)

    if (isReady) {
        // Golden corn cob + silk tassel
        drawOval(spec.ripeColor, Offset(w * 0.34f, h * 0.22f), Size(w * 0.32f, h * 0.52f))
        for (ky in listOf(0.34f, 0.46f, 0.58f)) {
            drawLine(spec.accentColor, Offset(w * 0.39f, h * ky), Offset(w * 0.61f, h * ky), (w * 0.04f).coerceAtLeast(1.2f))
        }
        drawLine(Color(0xFFD7CCC8), Offset(w * 0.50f, h * 0.22f), Offset(w * 0.44f, h * 0.10f), (w * 0.04f).coerceAtLeast(1.2f))
        drawLine(Color(0xFFD7CCC8), Offset(w * 0.50f, h * 0.22f), Offset(w * 0.56f, h * 0.10f), (w * 0.04f).coerceAtLeast(1.2f))
    } else {
        // Small closed pale-green ear bud
        drawOval(spec.growingColor, Offset(w * 0.40f, h * 0.44f), Size(w * 0.20f, h * 0.28f))
    }
}

private fun DrawScope.drawPumpkin(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val bodyColor = if (isReady) spec.ripeColor else spec.growingColor
    val ribColor = if (isReady) spec.accentColor else Color(0xFF558B2F)
    val scaleW = if (isReady) 0.76f else 0.46f
    val scaleH = if (isReady) 0.54f else 0.34f
    val left = w * (0.5f - scaleW / 2f)
    val top = h * (0.86f - scaleH)

    // Vine leaf behind pumpkin
    drawCircle(spec.leafColor, w * 0.16f, Offset(w * 0.22f, top + h * 0.08f))
    drawCircle(spec.leafColor, w * 0.14f, Offset(w * 0.78f, top + h * 0.10f))

    // Stem
    drawLine(Color(0xFF5D4037), Offset(w * 0.50f, top + h * 0.04f), Offset(w * 0.56f, top - h * 0.12f), (w * 0.08f).coerceAtLeast(2f), StrokeCap.Round)

    // Pumpkin body & side lobes
    drawOval(ribColor, Offset(left, top), Size(w * scaleW, h * scaleH))
    drawOval(bodyColor, Offset(left + w * scaleW * 0.14f, top), Size(w * scaleW * 0.72f, h * scaleH))
    drawOval(ribColor, Offset(left + w * scaleW * 0.32f, top), Size(w * scaleW * 0.36f, h * scaleH), style = Stroke(width = (w * 0.035f).coerceAtLeast(1f)))
}

private fun DrawScope.drawStrawberry(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Leafy bush mound
    drawCircle(spec.leafColor, w * 0.22f, Offset(w * 0.32f, h * 0.46f))
    drawCircle(spec.leafColor, w * 0.22f, Offset(w * 0.68f, h * 0.46f))
    drawCircle(spec.leafColor, w * 0.22f, Offset(w * 0.50f, h * 0.38f))

    if (isReady) {
        // Plump red strawberry
        val berry = Path().apply {
            moveTo(w * 0.24f, h * 0.42f)
            quadraticTo(w * 0.50f, h * 0.28f, w * 0.76f, h * 0.42f)
            quadraticTo(w * 0.76f, h * 0.76f, w * 0.50f, h * 0.90f)
            quadraticTo(w * 0.24f, h * 0.76f, w * 0.24f, h * 0.42f)
            close()
        }
        drawPath(berry, color = spec.ripeColor)
        // Yellow seeds
        val seeds = listOf(0.40f to 0.54f, 0.60f to 0.54f, 0.50f to 0.64f, 0.42f to 0.72f, 0.58f to 0.72f)
        for ((sx, sy) in seeds) {
            drawCircle(spec.accentColor, w * 0.03f, Offset(w * sx, h * sy))
        }
        // Green crown
        drawOval(Color(0xFF2E7D32), Offset(w * 0.32f, h * 0.32f), Size(w * 0.36f, h * 0.14f))
    } else {
        // White strawberry blossoms & tiny pale green berry
        drawCircle(Color.White, w * 0.09f, Offset(w * 0.36f, h * 0.48f))
        drawCircle(spec.accentColor, w * 0.04f, Offset(w * 0.36f, h * 0.48f))
        drawCircle(spec.growingColor, w * 0.10f, Offset(w * 0.62f, h * 0.56f))
    }
}

private fun DrawScope.drawOnion(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Green onion tubular shoots
    val shoots = listOf(0.36f, 0.50f, 0.64f)
    val topY = if (isReady) h * 0.10f else h * 0.20f
    for (sx in shoots) {
        drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.58f), Offset(w * sx, topY), (w * 0.07f).coerceAtLeast(1.8f), StrokeCap.Round)
    }

    val bulbColor = if (isReady) spec.ripeColor else spec.growingColor
    val bulbW = if (isReady) w * 0.62f else w * 0.36f
    val bulbH = if (isReady) h * 0.48f else h * 0.28f
    val left = (w - bulbW) / 2f
    val top = h * 0.88f - bulbH
    drawOval(bulbColor, Offset(left, top), Size(bulbW, bulbH))
    if (isReady) {
        drawOval(spec.accentColor, Offset(left + bulbW * 0.22f, top + bulbH * 0.06f), Size(bulbW * 0.56f, bulbH * 0.88f), style = Stroke((w * 0.035f).coerceAtLeast(1f)))
    }
}

private fun DrawScope.drawBroccoli(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Stout pale-green stalk
    val stalkW = if (isReady) w * 0.26f else w * 0.18f
    val stalkTop = if (isReady) h * 0.48f else h * 0.60f
    drawRoundRect(
        color = spec.leafColor,
        topLeft = Offset((w - stalkW) / 2f, stalkTop),
        size = Size(stalkW, h * 0.88f - stalkTop),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
    )
    // Fluffy floret crown
    val floretColor = if (isReady) spec.ripeColor else spec.growingColor
    val r = if (isReady) w * 0.22f else w * 0.13f
    val crownY = if (isReady) h * 0.36f else h * 0.50f
    drawCircle(floretColor, r, Offset(w * 0.30f, crownY + h * 0.06f))
    drawCircle(floretColor, r, Offset(w * 0.70f, crownY + h * 0.06f))
    drawCircle(floretColor, r * 1.1f, Offset(w * 0.50f, crownY - h * 0.04f))
    if (isReady) {
        drawCircle(spec.accentColor, r * 0.35f, Offset(w * 0.44f, crownY - h * 0.08f))
        drawCircle(spec.accentColor, r * 0.30f, Offset(w * 0.64f, crownY + h * 0.02f))
    }
}

private fun DrawScope.drawBellPepper(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val color = if (isReady) spec.ripeColor else spec.growingColor
    val lobeW = if (isReady) w * 0.34f else w * 0.22f
    val lobeH = if (isReady) h * 0.54f else h * 0.34f
    val top = h * 0.86f - lobeH

    // Stem
    drawLine(spec.leafColor, Offset(w * 0.50f, top + h * 0.06f), Offset(w * 0.56f, top - h * 0.14f), (w * 0.08f).coerceAtLeast(2f), StrokeCap.Round)
    // Three-lobed bell pepper silhouette
    drawRoundRect(color, Offset(w * 0.50f - lobeW * 1.05f, top), Size(lobeW, lobeH), CornerRadius(lobeW * 0.45f, lobeW * 0.45f))
    drawRoundRect(color, Offset(w * 0.50f + lobeW * 0.05f, top), Size(lobeW, lobeH), CornerRadius(lobeW * 0.45f, lobeW * 0.45f))
    drawRoundRect(color, Offset(w * 0.50f - lobeW * 0.5f, top + h * 0.03f), Size(lobeW, lobeH), CornerRadius(lobeW * 0.45f, lobeW * 0.45f))
    if (isReady) {
        drawRoundRect(spec.accentColor, Offset(w * 0.32f, top + lobeH * 0.16f), Size(w * 0.08f, lobeH * 0.36f), CornerRadius(w * 0.04f, w * 0.04f))
    }
}

private fun DrawScope.drawEggplant(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val bodyColor = if (isReady) spec.ripeColor else spec.growingColor
    val scale = if (isReady) 1f else 0.65f
    val topY = h * (0.86f - 0.64f * scale)

    // Calyx stem
    drawLine(spec.leafColor, Offset(w * 0.50f, topY + h * 0.06f), Offset(w * 0.56f, topY - h * 0.10f), (w * 0.08f).coerceAtLeast(2f), StrokeCap.Round)
    // Teardrop eggplant body
    val bodyW = w * 0.54f * scale
    val bodyH = h * 0.58f * scale
    drawOval(bodyColor, Offset((w - bodyW) / 2f, topY + h * 0.06f), Size(bodyW, bodyH))
    // Green cap
    drawOval(spec.leafColor, Offset(w * 0.50f - bodyW * 0.36f, topY), Size(bodyW * 0.72f, h * 0.16f * scale))
    if (isReady) {
        drawOval(spec.accentColor, Offset(w * 0.34f, topY + bodyH * 0.28f), Size(w * 0.09f, bodyH * 0.34f))
    }
}

private fun DrawScope.drawWatermelon(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val r = if (isReady) w * 0.36f else w * 0.21f
    val center = Offset(w * 0.50f, h * 0.86f - r)

    // Vine leaves
    drawCircle(spec.leafColor, w * 0.14f, Offset(center.x - r * 0.85f, center.y - r * 0.45f))
    drawCircle(spec.leafColor, w * 0.12f, Offset(center.x + r * 0.85f, center.y - r * 0.35f))

    // Round melon body
    drawCircle(if (isReady) spec.ripeColor else spec.growingColor, r, center)
    // Dark vertical melon stripes
    val stripeColor = if (isReady) spec.accentColor else Color(0xFF388E3C)
    drawOval(stripeColor, Offset(center.x - r * 0.55f, center.y - r * 0.92f), Size(r * 1.1f, r * 1.84f), style = Stroke((w * 0.055f).coerceAtLeast(1.4f)))
    drawLine(stripeColor, Offset(center.x, center.y - r * 0.94f), Offset(center.x, center.y + r * 0.94f), (w * 0.055f).coerceAtLeast(1.4f))
    if (isReady) {
        drawCircle(Color(0x66FFFFFF), r * 0.22f, Offset(center.x - r * 0.36f, center.y - r * 0.36f))
    }
}

private fun DrawScope.drawSunflower(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Stem & leaves
    drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.88f), Offset(w * 0.50f, h * 0.38f), (w * 0.09f).coerceAtLeast(2f), StrokeCap.Round)
    drawOval(spec.leafColor, Offset(w * 0.22f, h * 0.58f), Size(w * 0.26f, h * 0.14f))
    drawOval(spec.leafColor, Offset(w * 0.52f, h * 0.62f), Size(w * 0.26f, h * 0.14f))

    val headCenter = Offset(w * 0.50f, if (isReady) h * 0.36f else h * 0.42f)
    if (isReady) {
        // Golden petal ring
        val petalCount = 10
        val ringR = w * 0.23f
        for (i in 0 until petalCount) {
            val angle = (2.0 * PI * i / petalCount)
            val px = headCenter.x + (cos(angle) * ringR).toFloat()
            val py = headCenter.y + (sin(angle) * ringR).toFloat()
            drawCircle(spec.ripeColor, w * 0.10f, Offset(px, py))
        }
        // Dark brown seed disc
        drawCircle(spec.accentColor, w * 0.18f, headCenter)
        drawCircle(Color(0xFF8D6E63), w * 0.09f, headCenter)
    } else {
        // Closed green sunflower bud with tiny peek of yellow
        drawCircle(spec.growingColor, w * 0.16f, headCenter)
        drawCircle(Color(0xFFFFEE58), w * 0.06f, Offset(headCenter.x, headCenter.y - w * 0.04f))
    }
}

private fun DrawScope.drawGrape(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Vine & leaf
    drawLine(Color(0xFF5D4037), Offset(w * 0.24f, h * 0.22f), Offset(w * 0.76f, h * 0.22f), (w * 0.07f).coerceAtLeast(1.8f), StrokeCap.Round)
    drawCircle(spec.leafColor, w * 0.15f, Offset(w * 0.34f, h * 0.24f))
    drawCircle(spec.leafColor, w * 0.13f, Offset(w * 0.66f, h * 0.24f))

    val grapeColor = if (isReady) spec.ripeColor else spec.growingColor
    val r = if (isReady) w * 0.115f else w * 0.075f
    val berries = listOf(
        0.36f to 0.42f, 0.50f to 0.42f, 0.64f to 0.42f,
        0.42f to 0.58f, 0.58f to 0.58f,
        0.50f to 0.74f
    )
    for ((bx, by) in berries) {
        drawCircle(grapeColor, r, Offset(w * bx, h * by))
        if (isReady) {
            drawCircle(spec.accentColor, r * 0.3f, Offset(w * bx - r * 0.28f, h * by - r * 0.28f))
        }
    }
}

private fun DrawScope.drawPineapple(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val crownBaseY = if (isReady) h * 0.38f else h * 0.62f
    // Spiky leaf crown
    for ((dx, dy) in listOf(-0.24f to -0.18f, -0.12f to -0.26f, 0f to -0.30f, 0.12f to -0.26f, 0.24f to -0.18f)) {
        drawLine(
            color = spec.leafColor,
            start = Offset(w * 0.50f, crownBaseY),
            end = Offset(w * (0.50f + dx), crownBaseY + h * dy),
            strokeWidth = (w * 0.07f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }

    val bodyColor = if (isReady) spec.ripeColor else spec.growingColor
    val bodyW = if (isReady) w * 0.52f else w * 0.32f
    val bodyH = if (isReady) h * 0.50f else h * 0.28f
    val left = (w - bodyW) / 2f
    val top = h * 0.88f - bodyH
    drawOval(bodyColor, Offset(left, top), Size(bodyW, bodyH))
    if (isReady) {
        // Cross-hatch diamond lines
        drawLine(spec.accentColor, Offset(left + bodyW * 0.2f, top + bodyH * 0.2f), Offset(left + bodyW * 0.8f, top + bodyH * 0.8f), (w * 0.035f).coerceAtLeast(1f))
        drawLine(spec.accentColor, Offset(left + bodyW * 0.8f, top + bodyH * 0.2f), Offset(left + bodyW * 0.2f, top + bodyH * 0.8f), (w * 0.035f).coerceAtLeast(1f))
    }
}

private fun DrawScope.drawSugarcane(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val stalkColor = if (isReady) spec.ripeColor else spec.growingColor
    val topY = if (isReady) h * 0.14f else h * 0.42f
    val xs = listOf(0.32f, 0.50f, 0.68f)

    for (xFrac in xs) {
        val x = w * xFrac
        drawLine(stalkColor, Offset(x, h * 0.88f), Offset(x, topY), (w * 0.10f).coerceAtLeast(2.2f), StrokeCap.Round)
        // Bamboo-like segment rings
        val segments = if (isReady) listOf(0.34f, 0.54f, 0.74f) else listOf(0.62f, 0.78f)
        for (sy in segments) {
            drawLine(spec.accentColor, Offset(x - w * 0.06f, h * sy), Offset(x + w * 0.06f, h * sy), (w * 0.035f).coerceAtLeast(1.2f))
        }
    }
    // Arching top leaves
    drawLine(spec.leafColor, Offset(w * 0.32f, topY + h * 0.08f), Offset(w * 0.12f, topY - h * 0.04f), (w * 0.06f).coerceAtLeast(1.6f), StrokeCap.Round)
    drawLine(spec.leafColor, Offset(w * 0.68f, topY + h * 0.08f), Offset(w * 0.88f, topY - h * 0.04f), (w * 0.06f).coerceAtLeast(1.6f), StrokeCap.Round)
}

private fun DrawScope.drawCotton(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Woody stem
    drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.88f), Offset(w * 0.50f, h * 0.42f), (w * 0.08f).coerceAtLeast(2f), StrokeCap.Round)
    drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.68f), Offset(w * 0.28f, h * 0.48f), (w * 0.06f).coerceAtLeast(1.6f), StrokeCap.Round)
    drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.68f), Offset(w * 0.72f, h * 0.48f), (w * 0.06f).coerceAtLeast(1.6f), StrokeCap.Round)

    if (isReady) {
        // Fluffy white cotton cloud puffs
        val puffs = listOf(0.32f to 0.46f, 0.68f to 0.46f, 0.50f to 0.34f, 0.50f to 0.52f)
        for ((px, py) in puffs) {
            drawCircle(spec.accentColor, w * 0.16f, Offset(w * px, h * py + h * 0.02f))
            drawCircle(spec.ripeColor, w * 0.15f, Offset(w * px, h * py))
        }
    } else {
        // Closed green cotton bolls
        drawCircle(spec.growingColor, w * 0.11f, Offset(w * 0.32f, h * 0.48f))
        drawCircle(spec.growingColor, w * 0.11f, Offset(w * 0.68f, h * 0.48f))
        drawCircle(spec.growingColor, w * 0.12f, Offset(w * 0.50f, h * 0.38f))
    }
}

private fun DrawScope.drawCoffee(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Glossy green coffee shrub
    drawCircle(spec.leafColor, w * 0.26f, Offset(w * 0.50f, h * 0.48f))
    drawCircle(spec.leafColor, w * 0.20f, Offset(w * 0.28f, h * 0.56f))
    drawCircle(spec.leafColor, w * 0.20f, Offset(w * 0.72f, h * 0.56f))
    drawLine(Color(0xFF4E342E), Offset(w * 0.50f, h * 0.88f), Offset(w * 0.50f, h * 0.62f), (w * 0.08f).coerceAtLeast(2f))

    if (isReady) {
        // Ripe dark coffee beans / crimson coffee cherries
        val beans = listOf(0.34f to 0.52f, 0.64f to 0.50f, 0.50f to 0.34f)
        for ((bx, by) in beans) {
            drawOval(spec.ripeColor, Offset(w * bx - w * 0.11f, h * by - h * 0.08f), Size(w * 0.22f, h * 0.17f))
            drawLine(Color(0xFF3E2723), Offset(w * bx - w * 0.07f, h * by), Offset(w * bx + w * 0.07f, h * by), (w * 0.03f).coerceAtLeast(1f))
        }
        drawCircle(spec.accentColor, w * 0.07f, Offset(w * 0.48f, h * 0.60f))
    } else {
        // Tiny green coffee cherries
        drawCircle(spec.growingColor, w * 0.07f, Offset(w * 0.36f, h * 0.52f))
        drawCircle(spec.growingColor, w * 0.07f, Offset(w * 0.62f, h * 0.50f))
        drawCircle(spec.growingColor, w * 0.07f, Offset(w * 0.50f, h * 0.38f))
    }
}

private fun DrawScope.drawDragonfruit(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    if (isReady) {
        // Vibrant magenta dragonfruit with bright lime flame tips
        drawOval(spec.ripeColor, Offset(w * 0.22f, h * 0.20f), Size(w * 0.56f, h * 0.68f))
        val scales = listOf(0.24f to 0.32f, 0.76f to 0.32f, 0.20f to 0.58f, 0.80f to 0.58f, 0.50f to 0.16f)
        for ((sx, sy) in scales) {
            drawCircle(spec.accentColor, w * 0.09f, Offset(w * sx, h * sy))
        }
        drawOval(Color(0xFFF48FB1), Offset(w * 0.36f, h * 0.34f), Size(w * 0.12f, h * 0.28f))
    } else {
        // Green cactus shoot with tiny pink bud
        drawRoundRect(spec.growingColor, Offset(w * 0.38f, h * 0.40f), Size(w * 0.24f, h * 0.46f), CornerRadius(w * 0.10f, w * 0.10f))
        drawCircle(spec.ripeColor, w * 0.10f, Offset(w * 0.50f, h * 0.36f))
    }
}

private fun DrawScope.drawCacao(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    // Leaf at top
    drawOval(spec.leafColor, Offset(w * 0.50f, h * 0.14f), Size(w * 0.28f, h * 0.16f))
    drawLine(Color(0xFF4E342E), Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.32f), (w * 0.07f).coerceAtLeast(1.8f))

    val podColor = if (isReady) spec.ripeColor else spec.growingColor
    val podW = if (isReady) w * 0.50f else w * 0.30f
    val podH = if (isReady) h * 0.60f else h * 0.38f
    val left = (w - podW) / 2f
    val top = h * 0.88f - podH
    drawOval(podColor, Offset(left, top), Size(podW, podH))
    if (isReady) {
        drawOval(spec.accentColor, Offset(left + podW * 0.22f, top + podH * 0.06f), Size(podW * 0.56f, podH * 0.88f), style = Stroke((w * 0.04f).coerceAtLeast(1.2f)))
    }
}

private fun DrawScope.drawMushroom(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val stemW = if (isReady) w * 0.28f else w * 0.18f
    val stemH = if (isReady) h * 0.38f else h * 0.24f
    drawRoundRect(
        color = spec.leafColor,
        topLeft = Offset((w - stemW) / 2f, h * 0.88f - stemH),
        size = Size(stemW, stemH),
        cornerRadius = CornerRadius(stemW * 0.3f, stemW * 0.3f)
    )
    // Domed truffle mushroom cap
    val capW = if (isReady) w * 0.74f else w * 0.44f
    val capH = if (isReady) h * 0.48f else h * 0.30f
    val capTop = h * 0.88f - stemH - capH * 0.62f
    drawArc(
        color = if (isReady) spec.ripeColor else spec.growingColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset((w - capW) / 2f, capTop),
        size = Size(capW, capH)
    )
    if (isReady) {
        drawCircle(spec.accentColor, w * 0.055f, Offset(w * 0.36f, capTop + capH * 0.24f))
        drawCircle(spec.accentColor, w * 0.065f, Offset(w * 0.56f, capTop + capH * 0.18f))
        drawCircle(spec.accentColor, w * 0.045f, Offset(w * 0.66f, capTop + capH * 0.32f))
    }
}

private fun DrawScope.drawGoldenApple(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val r = if (isReady) w * 0.34f else w * 0.20f
    val center = Offset(w * 0.50f, h * 0.86f - r)

    // Stem & leaf
    drawLine(Color(0xFF5D4037), Offset(center.x, center.y - r * 0.8f), Offset(center.x + w * 0.04f, center.y - r * 1.3f), (w * 0.07f).coerceAtLeast(1.8f), StrokeCap.Round)
    drawOval(spec.leafColor, Offset(center.x + w * 0.02f, center.y - r * 1.3f), Size(w * 0.24f, h * 0.13f))

    // Apple body
    drawCircle(if (isReady) spec.ripeColor else spec.growingColor, r, center)
    if (isReady) {
        // Gleaming golden highlight
        drawOval(spec.accentColor, Offset(center.x - r * 0.58f, center.y - r * 0.52f), Size(r * 0.42f, r * 0.62f))
    }
}

private fun DrawScope.drawStarfruit(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val outerR = if (isReady) w * 0.42f else w * 0.24f
    val innerR = outerR * 0.46f
    val center = Offset(w * 0.50f, if (isReady) h * 0.52f else h * 0.64f)

    if (!isReady) {
        drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.88f), center, (w * 0.07f).coerceAtLeast(1.8f))
    }

    val starPath = Path().apply {
        for (i in 0 until 10) {
            val angle = (-PI / 2.0) + (i * PI / 5.0)
            val rad = if (i % 2 == 0) outerR else innerR
            val px = center.x + (cos(angle) * rad).toFloat()
            val py = center.y + (sin(angle) * rad).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(starPath, color = if (isReady) spec.ripeColor else spec.growingColor)
    if (isReady) {
        drawCircle(spec.accentColor, innerR * 0.55f, center)
    }
}

private fun DrawScope.drawAncientSeed(spec: CropVisualSpec, isReady: Boolean) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.50f, if (isReady) h * 0.50f else h * 0.60f)

    if (isReady) {
        // Radiant crystal fruit with golden ring
        drawCircle(Color(0x4400E5FF), w * 0.44f, center)
        val gem = Path().apply {
            moveTo(center.x, h * 0.10f)
            lineTo(w * 0.80f, center.y)
            lineTo(center.x, h * 0.90f)
            lineTo(w * 0.20f, center.y)
            close()
        }
        drawPath(gem, color = spec.leafColor)
        val innerGem = Path().apply {
            moveTo(center.x, h * 0.22f)
            lineTo(w * 0.68f, center.y)
            lineTo(center.x, h * 0.78f)
            lineTo(w * 0.32f, center.y)
            close()
        }
        drawPath(innerGem, color = spec.ripeColor)
        drawCircle(spec.accentColor, w * 0.11f, center)
        drawCircle(spec.accentColor, w * 0.34f, center, style = Stroke((w * 0.04f).coerceAtLeast(1.2f)))
    } else {
        // Dormant purple rune bud sprouting from soil
        drawLine(spec.leafColor, Offset(w * 0.50f, h * 0.86f), center, (w * 0.08f).coerceAtLeast(2f), StrokeCap.Round)
        drawCircle(spec.growingColor, w * 0.16f, center)
        drawCircle(spec.ripeColor, w * 0.07f, center)
    }
}
