package com.macat.app.feature.templates

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.macat.app.collage.CollageFormat
import com.macat.app.collage.TemplateDef
import com.macat.app.collage.slotCount
import com.macat.app.collage.titleFor
import com.macat.app.container
import com.macat.app.data.CatRepository
import com.macat.app.data.db.CollageEntity
import com.macat.app.data.db.StickerWithPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class EditorState(
    val template: TemplateDef? = null,
    val format: CollageFormat = CollageFormat.STORY,
    val title: String = "",
    val slots: List<Long?> = List(6) { null },
    val selected: Int? = null,
    val preview: Bitmap? = null,
    val all: List<StickerWithPhoto> = emptyList(),
    val monthKey: String = "",
    val canUndo: Boolean = false,
    val saving: Boolean = false,
) {
    val trayStickers: List<StickerWithPhoto> get() = all.filter { it.monthKey == monthKey }.ifEmpty { all }
    fun sticker(id: Long?) = all.firstOrNull { it.id == id }
}

class CollageEditorViewModel(app: Application) : AndroidViewModel(app) {
    private val c = app.container
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()
    private val history = ArrayDeque<EditorState>()
    private var renderJob: Job? = null
    private var initialised = false

    fun init(templateId: String?, preselect: Long?) {
        if (initialised) return
        initialised = true
        viewModelScope.launch {
            val all = c.repo.allStickers()
            val template = if (templateId != null) c.templates.byId(templateId) else c.templates.featured
            val count = template.slotCount
            val nowKey = CatRepository.monthKey(System.currentTimeMillis())
            val monthKey = if (all.any { it.monthKey == nowKey }) nowKey else all.firstOrNull()?.monthKey ?: nowKey
            // Prefill: favourites of the month first, then newest.
            val pool = all.filter { it.monthKey == monthKey }.sortedWith(compareByDescending<StickerWithPhoto> { it.isFavorite }.thenByDescending { it.takenAt })
            val ids = buildList<Long> {
                preselect?.let { add(it) }
                pool.forEach { if (size < count && it.id !in this) add(it.id) }
            }
            _state.value = EditorState(
                template = template,
                // The month in the title always follows the phone's local date.
                title = template.titleFor(LocalDate.now().monthValue),
                slots = List(count) { ids.getOrNull(it) },
                all = all,
                monthKey = monthKey,
            )
            rerender()
        }
    }

    private fun edit(block: (EditorState) -> EditorState) {
        history.addLast(_state.value.copy(preview = null))
        if (history.size > 30) history.removeFirst()
        _state.update { block(it).copy(canUndo = true) }
        rerender()
    }

    fun undo() {
        val prev = history.removeLastOrNull() ?: return
        _state.update { prev.copy(preview = it.preview, canUndo = history.isNotEmpty(), all = it.all) }
        rerender()
    }

    fun select(slot: Int?) = _state.update { it.copy(selected = if (it.selected == slot) null else slot) }

    fun place(slot: Int, stickerId: Long) = edit { s ->
        val slots = s.slots.toMutableList()
        // Moving a sticker that's already used swaps it with the target.
        val from = slots.indexOf(stickerId)
        if (from >= 0 && from != slot) slots[from] = slots[slot]
        slots[slot] = stickerId
        s.copy(slots = slots, selected = null)
    }

    /** Tap on tray: fill the selected slot, else the first empty one, else the last slot. */
    fun placeFromTray(stickerId: Long) {
        val s = _state.value
        val target = s.selected ?: s.slots.indexOfFirst { it == null }.takeIf { it >= 0 } ?: return select(null)
        place(target, stickerId)
    }

    fun clearSlot(slot: Int) = edit { s -> s.copy(slots = s.slots.toMutableList().also { it[slot] = null }, selected = null) }

    fun setTitle(title: String) = edit { it.copy(title = title) }

    fun setFormat(f: CollageFormat) { if (f != _state.value.format) edit { it.copy(format = f) } }

    private fun rerender() {
        val s = _state.value
        val template = s.template ?: return
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val bmp = withContext(Dispatchers.Default) {
                c.renderer.render(template, s.format, s.title, s.slots.map { s.sticker(it)?.thumbPath }, widthPx = 720, drawEmptySlots = true)
            }
            _state.update { it.copy(preview = bmp) }
        }
    }

    fun save(onSaved: (Long) -> Unit) {
        val s = _state.value
        val template = s.template ?: return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val bmp = c.renderer.render(template, s.format, s.title, s.slots.map { s.sticker(it)?.thumbPath }, s.format.exportWidth)
                c.storage.writePng(bmp, c.storage.newStickerFile("collage"))
            }
            val id = c.repo.saveCollage(
                CollageEntity(
                    templateId = template.id,
                    monthKey = s.monthKey,
                    title = s.title,
                    slots = s.slots.joinToString(",") { it?.toString() ?: "-" },
                    exportedPath = file.absolutePath,
                    createdAt = System.currentTimeMillis(),
                )
            )
            _state.update { it.copy(saving = false) }
            onSaved(id)
        }
    }
}
