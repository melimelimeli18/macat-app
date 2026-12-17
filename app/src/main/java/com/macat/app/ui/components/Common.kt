package com.macat.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.macat.app.R
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatTheme
import com.macat.app.ui.theme.MacatType
import java.io.File

/** Dot-grid background pattern (Ø 2.5 dp, 18 dp pitch). */
fun Modifier.dotGrid(background: Color = MacatPalette.Cream100, dot: Color = MacatPalette.Cream200): Modifier =
    this.drawBehind {
        drawRect(background)
        val step = 18.dp.toPx(); val r = 1.25.dp.toPx()
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) { drawCircle(dot, r, Offset(x, y)); x += step }
            y += step
        }
    }

enum class MacoMood(@DrawableRes val res: Int) {
    Peek(R.drawable.maco_peek), Happy(R.drawable.maco_happy), Amazed(R.drawable.maco_amazed),
    Curious(R.drawable.maco_curious), Sad(R.drawable.maco_sad), Sleep(R.drawable.maco_sleep),
}

/**
 * MauMau the mascot. MVP: layered vector per mood (from Figma) + Compose "idle" breathing.
 * Decorative by default (contentDescription = null).
 */
@Composable
fun Maco(mood: MacoMood, modifier: Modifier = Modifier, width: Dp = 140.dp, breathe: Boolean = true, onTap: (() -> Unit)? = null) {
    val reduce = MacatTheme.reduceMotion
    val scaleY = if (breathe && !reduce) {
        val t = rememberInfiniteTransition(label = "breath")
        t.animateFloat(1f, 1.025f, infiniteRepeatable(tween(1200, easing = MacatMotion.EaseStandard), RepeatMode.Reverse), label = "breathY").value
    } else 1f
    Image(
        painter = painterResource(mood.res),
        contentDescription = null,
        modifier = modifier
            .width(width)
            .graphicsLayer { this.scaleY = scaleY; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }
            .then(if (onTap != null) Modifier.clickable(indication = null, interactionSource = null, onClick = onTap) else Modifier),
        contentScale = ContentScale.FillWidth,
    )
}

/** Round sticker badge: photo crop inside a white ring (as drawn in all the Figma screens). */
@Composable
fun StickerBadge(path: String?, modifier: Modifier = Modifier, ring: Dp = 5.dp) {
    Box(
        modifier
            .clip(CircleShape)
            .background(MacatPalette.White)
            .padding(ring)
            .clip(CircleShape)
            .background(MacatPalette.Cream200),
        contentAlignment = Alignment.Center,
    ) {
        if (path != null) {
            AsyncImage(model = File(path), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(painterResource(R.drawable.ic_paw), null, tint = MacatPalette.Cream300, modifier = Modifier.size(28.dp))
        }
    }
}

/** Transparent cat cut-out (sticker PNG): only the cat's body, no photo background. */
@Composable
fun StickerCutout(path: String?, modifier: Modifier = Modifier, contentDescription: String? = null) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (path != null) {
            AsyncImage(model = File(path), contentDescription = contentDescription, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        } else {
            Icon(painterResource(R.drawable.ic_paw), null, tint = MacatPalette.Cream300, modifier = Modifier.size(28.dp))
        }
    }
}

/** Tile in the My Cats grid: white R16 card, slight hand-placed tilt, optional favorite heart. */
@Composable
fun StickerTile(
    thumbPath: String?,
    rotation: Float,
    favorite: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    ChunkySurface(
        modifier = modifier.rotate(rotation),
        color = MacatPalette.White,
        foot = MacatPalette.Cream300,
        shape = RoundedCornerShape(16.dp),
        depth = 3.dp,
        onClick = onClick,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .then(if (selected) Modifier.border(3.dp, MacatPalette.Honey400, RoundedCornerShape(16.dp)) else Modifier)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            StickerBadge(thumbPath, Modifier.fillMaxWidth().aspectSquare())
            if (favorite) {
                Icon(
                    painterResource(R.drawable.ic_heart_paw), "Favorit", tint = MacatPalette.Pink300,
                    modifier = Modifier.align(Alignment.TopEnd).size(16.dp),
                )
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(22.dp).background(MacatPalette.Green400, CircleShape)
                        .border(2.dp, MacatPalette.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_check), null, tint = MacatPalette.White, modifier = Modifier.size(14.dp)) }
            }
        }
    }
}

fun Modifier.aspectSquare() = this.aspectRatio(1f)

/** Filter chip: white + foot, selected = ink with white text. */
@Composable
fun MacatChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, iconTint: Color? = null) {
    ChunkySurface(
        modifier = modifier.height(38.dp),
        color = if (selected) MacatPalette.Ink900 else MacatPalette.White,
        foot = if (selected) MacatPalette.ShadowInk else MacatPalette.Cream300,
        shape = RoundedCornerShape(12.dp),
        depth = 2.dp,
        onClick = onClick,
    ) {
        Row(Modifier.height(36.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            icon?.let {
                Icon(painterResource(it), null, tint = iconTint ?: if (selected) MacatPalette.White else MacatPalette.Ink900, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MacatType.labelSm, color = if (selected) MacatPalette.White else MacatPalette.Ink900)
        }
    }
}

/** Colored tag: {color}-100 background with {color}-700 text, no foot. */
@Composable
fun MacatTag(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null) {
    Row(
        modifier.background(bg, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(painterResource(it), null, tint = MacatPalette.Cherry, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(4.dp)) }
        Text(text, style = MacatType.labelSm, color = fg)
    }
}

@Composable
fun MacatBadge(text: String, bg: Color = MacatPalette.Orange400, fg: Color = MacatPalette.White, modifier: Modifier = Modifier) {
    Box(modifier.background(bg, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
        Text(text, style = MacatType.labelSm, color = fg)
    }
}

/** Onboarding page indicator: active = honey pill 24 dp. */
@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val w by animateFloatAsState(if (i == current) 24f else 8f, MacatMotion.bouncy(), label = "dot")
            Box(
                Modifier.height(8.dp).width(w.dp)
                    .background(if (i == current) MacatPalette.Honey400 else if (i < current) MacatPalette.Cream300 else MacatPalette.Cream200, CircleShape)
            )
        }
    }
}

