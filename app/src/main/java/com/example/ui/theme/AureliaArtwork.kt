package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.cos
import kotlin.math.sin

enum class AureliaSticker(
    val id: String,
    val label: String,
    @DrawableRes val resId: Int
) {
    PRINCESS("princess", "Fairytale Princess", R.drawable.sticker_princess_fairytale),
    FASHION("fashion", "Fashion Doll", R.drawable.sticker_fashion_girl),
    CUTE_GIRL("cute_girl", "Blossom Girl", R.drawable.sticker_cute_blossom_girl),
    ROSE("rose", "Rose Bouquet", R.drawable.sticker_rose_bouquet),
    BUTTERFLY("butterfly", "Butterflies", R.drawable.sticker_butterfly_pair),
    BOW("bow", "Silk Ribbon Bow", R.drawable.sticker_ribbon_bow),
    TIARA("tiara", "Sparkle Tiara", R.drawable.sticker_tiara_sparkles);

    companion object {
        fun fromId(id: String?): AureliaSticker? = entries.find { it.id == id }
    }
}

enum class FeatureIconType {
    STYLE, TRAVEL, HEALTH, EXERCISE, NUTRITION, WALLET, MEMORY,
    SPACE, CALENDAR, TASKS, REMINDERS, SAFE, BACKUP
}

@Composable
fun AureliaStickerArt(
    sticker: AureliaSticker,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(id = sticker.resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun AureliaFeatureIcon(
    type: FeatureIconType,
    modifier: Modifier = Modifier
) {
    val palette = LocalAureliaPalette.current
    val cs = MaterialTheme.colorScheme

    val (bgStart, bgEnd, tint, mainIcon, accentIcon) = when (type) {
        FeatureIconType.STYLE -> FeatureIconSpec(
            palette.signaturePinkSurface, cs.primaryContainer, palette.signaturePinkAccent,
            Icons.Default.Checkroom, Icons.Default.AutoAwesome
        )
        FeatureIconType.TRAVEL -> FeatureIconSpec(
            Color(0xFFE3F3FC), cs.tertiaryContainer, Color(0xFF2B6CA3),
            Icons.Default.FlightTakeoff, Icons.Default.Explore
        )
        FeatureIconType.HEALTH -> FeatureIconSpec(
            Color(0xFFFFE5EE), cs.secondaryContainer, Color(0xFFD84378),
            Icons.Default.Favorite, Icons.Default.LocalFlorist
        )
        FeatureIconType.EXERCISE -> FeatureIconSpec(
            cs.tertiaryContainer, cs.primaryContainer, cs.primary,
            Icons.Default.SelfImprovement, Icons.Default.Bolt
        )
        FeatureIconType.NUTRITION -> FeatureIconSpec(
            Color(0xFFE5F8EF), cs.tertiaryContainer, palette.successColor,
            Icons.Default.Spa, Icons.Default.WaterDrop
        )
        FeatureIconType.WALLET -> FeatureIconSpec(
            Color(0xFFFFF4DC), cs.primaryContainer, palette.warningColor,
            Icons.Default.AccountBalanceWallet, Icons.Default.Savings
        )
        FeatureIconType.MEMORY -> FeatureIconSpec(
            cs.secondaryContainer, palette.signaturePinkSurface, cs.secondary,
            Icons.Default.PhotoCamera, Icons.Default.FavoriteBorder
        )
        FeatureIconType.SPACE -> FeatureIconSpec(
            cs.primaryContainer, cs.surfaceVariant, cs.primary,
            Icons.Default.FolderSpecial, Icons.Default.Mic
        )
        FeatureIconType.CALENDAR -> FeatureIconSpec(
            palette.signaturePinkSurface, palette.signaturePinkBorder.copy(alpha = 0.45f), palette.signaturePinkAccent,
            Icons.Default.CalendarMonth, Icons.Default.Celebration
        )
        FeatureIconType.TASKS -> FeatureIconSpec(
            cs.primaryContainer, cs.tertiaryContainer, cs.primary,
            Icons.Default.Checklist, Icons.Default.Star
        )
        FeatureIconType.REMINDERS -> FeatureIconSpec(
            cs.secondaryContainer, cs.primaryContainer, cs.secondary,
            Icons.Default.NotificationsActive, Icons.Default.Alarm
        )
        FeatureIconType.SAFE -> FeatureIconSpec(
            cs.errorContainer, palette.signaturePinkSurface, cs.error,
            Icons.Default.Shield, Icons.Default.GppGood
        )
        FeatureIconType.BACKUP -> FeatureIconSpec(
            cs.surfaceVariant, cs.primaryContainer, cs.primary,
            Icons.Default.CloudDone, Icons.Default.Inventory2
        )
    }

    Box(
        modifier = modifier.size(50.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier.size(46.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(bgStart, bgEnd))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = mainIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = cs.surface,
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier
                .size(20.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = accentIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

private data class FeatureIconSpec(
    val bgStart: Color,
    val bgEnd: Color,
    val tint: Color,
    val mainIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentIcon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun AureliaLogoAvatar(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAureliaPalette.current
    Image(
        painter = painterResource(id = R.drawable.img_aurelia_logo),
        contentDescription = "AURELIA Logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, palette.signaturePinkBorder, CircleShape)
    )
}

@Composable
fun AureliaPastelBackground(
    modifier: Modifier = Modifier,
    showDecorations: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = LocalAureliaPalette.current
    val stickersEnabled = LocalAppStickersEnabled.current
    val transition = rememberInfiniteTransition(label = "aurelia_sparkle")
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_alpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.gradientTop, palette.gradientBottom)
                )
            )
            if (showDecorations && stickersEnabled) {
                drawCircle(
                    color = palette.floralAccent.copy(alpha = 0.08f),
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.9f, size.height * 0.08f)
                )
                drawCircle(
                    color = palette.butterflyAccent.copy(alpha = 0.07f),
                    radius = size.width * 0.35f,
                    center = Offset(size.width * 0.1f, size.height * 0.85f)
                )
                drawBlossom(
                    center = Offset(size.width * 0.88f, size.height * 0.12f),
                    radius = 24f,
                    color = palette.floralAccent.copy(alpha = 0.14f)
                )
                drawBlossom(
                    center = Offset(size.width * 0.10f, size.height * 0.28f),
                    radius = 16f,
                    color = palette.butterflyAccent.copy(alpha = 0.12f)
                )
                drawButterfly(
                    center = Offset(size.width * 0.85f, size.height * 0.78f),
                    scale = 1.1f,
                    color = palette.butterflyAccent.copy(alpha = 0.14f)
                )
                drawSparkle(Offset(size.width * 0.18f, size.height * 0.14f), 8f, palette.sparkleGold.copy(alpha = 0.30f * pulse))
                drawSparkle(Offset(size.width * 0.76f, size.height * 0.22f), 7f, palette.sparkleGold.copy(alpha = 0.24f * pulse))
                drawSparkle(Offset(size.width * 0.90f, size.height * 0.56f), 8f, palette.floralAccent.copy(alpha = 0.20f * pulse))
            }
        }
        content()
    }
}

@Composable
fun FloralCornerOrnament(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
    butterflyColor: Color = LocalAureliaPalette.current.butterflyAccent.copy(alpha = 0.22f)
) {
    val sparkleColor = LocalAureliaPalette.current.sparkleGold.copy(alpha = 0.55f)
    Canvas(modifier = modifier) {
        drawBlossom(Offset(size.width * 0.85f, size.height * 0.28f), size.minDimension * 0.22f, color)
        drawButterfly(Offset(size.width * 0.24f, size.height * 0.72f), 0.85f, butterflyColor)
        drawSparkle(Offset(size.width * 0.55f, size.height * 0.22f), 6f, sparkleColor)
    }
}

private fun DrawScope.drawBlossom(center: Offset, radius: Float, color: Color) {
    val petalCount = 5
    for (i in 0 until petalCount) {
        val angle = i * (360f / petalCount)
        rotate(degrees = angle, pivot = center) {
            val path = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(
                    center.x - radius * 0.45f, center.y - radius * 0.55f,
                    center.x - radius * 0.35f, center.y - radius * 1.1f,
                    center.x, center.y - radius
                )
                cubicTo(
                    center.x + radius * 0.35f, center.y - radius * 1.1f,
                    center.x + radius * 0.45f, center.y - radius * 0.55f,
                    center.x, center.y
                )
                close()
            }
            drawPath(path, color = color)
        }
    }
    drawCircle(color = color.copy(alpha = (color.alpha * 1.5f).coerceAtMost(0.5f)), radius = radius * 0.18f, center = center)
}

