package com.maylove.launcher.launcher

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.doubleClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maylove.launcher.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on an Android device/emulator; validates Home -> Flower Drawer -> Back navigation. */
@RunWith(AndroidJUnit4::class)
class LauncherUiSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun acceptTermsIfShown() {
        val agreeId = compose.onNodeWithText("Setuju & Lanjutkan", useUnmergedTree = true)
        val agreeEn = compose.onNodeWithText("Agree & Continue", useUnmergedTree = true)
        val agree = if (runCatching { agreeId.assertExists() }.isSuccess) agreeId else agreeEn
        if (runCatching { agree.assertExists() }.isSuccess) {
            // The first-run dialog has one toggleable control: the terms checkbox.
            compose.onNode(isToggleable(), useUnmergedTree = true).performClick()
            agree.performClick()
        }
    }

    @Test fun homeOpensFlowerDrawerAndBackReturnsHome() {
        acceptTermsIfShown()
        val drawerButton = compose.onNodeWithContentDescription("Buka semua aplikasi")
        drawerButton.assertExists()
        drawerButton.performClick()
        compose.onNodeWithContentDescription(com.maylove.launcher.ui.localizedUiText("Cari aplikasi")).assertExists()
        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Buka semua aplikasi").assertExists()
    }

    @Test fun homeDoubleTapGestureOpensFlowerDrawer() {
        acceptTermsIfShown()
        compose.onNodeWithTag("home-gesture-surface")
            .performTouchInput { doubleClick(center) }
        compose.onNodeWithContentDescription(com.maylove.launcher.ui.localizedUiText("Cari aplikasi")).assertExists()
    }

    @Test fun homeSwipeDownOpensSettings() {
        acceptTermsIfShown()
        compose.onNodeWithTag("home-gesture-surface")
            .performTouchInput {
                // Swipe down from center
                down(center)
                moveTo(center.copy(y = center.y + 300f))
                up()
            }
        compose.waitForIdle()
        // Settings hub should expose Productivity or Themes label in either language.
        val id = compose.onNodeWithText("Produktivitas", useUnmergedTree = true)
        val en = compose.onNodeWithText("Productivity", useUnmergedTree = true)
        val ok = runCatching { id.assertExists() }.isSuccess || runCatching { en.assertExists() }.isSuccess
        assert(ok)
    }
}
