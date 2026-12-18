package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun appNameAndOnboardingTourAndNavigationFlowWorkCorrectly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Dompetku", context.getString(R.string.app_name))

    // Wait for initial DataStore check to display Welcome card
    composeTestRule.waitUntil(timeoutMillis = 8_000) {
      composeTestRule.mainClock.advanceTimeByFrame()
      try {
        composeTestRule.onNodeWithTag("tour_welcome_card").assertIsDisplayed()
        true
      } catch (_: Throwable) {
        false
      }
    }
    composeTestRule.onNodeWithText("Selamat datang di Dompetku!").assertIsDisplayed()

    // Start tour -> Step 1 (Tombol +) -> Step 2 (Saldo) -> Step 5 (Utang-Piutang auto nav)
    composeTestRule.onNodeWithTag("btn_tour_start").performClick()
    composeTestRule.onNodeWithText("Langkah 1 dari 9").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_tour_next").performClick()
    composeTestRule.onNodeWithText("Langkah 2 dari 9").assertIsDisplayed()

    // Skip rest of tour to reach HomeScreen cleanly
    composeTestRule.onNodeWithTag("btn_tour_skip").performClick()
    composeTestRule.onNodeWithText("Money Diary").assertIsDisplayed()

    // Navigate to Utang & Piutang, Tagihan, Patungan, Kurs & Emas
    composeTestRule.onNodeWithTag("shortcut_debts_Utang").performClick()
    composeTestRule.onNodeWithText("Utang & Piutang").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_home").performClick()
    composeTestRule.onNodeWithTag("shortcut_kurs_Kurs & Emas").performClick()
    composeTestRule.onNodeWithText("Kurs & Emas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tab_kurs_1").performClick()
    composeTestRule.onNodeWithTag("tab_kurs_0").performClick()
  }
}
