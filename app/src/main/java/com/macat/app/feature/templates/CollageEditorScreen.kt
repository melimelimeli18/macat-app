package com.macat.app.feature.templates

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.macat.app.R
import com.macat.app.collage.CollageFormat
import com.macat.app.collage.indonesianMonth
import com.macat.app.collage.isGrid
import com.macat.app.collage.layout
import com.macat.app.data.db.StickerWithPhoto
import com.macat.app.feature.stickers.MyCatsViewModel
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.MacatChip
import com.macat.app.ui.components.MacatSheet
import com.macat.app.ui.components.MacatTag
import com.macat.app.ui.components.MacatTopBar
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.components.PawLoader
import com.macat.app.ui.components.StickerBadge
import com.macat.app.ui.components.StickerTile
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.clickableNoRipple
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlin.math.hypot
import kotlin.math.roundToInt

/** 16 Editor Kolase (+ 17 Sheet Pilih Stiker, title edit). */
@Composable
fun CollageEditorScreen(
    templateId: String?,
    preselectStickerId: Long?,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    vm: CollageEditorViewModel = viewModel(),
) {
    LaunchedEffect(Unit) { vm.init(templateId, preselectStickerId) }
    val s by vm.state.collectAsState()
    var pickerSlot by remember { mutableStateOf<Int?>(null) }
    var editTitle by remember { mutableStateOf(false) }
    val density = LocalDensity.current

    // Drag-and-drop from the tray: positions in this screen's coordinates.
    var rootPos by remember { mutableStateOf(Offset.Zero) }
    var canvasPos by remember { mutableStateOf(Offset.Zero) }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf<StickerWithPhoto?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }

    fun slotAt(p: Offset): Int? {
        val t = s.template ?: return null
        val layout = t.layout(s.format)
        val scale = canvasWidthPx / layout.width
        return layout.slots.withIndex().minByOrNull { (_, sl) ->
            hypot(canvasPos.x + sl.cx * scale - p.x, canvasPos.y + sl.cy * scale - p.y)
        }?.takeIf { (_, sl) ->
            hypot(canvasPos.x + sl.cx * scale - p.x, canvasPos.y + sl.cy * scale - p.y) < sl.size * scale * 0.75f
        }?.index
    }

    Box(Modifier.fillMaxSize().dotGrid().onGloballyPositioned { rootPos = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val month = s.monthKey.substringAfter("-").toIntOrNull()
            MacatTopBar("Kolase ${indonesianMonth(java.time.LocalDate.now().monthValue)}", onBack, action = {
                ChunkyIconButton(R.drawable.ic_undo, "Urungkan", vm::undo, tint = if (s.canUndo) MacatPalette.Ink900 else MacatPalette.Ink300)
            })
            MacatTag(
                "Ketuk untuk edit judul", MacatPalette.Sky100, MacatPalette.Sky500,
                Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp).clickableNoRipple { editTitle = true },
                icon = R.drawable.ic_edit,
            )
            // Canvas
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                val t = s.template
                if (t == null) { PawLoader(tint = MacatPalette.Honey500); return@BoxWithConstraints }
                val layout = t.layout(s.format)
                val aspect = layout.width / layout.height
                val w = minOf(maxWidth, maxHeight * aspect)
                Box(
                    Modifier.width(w).aspectRatio(aspect)
                        .shadow(10.dp, RoundedCornerShape(16.dp))
                        .background(Color.White, RoundedCornerShape(16.dp))
                        .onGloballyPositioned {
                            canvasPos = it.positionInRoot() - rootPos
                            canvasWidthPx = it.size.width.toFloat()
                        },
                ) {
                    s.preview?.let { Image(it.asImageBitmap(), "Pratinjau kolase", Modifier.fillMaxSize()) }
                    val scale = with(density) { w.toPx() } / layout.width
                    // Slot hit areas + selection ring
                    layout.slots.forEachIndexed { i, sl ->
                        val sizeDp = with(density) { (sl.size * scale).toDp() }
                        val heightDp = with(density) { (sl.h * scale).toDp() }
                        val hover = dragging != null && slotAt(dragPos) == i
                        Box(
                            Modifier.offset { IntOffset(((sl.cx - sl.size / 2) * scale).roundToInt(), ((sl.cy - sl.h / 2) * scale).roundToInt()) }
                                .size(sizeDp, heightDp)
                                .pointerInput(i, s.slots[i]) {
                                    detectTapGestures(
                                        onTap = { if (s.slots[i] == null) pickerSlot = i else vm.select(i) },
                                        onLongPress = { if (s.slots[i] != null) vm.clearSlot(i) },
                                    )
                                },
                        ) {
                            if (s.selected == i || hover) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val ring = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                                    if (t.isGrid) {
                                        val d = 3.dp.toPx()
                                        drawRect(MacatPalette.Honey500, topLeft = Offset(d, d), size = androidx.compose.ui.geometry.Size(size.width - 2 * d, size.height - 2 * d), style = ring)
                                    } else {
                                        drawCircle(MacatPalette.Honey500, radius = size.minDimension / 2 + 6.dp.toPx(), style = ring)
                                    }
                                }
                            }
                            if (s.selected == i) {
                                ChunkyIconButton(
                                    R.drawable.ic_tab_camera, "Ganti stiker", { pickerSlot = i },
                                    Modifier.align(Alignment.BottomEnd).offset(x = if (t.isGrid) (-4).dp else 6.dp, y = if (t.isGrid) (-4).dp else 6.dp),
                                    kind = IconButtonKind.Honey, size = if (t.isGrid && sizeDp < 80.dp) 30.dp else 36.dp, iconSize = 18.dp,
                                )
                            }
                        }
                    }
                    // Title hit area (after slots so the centred grid badge wins over the cells beneath it)
                    val titleTop = if (t.isGrid) layout.titleY - layout.titleLineHeight - 6 else layout.titleY - 6
                    val titleW = if (t.isGrid) 220f else 300f
                    Box(
                        Modifier.offset { IntOffset(((layout.width - titleW) / 2 * scale).roundToInt(), (titleTop * scale).roundToInt()) }
                            .size(with(density) { (titleW * scale).toDp() }, with(density) { ((layout.titleLineHeight * 2 + 12) * scale).toDp() })
                            .clickableNoRipple { editTitle = true },
                    )
                }
            }
            // Story / Feed toggle
            FormatToggle(s.format, vm::setFormat, Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(10.dp))
            // Sticker tray
            Column(
                Modifier.fillMaxWidth().background(MacatPalette.Honey100, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).padding(top = 12.dp),
            ) {
                val monthName = month?.let { indonesianMonth(it) } ?: ""
                Text("Stiker $monthName · seret ke slot", style = MacatType.labelMd, color = MacatPalette.Honey700, modifier = Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(8.dp))
                if (s.trayStickers.isEmpty()) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MauMau(MauMauMood.Sleep, width = 56.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Belum ada stiker. Potret kucing dulu, yuk!", style = MacatType.bodyMd, color = MacatPalette.Ink500)
                    }
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(s.trayStickers, key = { it.id }) { st ->
                        var itemPos by remember { mutableStateOf(Offset.Zero) }
                        val used = st.id in s.slots
                        Box(
                            Modifier.size(64.dp)
                                .onGloballyPositioned { itemPos = it.positionInRoot() - rootPos }
                                .pointerInput(st.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { o -> dragging = st; dragPos = itemPos + o },
                                        onDrag = { ch, amount -> ch.consume(); dragPos += amount },
                                        onDragEnd = { slotAt(dragPos)?.let { vm.place(it, st.id) }; dragging = null },
                                        onDragCancel = { dragging = null },
                                    )
                                }
                                .pointerInput(st.id) { detectTapGestures { vm.placeFromTray(st.id) } },
                        ) {
                            StickerBadge(st.thumbPath, Modifier.fillMaxSize().rotate(st.rotation), ring = 3.dp)
                            if (used) Box(
                                Modifier.align(Alignment.TopEnd).size(20.dp).background(MacatPalette.Green400, CircleShape).border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { Icon(painterResource(R.drawable.ic_check), null, tint = Color.White, modifier = Modifier.size(12.dp)) }
                        }
                    }
                }
                ChunkyButton(
                    if (s.saving) "Menyimpan…" else "Simpan & Bagikan", { vm.save(onSaved) },
                    Modifier.fillMaxWidth().padding(16.dp),
                    enabled = !s.saving && s.slots.any { it != null },
                )
            }
        }
        // Floating dragged sticker
        dragging?.let { st ->
            val sz = 84.dp
            Box(Modifier.offset { IntOffset((dragPos.x - sz.toPx() / 2).roundToInt(), (dragPos.y - sz.toPx() / 2).roundToInt()) }.size(sz)) {
                StickerBadge(st.thumbPath, Modifier.fillMaxSize().rotate(-6f), ring = 4.dp)
            }
        }
    }

    pickerSlot?.let { slot ->
        StickerPickerSheet(
            slot = slot,
            all = s.all,
            defaultMonth = s.monthKey,
            current = s.slots[slot],
            // Cats already placed in another slot can't be picked again.
            used = s.slots.filterIndexed { i, id -> i != slot && id != null }.filterNotNull().toSet(),
            // Cats in another saved collage can't be reused here either.
            inOtherCollages = s.inOtherCollages,
            onDismiss = { pickerSlot = null },
            onPick = { id -> pickerSlot = null; vm.place(slot, id) },
        )
    }
    if (editTitle) {
        TitleSheet(s.title, onDismiss = { editTitle = false }) { editTitle = false; vm.setTitle(it) }
    }
}

