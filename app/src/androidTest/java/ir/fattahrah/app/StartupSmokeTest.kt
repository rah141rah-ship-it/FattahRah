package ir.fattahrah.app

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StartupSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appRemainsOpenDuringInitialDataSetup() {
        composeRule.onNodeWithText("مرجع جامع قوانین و مقررات راه، راهداری و حمل‌ونقل جاده‌ای ایران و سایر قوانین و مقررات مرتبط")
            .assertExists()

        // Keep the process alive while the first-launch database setup and PDF import run.
        Thread.sleep(90_000)

        composeRule.onNodeWithText("فتاح‌راه").assertExists()
    }
}
