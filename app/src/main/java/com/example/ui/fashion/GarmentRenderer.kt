package com.example.ui.fashion

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.local.GarmentSlotSelection
import kotlin.math.max
import kotlin.math.min

/**
 * Shared multi-layer vector garment renderer used in both Jetpack Compose previews
 * and local PNG Outfit Preview Board export.
 *
 * Uses a normalized 100x100 design coordinate space and separates:
 * 1) Base silhouette & sleeve fills (recolored dynamically)
 * 2) Shading, depth & garment lining folds
 * 3) Pattern overlays clipped strictly inside the fabric path
 * 4) Non-fabric structural details (outlines, collars, buttons, zippers, pockets, laces, soles)
 */
@Composable
fun GarmentIllustration(
    selection: GarmentSlotSelection,
    modifier: Modifier = Modifier,
    showSoftShadow: Boolean = true
) {
    val sil = runCatching { GarmentSilhouette.valueOf(selection.silhouette) }
        .getOrDefault(GarmentSilhouette.CLASSIC_SHIRT)
    val neck = runCatching { NecklineStyle.valueOf(selection.neckline) }
        .getOrDefault(NecklineStyle.ROUND)
    val sleeve = runCatching { SleeveStyle.valueOf(selection.sleeveStyle) }
        .getOrDefault(SleeveStyle.SHORT)
    val hem = runCatching { HemStyle.valueOf(selection.hemStyle) }
        .getOrDefault(HemStyle.STRAIGHT)
    val pat = runCatching { PatternStyle.valueOf(selection.pattern) }
        .getOrDefault(PatternStyle.SOLID)
    val det = runCatching { DetailStyle.valueOf(selection.detailStyle) }
        .getOrDefault(DetailStyle.CLEAN_MINIMAL)

    GarmentIllustration(
        silhouette = sil,
        neckline = neck,
        sleeveStyle = sleeve,
        hemStyle = hem,
        pattern = pat,
        detailStyle = det,
        fabricColorHex = selection.customColorHex,
        trimColorHex = selection.trimColorHex,
        modifier = modifier,
        showSoftShadow = showSoftShadow
    )
}

@Composable
fun GarmentIllustration(
    design: GarmentDesign,
    overrideColorHex: Long? = null,
    modifier: Modifier = Modifier,
    showSoftShadow: Boolean = true
) {
    GarmentIllustration(
        silhouette = design.silhouette,
        neckline = design.neckline,
        sleeveStyle = design.sleeveStyle,
        hemStyle = design.hemStyle,
        pattern = design.pattern,
        detailStyle = design.detailStyle,
        fabricColorHex = overrideColorHex ?: design.defaultColorHex,
        trimColorHex = design.trimColorHex,
        modifier = modifier,
        showSoftShadow = showSoftShadow
    )
}

@Composable
fun GarmentIllustration(
    silhouette: GarmentSilhouette,
    neckline: NecklineStyle,
    sleeveStyle: SleeveStyle,
    hemStyle: HemStyle,
    pattern: PatternStyle,
    detailStyle: DetailStyle,
    fabricColorHex: Long,
    trimColorHex: Long = 0xFF3E1F2E,
    modifier: Modifier = Modifier,
    showSoftShadow: Boolean = true
) {
    Box(modifier = modifier) {
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { canvas ->
                GarmentVectorEngine.drawGarmentOnBitmapCanvas(
                    canvas = canvas.nativeCanvas,
                    bounds = RectF(0f, 0f, size.width, size.height),
                    silhouette = silhouette,
                    neckline = neckline,
                    sleeveStyle = sleeveStyle,
                    hemStyle = hemStyle,
                    pattern = pattern,
                    detailStyle = detailStyle,
                    fabricColor = fabricColorHex.toInt(),
                    trimColor = trimColorHex.toInt(),
                    showShadow = showSoftShadow
                )
            }
        }
    }
}

object GarmentVectorEngine {

    fun drawSelectionOnBitmapCanvas(
        canvas: Canvas,
        bounds: RectF,
        selection: GarmentSlotSelection,
        showShadow: Boolean = true
    ) {
        val sil = runCatching { GarmentSilhouette.valueOf(selection.silhouette) }
            .getOrDefault(GarmentSilhouette.CLASSIC_SHIRT)
        val neck = runCatching { NecklineStyle.valueOf(selection.neckline) }
            .getOrDefault(NecklineStyle.ROUND)
        val sleeve = runCatching { SleeveStyle.valueOf(selection.sleeveStyle) }
            .getOrDefault(SleeveStyle.SHORT)
        val hem = runCatching { HemStyle.valueOf(selection.hemStyle) }
            .getOrDefault(HemStyle.STRAIGHT)
        val pat = runCatching { PatternStyle.valueOf(selection.pattern) }
            .getOrDefault(PatternStyle.SOLID)
        val det = runCatching { DetailStyle.valueOf(selection.detailStyle) }
            .getOrDefault(DetailStyle.CLEAN_MINIMAL)
        drawGarmentOnBitmapCanvas(
            canvas = canvas,
            bounds = bounds,
            silhouette = sil,
            neckline = neck,
            sleeveStyle = sleeve,
            hemStyle = hem,
            pattern = pat,
            detailStyle = det,
            fabricColor = selection.customColorHex.toInt(),
            trimColor = selection.trimColorHex.toInt(),
            showShadow = showShadow
        )
    }

