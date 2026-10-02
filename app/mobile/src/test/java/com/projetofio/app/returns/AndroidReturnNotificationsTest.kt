package com.projetofio.app.returns

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ListenableWorker
import com.projetofio.app.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AndroidReturnNotificationsTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun returnNotificationIdIsDeterministicAndAlwaysNonNegative() {
        val notifications = AndroidReturnNotifications(context)

        val testIds = listOf(
            "",
            "a",
            "return-12345",
            "return-uuid-c8f7e2d9-1122-3344-5566-778899aabbcc",
            "negative_hash_trigger_${Int.MIN_VALUE}",
            "fio_return_long_identifier_with_special_characters_#_!_@_$%^&*",
        )

        for (id in testIds) {
            val notificationId1 = notifications.returnNotificationId(id)
            val notificationId2 = notifications.returnNotificationId(id)

            assertEquals("Notification ID must be deterministic", notificationId1, notificationId2)
            assertTrue("Notification ID must be >= 0 (non-negative)", notificationId1 >= 0)
            assertTrue("Notification ID must be <= Int.MAX_VALUE", notificationId1 <= Int.MAX_VALUE)
        }
    }

    @Test
    fun notificationChannelConfigurationPreservesDiscretionInvariants() {
        val notifications = AndroidReturnNotifications(context)
        val channel = notifications.buildReturnNotificationChannel()

        assertEquals(AndroidReturnNotifications.CHANNEL_ID, channel.id)
        assertEquals("fio_returns_v1", channel.id)
        assertEquals(AndroidReturnNotifications.CHANNEL_NAME, channel.name)
        assertEquals("Lembranças do Fio", channel.name)
        assertEquals(AndroidReturnNotifications.CHANNEL_DESCRIPTION, channel.description)
        assertEquals("Uma devolução silenciosa das suas próprias palavras.", channel.description)

        // Invariant I-23 / ADR-011: Low importance (silent, no sound, no vibration popup)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)

        // Invariant I-28: No badge counts or unread numbers on app icon
        assertFalse(channel.canShowBadge())

        // Invariant I-01 / I-23: Hidden on lockscreen (VISIBILITY_PRIVATE)
        assertEquals(Notification.VISIBILITY_PRIVATE, channel.lockscreenVisibility)
    }

    @Test
    fun notificationPayloadNeverLeaksContentOrSnippet() {
        val notifications = AndroidReturnNotifications(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_RETURN
            putExtra(MainActivity.EXTRA_RETURN_ID, "return-abc-123")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            "return-abc-123".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = notifications.buildReturnNotification(context, pendingIntent)

        // Canonical title as specified in ADR-011
        assertEquals(AndroidReturnNotifications.NOTIFICATION_TITLE, notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Algo seu voltou.", notification.extras.getString(Notification.EXTRA_TITLE))

        // Invariants I-01, I-02, ADR-011: ABSOLUTELY ZERO plaintext snippet or teaser in the notification
        assertNull("Notification must not contain body text", notification.extras.getString(Notification.EXTRA_TEXT))
        assertNull("Notification must not contain big text", notification.extras.getString(Notification.EXTRA_BIG_TEXT))
        assertNull("Notification must not contain subtext", notification.extras.getString(Notification.EXTRA_SUB_TEXT))

        // Privacy and discretion attributes
        assertEquals(Notification.CATEGORY_REMINDER, notification.category)
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)

        // Auto-cancel on user tap
        assertTrue((notification.flags and Notification.FLAG_AUTO_CANCEL) != 0)

        // Small icon present
        assertNotNull(notification.smallIcon)
    }

    @Test
    fun canPostNotificationsReturnsFalseWhenPermissionDenied() {
        val notifications = AndroidReturnNotifications(context)
        // By default on SDK 33, POST_NOTIFICATIONS is not granted
        assertFalse(notifications.canPostNotifications())

        val returnId = "unauthorized-return-id"
        notifications.post(returnId)

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val shadowManager = shadowOf(notificationManager)
        val expectedNotificationId = notifications.returnNotificationId(returnId)
        assertNull("Notification must not be posted if permission is denied", shadowManager.getNotification(expectedNotificationId))
    }

    @Test
    fun postAndCancelLifecycleWhenPermissionGranted() {
        val app = RuntimeEnvironment.getApplication() as Application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val notifications = AndroidReturnNotifications(context)
        assertTrue("Permission should be granted", notifications.canPostNotifications())

        val returnId = "test-return-lifecycle-999"
        val expectedNotificationId = notifications.returnNotificationId(returnId)

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val shadowManager = shadowOf(notificationManager)

        // Post return notification
        notifications.post(returnId)

        val postedNotification = shadowManager.getNotification(expectedNotificationId)
        assertNotNull("Notification should be posted to NotificationManager", postedNotification)
        assertEquals("Algo seu voltou.", postedNotification.extras.getString(Notification.EXTRA_TITLE))

        // Cancel return notification
        notifications.cancel(returnId)

        val cancelledNotification = shadowManager.getNotification(expectedNotificationId)
        assertNull("Notification should be removed after cancel", cancelledNotification)
    }

    @Test
    fun calculateScheduleDelayMillisEnsuresNonNegativeDelays() {
        val now = Instant.parse("2026-09-28T12:00:00Z")

        // 1 hour in future -> 3,600,000 ms
        val future = now.plusSeconds(3600)
        assertEquals(3600000L, calculateScheduleDelayMillis(future, now))

        // Exactly now -> 0 ms
        assertEquals(0L, calculateScheduleDelayMillis(now, now))

        // 15 minutes in past -> coerced to 0 ms (never negative)
        val past = now.minusSeconds(900)
        assertEquals(0L, calculateScheduleDelayMillis(past, now))
    }

    @Test
    fun resolveWorkerResultFollowsRetryPolicy() {
        // Success always yields success result
        assertEquals(ListenableWorker.Result.success(), resolveWorkerResult(isSuccess = true, runAttemptCount = 0))
        assertEquals(ListenableWorker.Result.success(), resolveWorkerResult(isSuccess = true, runAttemptCount = 5))

        // Failure with attempt < 3 yields retry
        assertEquals(ListenableWorker.Result.retry(), resolveWorkerResult(isSuccess = false, runAttemptCount = 0))
        assertEquals(ListenableWorker.Result.retry(), resolveWorkerResult(isSuccess = false, runAttemptCount = 1))
        assertEquals(ListenableWorker.Result.retry(), resolveWorkerResult(isSuccess = false, runAttemptCount = 2))

        // Failure with attempt >= 3 yields final failure
        assertEquals(ListenableWorker.Result.failure(), resolveWorkerResult(isSuccess = false, runAttemptCount = 3))
        assertEquals(ListenableWorker.Result.failure(), resolveWorkerResult(isSuccess = false, runAttemptCount = 4))
    }

    @Test
    fun createChannelRegistersLowImportanceSilentChannelWithNotificationManager() {
        val notifications = AndroidReturnNotifications(context)
        notifications.createChannel()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channel = notificationManager.getNotificationChannel(AndroidReturnNotifications.CHANNEL_ID)
        assertNotNull("Channel must be registered with NotificationManager", channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertFalse(channel.canShowBadge())
        assertEquals(Notification.VISIBILITY_PRIVATE, channel.lockscreenVisibility)
    }

    @Test
    fun notificationDisablesShowWhenToAvoidUrgencyPressure() {
        val notifications = AndroidReturnNotifications(context)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = notifications.buildReturnNotification(context, pendingIntent)

        assertFalse("ShowWhen must be false to avoid urgency pressure", notification.extras.getBoolean(Notification.EXTRA_SHOW_WHEN, true))
    }

    @Test
    fun postAndCancelWithEmptyReturnIdExecutesSafely() {
        val app = RuntimeEnvironment.getApplication() as Application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val notifications = AndroidReturnNotifications(context)
        val emptyId = ""
        val expectedNotificationId = notifications.returnNotificationId(emptyId)
        assertEquals(0, expectedNotificationId)

        notifications.post(emptyId)
        val shadowManager = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertNotNull(shadowManager.getNotification(expectedNotificationId))

        notifications.cancel(emptyId)
        assertNull(shadowManager.getNotification(expectedNotificationId))
    }

    @Test
    fun workSchedulerWorkNameAndTagAreStableContracts() {
        assertEquals("fio-time-return-opportunity-v1", WorkManagerReturnScheduler.UNIQUE_WORK_NAME)
        assertEquals("fio-time-return", WorkManagerReturnScheduler.WORK_TAG)
    }

    @Test
    fun postDoesNotPostIfManagerNotificationsAreDisabledAtSystemLevel() {
        val app = RuntimeEnvironment.getApplication() as Application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val shadowManager = shadowOf(notificationManager)
        shadowManager.setNotificationsEnabled(false)

        val notifications = AndroidReturnNotifications(context)
        assertFalse("canPostNotifications must be false if system notifications are disabled", notifications.canPostNotifications())

        val returnId = "blocked-by-system-toggle"
        notifications.post(returnId)
        assertNull("Notification must not be posted when notifications are disabled at system level", shadowManager.getNotification(notifications.returnNotificationId(returnId)))
    }

    @Test
    fun multipleSequentialPostsWithDifferentReturnIdsOperateIndependently() {
        val app = RuntimeEnvironment.getApplication() as Application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val notifications = AndroidReturnNotifications(context)
        val shadowManager = shadowOf(context.getSystemService(NotificationManager::class.java))

        val id1 = "return-session-alpha"
        val id2 = "return-session-beta"
        val notifId1 = notifications.returnNotificationId(id1)
        val notifId2 = notifications.returnNotificationId(id2)

        // Ensure distinct IDs
        assertFalse(notifId1 == notifId2)

        // Post both
        notifications.post(id1)
        notifications.post(id2)

        assertNotNull(shadowManager.getNotification(notifId1))
        assertNotNull(shadowManager.getNotification(notifId2))

        // Cancel first only
        notifications.cancel(id1)
        assertNull("First notification must be removed", shadowManager.getNotification(notifId1))
        assertNotNull("Second notification must remain active", shadowManager.getNotification(notifId2))

        // Cancel second
        notifications.cancel(id2)
        assertNull("Second notification must also be removed", shadowManager.getNotification(notifId2))
    }

    @Test
    fun calculateScheduleDelayMillisExtremeFutureAndPastValues() {
        val now = Instant.parse("2026-09-28T12:00:00Z")

        // 1 millisecond ahead
        assertEquals(1L, calculateScheduleDelayMillis(now.plusMillis(1), now))

        // 1 millisecond behind (coerced to 0)
        assertEquals(0L, calculateScheduleDelayMillis(now.minusMillis(1), now))

        // 10 years in the future (3650 days)
        val tenYearsAhead = now.plusSeconds(86400L * 3650)
        assertEquals(86400L * 3650 * 1000, calculateScheduleDelayMillis(tenYearsAhead, now))

        // 10 years in the past (coerced to 0)
        val tenYearsPast = now.minusSeconds(86400L * 3650)
        assertEquals(0L, calculateScheduleDelayMillis(tenYearsPast, now))
    }

    @Test
    fun resolveWorkerResultExhaustiveRunAttemptBoundaries() {
        // Success always succeeds across all attempt levels
        listOf(0, 1, 2, 3, 4, 10, 100).forEach { attempts ->
            assertEquals(ListenableWorker.Result.success(), resolveWorkerResult(isSuccess = true, runAttemptCount = attempts))
        }

        // Failure retries for attempts < 3
        assertEquals(ListenableWorker.Result.retry(), resolveWorkerResult(isSuccess = false, runAttemptCount = -1))
        assertEquals(ListenableWorker.Result.retry(), resolveWorkerResult(isSuccess = false, runAttemptCount = 0))
        assertEquals(ListenableWorker.Result.retry(), resolveWorkerResult(isSuccess = false, runAttemptCount = 1))
        assertEquals(ListenableWorker.Result.retry(), resolveWorkerResult(isSuccess = false, runAttemptCount = 2))

        // Failure terminates permanently for attempts >= 3
        assertEquals(ListenableWorker.Result.failure(), resolveWorkerResult(isSuccess = false, runAttemptCount = 3))
        assertEquals(ListenableWorker.Result.failure(), resolveWorkerResult(isSuccess = false, runAttemptCount = 4))
        assertEquals(ListenableWorker.Result.failure(), resolveWorkerResult(isSuccess = false, runAttemptCount = 100))
    }

    @Test
    fun createChannelIsIdempotentAndRegistersSingleChannel() {
        val notifications = AndroidReturnNotifications(context)
        val notificationManager = context.getSystemService(NotificationManager::class.java)

        // Multiple channel creations
        notifications.createChannel()
        notifications.createChannel()
        notifications.createChannel()

        val channel = notificationManager.getNotificationChannel(AndroidReturnNotifications.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals("fio_returns_v1", channel.id)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
    }

    @Test
    fun buildReturnNotificationAttachesExplicitContentIntent() {
        val notifications = AndroidReturnNotifications(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_RETURN
            putExtra(MainActivity.EXTRA_RETURN_ID, "return-test-intent")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            123,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = notifications.buildReturnNotification(context, pendingIntent)
        assertNotNull("ContentIntent must be attached to the notification", notification.contentIntent)
        assertEquals(pendingIntent, notification.contentIntent)
    }

    @Test
    fun returnNotificationIdMathematicalGuaranteeForArbitraryHashes() {
        val notifications = AndroidReturnNotifications(context)

        // Verify mathematical guarantee that (hashCode and Int.MAX_VALUE) >= 0 and <= Int.MAX_VALUE
        fun computeExpected(hash: Int): Int = hash and Int.MAX_VALUE

        assertEquals(0, computeExpected(0))
        assertEquals(Int.MAX_VALUE, computeExpected(Int.MAX_VALUE))
        assertEquals(0, computeExpected(Int.MIN_VALUE))
        assertEquals(Int.MAX_VALUE, computeExpected(-1))
        assertEquals(Int.MAX_VALUE - 1, computeExpected(-2))

        // Verify across arbitrary string hashes
        val samples = listOf("a", "abc", "fio-2026", "retorno-noturno", "uma-lembrança-silenciosa")
        for (sample in samples) {
            val id = notifications.returnNotificationId(sample)
            assertTrue("ID must be >= 0", id >= 0)
            assertTrue("ID must be <= Int.MAX_VALUE", id <= Int.MAX_VALUE)
        }
    }

    @Test
    fun cancelNonExistentReturnIdIsSafeAndPreservesActiveNotifications() {
        val app = RuntimeEnvironment.getApplication() as Application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val notifications = AndroidReturnNotifications(context)
        val shadowManager = shadowOf(context.getSystemService(NotificationManager::class.java))

        // Post an active notification
        val activeId = "active-return-notification-123"
        notifications.post(activeId)
        val activeNotificationId = notifications.returnNotificationId(activeId)
        assertNotNull(shadowManager.getNotification(activeNotificationId))

        // Cancel an unrelated non-existent return ID
        notifications.cancel("never-posted-return-id-999")

        // Active notification must remain completely untouched
        assertNotNull("Active notification must remain active", shadowManager.getNotification(activeNotificationId))

        // Cancel active notification
        notifications.cancel(activeId)
        assertNull("Active notification must now be cancelled", shadowManager.getNotification(activeNotificationId))
    }

    @Test
    fun notificationCategoryAndVisibilityPreserveInvariants() {
        val notifications = AndroidReturnNotifications(context)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = notifications.buildReturnNotification(context, pendingIntent)

        // Invariant I-23: Category REMINDER (silent, discreet, no alarm sound)
        assertEquals(Notification.CATEGORY_REMINDER, notification.category)

        // Invariant I-01 / I-23: Visibility PRIVATE (concealed on lockscreen)
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)

        // Restrained title
        assertEquals("Algo seu voltou.", notification.extras.getString(Notification.EXTRA_TITLE))
    }
}

