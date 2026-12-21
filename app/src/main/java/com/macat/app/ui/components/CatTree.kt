package com.macat.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.macat.app.R
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType

/** Lime header block with the green dot grid and rounded bottom corners (R36), drawn behind the page. */
@Composable
fun LimeHeader(height: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    Box(
        modifier.fillMaxWidth().height(height)
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .limeGrid(),
        content = content,
    )
}

/**
 * MauMau sitting in the round cat bed (Figma: bed back → MauMau → bed front).
 * Proportions from the My Cats / Bagikan headers: bed W × 0.624W, MauMau 0.654W wide, 0.078W above the bed.
 */
@Composable
fun MauMauInBed(
    width: Dp,
    modifier: Modifier = Modifier,
    mood: MauMauMood = MauMauMood.Happy,
    /** Applied to MauMau only (not the bed), e.g. to make him lean or hop. */
    catModifier: Modifier = Modifier,
) {
    val bedH = width * 0.6241f
    val mauMauW = width * 0.6542f
    val lift = width * 0.0784f
    Box(modifier.size(width, bedH + lift), contentAlignment = Alignment.TopCenter) {
        Image(painterResource(R.drawable.patpat_bed_back), null, Modifier.offset(y = lift).size(width, bedH), contentScale = ContentScale.FillBounds)
        if (mood == MauMauMood.Sleep) {
            // Figma "MauMau / Sleep in bed": a curled-up head with floating Zs, exported 183 × 179 from (45, -47.1) on a 255-wide bed.
            val s = width / 255.dp
            Image(
                painterResource(R.drawable.maumau_sleep_bed), "MauMau tidur",
                Modifier.align(Alignment.TopStart).wrapContentSize(Alignment.TopStart, unbounded = true)
                    .offset(x = 45.dp * s, y = (-47.1).dp * s).size(183.dp * s, 179.dp * s),
            )
        } else {
            MauMau(mood, catModifier, width = mauMauW, breathe = true)
        }
        Image(painterResource(R.drawable.patpat_bed_front), null, Modifier.offset(y = lift).size(width, bedH), contentScale = ContentScale.FillBounds)
    }
}

/** Faint green paw print scattered over the mint page. */
@Composable
fun BgPaw(size: Dp, rotation: Float, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.bg_paw), null, modifier.size(size).rotate(rotation))
}

/** Sisal scratching post (honey-200, diagonal honey-400 rope stripes every 10 dp). */
@Composable
fun SisalPost(height: Dp, modifier: Modifier = Modifier, roundTop: Boolean = true, roundBottom: Boolean = true) {
    val shape = RoundedCornerShape(
        topStart = if (roundTop) 10.dp else 0.dp, topEnd = if (roundTop) 10.dp else 0.dp,
        bottomStart = if (roundBottom) 10.dp else 0.dp, bottomEnd = if (roundBottom) 10.dp else 0.dp,
    )
    Box(
        modifier.width(20.dp).height(height).clip(shape).background(MacatPalette.Honey200)
            .drawBehind {
                val step = 10.dp.toPx()
                val stroke = 2.5.dp.toPx()
                val rope = MacatPalette.Honey400.copy(alpha = 0.55f)
                var y = 0.93.dp.toPx() + 4.75.dp.toPx()
                while (y < size.height + step) {
                    rotate(-12f, Offset(size.width / 2, y)) {
                        drawLine(rope, Offset(-6.dp.toPx(), y), Offset(size.width + 6.dp.toPx(), y), stroke)
                    }
                    y += step
                }
            },
    )
}

/** Shelf plank: orange-300 board, 3 dp white top highlight, orange-500 foot and a soft green shadow. */
@Composable
fun Plank(modifier: Modifier = Modifier, height: Dp = 24.dp) {
    Box(modifier.fillMaxWidth().height(height + 5.dp)) {
        Box(
            Modifier.offset(y = 5.dp).fillMaxWidth().height(height)
                .shadow(10.dp, RoundedCornerShape(12.dp), clip = false, ambientColor = MacatPalette.GreenGlow, spotColor = MacatPalette.GreenGlow)
                .background(MacatPalette.Orange500, RoundedCornerShape(12.dp)),
        )
        Box(
            Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(12.dp)).background(MacatPalette.Orange300)
                .drawBehind { drawRect(Color.White.copy(alpha = 0.55f), size = Size(size.width, 3.dp.toPx())) },
        )
    }
}

/** Soft brown oval shadow where a cat touches the shelf. */
@Composable
fun ContactShadow(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawOval(
            Brush.radialGradient(
                listOf(Color(0x59663300), Color(0x40663300), Color(0x00663300)),
                center = center, radius = size.width / 2,
            ),
            topLeft = Offset.Zero, size = size,
        )
    }
}

/** White name tag with honey foot under each cat on a shelf. */
@Composable
fun NameTag(text: String, modifier: Modifier = Modifier) {
    ChunkySurface(
        modifier, color = MacatPalette.White, foot = MacatPalette.Honey400, shape = RoundedCornerShape(12.dp), depth = 3.dp,
        glow = MacatPalette.GreenGlow, glowElevation = 5.dp,
    ) {
        Text(text, style = MacatType.labelMd, color = MacatPalette.Ink900, maxLines = 1, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
    }
}

/** Little white circle with a heart-paw, pinned to a favourite cat. */
@Composable
fun FavoriteDot(modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Box(
        modifier.size(size).shadow(2.dp, CircleShape, ambientColor = MacatPalette.GreenGlow, spotColor = MacatPalette.GreenGlow)
            .background(MacatPalette.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.ic_heart_paw), "Favorit", tint = MacatPalette.Pink400, modifier = Modifier.size(size * 0.64f))
    }
}

/** Dashed circle used as an empty slot placeholder (empty My Cats shelf, empty PatPat bed). */
@Composable
fun DashedCircle(modifier: Modifier = Modifier, color: Color = MacatPalette.Green300, fill: Color = MacatPalette.Green100, content: @Composable BoxScope.() -> Unit = {}) {
    Box(
        modifier.drawBehind {
            drawCircle(fill)
            val r = size.minDimension / 2 - 1.5.dp.toPx()
            drawCircle(
                color, r, style = Stroke(3.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
            )
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Draws the content [by] higher and shrinks the measured height by the same amount (unlike offset, which keeps the space). */
fun Modifier.pullUp(by: Dp) = this.layout { m, c ->
    val p = m.measure(c)
    val d = by.roundToPx()
    layout(p.width, (p.height - d).coerceAtLeast(0)) { p.place(0, -d) }
}

/** Lightweight parallax helper: a layer that is not clickable and only decorates. */
fun Modifier.decor(alpha: Float = 1f) = this.graphicsLayer { this.alpha = alpha }
