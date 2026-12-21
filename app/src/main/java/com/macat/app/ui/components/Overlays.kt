package com.macat.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.macat.app.R
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatTheme
import com.macat.app.ui.theme.MacatType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Bottom sheet: white, R28 top, short rounded handle, ink scrim 40%. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacatSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    handleColor: Color = MacatPalette.Cream200,
    /** Height of [topDecor] that sticks out above the sheet's top edge (e.g. MauMau peeking over it). */
    decorHeight: androidx.compose.ui.unit.Dp = 0.dp,
    /** Drawn over the sheet's top edge, unclipped; the sheet panel starts [decorHeight] below it. */
    topDecor: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val handle = @Composable {
        Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(40.dp, 5.dp).background(handleColor, CircleShape))
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // With a top decoration the container is transparent and the panel is drawn below the decoration,
        // because ModalBottomSheet clips everything to its own shape.
        containerColor = if (topDecor == null) MacatPalette.White else Color.Transparent,
        scrimColor = MacatPalette.Ink900.copy(alpha = 0.4f),
        shape = if (topDecor == null) shape else androidx.compose.ui.graphics.RectangleShape,
        dragHandle = if (topDecor == null) handle else null,
        // The decorated panel pads the nav bar itself, so the white reaches the screen bottom.
        contentWindowInsets = { if (topDecor == null) BottomSheetDefaults.windowInsets else androidx.compose.foundation.layout.WindowInsets(0) },
        tonalElevation = 0.dp,
    ) {
        if (topDecor == null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding(), content = content)
        } else {
            Box(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(top = decorHeight).background(MacatPalette.White, shape)
                        .padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding(),
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { handle() }
                    content()
                }
                topDecor()
            }
        }
    }
}

/** Dialog with MauMau peeking out of the top edge (DESIGN_SYSTEM §10.12). */
@Composable
fun MauMauDialog(
    mood: MauMauMood,
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    onDismiss: () -> Unit,
    confirmKind: ButtonKind = ButtonKind.Primary,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pop = remember { Animatable(0.85f) }
        val mauMauY = remember { Animatable(40f) }
        LaunchedEffect(Unit) {
            pop.animateTo(1f, MacatMotion.bouncy())
        }
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(80); mauMauY.animateTo(0f, MacatMotion.bouncy())
        }
        Box(Modifier.padding(horizontal = 24.dp).widthIn(max = 340.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
            ChunkyCard(Modifier.padding(top = 70.dp).fillMaxWidth(), radius = 28.dp) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(title, style = MacatType.headlineMd, color = MacatPalette.Ink900, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(body, style = MacatType.bodyMd, color = MacatPalette.Ink500, textAlign = TextAlign.Center)
                    extra?.invoke(this)
                    Spacer(Modifier.height(16.dp))
                    ChunkyButton(confirmText, onConfirm, Modifier.fillMaxWidth(), kind = confirmKind, height = 48.dp, textStyle = MacatType.labelMd)
                    TextAction(dismissText, onDismiss, Modifier.padding(top = 4.dp))
                }
            }
            MauMau(mood, Modifier.align(Alignment.TopCenter).offset(y = mauMauY.value.dp), width = 128.dp)
        }
    }
}

@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = MacatPalette.Ink500) {
    Box(
        modifier.height(40.dp).padding(horizontal = 12.dp)
            .clickableNoRipple(onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MacatType.labelMd, color = color) }
}

fun Modifier.clickableNoRipple(onClick: () -> Unit) =
    this.clickable(indication = null, interactionSource = null, onClick = onClick)

/** Three paw prints walking (small loader). */
@Composable
fun PawLoader(modifier: Modifier = Modifier, tint: Color = MacatPalette.White) {
    val t = rememberInfiniteTransition(label = "paws")
    val phase = t.animateFloat(0f, 3f, infiniteRepeatable(tween(480 * 2, easing = LinearEasing)), label = "pawPhase").value
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val a = if (phase.toInt() == i) 1f else 0.3f
            Icon(painterResource(R.drawable.ic_paw), null, tint = tint.copy(alpha = a),
                modifier = Modifier.size(16.dp).offset(y = if (i % 2 == 0) 2.dp else (-2).dp))
        }
    }
}

