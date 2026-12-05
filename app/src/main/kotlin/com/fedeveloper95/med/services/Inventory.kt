package com.fedeveloper95.med.services

import android.content.SharedPreferences
import com.fedeveloper95.med.ItemType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.floor

enum class StockStatus { Ok, Low, Empty, NotSet }

enum class InventorySort { Urgency, Name, Remaining }

class InventoryEntry(
    val med: MedData,
    val key: String,
    val unit: String,
    val total: Double,
    val remaining: Double?,
    val fraction: Float,
    val dailyUsage: Double,
    val daysLeft: Int?,
    val runOutDate: LocalDate?,
    val lastRefill: LocalDateTime?,
    val dosesSinceRefill: Int,
    val status: StockStatus,
    val needsQuantity: Boolean,
    val needsDose: Boolean
)

object InventoryPrefs {
    const val KEY_ENABLED = "pref_inventory_enabled"
    const val KEY_SHOW_TAB = "pref_inventory_show_tab"
    const val KEY_NOTIFS = "pref_inventory_notifs_enabled"
    const val KEY_WARNING_DAYS = "pref_inventory_warning_days"
    const val KEY_HIDDEN = "pref_inventory_hidden_meds"
    const val KEY_SORT = "pref_inventory_sort"
    const val DEFAULT_SHOW_TAB = false
    const val DEFAULT_WARNING_DAYS = 5
    private const val REFILL_PREFIX = "refill_time_"
    private const val REFILL_PREV_PREFIX = "refill_prev_"

    fun normalize(title: String): String = title.trim().lowercase()

    fun migrate(prefs: SharedPreferences) {
        if (prefs.contains(KEY_SHOW_TAB)) return
        val editor = prefs.edit()
        if (prefs.contains(KEY_ENABLED)) {
            val old = prefs.getBoolean(KEY_ENABLED, true)
            editor.putBoolean(KEY_SHOW_TAB, old)
            if (!old) editor.putBoolean(KEY_ENABLED, true)
        } else {
            editor.putBoolean(KEY_SHOW_TAB, DEFAULT_SHOW_TAB)
        }
        editor.apply()
    }

    fun isEnabled(prefs: SharedPreferences): Boolean = prefs.getBoolean(KEY_ENABLED, true)

    fun showTab(prefs: SharedPreferences): Boolean {
        migrate(prefs)
        return prefs.getBoolean(KEY_SHOW_TAB, DEFAULT_SHOW_TAB)
    }

    fun warningDays(prefs: SharedPreferences): Int = prefs.getInt(KEY_WARNING_DAYS, DEFAULT_WARNING_DAYS)

    fun hiddenMeds(prefs: SharedPreferences): Set<String> =
        prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()

    fun sort(prefs: SharedPreferences): InventorySort =
        InventorySort.values().getOrElse(prefs.getInt(KEY_SORT, 0)) { InventorySort.Urgency }

    fun lastRefill(prefs: SharedPreferences, key: String): LocalDateTime? {
        val stored = prefs.getString(REFILL_PREFIX + key, null) ?: return null
        return try {
            LocalDateTime.parse(stored)
        } catch (e: Exception) {
            null
        }
    }

    fun refill(prefs: SharedPreferences, key: String) {
        val previous = prefs.getString(REFILL_PREFIX + key, null)
        prefs.edit()
            .putString(REFILL_PREV_PREFIX + key, previous ?: "")
            .putString(REFILL_PREFIX + key, LocalDateTime.now().toString())
            .apply()
    }

    fun undoRefill(prefs: SharedPreferences, key: String): Boolean {
        val previous = prefs.getString(REFILL_PREV_PREFIX + key, null) ?: return false
        val editor = prefs.edit()
        if (previous.isEmpty()) {
            editor.remove(REFILL_PREFIX + key)
        } else {
            editor.putString(REFILL_PREFIX + key, previous)
        }
        editor.remove(REFILL_PREV_PREFIX + key).apply()
        return true
    }

    fun setHidden(prefs: SharedPreferences, key: String, hidden: Boolean) {
        val updated = hiddenMeds(prefs).toMutableSet()
        if (hidden) updated.add(key) else updated.remove(key)
        prefs.edit().putStringSet(KEY_HIDDEN, updated).apply()
    }
}

object InventoryCalc {
    const val LOW_FALLBACK = 5.0

    private fun isActive(item: MedData, day: LocalDate): Boolean =
        !day.isBefore(item.creationDate) && (item.endDate == null || !day.isAfter(item.endDate))

