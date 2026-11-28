package com.meloflow.app.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.meloflow.app.MainActivity
import com.meloflow.app.R
import com.meloflow.app.domain.model.UserPreferences
import com.meloflow.app.domain.repository.PreferencesRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Needs a device/emulator. Uses the real (demo) data layer; preferences are reset per test. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()

    @Inject lateinit var preferences: PreferencesRepository
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun str(id: Int) = context.getString(id)

    @Before fun setUp() = hilt.inject()
    @After fun tearDown() { scenario?.close() }

    private fun launch() { scenario = ActivityScenario.launch(MainActivity::class.java) }

    @Test
    fun bottomNavigation_reachesEveryTab() {
        runBlocking { preferences.save(UserPreferences(onboardingCompleted = true)) }
        launch()

        compose.onNodeWithText(str(R.string.nav_search)).performClick()
        compose.onNodeWithText(str(R.string.search_hint)).assertIsDisplayed()

        compose.onNodeWithText(str(R.string.nav_discover)).performClick()
        compose.onNodeWithText(str(R.string.discover_hint)).assertIsDisplayed()

        compose.onNodeWithText(str(R.string.nav_library)).performClick()
        compose.onNodeWithText(str(R.string.library_tab_favorites)).assertIsDisplayed()

        compose.onNodeWithText(str(R.string.nav_settings)).performClick()
        compose.onNodeWithText(str(R.string.settings_clear_watch)).assertIsDisplayed()
    }

    @Test
    fun firstLaunch_showsOnboarding_thenHome_andNeverAgain() {
        runBlocking { preferences.clear() }
        launch()

        compose.onNodeWithText(str(R.string.onb_step1_title)).assertIsDisplayed()
        repeat(4) { compose.onNodeWithText(str(R.string.onb_skip)).performClick() }
        compose.onNodeWithText(str(R.string.onb_start)).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(str(R.string.nav_search)).fetchSemanticsNodes().isNotEmpty()
        }

        scenario?.close()
        launch() // second launch must go straight to the app
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(str(R.string.nav_search)).fetchSemanticsNodes().isNotEmpty()
        }
        assert(compose.onAllNodesWithText(str(R.string.onb_step1_title)).fetchSemanticsNodes().isEmpty())
    }
}
