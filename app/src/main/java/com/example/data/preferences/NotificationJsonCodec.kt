package com.example.data.preferences

import com.example.domain.notifications.CategoryNotificationConfig
import com.example.domain.notifications.ClockFormatMode
import com.example.domain.notifications.DayScheduleOverride
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.GroupingMode
import com.example.domain.notifications.MessageTemplateSet
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationLanguageMode
import com.example.domain.notifications.QuietHoursConfig
import com.example.domain.notifications.QuietHoursPolicy
import com.example.domain.notifications.ReminderSlot
import com.example.domain.notifications.SchedulingMode
import com.example.domain.notifications.VibrationPattern
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure org.json serializer/deserializer for customizable notification preferences.
 * Avoids reflection/ProGuard pitfalls and guarantees forward-compatible defaults.
 */
object NotificationJsonCodec {

    fun encodeSettings(settings: GlobalNotificationSettings): String {
        val root = JSONObject()
        root.put("masterEnabled", settings.masterEnabled)
        root.put("clockFormat", settings.clockFormat.name)
        root.put("globalLanguageMode", settings.globalLanguageMode.name)
        root.put("allowedDays", JSONArray(settings.allowedDays.sorted()))
        root.put("selectedDaysOnly", settings.selectedDaysOnly)
        root.put("groupingMode", settings.groupingMode.name)
        root.put("autoGroupThreshold", settings.autoGroupThreshold)
        root.put("defaultSoundEnabled", settings.defaultSoundEnabled)
        root.put("defaultSoundUri", settings.defaultSoundUri ?: JSONObject.NULL)
        root.put("defaultSoundTitle", settings.defaultSoundTitle)
        root.put("defaultVibrationEnabled", settings.defaultVibrationEnabled)
        root.put("defaultVibrationPattern", settings.defaultVibrationPattern.name)
        root.put("defaultBadgeEnabled", settings.defaultBadgeEnabled)
        root.put("defaultFallbackDeadlineMinutes", settings.defaultFallbackDeadlineMinutes)

        val dayOverridesObj = JSONObject()
        settings.dayOverrides.forEach { (day, override) ->
            val o = JSONObject()
            o.put("isoDayOfWeek", override.isoDayOfWeek)
            o.put("enabled", override.enabled)
            if (override.customSlots != null) o.put("customSlots", encodeSlots(override.customSlots))
            if (override.quietStartMinutes != null) o.put("quietStartMinutes", override.quietStartMinutes)
            if (override.quietEndMinutes != null) o.put("quietEndMinutes", override.quietEndMinutes)
            dayOverridesObj.put(day.toString(), o)
        }
        root.put("dayOverrides", dayOverridesObj)

        val q = settings.quietHours
        val qObj = JSONObject()
        qObj.put("enabled", q.enabled)
        qObj.put("startMinutes", q.startMinutes)
        qObj.put("endMinutes", q.endMinutes)
        qObj.put("policy", q.policy.name)
        qObj.put("deliverAfterEnd", q.deliverAfterEnd)
        val qDaysObj = JSONObject()
        q.perDayOverrides.forEach { (day, pair) ->
            qDaysObj.put(day.toString(), JSONArray(listOf(pair.first, pair.second)))
        }
        qObj.put("perDayOverrides", qDaysObj)
        qObj.put("bypassedCategories", JSONArray(q.bypassedCategories.map { it.name }))
        root.put("quietHours", qObj)

        val catsObj = JSONObject()
        settings.categories.forEach { (cat, cfg) ->
            catsObj.put(cat.name, encodeCategoryConfig(cfg))
        }
        root.put("categories", catsObj)
        return root.toString()
    }