/** Candy progress bar (track sunken, green fill with a white highlight). */
@Composable
fun CandyProgress(progress: Float, label: String, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), MacatMotion.gentle(), label = "progress")
    Box(modifier.height(16.dp).background(MacatPalette.Cream200, CircleShape)) {
        Box(Modifier.fillMaxWidth(p.coerceAtLeast(0.06f)).height(16.dp).background(MacatPalette.Green400, CircleShape)) {
            Box(Modifier.padding(horizontal = 6.dp, vertical = 4.dp).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.35f), CircleShape))
        }
        Text(label, style = MacatType.caption, color = MacatPalette.Ink400, modifier = Modifier.align(Alignment.Center))
    }
}

/** Speech bubble for Maco, rotated a few degrees with a tail. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, tailLeft: Boolean = true, color: Color = MacatPalette.White) {
    Box(modifier.rotate(-3f)) {
        ChunkySurface(color = color, foot = MacatPalette.Cream300, shape = RoundedCornerShape(20.dp), depth = 3.dp) {
            Text(text, style = MacatType.labelLg.copy(fontSize = MacatType.labelLg.fontSize * 0.95f), color = MacatPalette.Ink900,
                textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        }
        Canvas(
            Modifier.align(if (tailLeft) Alignment.BottomStart else Alignment.BottomEnd)
                .padding(start = if (tailLeft) 18.dp else 0.dp, end = if (tailLeft) 0.dp else 18.dp)
                .size(14.dp, 12.dp)
                .graphicsLayer { translationY = 9.dp.toPx() }
        ) {
            val path = androidx.compose.ui.graphics.Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width * 0.2f, size.height); close() }
            drawPath(path, color)
        }
    }
}

/** Twinkling 4-point sparkle (decor_sparkle) for success moments. */
@Composable
fun Sparkle(modifier: Modifier = Modifier, size: Dp = 24.dp, delayMs: Int = 0, white: Boolean = false) {
    val reduce = MacatTheme.reduceMotion
    val s = if (reduce) 1f else {
        val t = rememberInfiniteTransition(label = "twinkle")
        t.animateFloat(
            0.55f, 1f,
            infiniteRepeatable(tween(900, delayMillis = delayMs, easing = LinearEasing), RepeatMode.Reverse), label = "twinkleScale",
        ).value
    }
    Image(
        painterResource(if (white) R.drawable.decor_star_white else R.drawable.decor_sparkle), null,
        modifier.size(size).graphicsLayer { scaleX = s; scaleY = s; rotationZ = (1 - s) * 90f },
    )
}

/** Small tag-like label used on the camera ("Mencari kucing…"). */
@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, bg: Color = Color(0x99231A1F), fg: Color = MacatPalette.White, pawTint: Color = MacatPalette.Honey400) {
    Row(
        modifier.background(bg, CircleShape).padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_paw), null, tint = pawTint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MacatType.labelMd, color = fg)
    }
}

/** Title pill used by the standard top bar (white pill + MauMau head icon). */
@Composable
fun TitlePill(title: String, modifier: Modifier = Modifier) {
    ChunkySurface(modifier, color = MacatPalette.White, foot = MacatPalette.Cream300, shape = CircleShape, depth = 3.dp) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_tab_cats), null, tint = MacatPalette.Ink900, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MacatType.titleLg.copy(fontSize = MacatType.titleLg.fontSize * 0.9f), color = MacatPalette.Ink900, maxLines = 1)
        }
    }
}

/** Standard top bar: honey back button, centered title pill, optional action. */
@Composable
fun MacatTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        ChunkyIconButton(R.drawable.ic_arrow_left, "Kembali", onBack, Modifier.align(Alignment.CenterStart), kind = IconButtonKind.Honey)
        TitlePill(title, Modifier.align(Alignment.Center).padding(horizontal = 64.dp))
        if (action != null) Box(Modifier.align(Alignment.CenterEnd)) { action() }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MacatType.titleLg, color = MacatPalette.Ink900, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Header avatar: MauMau head in a white circle. */
@Composable
fun MacoAvatar(size: Dp = 48.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).background(MacatPalette.White, CircleShape).border(3.dp, MacatPalette.White, CircleShape).clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.maco_happy), null, Modifier.size(size * 0.82f).padding(top = 4.dp))
    }
}

/** Soft, rounded cat ear used by the shutter (rounded tip, wide base hidden behind the ring). */
val EarShape = GenericShape { size, _ ->
    val w = size.width; val h = size.height
    moveTo(0f, h)
    cubicTo(0f, h * 0.62f, w * 0.12f, h * 0.30f, w * 0.30f, h * 0.12f)
    quadraticTo(w * 0.50f, -h * 0.06f, w * 0.70f, h * 0.12f)
    cubicTo(w * 0.88f, h * 0.30f, w, h * 0.62f, w, h)
    close()
}
