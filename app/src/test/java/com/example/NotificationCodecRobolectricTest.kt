package com.example

import com.example.data.local.AppDatabase
import com.example.data.preferences.NotificationJsonCodec
import com.example.domain.notifications.ClockFormatMode
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.GroupingMode
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationLanguageMode
import com.example.domain.notifications.QuietHoursConfig
import com.example.domain.notifications.QuietHoursPolicy
import com.example.domain.notifications.ReminderSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationCodecRobolectricTest {

    @Test
    fun jsonCodecRoundTrip_preservesCustomSettingsAndSlots() {
        val meCfg = GlobalNotificationSettings.defaultCategoryConfig(NotificationCategory.MISSING_ENTRY).copy(
            slots = listOf(
                ReminderSlot("a", 8, 15, true, "Morning"),
                ReminderSlot("b", 20, 45, false, "Evening", setOf(1, 3, 5))
            ),
            maxPerDay = 6,
            maxPerMissingEntry = 6,
            minGapMinutes = 45
        )
        val original = GlobalNotificationSettings(
            masterEnabled = true,
            clockFormat = ClockFormatMode.HOUR_24,
            globalLanguageMode = NotificationLanguageMode.BANGLA,
            groupingMode = GroupingMode.ALWAYS_GROUP,
            autoGroupThreshold = 4,
            quietHours = QuietHoursConfig(true, 23 * 60, 6 * 60 + 30, QuietHoursPolicy.SKIP, false),
            categories = GlobalNotificationSettings.defaultCategoryConfigs() +
                (NotificationCategory.MISSING_ENTRY to meCfg)
        )

        val encoded = NotificationJsonCodec.encodeSettings(original)
        val decoded = NotificationJsonCodec.decodeSettings(encoded)

        assertEquals(ClockFormatMode.HOUR_24, decoded.clockFormat)
        assertEquals(GroupingMode.ALWAYS_GROUP, decoded.groupingMode)
        assertEquals(4, decoded.autoGroupThreshold)
        assertEquals(NotificationLanguageMode.BANGLA, decoded.globalLanguageMode)
        assertEquals(QuietHoursPolicy.SKIP, decoded.quietHours.policy)
        assertEquals(23 * 60, decoded.quietHours.startMinutes)
        assertEquals(6 * 60 + 30, decoded.quietHours.endMinutes)
        val slots = decoded.categoryConfig(NotificationCategory.MISSING_ENTRY).slots
        assertEquals(2, slots.size)
        assertEquals("Morning", slots[0].label)
        assertEquals(setOf(1, 3, 5), slots[1].daysOverride)
    }

    @Test
    fun migration1To2_definesExpectedVersions() {
        assertEquals(1, AppDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AppDatabase.MIGRATION_1_2.endVersion)
        assertTrue(AppDatabase.MIGRATION_1_2.startVersion < AppDatabase.MIGRATION_1_2.endVersion)
    }
}