    fun drawGarmentOnBitmapCanvas(
        canvas: Canvas,
        bounds: RectF,
        silhouette: GarmentSilhouette,
        neckline: NecklineStyle,
        sleeveStyle: SleeveStyle,
        hemStyle: HemStyle,
        pattern: PatternStyle,
        detailStyle: DetailStyle,
        fabricColor: Int,
        trimColor: Int,
        showShadow: Boolean = true
    ) {
        val side = min(bounds.width(), bounds.height())
        if (side <= 1f) return
        val offsetX = bounds.left + (bounds.width() - side) / 2f
        val offsetY = bounds.top + (bounds.height() - side) / 2f

        val matrix = Matrix().apply {
            setScale(side / 100f, side / 100f)
            postTranslate(offsetX, offsetY)
        }

        val isVeryDark = luminance(fabricColor) < 0.20f
        val isVeryLight = luminance(fabricColor) > 0.88f

        val outlineColor = if (isVeryDark) 0xFF8C7A8E.toInt() else adjustColor(fabricColor, 0.38f, 0.25f)
        val shadeColor = if (isVeryDark) lightenColor(fabricColor, 0.16f) else darkenColor(fabricColor, 0.14f)
        val highlightColor = lightenColor(fabricColor, if (isVeryLight) 0.04f else 0.22f)
        val patternColor = if (isVeryDark) lightenColor(fabricColor, 0.35f) else darkenColor(fabricColor, 0.28f)
        val contrastAccent = if (isVeryDark) 0xFFF2E6EC.toInt() else trimColor

        val fabricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fabricColor
        }
        val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = shadeColor
        }
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = highlightColor
        }
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * (side / 100f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = outlineColor
        }
        val fineStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.05f * (side / 100f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = outlineColor
        }

        fun transformPath(p: Path): Path = Path(p).apply { transform(matrix) }
        fun pt(x: Float, y: Float): Pair<Float, Float> = (offsetX + x * side / 100f) to (offsetY + y * side / 100f)

        // Subtle drop shadow
        if (showShadow) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x16000000
                style = Paint.Style.FILL
            }
            val (sx, sy) = pt(50f, 94f)
            canvas.drawOval(
                RectF(
                    sx - side * 0.28f,
                    sy - side * 0.03f,
                    sx + side * 0.28f,
                    sy + side * 0.03f
                ),
                shadowPaint
            )
        }

        when {
            silhouette.isShoe() -> drawFootwear(
                canvas, silhouette, detailStyle, fabricColor, shadeColor, outlineColor, side, offsetX, offsetY, matrix
            )
            silhouette.isAccessory() -> drawAccessory(
                canvas, silhouette, pattern, detailStyle, fabricColor, shadeColor, highlightColor, outlineColor, patternColor, side, offsetX, offsetY, matrix
            )
            silhouette.isLowerGarment() -> drawLowerGarment(
                canvas, silhouette, hemStyle, pattern, detailStyle, fabricColor, shadeColor, highlightColor, outlineColor, patternColor, side, offsetX, offsetY, matrix
            )
            else -> drawUpperOrFullGarment(
                canvas, silhouette, neckline, sleeveStyle, hemStyle, pattern, detailStyle,
                fabricColor, shadeColor, highlightColor, outlineColor, patternColor, contrastAccent,
                side, offsetX, offsetY, matrix
            )
        }
    }

    private fun GarmentSilhouette.isShoe(): Boolean = when (this) {
        GarmentSilhouette.SHOE_HEEL,
        GarmentSilhouette.SHOE_SNEAKER,
        GarmentSilhouette.SHOE_LOAFER,
        GarmentSilhouette.SHOE_BOOT,
        GarmentSilhouette.SHOE_SANDAL,
        GarmentSilhouette.SHOE_FLAT -> true
        else -> false
    }

    private fun GarmentSilhouette.isAccessory(): Boolean = when (this) {
        GarmentSilhouette.HIJAB_DRAPE,
        GarmentSilhouette.SCARF_NECK,
        GarmentSilhouette.BAG_TOTE,
        GarmentSilhouette.BAG_CROSSBODY,
        GarmentSilhouette.JEWELLERY_NECKLACE -> true
        else -> false
    }

    private fun GarmentSilhouette.isLowerGarment(): Boolean = when (this) {
        GarmentSilhouette.PANTS_STRAIGHT,
        GarmentSilhouette.TROUSERS_WIDE,
        GarmentSilhouette.TROUSERS_PLEATED,
        GarmentSilhouette.JEANS_MOM,
        GarmentSilhouette.JEANS_FLARE,
        GarmentSilhouette.SKIRT_ALINE,
        GarmentSilhouette.SKIRT_PLEATED,
        GarmentSilhouette.SKIRT_PENCIL,
        GarmentSilhouette.SKIRT_TIERED -> true
        else -> false
    }

    private fun drawUpperOrFullGarment(
        canvas: Canvas,
        sil: GarmentSilhouette,
        neck: NecklineStyle,
        sleeve: SleeveStyle,
        hem: HemStyle,
        pat: PatternStyle,
        det: DetailStyle,
        fabricColor: Int,
        shadeColor: Int,
        highlightColor: Int,
        outlineColor: Int,
        patternColor: Int,
        contrastAccent: Int,
        side: Float,
        ox: Float,
        oy: Float,
        matrix: Matrix
    ) {
        val scale = side / 100f
        fun tx(x: Float) = ox + x * scale
        fun ty(y: Float) = oy + y * scale
        fun tPath(p: Path) = Path(p).apply { transform(matrix) }

        val fabricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fabricColor }
        val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadeColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = outlineColor
        }
        val fineStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.0f * scale
            strokeCap = Paint.Cap.ROUND
            color = outlineColor
        }

        // Determine bodice geometry based on silhouette
        val isFullLength = sil in setOf(
            GarmentSilhouette.DRESS_ALINE, GarmentSilhouette.DRESS_MAXI,
            GarmentSilhouette.DRESS_WRAP, GarmentSilhouette.DRESS_TIERED,
            GarmentSilhouette.THREE_PIECE_KAMEEZ, GarmentSilhouette.THREE_PIECE_SUIT,
            GarmentSilhouette.JACKET_TRENCH, GarmentSilhouette.CARDIGAN_BELTED,
            GarmentSilhouette.TRADITIONAL_SAREE, GarmentSilhouette.TRADITIONAL_ANARKALI,
            GarmentSilhouette.TRADITIONAL_KURTI
        )
        val isOpenFront = sil in setOf(
            GarmentSilhouette.JACKET_BLAZER, GarmentSilhouette.JACKET_DENIM,
            GarmentSilhouette.JACKET_TRENCH, GarmentSilhouette.JACKET_CROPPED,
            GarmentSilhouette.CARDIGAN_OPEN, GarmentSilhouette.CARDIGAN_BELTED
        )

        val topY = 16f
        val shoulderHalfW = when (sil) {
            GarmentSilhouette.RELAXED_SHIRT, GarmentSilhouette.JACKET_BLAZER,
            GarmentSilhouette.JACKET_TRENCH, GarmentSilhouette.SWEATER_CREW -> 20f
            GarmentSilhouette.TOP_CROP -> 16.5f
            else -> 18f
        }
        val waistY = if (isFullLength) 43f else 48f
        val waistHalfW = when (sil) {
            GarmentSilhouette.RELAXED_SHIRT, GarmentSilhouette.TOP_TUNIC,
            GarmentSilhouette.CARDIGAN_OPEN, GarmentSilhouette.SWEATER_CREW -> 19f
            GarmentSilhouette.DRESS_ALINE, GarmentSilhouette.DRESS_MAXI,
            GarmentSilhouette.TRADITIONAL_ANARKALI -> 13.5f
            else -> 15.5f
        }
        val hemY = when (sil) {
            GarmentSilhouette.TOP_CROP, GarmentSilhouette.JACKET_CROPPED -> 58f
            GarmentSilhouette.TOP_PEPLUM -> 72f
            GarmentSilhouette.TOP_TUNIC -> 82f
            GarmentSilhouette.DRESS_MAXI, GarmentSilhouette.TRADITIONAL_SAREE,
            GarmentSilhouette.TRADITIONAL_ANARKALI, GarmentSilhouette.THREE_PIECE_KAMEEZ,
            GarmentSilhouette.THREE_PIECE_SUIT -> 91f
            GarmentSilhouette.DRESS_ALINE, GarmentSilhouette.DRESS_WRAP,
            GarmentSilhouette.DRESS_TIERED, GarmentSilhouette.JACKET_TRENCH,
            GarmentSilhouette.CARDIGAN_BELTED, GarmentSilhouette.TRADITIONAL_KURTI -> 86f
            else -> 76f
        }
        val hemHalfW = when (sil) {
            GarmentSilhouette.TOP_PEPLUM -> 27f
            GarmentSilhouette.DRESS_MAXI, GarmentSilhouette.TRADITIONAL_ANARKALI -> 33f
            GarmentSilhouette.DRESS_ALINE, GarmentSilhouette.DRESS_WRAP,
            GarmentSilhouette.DRESS_TIERED -> 29f
            GarmentSilhouette.JACKET_TRENCH, GarmentSilhouette.TRADITIONAL_KURTI -> 23f
            GarmentSilhouette.THREE_PIECE_KAMEEZ -> 22f
            GarmentSilhouette.RELAXED_SHIRT, GarmentSilhouette.TOP_TUNIC -> 21f
            else -> 18.5f
        }

        // 1) Draw Sleeves first behind torso
        val sleevePaths = buildSleeves(sleeve, topY, shoulderHalfW)
        sleevePaths.forEach { sp ->
            val tp = tPath(sp)
            canvas.drawPath(tp, fabricPaint)
            canvas.save()
            canvas.clipPath(tp)
            drawPattern(canvas, pat, patternColor, highlightColor, scale, ox, oy)
            canvas.restore()
            canvas.drawPath(tp, strokePaint)
        }

        // If 3-piece suit/kameez, draw inner trouser/salwar silhouette peeking underneath
        if (sil == GarmentSilhouette.THREE_PIECE_KAMEEZ || sil == GarmentSilhouette.THREE_PIECE_SUIT) {
            val innerLegColor = shadeColor
            val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = innerLegColor }
            val leftLeg = Path().apply {
                moveTo(35f, 65f); lineTo(49f, 65f); lineTo(47f, 92f); lineTo(35f, 92f); close()
            }
            val rightLeg = Path().apply {
                moveTo(51f, 65f); lineTo(65f, 65f); lineTo(65f, 92f); lineTo(53f, 92f); close()
            }
            listOf(leftLeg, rightLeg).forEach { lp ->
                val tlp = tPath(lp)
                canvas.drawPath(tlp, legPaint)
                canvas.drawPath(tlp, fineStroke)
            }
        }

        // 2) Main Bodice / Dress Path
        val bodyPath = Path().apply {
            val leftNeckX = 50f - 8f
            val rightNeckX = 50f + 8f
            val shL = 50f - shoulderHalfW
            val shR = 50f + shoulderHalfW
            val wL = 50f - waistHalfW
            val wR = 50f + waistHalfW
            val hL = 50f - hemHalfW
            val hR = 50f + hemHalfW

            moveTo(leftNeckX, topY)
            when (neck) {
                NecklineStyle.V_NECK, NecklineStyle.WRAP_V -> {
                    lineTo(50f, topY + 13f)
                    lineTo(rightNeckX, topY)
                }
                NecklineStyle.SWEETHEART -> {
                    quadTo(46f, topY + 10f, 50f, topY + 7f)
                    quadTo(54f, topY + 10f, rightNeckX, topY)
                }
                NecklineStyle.SQUARE -> {
                    lineTo(leftNeckX, topY + 8f)
                    lineTo(rightNeckX, topY + 8f)
                    lineTo(rightNeckX, topY)
                }
                NecklineStyle.BOAT -> {
                    quadTo(50f, topY + 3f, rightNeckX + 2f, topY)
                }
                else -> {
                    quadTo(50f, topY + 6.5f, rightNeckX, topY)
                }
            }
            lineTo(shR, topY + 3.5f)
            lineTo(shR - 1f, topY + 18f) // armhole
            quadTo(wR, waistY, hR, hemY)

            when (hem) {
                HemStyle.CURVED -> quadTo(50f, hemY + 4.5f, hL, hemY)
                HemStyle.TIED_WAIST -> {
                    lineTo(54f, hemY - 2f)
                    lineTo(50f, hemY - 6f)
                    lineTo(46f, hemY - 2f)
                    lineTo(hL, hemY)
                }
                else -> lineTo(hL, hemY)
            }
            quadTo(wL, waistY, shL + 1f, topY + 18f)
            lineTo(shL, topY + 3.5f)
            close()
        }

        val tBody = tPath(bodyPath)
        canvas.drawPath(tBody, fabricPaint)

        // Clipped internal shading + patterns
        canvas.save()
        canvas.clipPath(tBody)
        drawPattern(canvas, pat, patternColor, highlightColor, scale, ox, oy)

        // Subtle side contour shading
        val sideShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = shadeColor
            alpha = 45
        }
        canvas.drawRect(tx(50f + waistHalfW - 4f), ty(topY), tx(85f), ty(hemY + 5f), sideShade)

        // Soft, curved fabric highlights add depth while keeping every silhouette readable.
        // Draw inside the fabric clip so the folds can never spill beyond the garment edge.
        val foldHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.35f * scale
            strokeCap = Paint.Cap.ROUND
            color = highlightColor
            alpha = 82
        }
        val foldShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * scale
            strokeCap = Paint.Cap.ROUND
            color = shadeColor
            alpha = 64
        }
        val folds = listOf(
            Path().apply { moveTo(50f, topY + 15f); cubicTo(47f, waistY - 7f, 47f, waistY + 2f, 49f, hemY - 4f) },
            Path().apply { moveTo(50f, topY + 15f); cubicTo(53f, waistY - 7f, 53f, waistY + 2f, 51f, hemY - 4f) },
            Path().apply { moveTo(34f, waistY + 2f); cubicTo(39f, waistY + 7f, 42f, waistY + 7f, 45f, waistY + 4f) },
            Path().apply { moveTo(66f, waistY + 2f); cubicTo(61f, waistY + 7f, 58f, waistY + 7f, 55f, waistY + 4f) }
        )
        folds.forEachIndexed { index, fold -> canvas.drawPath(tPath(fold), if (index < 2) foldHighlight else foldShade) }

        // Ribbed hem/cuff band for sweaters/cardigans
        if (hem == HemStyle.RIBBED_TRIM) {
            val ribBandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadeColor; alpha = 110 }
            canvas.drawRect(tx(15f), ty(hemY - 5.5f), tx(85f), ty(hemY + 2f), ribBandPaint)
            for (rx in 25..75 step 3) {
                canvas.drawLine(tx(rx.toFloat()), ty(hemY - 5f), tx(rx.toFloat()), ty(hemY), fineStroke)
            }
        }

        // Dress tiers / saree pallu / pleats
        if (sil == GarmentSilhouette.DRESS_TIERED) {
            canvas.drawLine(tx(22f), ty(58f), tx(78f), ty(58f), fineStroke)
            canvas.drawLine(tx(20f), ty(72f), tx(80f), ty(72f), fineStroke)
        }
        if (sil == GarmentSilhouette.TRADITIONAL_SAREE) {
            // Diagonal draped pallu sash + golden border
            val pallu = Path().apply {
                moveTo(35f, 18f); lineTo(47f, 18f); lineTo(68f, 65f); lineTo(58f, 68f); close()
            }
            canvas.drawPath(tPath(pallu), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadeColor })
            canvas.drawPath(tPath(pallu), fineStroke)
            val borderStrip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9B26F.toInt() }
            canvas.drawRect(tx(17f), ty(hemY - 5f), tx(83f), ty(hemY), borderStrip)
        }
        if (sil == GarmentSilhouette.THREE_PIECE_KAMEEZ) {
            // Flowing dupatta scarf draped diagonally across front
            val dupatta = Path().apply {
                moveTo(34f, 18f); lineTo(43f, 18f); lineTo(72f, 78f); lineTo(63f, 80f); close()
            }
            val dupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightenColor(fabricColor, 0.25f); alpha = 215 }
            canvas.drawPath(tPath(dupatta), dupPaint)
            canvas.drawPath(tPath(dupatta), fineStroke)
        }
        canvas.restore()

        // Outer silhouette stroke
        canvas.drawPath(tBody, strokePaint)

        // 3) Preserved structural details (collars, lapels, buttons, zippers, belts, pockets, bows)
        drawUpperDetails(
            canvas, sil, neck, det, topY, waistY, waistHalfW, hemY,
            fabricColor, shadeColor, outlineColor, contrastAccent,
            scale, ox, oy, matrix
        )
    }

    private fun buildSleeves(sleeve: SleeveStyle, topY: Float, shHalf: Float): List<Path> {
        val lx = 50f - shHalf
        val rx = 50f + shHalf
        return when (sleeve) {
            SleeveStyle.NONE, SleeveStyle.SLEEVELESS -> emptyList()
            SleeveStyle.CAP -> listOf(
                Path().apply { moveTo(lx, topY + 3.5f); lineTo(lx - 5.5f, topY + 12f); lineTo(lx + 1f, topY + 15f); close() },
                Path().apply { moveTo(rx, topY + 3.5f); lineTo(rx + 5.5f, topY + 12f); lineTo(rx - 1f, topY + 15f); close() }
            )
            SleeveStyle.SHORT -> listOf(
                Path().apply { moveTo(lx, topY + 3.5f); lineTo(lx - 11f, topY + 16f); lineTo(lx - 5f, topY + 21f); lineTo(lx + 1f, topY + 17f); close() },
                Path().apply { moveTo(rx, topY + 3.5f); lineTo(rx + 11f, topY + 16f); lineTo(rx + 5f, topY + 21f); lineTo(rx - 1f, topY + 17f); close() }
            )
            SleeveStyle.PUFF_SHORT -> listOf(
                Path().apply {
                    moveTo(lx, topY + 3.5f)
                    cubicTo(lx - 12f, topY + 3f, lx - 14f, topY + 16f, lx - 5f, topY + 19f)
                    lineTo(lx + 1f, topY + 16f); close()
                },
                Path().apply {
                    moveTo(rx, topY + 3.5f)
                    cubicTo(rx + 12f, topY + 3f, rx + 14f, topY + 16f, rx + 5f, topY + 19f)
                    lineTo(rx - 1f, topY + 16f); close()
                }
            )
            SleeveStyle.THREE_QUARTER -> listOf(
                Path().apply { moveTo(lx, topY + 3.5f); lineTo(lx - 15f, topY + 28f); lineTo(lx - 9f, topY + 31f); lineTo(lx + 1f, topY + 17f); close() },
                Path().apply { moveTo(rx, topY + 3.5f); lineTo(rx + 15f, topY + 28f); lineTo(rx + 9f, topY + 31f); lineTo(rx - 1f, topY + 17f); close() }
            )
            SleeveStyle.BELL -> listOf(
                Path().apply { moveTo(lx, topY + 3.5f); lineTo(lx - 17f, topY + 36f); lineTo(lx - 7f, topY + 39f); lineTo(lx + 1f, topY + 18f); close() },
                Path().apply { moveTo(rx, topY + 3.5f); lineTo(rx + 17f, topY + 36f); lineTo(rx + 7f, topY + 39f); lineTo(rx - 1f, topY + 18f); close() }
            )
            SleeveStyle.KIMONO -> listOf(
                Path().apply { moveTo(lx, topY + 3.5f); lineTo(lx - 16f, topY + 19f); lineTo(lx - 10f, topY + 28f); lineTo(lx + 1f, topY + 20f); close() },
                Path().apply { moveTo(rx, topY + 3.5f); lineTo(rx + 16f, topY + 19f); lineTo(rx + 10f, topY + 28f); lineTo(rx - 1f, topY + 20f); close() }
            )
            SleeveStyle.BALLOON, SleeveStyle.PUFF_LONG -> listOf(
                Path().apply {
                    moveTo(lx, topY + 3.5f)
                    cubicTo(lx - 15f, topY + 10f, lx - 18f, topY + 32f, lx - 11f, topY + 39f)
                    lineTo(lx - 7f, topY + 39f); lineTo(lx + 1f, topY + 18f); close()
                },
                Path().apply {
                    moveTo(rx, topY + 3.5f)
                    cubicTo(rx + 15f, topY + 10f, rx + 18f, topY + 32f, rx + 11f, topY + 39f)
                    lineTo(rx + 7f, topY + 39f); lineTo(rx - 1f, topY + 18f); close()
                }
            )
            SleeveStyle.LONG_CUFF -> listOf(
                Path().apply { moveTo(lx, topY + 3.5f); lineTo(lx - 14f, topY + 40f); lineTo(lx - 8.5f, topY + 41.5f); lineTo(lx + 1f, topY + 18f); close() },
                Path().apply { moveTo(rx, topY + 3.5f); lineTo(rx + 14f, topY + 40f); lineTo(rx + 8.5f, topY + 41.5f); lineTo(rx - 1f, topY + 18f); close() }
            )
        }
    }

    private fun drawUpperDetails(
        canvas: Canvas,
        sil: GarmentSilhouette,
        neck: NecklineStyle,
        det: DetailStyle,
        topY: Float,
        waistY: Float,
        waistHalfW: Float,
        hemY: Float,
        fabricColor: Int,
        shadeColor: Int,
        outlineColor: Int,
        contrastAccent: Int,
        scale: Float,
        ox: Float,
        oy: Float,
        matrix: Matrix
    ) {
        fun tx(x: Float) = ox + x * scale
        fun ty(y: Float) = oy + y * scale
        fun tPath(p: Path) = Path(p).apply { transform(matrix) }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.25f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = outlineColor
        }
        val collarFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightenColor(fabricColor, 0.14f) }
        val buttonFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF7F2EC.toInt() }
        val darkButtonFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = contrastAccent }
        val metalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC5A872.toInt() }

        // Neckline / Collar geometry
        when (neck) {
            NecklineStyle.POINTED_COLLAR -> {
                val leftCollar = Path().apply { moveTo(42f, topY); lineTo(50f, topY + 6f); lineTo(44f, topY + 10.5f); close() }
                val rightCollar = Path().apply { moveTo(58f, topY); lineTo(50f, topY + 6f); lineTo(56f, topY + 10.5f); close() }
                listOf(leftCollar, rightCollar).forEach { c ->
                    canvas.drawPath(tPath(c), collarFill)
                    canvas.drawPath(tPath(c), strokePaint)
                }
            }
            NecklineStyle.PETER_PAN_COLLAR -> {
                val leftCollar = Path().apply {
                    moveTo(42f, topY); cubicTo(40f, topY + 8f, 47f, topY + 10f, 50f, topY + 6f); close()
                }
                val rightCollar = Path().apply {
                    moveTo(58f, topY); cubicTo(60f, topY + 8f, 53f, topY + 10f, 50f, topY + 6f); close()
                }
                listOf(leftCollar, rightCollar).forEach { c ->
                    canvas.drawPath(tPath(c), collarFill)
                    canvas.drawPath(tPath(c), strokePaint)
                }
            }
            NecklineStyle.MANDARIN_COLLAR -> {
                val band = Path().apply {
                    moveTo(42f, topY - 2.5f); lineTo(58f, topY - 2.5f); lineTo(58f, topY + 3f)
                    quadTo(50f, topY + 5f, 42f, topY + 3f); close()
                }
                canvas.drawPath(tPath(band), collarFill)
                canvas.drawPath(tPath(band), strokePaint)
            }
            NecklineStyle.TURTLENECK -> {
                val neckTube = Path().apply {
                    moveTo(43f, topY - 6f); lineTo(57f, topY - 6f); lineTo(57f, topY + 3f); lineTo(43f, topY + 3f); close()
                }
                canvas.drawPath(tPath(neckTube), collarFill)
                canvas.drawPath(tPath(neckTube), strokePaint)
            }
            NecklineStyle.SHIRT_LAPEL -> {
                val lLapel = Path().apply { moveTo(42f, topY); lineTo(38f, topY + 13f); lineTo(44f, topY + 16f); lineTo(49f, topY + 23f); close() }
                val rLapel = Path().apply { moveTo(58f, topY); lineTo(62f, topY + 13f); lineTo(56f, topY + 16f); lineTo(51f, topY + 23f); close() }
                listOf(lLapel, rLapel).forEach { lp ->
                    canvas.drawPath(tPath(lp), collarFill)
                    canvas.drawPath(tPath(lp), strokePaint)
                }
            }
            NecklineStyle.BOW_TIE -> {
                // Draw pussy-bow ribbon at neck
                val lBow = Path().apply { moveTo(50f, topY + 6f); lineTo(42f, topY + 2f); lineTo(43f, topY + 9f); close() }
                val rBow = Path().apply { moveTo(50f, topY + 6f); lineTo(58f, topY + 2f); lineTo(57f, topY + 9f); close() }
                listOf(lBow, rBow).forEach { b ->
                    canvas.drawPath(tPath(b), collarFill)
                    canvas.drawPath(tPath(b), strokePaint)
                }
                canvas.drawLine(tx(50f), ty(topY + 6f), tx(46f), ty(topY + 16f), strokePaint)
                canvas.drawLine(tx(50f), ty(topY + 6f), tx(54f), ty(topY + 16f), strokePaint)
            }
            NecklineStyle.WRAP_V -> {
                canvas.drawLine(tx(43f), ty(topY), tx(57f), ty(waistY - 3f), strokePaint)
            }
            else -> {}
        }

        // Open cardigan/jacket center line
        if (sil in setOf(
                GarmentSilhouette.JACKET_BLAZER, GarmentSilhouette.JACKET_DENIM,
                GarmentSilhouette.JACKET_TRENCH, GarmentSilhouette.JACKET_CROPPED,
                GarmentSilhouette.CARDIGAN_OPEN, GarmentSilhouette.CARDIGAN_BELTED
            )
        ) {
            val startCenterY = if (neck == NecklineStyle.SHIRT_LAPEL) topY + 22f else topY + 6f
            canvas.drawLine(tx(50f), ty(startCenterY), tx(50f), ty(hemY), strokePaint)
        }

        // Functional structural details (never recolored into fabric flatness)
        when (det) {
            DetailStyle.BUTTON_PLACKET, DetailStyle.PEARL_BUTTONS -> {
                val bPaint = if (det == DetailStyle.PEARL_BUTTONS) buttonFill else darkButtonFill
                canvas.drawLine(tx(50f), ty(topY + 7f), tx(50f), ty(hemY - 4f), strokePaint.apply { alpha = 140 })
                val count = if (hemY > 75f) 5 else 4
                for (i in 0 until count) {
                    val by = topY + 12f + i * 10.5f
                    if (by < hemY - 3f) {
                        canvas.drawCircle(tx(50f), ty(by), 1.35f * scale, bPaint)
                        canvas.drawCircle(tx(50f), ty(by), 1.35f * scale, strokePaint)
                    }
                }
            }
            DetailStyle.DOUBLE_BREASTED -> {
                for (i in 0 until 3) {
                    val by = topY + 20f + i * 10f
                    canvas.drawCircle(tx(46f), ty(by), 1.4f * scale, darkButtonFill)
                    canvas.drawCircle(tx(54f), ty(by), 1.4f * scale, darkButtonFill)
                }
            }
            DetailStyle.ZIPPER_FRONT -> {
                val zipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * scale
                    color = 0xFFB0B8C5.toInt()
                    pathEffect = DashPathEffect(floatArrayOf(2f * scale, 1.5f * scale), 0f)
                }
                canvas.drawLine(tx(50f), ty(topY + 7f), tx(50f), ty(hemY - 2f), zipPaint)
                canvas.drawRect(tx(49f), ty(topY + 9f), tx(51f), ty(topY + 13f), metalPaint)
            }
            DetailStyle.CHEST_POCKETS -> {
                listOf(37f, 55f).forEach { px ->
                    canvas.drawRect(tx(px), ty(topY + 14f), tx(px + 8f), ty(topY + 23f), strokePaint)
                    canvas.drawLine(tx(px), ty(topY + 17f), tx(px + 8f), ty(topY + 17f), strokePaint)
                }
            }
            DetailStyle.BELT_SASH, DetailStyle.BUCKLE_STRAP -> {
                val bw = waistHalfW
                canvas.drawRect(tx(50f - bw), ty(waistY - 2f), tx(50f + bw), ty(waistY + 2.5f), Paint().apply { color = shadeColor })
                canvas.drawRect(tx(50f - bw), ty(waistY - 2f), tx(50f + bw), ty(waistY + 2.5f), strokePaint)
                if (det == DetailStyle.BUCKLE_STRAP) {
                    canvas.drawRect(tx(47.5f), ty(waistY - 2.6f), tx(52.5f), ty(waistY + 3.1f), metalPaint)
                } else {
                    canvas.drawLine(tx(50f), ty(waistY + 2.5f), tx(46f), ty(waistY + 13f), strokePaint)
                    canvas.drawLine(tx(50f), ty(waistY + 2.5f), tx(53f), ty(waistY + 11f), strokePaint)
                }
            }
            DetailStyle.PLEAT_FOLDS -> {
                val pleatStart = if (hemY > 78f) waistY else topY + 12f
                listOf(42f, 46f, 54f, 58f).forEach { px ->
                    canvas.drawLine(tx(px), ty(pleatStart), tx(px + (px - 50f) * 0.45f), ty(hemY - 2f), strokePaint)
                }
            }
            DetailStyle.DENIM_STITCH -> {
                val stitchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f * scale
                    color = 0xFFE3B778.toInt()
                    pathEffect = DashPathEffect(floatArrayOf(2.2f * scale, 1.8f * scale), 0f)
                }
                canvas.drawLine(tx(47f), ty(topY + 8f), tx(47f), ty(hemY - 2f), stitchPaint)
                canvas.drawLine(tx(53f), ty(topY + 8f), tx(53f), ty(hemY - 2f), stitchPaint)
                listOf(37f, 55f).forEach { px ->
                    canvas.drawRect(tx(px), ty(topY + 14f), tx(px + 8f), ty(topY + 22f), stitchPaint)
                }
            }
            DetailStyle.BOW_ACCENT -> {
                val bowY = if (sil == GarmentSilhouette.TOP_CROP || sil == GarmentSilhouette.DRESS_WRAP) waistY else topY + 10f
                val l = Path().apply { moveTo(50f, bowY); lineTo(44f, bowY - 3f); lineTo(44f, bowY + 3f); close() }
                val r = Path().apply { moveTo(50f, bowY); lineTo(56f, bowY - 3f); lineTo(56f, bowY + 3f); close() }
                canvas.drawPath(tPath(l), collarFill); canvas.drawPath(tPath(l), strokePaint)
                canvas.drawPath(tPath(r), collarFill); canvas.drawPath(tPath(r), strokePaint)
            }
            DetailStyle.RUFFLE_TRIM -> {
                val wave = Path().apply {
                    moveTo(50f - waistHalfW, hemY - 2f)
                    for (x in (50 - waistHalfW.toInt())..(50 + waistHalfW.toInt()) step 6) {
                        quadTo(x + 3f, hemY + 2.5f, (x + 6f).coerceAtMost(50f + waistHalfW), hemY - 2f)
                    }
                }
                canvas.drawPath(tPath(wave), strokePaint)
            }
            DetailStyle.LACE_UP -> {
                for (i in 0 until 4) {
                    val ly = topY + 9f + i * 3.5f
                    canvas.drawLine(tx(47f), ty(ly), tx(53f), ty(ly + 2.5f), strokePaint)
                    canvas.drawLine(tx(53f), ty(ly), tx(47f), ty(ly + 2.5f), strokePaint)
                }
            }
            DetailStyle.CLEAN_MINIMAL -> {}
        }
    }

    private fun drawLowerGarment(
        canvas: Canvas,
        sil: GarmentSilhouette,
        hem: HemStyle,
        pat: PatternStyle,
        det: DetailStyle,
        fabricColor: Int,
        shadeColor: Int,
        highlightColor: Int,
        outlineColor: Int,
        patternColor: Int,
        side: Float,
        ox: Float,
        oy: Float,
        matrix: Matrix
    ) {
        val scale = side / 100f
        fun tx(x: Float) = ox + x * scale
        fun ty(y: Float) = oy + y * scale
        fun tPath(p: Path) = Path(p).apply { transform(matrix) }

        val fabricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fabricColor }
        val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadeColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = outlineColor
        }
        val fineStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.0f * scale
            color = outlineColor
        }

        val isSkirt = sil in setOf(
            GarmentSilhouette.SKIRT_ALINE, GarmentSilhouette.SKIRT_PLEATED,
            GarmentSilhouette.SKIRT_PENCIL, GarmentSilhouette.SKIRT_TIERED
        )

        if (isSkirt) {
            val topY = 14f
            val waistHalf = 19f
            val hemY = when (sil) {
                GarmentSilhouette.SKIRT_PENCIL -> 80f
                GarmentSilhouette.SKIRT_TIERED -> 88f
                else -> 84f
            }
            val hemHalf = when (sil) {
                GarmentSilhouette.SKIRT_PENCIL -> 20f
                GarmentSilhouette.SKIRT_PLEATED -> 34f
                GarmentSilhouette.SKIRT_TIERED -> 35f
                else -> 31f
            }

            val skirtPath = Path().apply {
                moveTo(50f - waistHalf, topY)
                lineTo(50f + waistHalf, topY)
                lineTo(50f + hemHalf, hemY)
                quadTo(50f, hemY + 3f, 50f - hemHalf, hemY)
                close()
            }
            val tSkirt = tPath(skirtPath)
            canvas.drawPath(tSkirt, fabricPaint)
            canvas.save()
            canvas.clipPath(tSkirt)
            drawPattern(canvas, pat, patternColor, highlightColor, scale, ox, oy)
            if (sil == GarmentSilhouette.SKIRT_PLEATED || det == DetailStyle.PLEAT_FOLDS) {
                for (i in -3..3) {
                    val topX = 50f + i * 4.6f
                    val botX = 50f + i * 8.5f
                    canvas.drawLine(tx(topX), ty(topY + 5f), tx(botX), ty(hemY), fineStroke)
                }
            }
            if (sil == GarmentSilhouette.SKIRT_TIERED) {
                canvas.drawLine(tx(24f), ty(38f), tx(76f), ty(38f), fineStroke)
                canvas.drawLine(tx(20f), ty(62f), tx(80f), ty(62f), fineStroke)
            }
            canvas.restore()
            canvas.drawPath(tSkirt, strokePaint)
            // Waistband
            canvas.drawRect(tx(50f - waistHalf), ty(topY), tx(50f + waistHalf), ty(topY + 5f), shadePaint)
            canvas.drawRect(tx(50f - waistHalf), ty(topY), tx(50f + waistHalf), ty(topY + 5f), strokePaint)
        } else {
            // Pants / Trousers / Jeans
            val topY = 12f
            val waistHalf = 20f
            val hipHalf = 22.5f
            val hemY = if (hem == HemStyle.CROPPED) 83f else 90f
            val legOut = when (sil) {
                GarmentSilhouette.TROUSERS_WIDE -> 30f
                GarmentSilhouette.JEANS_FLARE -> 29f
                GarmentSilhouette.TROUSERS_PLEATED -> 23f
                else -> 21.5f
            }
            val legIn = when (sil) {
                GarmentSilhouette.TROUSERS_WIDE -> 3.5f
                GarmentSilhouette.JEANS_FLARE -> 4.5f
                else -> 6f
            }

            val pantsPath = Path().apply {
                moveTo(50f - waistHalf, topY)
                lineTo(50f + waistHalf, topY)
                lineTo(50f + hipHalf, 28f)
                if (sil == GarmentSilhouette.JEANS_FLARE) {
                    lineTo(50f + hipHalf - 3f, 55f) // fitted knee
                    lineTo(50f + legOut, hemY)
                } else {
                    lineTo(50f + legOut, hemY)
                }
                lineTo(50f + legIn, hemY)
                lineTo(50f, 40f) // rise crotch
                lineTo(50f - legIn, hemY)
                lineTo(50f - legOut, hemY)
                if (sil == GarmentSilhouette.JEANS_FLARE) {
                    lineTo(50f - hipHalf + 3f, 55f)
                }
                lineTo(50f - hipHalf, 28f)
                close()
            }
            val tPants = tPath(pantsPath)
            canvas.drawPath(tPants, fabricPaint)
            canvas.save()
            canvas.clipPath(tPants)
            drawPattern(canvas, pat, patternColor, highlightColor, scale, ox, oy)
            if (sil == GarmentSilhouette.TROUSERS_PLEATED || det == DetailStyle.PLEAT_FOLDS) {
                canvas.drawLine(tx(39f), ty(18f), tx(38f), ty(76f), fineStroke)
                canvas.drawLine(tx(61f), ty(18f), tx(62f), ty(76f), fineStroke)
            }
            if (hem == HemStyle.CUFFED) {
                canvas.drawRect(tx(16f), ty(hemY - 5f), tx(84f), ty(hemY), shadePaint)
                canvas.drawLine(tx(16f), ty(hemY - 5f), tx(84f), ty(hemY - 5f), fineStroke)
            }
            canvas.restore()
            canvas.drawPath(tPants, strokePaint)

            // Waistband + fly + pockets
            canvas.drawRect(tx(50f - waistHalf), ty(topY), tx(50f + waistHalf), ty(topY + 5f), shadePaint)
            canvas.drawRect(tx(50f - waistHalf), ty(topY), tx(50f + waistHalf), ty(topY + 5f), strokePaint)
            canvas.drawLine(tx(50f), ty(topY + 5f), tx(50f), ty(35f), fineStroke)
            canvas.drawArc(RectF(tx(27f), ty(17f), tx(38f), ty(28f)), 0f, 90f, false, fineStroke)
            canvas.drawArc(RectF(tx(62f), ty(17f), tx(73f), ty(28f)), 90f, 90f, false, fineStroke)

            if (det == DetailStyle.DENIM_STITCH) {
                val stitchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f * scale
                    color = 0xFFE3B778.toInt()
                    pathEffect = DashPathEffect(floatArrayOf(2f * scale, 1.5f * scale), 0f)
                }
                canvas.drawLine(tx(51.5f), ty(topY + 5.5f), tx(51.5f), ty(35f), stitchPaint)
                canvas.drawLine(tx(50f - waistHalf + 2f), ty(topY + 2.5f), tx(50f + waistHalf - 2f), ty(topY + 2.5f), stitchPaint)
            } else if (det == DetailStyle.BELT_SASH || det == DetailStyle.BUCKLE_STRAP) {
                val buckle = Paint().apply { color = 0xFFC5A872.toInt() }
                canvas.drawRect(tx(47.5f), ty(topY - 0.5f), tx(52.5f), ty(topY + 5.5f), buckle)
            }
        }
    }

    private fun drawFootwear(
        canvas: Canvas,
        sil: GarmentSilhouette,
        det: DetailStyle,
        fabricColor: Int,
        shadeColor: Int,
        outlineColor: Int,
        side: Float,
        ox: Float,
        oy: Float,
        matrix: Matrix
    ) {
        val scale = side / 100f
        fun tx(x: Float) = ox + x * scale
        fun ty(y: Float) = oy + y * scale
        fun tPath(p: Path) = Path(p).apply { transform(matrix) }

        val fabricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fabricColor }
        val solePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEFECE8.toInt() }
        val darkSolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF342A30.toInt() }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = outlineColor
        }

        val upperPath = when (sil) {
            GarmentSilhouette.SHOE_SNEAKER -> Path().apply {
                moveTo(22f, 44f); lineTo(34f, 48f); lineTo(55f, 38f); lineTo(76f, 58f)
                quadTo(86f, 65f, 84f, 71f); lineTo(18f, 71f); close()
            }
            GarmentSilhouette.SHOE_BOOT -> Path().apply {
                moveTo(24f, 22f); lineTo(46f, 22f); lineTo(49f, 52f); lineTo(77f, 62f)
                quadTo(85f, 67f, 82f, 74f); lineTo(22f, 74f); close()
            }
            GarmentSilhouette.SHOE_HEEL -> Path().apply {
                moveTo(22f, 46f); lineTo(30f, 52f); quadTo(48f, 66f, 66f, 64f)
                lineTo(84f, 69f); quadTo(88f, 74f, 76f, 76f)
                lineTo(44f, 70f); lineTo(31f, 60f); lineTo(31f, 80f); lineTo(26f, 80f); lineTo(25f, 58f); close()
            }
            GarmentSilhouette.SHOE_SANDAL -> Path().apply {
                moveTo(25f, 44f); lineTo(33f, 44f); lineTo(35f, 62f)
                lineTo(66f, 63f); lineTo(82f, 71f); lineTo(24f, 71f); close()
            }
            GarmentSilhouette.SHOE_LOAFER -> Path().apply {
                moveTo(20f, 50f); lineTo(48f, 52f); lineTo(68f, 58f)
                quadTo(86f, 63f, 83f, 72f); lineTo(18f, 72f); close()
            }
            else -> Path().apply { // SHOE_FLAT
                moveTo(20f, 55f); quadTo(45f, 68f, 67f, 60f)
                quadTo(84f, 62f, 82f, 72f); lineTo(18f, 72f); close()
            }
        }

        val tUpper = tPath(upperPath)
        canvas.drawPath(tUpper, fabricPaint)
        canvas.drawPath(tUpper, strokePaint)

        // Sole / heel details
        when (sil) {
            GarmentSilhouette.SHOE_SNEAKER -> {
                canvas.drawRect(tx(17f), ty(71f), tx(85f), ty(78f), solePaint)
                canvas.drawRect(tx(17f), ty(71f), tx(85f), ty(78f), strokePaint)
                // Laces
                listOf(48f, 54f, 60f).forEach { lx ->
                    canvas.drawLine(tx(lx), ty(45f), tx(lx + 4f), ty(50f), strokePaint)
                }
            }
            GarmentSilhouette.SHOE_BOOT -> {
                canvas.drawRect(tx(21f), ty(74f), tx(83f), ty(80f), darkSolePaint)
                canvas.drawRect(tx(22f), ty(74f), tx(36f), ty(84f), darkSolePaint)
                if (det == DetailStyle.LACE_UP) {
                    for (y in 30..54 step 6) {
                        canvas.drawLine(tx(34f), ty(y.toFloat()), tx(45f), ty(y + 3f), strokePaint)
                    }
                }
            }
            GarmentSilhouette.SHOE_SANDAL -> {
                canvas.drawRect(tx(23f), ty(71f), tx(83f), ty(76f), darkSolePaint)
                canvas.drawRect(tx(24f), ty(76f), tx(34f), ty(84f), darkSolePaint)
            }
            GarmentSilhouette.SHOE_LOAFER -> {
                canvas.drawRect(tx(18f), ty(72f), tx(83f), ty(77f), darkSolePaint)
                canvas.drawRect(tx(46f), ty(54f), tx(58f), ty(58f), Paint().apply { color = 0xFFC5A872.toInt() })
            }
            GarmentSilhouette.SHOE_FLAT -> {
                canvas.drawRect(tx(18f), ty(72f), tx(82f), ty(76f), darkSolePaint)
                if (det == DetailStyle.BOW_ACCENT) {
                    canvas.drawCircle(tx(68f), ty(59f), 2.5f * scale, strokePaint)
                }
            }
            else -> {}
        }
    }

    private fun drawAccessory(
        canvas: Canvas,
        sil: GarmentSilhouette,
        pat: PatternStyle,
        det: DetailStyle,
        fabricColor: Int,
        shadeColor: Int,
        highlightColor: Int,
        outlineColor: Int,
        patternColor: Int,
        side: Float,
        ox: Float,
        oy: Float,
        matrix: Matrix
    ) {
        val scale = side / 100f
        fun tx(x: Float) = ox + x * scale
        fun ty(y: Float) = oy + y * scale
        fun tPath(p: Path) = Path(p).apply { transform(matrix) }

        val fabricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fabricColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = outlineColor
        }
        val metalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
            color = 0xFFC5A872.toInt()
        }

        when (sil) {
            GarmentSilhouette.HIJAB_DRAPE -> {
                val p = Path().apply {
                    moveTo(32f, 20f); cubicTo(32f, 10f, 68f, 10f, 68f, 24f)
                    lineTo(75f, 82f); quadTo(50f, 88f, 28f, 76f); close()
                }
                val tp = tPath(p)
                canvas.drawPath(tp, fabricPaint)
                canvas.save(); canvas.clipPath(tp)
                drawPattern(canvas, pat, patternColor, highlightColor, scale, ox, oy)
                canvas.restore()
                canvas.drawPath(tp, strokePaint)
                canvas.drawArc(RectF(tx(37f), ty(18f), tx(63f), ty(42f)), 0f, 180f, false, strokePaint)
            }
            GarmentSilhouette.SCARF_NECK -> {
                val p = Path().apply {
                    moveTo(28f, 34f); quadTo(50f, 24f, 72f, 34f); lineTo(76f, 50f)
                    lineTo(56f, 52f); lineTo(62f, 82f); lineTo(47f, 82f); lineTo(43f, 54f)
                    lineTo(24f, 50f); close()
                }
                val tp = tPath(p)
                canvas.drawPath(tp, fabricPaint)
                canvas.save(); canvas.clipPath(tp)
                drawPattern(canvas, pat, patternColor, highlightColor, scale, ox, oy)
                canvas.restore()
                canvas.drawPath(tp, strokePaint)
            }
            GarmentSilhouette.BAG_TOTE -> {
                canvas.drawArc(RectF(tx(36f), ty(16f), tx(64f), ty(44f)), 180f, 180f, false, strokePaint)
                val bag = Path().apply {
                    moveTo(24f, 36f); lineTo(76f, 36f); lineTo(72f, 84f); lineTo(28f, 84f); close()
                }
                val tb = tPath(bag)
                canvas.drawPath(tb, fabricPaint)
                canvas.drawPath(tb, strokePaint)
                canvas.drawLine(tx(28f), ty(46f), tx(72f), ty(46f), strokePaint)
            }
            GarmentSilhouette.BAG_CROSSBODY -> {
                canvas.drawLine(tx(26f), ty(42f), tx(50f), ty(14f), metalPaint)
                canvas.drawLine(tx(74f), ty(42f), tx(50f), ty(14f), metalPaint)
                val body = Path().apply {
                    moveTo(24f, 40f); lineTo(76f, 40f); lineTo(74f, 80f); lineTo(26f, 80f); close()
                }
                canvas.drawPath(tPath(body), fabricPaint)
                canvas.drawPath(tPath(body), strokePaint)
                val flap = Path().apply { moveTo(24f, 40f); lineTo(76f, 40f); quadTo(50f, 64f, 24f, 40f); close() }
                canvas.drawPath(tPath(flap), strokePaint)
                canvas.drawCircle(tx(50f), ty(57f), 2.5f * scale, Paint().apply { color = 0xFFC5A872.toInt() })
            }
            GarmentSilhouette.JEWELLERY_NECKLACE -> {
                canvas.drawArc(RectF(tx(26f), ty(22f), tx(74f), ty(68f)), 10f, 160f, false, metalPaint)
                val pearlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fabricColor }
                for (i in 0..4) {
                    val px = 34f + i * 8f
                    val py = 62f + if (i == 2) 7f else if (i == 1 || i == 3) 4f else 0f
                    canvas.drawCircle(tx(px), ty(py), 3.2f * scale, pearlPaint)
                    canvas.drawCircle(tx(px), ty(py), 3.2f * scale, strokePaint)
                }
            }
            else -> {}
        }
    }

    private fun drawPattern(
        canvas: Canvas,
        pat: PatternStyle,
        patternColor: Int,
        highlightColor: Int,
        scale: Float,
        ox: Float,
        oy: Float
    ) {
        fun tx(x: Float) = ox + x * scale
        fun ty(y: Float) = oy + y * scale
        val pStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * scale
            color = patternColor
            alpha = 110
        }
        val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = patternColor
            alpha = 115
        }
        when (pat) {
            PatternStyle.SOLID -> {}
            PatternStyle.VERTICAL_STRIPES, PatternStyle.RIBBED_KNIT -> {
                val step = if (pat == PatternStyle.RIBBED_KNIT) 3 else 5
                for (x in 15..85 step step) {
                    canvas.drawLine(tx(x.toFloat()), ty(10f), tx(x.toFloat()), ty(95f), pStroke)
                }
            }
            PatternStyle.HORIZONTAL_STRIPES -> {
                for (y in 18..90 step 6) {
                    canvas.drawLine(tx(10f), ty(y.toFloat()), tx(90f), ty(y.toFloat()), pStroke)
                }
            }
            PatternStyle.GINGHAM_PLAID -> {
                val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = patternColor; alpha = 60 }
                for (x in 12..88 step 12) canvas.drawRect(tx(x.toFloat()), ty(10f), tx(x + 6f), ty(95f), checkPaint)
                for (y in 12..92 step 12) canvas.drawRect(tx(10f), ty(y.toFloat()), tx(90f), ty(y + 6f), checkPaint)
            }
            PatternStyle.POLKA_DOTS -> {
                for (y in 20..88 step 10) {
                    val shift = if ((y / 10) % 2 == 0) 0f else 5f
                    for (x in 20..82 step 10) {
                        canvas.drawCircle(tx(x + shift), ty(y.toFloat()), 1.4f * scale, pFill)
                    }
                }
            }
            PatternStyle.FLORAL_BOTANICAL -> {
                val petal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = highlightColor; alpha = 180 }
                val centers = listOf(38f to 36f, 60f to 42f, 46f to 62f, 62f to 74f, 36f to 76f)
                centers.forEach { (cx, cy) ->
                    canvas.drawCircle(tx(cx - 2f), ty(cy), 1.6f * scale, petal)
                    canvas.drawCircle(tx(cx + 2f), ty(cy), 1.6f * scale, petal)
                    canvas.drawCircle(tx(cx), ty(cy - 2f), 1.6f * scale, petal)
                    canvas.drawCircle(tx(cx), ty(cy + 2f), 1.6f * scale, petal)
                    canvas.drawCircle(tx(cx), ty(cy), 1.1f * scale, pFill)
                }
            }
            PatternStyle.COLOR_BLOCK -> {
                val block = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = patternColor; alpha = 75 }
                canvas.drawRect(tx(10f), ty(50f), tx(90f), ty(95f), block)
            }
            PatternStyle.EMBROIDERY_TRIM -> {
                val emb = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = highlightColor; alpha = 210 }
                for (x in 38..62 step 6) {
                    canvas.drawCircle(tx(x.toFloat()), ty(25f), 1.4f * scale, emb)
                    canvas.drawCircle(tx(x.toFloat()), ty(82f), 1.3f * scale, emb)
                }
            }
        }
    }

    private fun luminance(color: Int): Float {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val a = (color ushr 24) and 0xFF
        val r = (((color shr 16) and 0xFF) * (1f - factor)).toInt().coerceIn(0, 255)
        val g = (((color shr 8) and 0xFF) * (1f - factor)).toInt().coerceIn(0, 255)
        val b = ((color and 0xFF) * (1f - factor)).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun lightenColor(color: Int, factor: Float): Int {
        val a = (color ushr 24) and 0xFF
        val r0 = (color shr 16) and 0xFF
        val g0 = (color shr 8) and 0xFF
        val b0 = color and 0xFF
        val r = (r0 + (255 - r0) * factor).toInt().coerceIn(0, 255)
        val g = (g0 + (255 - g0) * factor).toInt().coerceIn(0, 255)
        val b = (b0 + (255 - b0) * factor).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun adjustColor(color: Int, mul: Float, mixDark: Float): Int {
        val dark = darkenColor(color, mul)
        val r = (((dark shr 16) and 0xFF) * (1f - mixDark)).toInt().coerceIn(0, 255)
        val g = (((dark shr 8) and 0xFF) * (1f - mixDark)).toInt().coerceIn(0, 255)
        val b = ((dark and 0xFF) * (1f - mixDark)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