@Composable
fun FormatToggle(format: CollageFormat, onChange: (CollageFormat) -> Unit, modifier: Modifier = Modifier, dark: Boolean = false) {
    Row(
        modifier.background(if (dark) Color(0x33231A1F) else MacatPalette.Cream200, CircleShape).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CollageFormat.entries.forEach { f ->
            val active = f == format
            Box(
                Modifier.height(36.dp).background(if (active) MacatPalette.White else Color.Transparent, CircleShape)
                    .clickableNoRipple { onChange(f) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(f.label, style = MacatType.labelSm, color = if (active) MacatPalette.Ink900 else MacatPalette.Ink500)
            }
        }
    }
}

/** 17 Sheet Pilih Stiker */
@Composable
private fun StickerPickerSheet(
    slot: Int,
    all: List<StickerWithPhoto>,
    defaultMonth: String,
    current: Long?,
    used: Set<Long>,
    inOtherCollages: Set<Long>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    var filter by remember { mutableStateOf<String?>(defaultMonth) } // month key, "fav" or null = all
    var chosen by remember { mutableStateOf(current) }
    val months = all.map { it.monthKey }.distinct().sortedDescending()
    val list = when (filter) {
        null -> all
        "fav" -> all.filter { it.isFavorite }
        else -> all.filter { it.monthKey == filter }
    }
    MacatSheet(onDismiss = onDismiss) {
        Text("Pilih kucing untuk slot ${slot + 1}", style = MacatType.headlineMd, color = MacatPalette.Ink900)
        Text("Default: stiker bulan ini. Boleh dari bulan lain.", style = MacatType.bodyMd, color = MacatPalette.Ink500)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(months) { m -> MacatChip(MyCatsViewModel.monthLabel(m, short = false), filter == m, { filter = m }) }
            item { MacatChip("Favorit", filter == "fav", { filter = "fav" }, icon = R.drawable.ic_heart_paw, iconTint = MacatPalette.Cherry) }
            item { MacatChip("Semua", filter == null, { filter = null }) }
        }
        Spacer(Modifier.height(12.dp))
        if (list.isEmpty()) {
            Text("Belum ada stiker di sini.", style = MacatType.bodyMd, color = MacatPalette.Ink400, modifier = Modifier.padding(vertical = 24.dp))
        }
        LazyVerticalGrid(
            GridCells.Fixed(3),
            Modifier.fillMaxWidth().height(320.dp),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(list, key = { it.id }) { st ->
                val elsewhere = st.id in inOtherCollages
                val taken = elsewhere || st.id in used
                Box(contentAlignment = Alignment.Center) {
                    StickerTile(
                        st.thumbPath, st.rotation, st.isFavorite,
                        onClick = if (taken) null else ({ chosen = st.id }),
                        selected = chosen == st.id,
                        modifier = if (taken) Modifier.alpha(0.35f) else Modifier,
                    )
                    if (taken) {
                        Text(
                            if (elsewhere) "Di kolase lain" else "Sudah dipakai", style = MacatType.caption, color = MacatPalette.White,
                            modifier = Modifier.background(MacatPalette.Ink900.copy(alpha = 0.75f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ChunkyButton("Pasang di Slot", { chosen?.let(onPick) }, Modifier.fillMaxWidth(), enabled = chosen != null)
    }
}

@Composable
private fun TitleSheet(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    MacatSheet(onDismiss = onDismiss) {
        Text("Judul kolase", style = MacatType.headlineMd, color = MacatPalette.Ink900)
        Text("Maksimal 2 baris.", style = MacatType.bodyMd, color = MacatPalette.Ink500)
        Spacer(Modifier.height(12.dp))
        BasicTextField(
            value = text,
            onValueChange = { v -> if (v.count { it == '\n' } <= 1) text = v.take(48) },
            textStyle = MacatType.titleLg.copy(color = MacatPalette.Ink900),
            minLines = 2, maxLines = 2,
            modifier = Modifier.fillMaxWidth().background(MacatPalette.White, RoundedCornerShape(16.dp))
                .border(2.dp, MacatPalette.Honey400, RoundedCornerShape(16.dp)).padding(16.dp),
        )
        Spacer(Modifier.height(16.dp))
        ChunkyButton("Simpan Judul", { onSave(text.trim().ifBlank { initial }) }, Modifier.fillMaxWidth(), kind = ButtonKind.Strong)
        TextAction("Batal", onDismiss, Modifier.align(Alignment.CenterHorizontally))
    }
}
