package com.macat.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.patPatStore: DataStore<Preferences> by preferencesDataStore(name = "macat_patpat")

/** A food in the PatPat shop: costs fish, keeps the cat full for [days] more days. */
enum class CatFood(val label: String, val emoji: String, val price: Int, val days: Int) {
    Biscuit("Biskuit", "🍪", 5, 3),
    WetFood("Wet Food", "🥫", 12, 5),
    Tuna("Tuna Utuh", "🐟", 25, 7),
}

data class PatPatData(
    val fish: Int = PatPatStore.STARTER_FISH,
    /** Photos that already earned fish today (max [PatPatStore.DAILY_REWARDS]). */
    val rewardedToday: Int = 0,
    /** Cat keys in slots 2, 3, … ("s<stickerId>", or null when empty). Slot 1 is always MauMau. */
    val slots: List<String?> = emptyList(),
    /** Epoch millis until which each cat is full, by cat key ("maco", "s<id>"). */
    val fullUntil: Map<String, Long> = emptyMap(),
)

/** Result of a photo that may earn fish. */
data class FishReward(val gained: Int, val rewardedToday: Int)

/**
 * PatPat economy, kept on the device in DataStore:
 * photos earn fish (camera +5, gallery import +1, max 10 rewarded photos a day), fish buy food,
 * food keeps a cat full for some days. Slot 1 is MauMau; more slots unlock as the collection grows.
 */
class PatPatStore(private val context: Context) {
    private object Keys {
        val fish = intPreferencesKey("fish")
        val rewardDay = stringPreferencesKey("reward_day")
        val rewardCount = intPreferencesKey("reward_count")
        val slots = stringPreferencesKey("slots")
    }

    val data: Flow<PatPatData> = context.patPatStore.data.map { p ->
        val today = LocalDate.now().toString()
        PatPatData(
            fish = p[Keys.fish] ?: STARTER_FISH,
            rewardedToday = if (p[Keys.rewardDay] == today) p[Keys.rewardCount] ?: 0 else 0,
            slots = decodeSlots(p[Keys.slots]),
            fullUntil = p.asMap().mapNotNull { (k, v) ->
                if (k.name.startsWith(FULL_PREFIX) && v is Long) k.name.removePrefix(FULL_PREFIX) to v else null
            }.toMap(),
        )
    }

    /** Gives fish for a new cat photo unless today's limit was reached. */
    suspend fun rewardPhoto(fromCamera: Boolean): FishReward {
        var result = FishReward(0, 0)
        context.patPatStore.edit { p ->
            val today = LocalDate.now().toString()
            val count = if (p[Keys.rewardDay] == today) p[Keys.rewardCount] ?: 0 else 0
            if (count >= DAILY_REWARDS) {
                result = FishReward(0, count)
            } else {
                val gain = if (fromCamera) CAMERA_FISH else IMPORT_FISH
                p[Keys.fish] = (p[Keys.fish] ?: STARTER_FISH) + gain
                p[Keys.rewardDay] = today
                p[Keys.rewardCount] = count + 1
                result = FishReward(gain, count + 1)
            }
        }
        return result
    }

    /** Buys [food] for [catKey]. Throws [NotEnoughFishException] (nothing changes) when the balance is too low. */
    suspend fun feed(catKey: String, food: CatFood, now: Long = System.currentTimeMillis()) {
        context.patPatStore.edit { p ->
            val fish = p[Keys.fish] ?: STARTER_FISH
            if (fish < food.price) throw NotEnoughFishException(food.price - fish)
            p[Keys.fish] = fish - food.price
            val key = longPreferencesKey(FULL_PREFIX + catKey)
            val from = maxOf(now, p[key] ?: 0L)
            p[key] = minOf(from + food.days * DAY_MS, now + MAX_FULL_DAYS * DAY_MS)
        }
    }

    /** Puts a cat in slot [slot] (2-based in the UI, 0-based here over the user slots); a new cat starts full for one day. */
    suspend fun setSlot(index: Int, catKey: String, now: Long = System.currentTimeMillis()) {
        context.patPatStore.edit { p ->
            val slots = decodeSlots(p[Keys.slots]).toMutableList()
            // A cat lives in one slot only.
            for (i in slots.indices) if (slots[i] == catKey) slots[i] = null
            while (slots.size <= index) slots += null
            slots[index] = catKey
            p[Keys.slots] = encodeSlots(slots)
            val key = longPreferencesKey(FULL_PREFIX + catKey)
            if ((p[key] ?: 0L) < now) p[key] = now + NEW_CAT_FULL_DAYS * DAY_MS
        }
    }

    /** MauMau starts full for a few days the first time PatPat opens. */
    suspend fun ensureMauMau(now: Long = System.currentTimeMillis()) {
        if (context.patPatStore.data.first()[longPreferencesKey(FULL_PREFIX + MAUMAU)] != null) return
        context.patPatStore.edit { p ->
            val key = longPreferencesKey(FULL_PREFIX + MAUMAU)
            if (p[key] == null) p[key] = now + 3 * DAY_MS
        }
    }

    private fun decodeSlots(raw: String?): List<String?> =
        raw?.split(",")?.map { it.ifBlank { null } } ?: emptyList()

    private fun encodeSlots(slots: List<String?>): String = slots.joinToString(",") { it ?: "" }

    companion object {
        /** Storage key for MauMau stays "maco" so pats and fullness saved by older builds still load. */
        const val MAUMAU = "maco"
        const val STARTER_FISH = 10
        const val CAMERA_FISH = 5
        const val IMPORT_FISH = 1
        const val DAILY_REWARDS = 10
        const val NEW_CAT_FULL_DAYS = 1
        const val MAX_FULL_DAYS = 7
        /** A full hunger bar means this many days of food left. */
        const val BAR_DAYS = 3
        const val DAY_MS = 24L * 60 * 60 * 1000
        private const val FULL_PREFIX = "full_until_"

        /** Total PatPat slots (MauMau included): 2 at the start, one more at 25 cats, then every 25 more. */
        fun slotCount(totalCats: Int): Int = 2 + totalCats / 25

        /** Cats needed for the next slot. */
        fun nextSlotAt(totalCats: Int): Int = (totalCats / 25 + 1) * 25

        /** Affection: Lv 2 at 10 pats, Lv 3 at 25, Lv 4 at 45, Lv 5 at 70, then every 40 pats. */
        private val LOVE = listOf(10, 25, 45, 70)

        /** Level and the pats needed for the next level. */
        fun loveLevel(pats: Int): Triple<Int, Int, Int> {
            var prev = 0
            LOVE.forEachIndexed { i, need -> if (pats < need) return Triple(i + 1, prev, need); prev = need }
            val extra = (pats - LOVE.last()) / 40
            val from = LOVE.last() + extra * 40
            return Triple(LOVE.size + 1 + extra, from, from + 40)
        }
    }
}

class NotEnoughFishException(val missing: Int) : IllegalStateException("Not enough fish: $missing missing")