private fun DrawScope.drawButterfly(center: Offset, scale: Float, color: Color) {
    val w = 22f * scale
    val h = 18f * scale
    val leftWing = Path().apply {
        moveTo(center.x, center.y)
        cubicTo(center.x - w, center.y - h, center.x - w * 1.1f, center.y + h * 0.2f, center.x - w * 0.2f, center.y + h * 0.3f)
        cubicTo(center.x - w * 0.9f, center.y + h * 0.9f, center.x - w * 0.2f, center.y + h, center.x, center.y + h * 0.2f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(center.x, center.y)
        cubicTo(center.x + w, center.y - h, center.x + w * 1.1f, center.y + h * 0.2f, center.x + w * 0.2f, center.y + h * 0.3f)
        cubicTo(center.x + w * 0.9f, center.y + h * 0.9f, center.x + w * 0.2f, center.y + h, center.x, center.y + h * 0.2f)
        close()
    }
    drawPath(leftWing, color = color)
    drawPath(rightWing, color = color)
}

private fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x, center.y, center.x + r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + r)
        quadraticTo(center.x, center.y, center.x - r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(path, color = color)
}

fun polarPoint(center: Offset, radius: Float, angleDeg: Float): Offset {
    val rad = Math.toRadians(angleDeg.toDouble())
    return Offset(
        x = center.x + (radius * cos(rad)).toFloat(),
        y = center.y + (radius * sin(rad)).toFloat()
    )
}