    fun decodeSettings(raw: String?): GlobalNotificationSettings {
        if (raw.isNullOrBlank()) return GlobalNotificationSettings()
        return runCatching {
            val root = JSONObject(raw)
            val defaults = GlobalNotificationSettings()

            val allowedDays = parseIntSet(root.optJSONArray("allowedDays"))
                ?.takeIf { it.isNotEmpty() } ?: defaults.allowedDays

            val dayOverrides = mutableMapOf<Int, DayScheduleOverride>()
            root.optJSONObject("dayOverrides")?.let { obj ->
                obj.keys().forEach { key ->
                    val day = key.toIntOrNull() ?: return@forEach
                    val o = obj.optJSONObject(key) ?: return@forEach
                    val customSlots = if (o.has("customSlots") && !o.isNull("customSlots")) {
                        decodeSlots(o.optJSONArray("customSlots"))
                    } else null
                    dayOverrides[day] = DayScheduleOverride(
                        isoDayOfWeek = day,
                        enabled = o.optBoolean("enabled", true),
                        customSlots = customSlots,
                        quietStartMinutes = if (o.has("quietStartMinutes") && !o.isNull("quietStartMinutes")) o.optInt("quietStartMinutes") else null,
                        quietEndMinutes = if (o.has("quietEndMinutes") && !o.isNull("quietEndMinutes")) o.optInt("quietEndMinutes") else null
                    )
                }
            }

            val quietHours = root.optJSONObject("quietHours")?.let { qObj ->
                val perDay = mutableMapOf<Int, Pair<Int, Int>>()
                qObj.optJSONObject("perDayOverrides")?.let { pdObj ->
                    pdObj.keys().forEach { k ->
                        val d = k.toIntOrNull() ?: return@forEach
                        val arr = pdObj.optJSONArray(k) ?: return@forEach
                        if (arr.length() >= 2) {
                            perDay[d] = arr.optInt(0) to arr.optInt(1)
                        }
                    }
                }
                val bypassed = qObj.optJSONArray("bypassedCategories")?.let { arr ->
                    (0 until arr.length()).map { NotificationCategory.fromName(arr.optString(it)) }.toSet()
                } ?: setOf(NotificationCategory.SYSTEM)
                QuietHoursConfig(
                    enabled = qObj.optBoolean("enabled", false),
                    startMinutes = qObj.optInt("startMinutes", 22 * 60),
                    endMinutes = qObj.optInt("endMinutes", 7 * 60),
                    policy = QuietHoursPolicy.fromName(qObj.optString("policy")),
                    deliverAfterEnd = qObj.optBoolean("deliverAfterEnd", true),
                    perDayOverrides = perDay,
                    bypassedCategories = bypassed
                )
            } ?: defaults.quietHours

            val cats = mutableMapOf<NotificationCategory, CategoryNotificationConfig>()
            val catsObj = root.optJSONObject("categories")
            NotificationCategory.entries.forEach { cat ->
                val cObj = catsObj?.optJSONObject(cat.name)
                cats[cat] = if (cObj != null) {
                    decodeCategoryConfig(cat, cObj)
                } else {
                    GlobalNotificationSettings.defaultCategoryConfig(cat)
                }
            }

            GlobalNotificationSettings(
                masterEnabled = root.optBoolean("masterEnabled", defaults.masterEnabled),
                clockFormat = ClockFormatMode.fromName(root.optString("clockFormat")),
                globalLanguageMode = NotificationLanguageMode.fromName(root.optString("globalLanguageMode")),
                allowedDays = allowedDays,
                selectedDaysOnly = root.optBoolean("selectedDaysOnly", true),
                dayOverrides = dayOverrides,
                quietHours = quietHours,
                groupingMode = GroupingMode.fromName(root.optString("groupingMode")),
                autoGroupThreshold = root.optInt("autoGroupThreshold", 2).coerceIn(2, 10),
                defaultSoundEnabled = root.optBoolean("defaultSoundEnabled", true),
                defaultSoundUri = root.optNullableString("defaultSoundUri"),
                defaultSoundTitle = root.optString("defaultSoundTitle", "Default"),
                defaultVibrationEnabled = root.optBoolean("defaultVibrationEnabled", true),
                defaultVibrationPattern = VibrationPattern.fromName(root.optString("defaultVibrationPattern")),
                defaultBadgeEnabled = root.optBoolean("defaultBadgeEnabled", true),
                defaultFallbackDeadlineMinutes = root.optInt("defaultFallbackDeadlineMinutes", 18 * 60).coerceIn(0, 1439),
                categories = cats
            )
        }.getOrElse { GlobalNotificationSettings() }
    }

    fun encodeSlots(slots: List<ReminderSlot>): JSONArray {
        val arr = JSONArray()
        slots.forEach { slot ->
            val o = JSONObject()
            o.put("id", slot.id)
            o.put("hour", slot.hour)
            o.put("minute", slot.minute)
            o.put("enabled", slot.enabled)
            o.put("label", slot.label)
            if (slot.daysOverride != null) {
                o.put("daysOverride", JSONArray(slot.daysOverride.sorted()))
            }
            arr.put(o)
        }
        return arr
    }

