package com.macat.app.feature.stickers

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.macat.app.R
import com.macat.app.container
import com.macat.app.ui.components.BgPaw
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.LimeHeader
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.components.pullUp
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatTheme
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.flow.map

private const val PATH_LEVELS = 10
private val STEP = 140.dp
private val PATH_TOP = 70.dp

/** Sideways offset of each node from the centre, in Figma dp for a 402 dp wide screen. */
private val OFFSETS = listOf(-40, -90, -40, 40, 90, 40, -40, -90, -40, 40)

private enum class NodeState { Done, Current, Next, Locked }

/** 31 Level · Perjalanan Foto — a winding path of the first 10 levels and the photos each one needs. */
@Composable
fun LevelPathScreen(onBack: () -> Unit) {
    val repo = LocalContext.current.container.repo
    val totalFlow = remember { repo.observeStickers().map { it.size } }
    val total by totalFlow.collectAsState(initial = null)
    val scroll = rememberScrollState()
    val density = LocalDensity.current

    Box(Modifier.fillMaxSize().dotGrid()) {
        val count = total ?: return@Box
        val (level, goal) = MyCatsViewModel.levelFor(count)

        // Open with the current level in view.
        LaunchedEffect(Unit) {
            val y = with(density) { (STEP * (level.coerceAtMost(PATH_LEVELS) - 1)).toPx() }
            scroll.scrollTo(y.toInt().coerceAtMost(scroll.maxValue))
        }

        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth()) {
                LimeHeader(236.dp) {
                    MauMau(
                        MauMauMood.Peek, Modifier.align(Alignment.BottomEnd).offset(x = (-12).dp, y = 34.dp),
                        width = 150.dp,
                    )
                }
                Column(Modifier.fillMaxWidth().statusBarsPadding().pullUp(40.dp).padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(48.dp))
                    ChunkyIconButton(R.drawable.ic_arrow_left, "Kembali", onBack, kind = IconButtonKind.White)
                    Spacer(Modifier.height(4.dp))
                    Text("Perjalanan Level", style = MacatType.headlineLg, color = MacatPalette.White)
                    Text(
                        "Makin banyak kucing kamu foto, makin tinggi levelmu!",
                        style = MacatType.bodyMd, color = MacatPalette.White, modifier = Modifier.width(220.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    HeroCard(
                        MyCatsState(loading = false, total = count, level = level, levelGoal = goal),
                        Modifier,
                    )
                }
            }
            LevelPath(count, level)
            ChunkyCard(
                Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp, bottom = 32.dp),
                radius = 18.dp, depth = 3.dp,
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(painterResource(R.drawable.bg_paw), null, tint = MacatPalette.Green400, modifier = Modifier.size(20.dp))
                    Text("Setelah Lv 10, tiap +50 foto naik 1 level", style = MacatType.labelSm, color = MacatPalette.Green700)
                }
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun LevelPath(total: Int, level: Int) {
    val reduce = MacatTheme.reduceMotion
    val pulse = if (reduce) 1f else rememberInfiniteTransition(label = "level").animateFloat(
        1f, 1.06f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse",
    ).value

    BoxWithConstraints(Modifier.fillMaxWidth().height(PATH_TOP + STEP * (PATH_LEVELS - 1) + 90.dp)) {
        val scale = maxWidth.value / 402f
        val centers = List(PATH_LEVELS) { i -> (maxWidth / 2 + (OFFSETS[i] * scale).dp) to (PATH_TOP + STEP * i) }

        BgPaw(36.dp, 18f, Modifier.offset(x = 10.dp, y = 180.dp))
        BgPaw(44.dp, -20f, Modifier.offset(x = maxWidth - 60.dp, y = 420.dp))
        BgPaw(30.dp, 12f, Modifier.offset(x = 16.dp, y = 760.dp))
        BgPaw(34.dp, -10f, Modifier.offset(x = maxWidth - 52.dp, y = 1000.dp))

        Canvas(Modifier.fillMaxSize()) {
            val pts = centers.map { (x, y) -> Offset(x.toPx(), y.toPx()) }
            val bend = STEP.toPx() / 2
            for (i in 0 until PATH_LEVELS - 1) {
                val a = pts[i]; val b = pts[i + 1]
                val seg = Path().apply { moveTo(a.x, a.y); cubicTo(a.x, a.y + bend, b.x, b.y - bend, b.x, b.y) }
                val toLevel = i + 2
                val (color, effect) = when {
                    toLevel <= level -> MacatPalette.Lime to null
                    toLevel == level + 1 -> MacatPalette.Honey400 to null
                    else -> MacatPalette.Green200 to PathEffect.dashPathEffect(floatArrayOf(1f, 22.dp.toPx()))
                }
                drawPath(seg, color, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round, pathEffect = effect))
            }
        }

        centers.forEachIndexed { i, (x, y) ->
            val lv = i + 1
            val state = when {
                lv < level -> NodeState.Done
                lv == level -> NodeState.Current
                lv == level + 1 -> NodeState.Next
                else -> NodeState.Locked
            }
            val size = if (state == NodeState.Current || lv == PATH_LEVELS) 88.dp else 72.dp
            val from = MyCatsViewModel.catsFor(lv - 1)
            val need = MyCatsViewModel.catsFor(lv)
            val progress = if (state == NodeState.Next) ((total - from).toFloat() / (need - from)).coerceIn(0f, 1f) else 0f

            LevelNode(
                state, size, progress, lv == PATH_LEVELS,
                Modifier.centerAt(x, y).graphicsLayer { if (state == NodeState.Current) { scaleX = pulse; scaleY = pulse } }
                    .semantics { contentDescription = "Level $lv, ${MyCatsViewModel.LEVEL_NAMES[i]}" },
            )
            if (state == NodeState.Current) {
                Text(
                    "Kamu di sini", style = MacatType.labelSm, color = MacatPalette.White,
                    modifier = Modifier.centerAt(x, y - size / 2 - 22.dp)
                        .background(MacatPalette.Ink900, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            val onRight = OFFSETS[i] <= 0
            val labelX = if (onRight) x + size / 2 + 14.dp else x - size / 2 - 14.dp
            LevelLabel(
                lv, MyCatsViewModel.LEVEL_NAMES[i], state,
                when (state) {
                    NodeState.Next -> "$total/$need foto · ${need - total} lagi"
                    NodeState.Locked -> "$need foto kucing"
                    else -> if (lv == 1) "Foto pertamamu" else "$need foto · tercapai"
                },
                Modifier.anchorAt(labelX, y, alignEnd = !onRight),
            )
        }
    }
}

@Composable
private fun LevelNode(state: NodeState, size: Dp, progress: Float, last: Boolean, modifier: Modifier) {
    val face = when (state) {
        NodeState.Done, NodeState.Current -> MacatPalette.Lime
        NodeState.Next -> MacatPalette.Honey50
        NodeState.Locked -> LockedFace
    }
    val depth = when (state) {
        NodeState.Done, NodeState.Current -> LimeDeep
        NodeState.Next -> MacatPalette.Honey600
        NodeState.Locked -> LockedDepth
    }
    Box(modifier.size(size + 20.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val ring = 10.dp.toPx()
            val r = size.toPx() / 2
            val c = center
            if (state == NodeState.Next) {
                val ringSize = Size(this.size.width - ring / 2, this.size.height - ring / 2)
                val tl = Offset(ring / 4, ring / 4)
                drawArc(MacatPalette.White, 0f, 360f, false, tl, ringSize, style = Stroke(ring / 1.4f))
                drawArc(MacatPalette.Honey400, -90f, 360f * progress, false, tl, ringSize, style = Stroke(ring / 1.4f, cap = StrokeCap.Round))
            }
            drawCircle(depth, r, c + Offset(0f, 6.dp.toPx()))
            drawCircle(face, r, c)
            if (state == NodeState.Current) drawCircle(MacatPalette.White, r - 2.5.dp.toPx(), c, style = Stroke(5.dp.toPx()))
        }
        val icon = when (state) {
            NodeState.Done -> R.drawable.ic_check
            NodeState.Locked -> R.drawable.ic_lock
            else -> R.drawable.ic_star
        }
        val tint = when (state) {
            NodeState.Locked -> LockedIcon
            NodeState.Next -> MacatPalette.Honey600
            else -> MacatPalette.White
        }
        Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(if (state == NodeState.Current || last) 40.dp else 32.dp))
    }
}

@Composable
private fun LevelLabel(level: Int, name: String, state: NodeState, detail: String, modifier: Modifier) {
    val locked = state == NodeState.Locked
    val accent = when (state) {
        NodeState.Locked -> LockedText
        NodeState.Next -> MacatPalette.Honey700
        else -> MacatPalette.Green700
    }
    ChunkyCard(
        modifier, color = if (locked) LockedCard else MacatPalette.White, radius = 18.dp, depth = 3.dp,
        foot = if (locked) MacatPalette.Green200 else MacatPalette.Green300,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text("Lv $level", style = MacatType.labelLg, color = accent)
            Text(name, style = MacatType.labelMd, color = if (locked) LockedText else MacatPalette.Ink900)
            Text(detail, style = MacatType.labelSm, color = accent)
        }
    }
}

/** Places the node so its centre sits at ([x], [y]) inside the path box. */
private fun Modifier.centerAt(x: Dp, y: Dp) = layout { m, c ->
    val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
    layout(p.width, p.height) { p.place(x.roundToPx() - p.width / 2, y.roundToPx() - p.height / 2) }
}

/** Places a label vertically centred on [y], starting at [x] (or ending there when [alignEnd]). */
private fun Modifier.anchorAt(x: Dp, y: Dp, alignEnd: Boolean) = layout { m, c ->
    val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
    layout(p.width, p.height) {
        p.place(if (alignEnd) x.roundToPx() - p.width else x.roundToPx(), y.roundToPx() - p.height / 2)
    }
}

private val LimeDeep = Color(0xFF4A8A00)
private val LockedFace = Color(0xFFE6EFE8)
private val LockedDepth = Color(0xFFBFD3C4)
private val LockedIcon = Color(0xFF8FA596)
private val LockedText = Color(0xFF7D8A80)
private val LockedCard = Color(0xFFF4FBF6)
