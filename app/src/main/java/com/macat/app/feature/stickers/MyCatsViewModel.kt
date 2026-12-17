package com.macat.app.feature.stickers

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.macat.app.collage.indonesianMonth
import com.macat.app.container
import com.macat.app.data.CatRepository
import com.macat.app.data.MacatSettings
import com.macat.app.data.ProcessResult
import com.macat.app.data.db.StickerWithPhoto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CatFilter {
    data object All : CatFilter
    data object Favorites : CatFilter
    data class Month(val key: String) : CatFilter
    data class Name(val name: String) : CatFilter
}

data class MonthGroup(val key: String, val label: String, val stickers: List<StickerWithPhoto>)

data class MyCatsState(
    val loading: Boolean = true,
    val userName: String = "Pemburu Kucing",
    val total: Int = 0,
    val thisMonth: Int = 0,
    val level: Int = 1,
    val months: List<Pair<String, String>> = emptyList(),
    val names: List<String> = emptyList(),
    val filter: CatFilter = CatFilter.All,
    val groups: List<MonthGroup> = emptyList(),
    val importing: String? = null,
)

class MyCatsViewModel(app: Application) : AndroidViewModel(app) {
    private val c = app.container
    private val filter = MutableStateFlow<CatFilter>(CatFilter.All)
    private val importing = MutableStateFlow<String?>(null)
    val monthlyGoal = 30

    val state: StateFlow<MyCatsState> = combine(
        c.repo.observeStickers(), c.repo.observeCatNames(), c.settings.settings, filter, importing,
    ) { all, names, settings: MacatSettings, f, imp ->
        val nowKey = CatRepository.monthKey(System.currentTimeMillis())
        val filtered = when (f) {
            CatFilter.All -> all
            CatFilter.Favorites -> all.filter { it.isFavorite }
            is CatFilter.Month -> all.filter { it.monthKey == f.key }
            is CatFilter.Name -> all.filter { it.catName == f.name }
        }
        val months = all.map { it.monthKey }.distinct().sortedDescending()
        MyCatsState(
            loading = false,
            userName = settings.userName,
            total = all.size,
            thisMonth = all.count { it.monthKey == nowKey },
            level = 1 + all.size / 20,
            months = months.map { it to monthLabel(it, short = true) },
            names = names,
            filter = f,
            groups = filtered.groupBy { it.monthKey }.toSortedMap(compareByDescending { it })
                .map { (k, v) -> MonthGroup(k, monthLabel(k, short = false), v) },
            importing = imp,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyCatsState())

    fun setFilter(f: CatFilter) { filter.value = f }

    /** Photo Picker import: no gallery permission needed. */
    fun import(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var made = 0
            uris.forEachIndexed { i, uri ->
                importing.value = "Memproses foto ${i + 1} dari ${uris.size}…"
                try {
                    val id = c.repo.importImage(uri)
                    val r = c.repo.processPhoto(id)
                    if (r is ProcessResult.Stickers) made += r.stickers.size
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (t: Throwable) { android.util.Log.e("MaCat", "import failed: $uri", t) }
            }
            importing.value = if (made > 0) "$made stiker baru! 🎉" else "MauMau nggak nemu kucing di foto itu 🙀"
            kotlinx.coroutines.delay(2500)
            importing.value = null
        }
    }

    companion object {
        fun monthLabel(key: String, short: Boolean): String {
            val (y, m) = key.split("-").let { it[0] to it[1].toInt() }
            return if (short) indonesianMonth(m) else "${indonesianMonth(m)} $y"
        }
    }
}