    fun decodeSlots(arr: JSONArray?): List<ReminderSlot> {
        if (arr == null) return emptyList()
        val list = mutableListOf<ReminderSlot>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val daysOverride = if (o.has("daysOverride") && !o.isNull("daysOverride")) {
                parseIntSet(o.optJSONArray("daysOverride"))
            } else null
            list += ReminderSlot(
                id = o.optString("id", "slot_$i"),
                hour = o.optInt("hour", 19).coerceIn(0, 23),
                minute = o.optInt("minute", 0).coerceIn(0, 59),
                enabled = o.optBoolean("enabled", true),
                label = o.optString("label", ""),
                daysOverride = daysOverride
            )
        }
        return list
    }

    fun encodeTemplates(t: MessageTemplateSet): JSONObject = JSONObject().apply {
        put("firstTitle", t.firstTitle)
        put("firstBody", t.firstBody)
        put("secondTitle", t.secondTitle)
        put("secondBody", t.secondBody)
        put("finalTitle", t.finalTitle)
        put("finalBody", t.finalBody)
        put("groupedTitle", t.groupedTitle)
        put("groupedBody", t.groupedBody)
    }

    fun decodeTemplates(obj: JSONObject?, fallback: MessageTemplateSet): MessageTemplateSet {
        if (obj == null) return fallback
        return MessageTemplateSet(
            firstTitle = obj.optString("firstTitle", fallback.firstTitle),
            firstBody = obj.optString("firstBody", fallback.firstBody),
            secondTitle = obj.optString("secondTitle", fallback.secondTitle),
            secondBody = obj.optString("secondBody", fallback.secondBody),
            finalTitle = obj.optString("finalTitle", fallback.finalTitle),
            finalBody = obj.optString("finalBody", fallback.finalBody),
            groupedTitle = obj.optString("groupedTitle", fallback.groupedTitle),
            groupedBody = obj.optString("groupedBody", fallback.groupedBody)
        )
    }

    private fun encodeCategoryConfig(cfg: CategoryNotificationConfig): JSONObject = JSONObject().apply {
        put("enabled", cfg.enabled)
        put("schedulingMode", cfg.schedulingMode.name)
        put("slots", encodeSlots(cfg.slots))
        put("intervalMinutesList", JSONArray(cfg.intervalMinutesList))
        put("firstDelayMinutes", cfg.firstDelayMinutes)
        put("cutoffMinutes", cfg.cutoffMinutes)
        put("stopAfterCutoff", cfg.stopAfterCutoff)
        put("maxPerDay", cfg.maxPerDay)
        put("maxPerMissingEntry", cfg.maxPerMissingEntry)
        put("minGapMinutes", cfg.minGapMinutes)
        put("repeatNextDay", cfg.repeatNextDay)
        put("rescheduleMissed", cfg.rescheduleMissed)
        put("languageMode", cfg.languageMode.name)
        put("englishTemplates", encodeTemplates(cfg.englishTemplates))
        put("banglaTemplates", encodeTemplates(cfg.banglaTemplates))
        if (cfg.customTemplates != null) put("customTemplates", encodeTemplates(cfg.customTemplates))
        put("soundEnabled", cfg.soundEnabled)
        put("soundUri", cfg.soundUri ?: JSONObject.NULL)
        put("vibrationEnabled", cfg.vibrationEnabled)
        put("vibrationPattern", cfg.vibrationPattern.name)
        put("badgeEnabled", cfg.badgeEnabled)
        put("quietHoursRespect", cfg.quietHoursRespect)
    }

    private fun decodeCategoryConfig(category: NotificationCategory, obj: JSONObject): CategoryNotificationConfig {
        val def = GlobalNotificationSettings.defaultCategoryConfig(category)
        val intervals = obj.optJSONArray("intervalMinutesList")?.let { arr ->
            (0 until arr.length()).map { arr.optInt(it) }.filter { it > 0 }
        }?.takeIf { it.isNotEmpty() } ?: def.intervalMinutesList
        val customTpl = if (obj.has("customTemplates") && !obj.isNull("customTemplates")) {
            decodeTemplates(obj.optJSONObject("customTemplates"), def.englishTemplates)
        } else null
        return CategoryNotificationConfig(
            enabled = obj.optBoolean("enabled", def.enabled),
            schedulingMode = SchedulingMode.fromName(obj.optString("schedulingMode")),
            slots = if (obj.has("slots")) decodeSlots(obj.optJSONArray("slots")) else def.slots,
            intervalMinutesList = intervals,
            firstDelayMinutes = obj.optInt("firstDelayMinutes", def.firstDelayMinutes).coerceAtLeast(0),
            cutoffMinutes = obj.optInt("cutoffMinutes", def.cutoffMinutes).coerceIn(0, 1439),
            stopAfterCutoff = obj.optBoolean("stopAfterCutoff", def.stopAfterCutoff),
            maxPerDay = obj.optInt("maxPerDay", def.maxPerDay).coerceIn(1, 20),
            maxPerMissingEntry = obj.optInt("maxPerMissingEntry", def.maxPerMissingEntry).coerceIn(1, 20),
            minGapMinutes = obj.optInt("minGapMinutes", def.minGapMinutes).coerceIn(1, 720),
            repeatNextDay = obj.optBoolean("repeatNextDay", def.repeatNextDay),
            rescheduleMissed = obj.optBoolean("rescheduleMissed", def.rescheduleMissed),
            languageMode = NotificationLanguageMode.fromName(obj.optString("languageMode")),
            englishTemplates = decodeTemplates(obj.optJSONObject("englishTemplates"), def.englishTemplates),
            banglaTemplates = decodeTemplates(obj.optJSONObject("banglaTemplates"), def.banglaTemplates),
            customTemplates = customTpl,
            soundEnabled = obj.optBoolean("soundEnabled", def.soundEnabled),
            soundUri = obj.optNullableString("soundUri"),
            vibrationEnabled = obj.optBoolean("vibrationEnabled", def.vibrationEnabled),
            vibrationPattern = VibrationPattern.fromName(obj.optString("vibrationPattern")),
            badgeEnabled = obj.optBoolean("badgeEnabled", def.badgeEnabled),
            quietHoursRespect = obj.optBoolean("quietHoursRespect", def.quietHoursRespect)
        )
    }

    private fun parseIntSet(arr: JSONArray?): Set<Int>? {
        if (arr == null) return null
        val set = mutableSetOf<Int>()
        for (i in 0 until arr.length()) {
            val v = arr.optInt(i, -1)
            if (v in 1..7) set += v
        }
        return set
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }
}
