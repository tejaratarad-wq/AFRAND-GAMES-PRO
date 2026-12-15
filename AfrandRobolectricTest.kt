package ir.afrandsazeh.games

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ir.afrandsazeh.games.core.common.GameType
import ir.afrandsazeh.games.core.database.AfrandDatabase
import ir.afrandsazeh.games.core.database.GameRepository
import ir.afrandsazeh.games.core.datastore.PreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AfrandRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun roomPersistence_savesProgressDailyAndSessions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AfrandDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = PreferencesRepository(context)
        val repo = GameRepository(db.gameDao(), prefs)

        repo.saveSession(GameType.SUDOKU, 1, false, 42, "{\"dummy\":1}")
        val restored = repo.loadSession(GameType.SUDOKU, 1, false)
        assertNotNull(restored)
        assertEquals(42, restored?.elapsedSeconds)

        val result = repo.recordCompletion(GameType.SUDOKU, 1, false, 350, 42)
        assertTrue(result.isNewBest)
        assertEquals(2, result.nextLevel)
        assertNull(repo.loadSession(GameType.SUDOKU, 1, false))

        val progress = repo.getProgress(GameType.SUDOKU)
        assertEquals(350, progress.bestScore)
        assertEquals(1, progress.completedLevels)

        repo.recordCompletion(GameType.QUEENS, 1, true, 300, 30)
        val dailyMap = repo.observeTodayDailyMap().first()
        assertEquals(true, dailyMap[GameType.QUEENS])

        repo.resetAllData()
        assertEquals(0, repo.getProgress(GameType.SUDOKU).bestScore)
        db.close()
    }

    @Test
    fun homeScreen_displaysAllGames_switchesLanguageAndNavigates() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("AFRAND GAMES").assertIsDisplayed()
        composeRule.onNodeWithTag("home_grid").performScrollToNode(hasTestTag("game_card_wend"))
        composeRule.onNodeWithTag("game_card_wend").assertIsDisplayed()
        composeRule.onNodeWithTag("home_grid").performScrollToNode(hasTestTag("game_card_patches"))
        composeRule.onNodeWithTag("game_card_patches").assertIsDisplayed()
        composeRule.onNodeWithTag("home_language_toggle").performClick()
        composeRule.waitForIdle()

        // Navigate to Settings and back
        composeRule.onNodeWithTag("home_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lang_en").performClick()
        composeRule.onNodeWithTag("settings_back_button").performClick()
        composeRule.waitForIdle()

        // Launch Queens game and verify board loads
        composeRule.onNodeWithTag("home_grid").performScrollToNode(hasTestTag("game_card_queens"))
        composeRule.onNodeWithTag("play_button_queens").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("queens_cell_0_0").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("queens_cell_0_0").assertIsDisplayed()
    }
}