    fun occurrencesPerDay(item: MedData): Double {
        var factor = 1.0
        val days = item.recurrenceDays
        if (!days.isNullOrEmpty()) factor *= days.size / 7.0
        val gap = item.intervalGap
        if (gap != null && gap > 0) factor /= gap
        return factor
    }

    fun build(
        items: List<MedData>,
        prefs: SharedPreferences,
        today: LocalDate = LocalDate.now()
    ): List<InventoryEntry> {
        val hidden = InventoryPrefs.hiddenMeds(prefs)
        val warningDays = InventoryPrefs.warningDays(prefs)
        val groups = LinkedHashMap<String, MutableList<MedData>>()
        for (item in items) {
            if (item.type != ItemType.Medicine) continue
            groups.getOrPut(InventoryPrefs.normalize(item.title)) { mutableListOf() }.add(item)
        }

        val result = ArrayList<InventoryEntry>()
        for ((key, group) in groups) {
            if (key in hidden) continue
            val active = group.filter { isActive(it, today) }
            val representative = active.firstOrNull() ?: continue
            result.add(entryFor(representative, key, group, active, prefs, warningDays, today))
        }
        return result
    }

    private fun entryFor(
        representative: MedData,
        key: String,
        group: List<MedData>,
        active: List<MedData>,
        prefs: SharedPreferences,
        warningDays: Int,
        today: LocalDate
    ): InventoryEntry {
        val total: Double = representative.totalQuantity ?: 0.0
        val representativeDose: Double = representative.dose ?: 0.0
        val unit: String = representative.unit ?: ""
        val needsQuantity = total <= 0.0
        val needsDose = !needsQuantity && representativeDose <= 0.0

        val refill = InventoryPrefs.lastRefill(prefs, key)
        val baseline = refill ?: LocalDateTime.of(representative.creationDate, LocalTime.MIN)

        var consumed = 0.0
        var doses = 0
        if (!needsQuantity && !needsDose) {
            for (item in group) {
                val dose: Double = item.dose ?: 0.0
                item.takenHistory.forEach { (date, time) ->
                    val inPeriod = !date.isBefore(item.creationDate) &&
                            (item.endDate == null || !date.isAfter(item.endDate))
                    if (inPeriod && !LocalDateTime.of(date, time).isBefore(baseline)) {
                        doses++
                        consumed += dose
                    }
                }
            }
        }

        val rawRemaining = if (needsQuantity || needsDose) null else total - consumed
        val usage = active.sumOf { (it.dose ?: 0.0) * occurrencesPerDay(it) }
        val daysLeft = if (rawRemaining != null && usage > 0.0) {
            floor(maxOf(rawRemaining, 0.0) / usage).toInt()
        } else {
            null
        }
        val runOut = daysLeft?.let { today.plusDays(it.toLong()) }

        val status = when {
            rawRemaining == null -> StockStatus.NotSet
            rawRemaining <= 0.0 -> StockStatus.Empty
            daysLeft != null -> if (daysLeft <= warningDays) StockStatus.Low else StockStatus.Ok
            else -> if (rawRemaining <= LOW_FALLBACK) StockStatus.Low else StockStatus.Ok
        }
        val fraction = if (rawRemaining != null && total > 0.0) {
            (rawRemaining / total).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        return InventoryEntry(
            med = representative,
            key = key,
            unit = unit,
            total = total,
            remaining = rawRemaining?.coerceAtLeast(0.0),
            fraction = fraction,
            dailyUsage = usage,
            daysLeft = daysLeft,
            runOutDate = runOut,
            lastRefill = refill,
            dosesSinceRefill = doses,
            status = status,
            needsQuantity = needsQuantity,
            needsDose = needsDose
        )
    }

    private fun rank(status: StockStatus): Int = when (status) {
        StockStatus.Empty -> 0
        StockStatus.Low -> 1
        StockStatus.Ok -> 2
        StockStatus.NotSet -> 3
    }

    fun sort(entries: List<InventoryEntry>, mode: InventorySort): List<InventoryEntry> = when (mode) {
        InventorySort.Urgency -> entries.sortedWith(
            compareBy<InventoryEntry>(
                { rank(it.status) },
                { it.daysLeft ?: Int.MAX_VALUE },
                { it.fraction },
                { it.med.title.lowercase() }
            )
        )

        InventorySort.Name -> entries.sortedBy { it.med.title.lowercase() }

        InventorySort.Remaining -> entries.sortedWith(
            compareBy<InventoryEntry>(
                { it.status == StockStatus.NotSet },
                { it.fraction },
                { it.med.title.lowercase() }
            )
        )
    }
}