/** Slow-rotating honey sunburst (16 rays) for the success screen. */
@Composable
fun Sunburst(modifier: Modifier = Modifier) {
    val reduce = MacatTheme.reduceMotion
    val angle = if (reduce) 0f else rememberInfiniteTransition(label = "sun")
        .animateFloat(0f, 360f, infiniteRepeatable(tween(20_000, easing = LinearEasing), RepeatMode.Restart), label = "sunAngle").value
    Canvas(modifier.fillMaxSize()) {
        drawRect(MacatPalette.Honey400)
        val c = Offset(size.width / 2, size.height * 0.35f)
        val r = size.maxDimension * 1.5f
        rotate(angle, c) {
            for (i in 0 until 16 step 2) {
                val a0 = (i * 2 * PI / 16).toFloat(); val a1 = ((i + 1) * 2 * PI / 16).toFloat()
                val p = Path().apply {
                    moveTo(c.x, c.y)
                    lineTo(c.x + r * cos(a0), c.y + r * sin(a0))
                    lineTo(c.x + r * cos(a1), c.y + r * sin(a1))
                    close()
                }
                drawPath(p, MacatPalette.Honey300)
            }
        }
    }
}

/** One-shot confetti burst (Canvas particles, no Lottie), ~70 pieces, 1.8 s. */
@Composable
fun Confetti(modifier: Modifier = Modifier, key: Any = Unit) {
    if (MacatTheme.reduceMotion) return
    val colors = listOf(MacatPalette.Honey300, MacatPalette.Pink300, MacatPalette.Green400, MacatPalette.Sky400, MacatPalette.Orange400, MacatPalette.Cherry)
    data class P(val x: Float, val vx: Float, val vy: Float, val rot: Float, val vr: Float, val color: Color, val w: Float, val h: Float)
    val parts = remember(key) {
        val rnd = Random(42)
        List(70) { P(0.5f + (rnd.nextFloat() - 0.5f) * 0.2f, (rnd.nextFloat() - 0.5f) * 1.2f, -rnd.nextFloat() * 0.9f - 0.2f,
            rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 720f, colors[rnd.nextInt(colors.size)], 6f + rnd.nextFloat() * 6f, 10f + rnd.nextFloat() * 6f) }
    }
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(2400, easing = LinearEasing)) }
    Canvas(modifier.fillMaxSize()) {
        val t = progress.value * 1.8f
        parts.forEach { p ->
            val x = (p.x + p.vx * t * 0.5f) * size.width
            val y = (0.05f + p.vy * t + 0.9f * t * t) * size.height * 0.6f
            if (y > size.height) return@forEach
            rotate(p.rot + p.vr * t, Offset(x, y)) {
                drawRect(p.color.copy(alpha = (1.6f - t).coerceIn(0f, 1f)), Offset(x, y), Size(p.w.dp.toPx() / 2, p.h.dp.toPx() / 2))
            }
        }
    }
}

/** Dark toast pinned near the top (Figma "28b · Toast"): message plus an honey "OK" that closes it; auto-hides after [millis]. */
@Composable
fun MacatToast(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionText: String = "OK",
    millis: Long = 3500,
    /** Runs instead of plain dismiss when the action is tapped (e.g. "PatPat" opens that tab); the toast still closes. */
    onAction: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    LaunchedEffect(text) { kotlinx.coroutines.delay(millis); onDismiss() }
    ChunkySurface(
        modifier.fillMaxWidth(), color = MacatPalette.Ink900, foot = MacatPalette.Cream300,
        shape = RoundedCornerShape(16.dp), depth = 3.dp, contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) { leading(); androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 10.dp)) }
            Text(text, style = MacatType.bodyMd.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = MacatPalette.White, modifier = Modifier.weight(1f))
            TextAction(actionText, { onAction?.invoke(); onDismiss() }, color = MacatPalette.Honey400)
        }
    }
}
