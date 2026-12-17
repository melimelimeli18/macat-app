package com.macat.app.collage

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Serializable
data class SlotDef(val cx: Float, val cy: Float, val size: Float, val rotation: Float, val height: Float? = null) {
    /** Cell height; [size] is the width (and the height when [height] is absent, i.e. square/round slots). */
    val h: Float get() = height ?: size
}

@Serializable
data class LayoutDef(
    val width: Float,
    val height: Float,
    val titleY: Float,
    val titleSize: Float,
    val titleLineHeight: Float,
    val footerY: Float,
    val slots: List<SlotDef>,
    /** Grid style only: space between photo cells, in design units. */
    val gap: Float = 0f,
)

/**
 * Data-driven template (assets/templates/ JSON files, PLAN.md §4.5). Coordinates are in a 360-wide design unit.
 * Templates are themes, not tied to a month: the month in the title always follows the phone's local date.
 */
@Serializable
data class TemplateDef(
    val id: String,
    val name: String,
    val themeName: String,
    /** Legacy (themes used to be monthly); no longer used for titles or ordering. */
    val month: Int = 0,
    val monthLabel: String = "",
    /** "sticker" = round sticker badges, "grid" = full-bleed 1:1 photo cells with a title badge. */
    val style: String = "sticker",
    /** Default collage title; {month} is replaced by the current month. */
    val title: String = "Cats I captured\nin {month}",
    val layoutLabel: String = "Grid 6",
    val order: Int = 50,
    val background: String,
    val titleColor: String,
    val footerColor: String,
    val decor: String,
    val footer: String,
    val unit: Float,
    val story: LayoutDef,
    val feed: LayoutDef,
    val available: Boolean = true,
)

enum class CollageFormat(val label: String, val exportWidth: Int) {
    STORY("Story 9:16", 1080), FEED("Feed 4:5", 1080);
}

fun TemplateDef.layout(format: CollageFormat) = if (format == CollageFormat.STORY) story else feed

val TemplateDef.isGrid get() = style == "grid"
val TemplateDef.slotCount get() = story.slots.size

/** Default title for this theme, with the given month (defaults to the phone's current month). */
fun TemplateDef.titleFor(month: Int = LocalDate.now().monthValue) = title.replace("{month}", englishMonth(month))

class TemplateRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val all: List<TemplateDef> by lazy {
        context.assets.list("templates").orEmpty().filter { it.endsWith(".json") }.map { file ->
            context.assets.open("templates/$file").bufferedReader().use { json.decodeFromString<TemplateDef>(it.readText()) }
        }.sortedWith(compareBy({ !it.available }, { it.order }))
    }

    /** Featured theme (first available by order). */
    val featured: TemplateDef get() = all.first { it.available }

    fun byId(id: String): TemplateDef = all.firstOrNull { it.id == id } ?: featured
}

/** "November" in English for the collage title (template copy is English, as in the Figma). */
/** Month outside 1..12 falls back to the current month. */
private fun safeMonth(month: Int) = if (month in 1..12) month else LocalDate.now().monthValue

fun englishMonth(month: Int): String =
    java.time.Month.of(safeMonth(month)).getDisplayName(TextStyle.FULL, Locale.ENGLISH)

fun indonesianMonth(month: Int): String =
    listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")[safeMonth(month) - 1]
