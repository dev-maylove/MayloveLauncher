package com.maylove.launcher.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationOpenPolicyTest {
    @Test fun doesNotDismissWhenNotificationHasNoDestination() {
        assertFalse(canDismissAfterOpen(contentIntentExists = false, openSucceeded = false))
    }

    @Test fun doesNotDismissWhenDestinationFailsToOpen() {
        assertFalse(canDismissAfterOpen(contentIntentExists = true, openSucceeded = false))
    }

    @Test fun dismissesOnlyAfterDestinationOpensSuccessfully() {
        assertTrue(canDismissAfterOpen(contentIntentExists = true, openSucceeded = true))
    }
}
