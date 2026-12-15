package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.OptiVisionDatabase
import com.example.data.repository.JobDraft
import com.example.data.repository.OptiVisionRepository
import com.example.models.DailyCountInput
import com.example.models.FrameCategory
import com.example.models.LensIndication
import com.example.ui.OptiVisionAppRoot
import com.example.ui.theme.OptiVisionTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OptiVisionUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: OptiVisionDatabase
    private lateinit var repository: OptiVisionRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, OptiVisionDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = OptiVisionRepository(database)
        runBlocking {
            repository.initializeAppData()
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `dashboard metrics exclude trashed jobs and daily count adjusts stock accurately`() = runBlocking {
        val now = System.currentTimeMillis()
        repository.updateExchangeRate(BigDecimal("300.00"), now)
        repository.addStock(FrameCategory.HOMBRE_METAL, 10, "Inicio", now)

        val activeJobId = repository.createJob(
            JobDraft(
                clientName = "Roberto",
                clientPhone = "55512312",
                entryDateMillis = now,
                workshopDateMillis = now,
                frameCategory = FrameCategory.HOMBRE_METAL,
                indication = LensIndication.LEJOS,
                otherIndicationText = "",
                frameCost = BigDecimal("1000.00"),
                lensCost = BigDecimal("1000.00"),
                cuttingAndMountingCost = BigDecimal("400.00"),
                amountPaid = BigDecimal("3000.00"),
            ),
            nowMillis = now,
        )

        val trashedJobId = repository.createJob(
            JobDraft(
                clientName = "Sofia",
                clientPhone = "55598765",
                entryDateMillis = now,
                workshopDateMillis = now,
                frameCategory = FrameCategory.HOMBRE_METAL,
                indication = LensIndication.CERCA,
                otherIndicationText = "",
                frameCost = BigDecimal("500.00"),
                lensCost = BigDecimal("500.00"),
                cuttingAndMountingCost = BigDecimal("200.00"),
                amountPaid = BigDecimal("5400.00"),
            ),
            nowMillis = now,
        )
        repository.markJobAsDelivered(trashedJobId, now)

        val metrics = repository.observeDashboardMetrics { now }.first()
        // Active job profit: 5400 - 2400 = 3000. Trashed job is excluded from monthly profit.
        assertEquals(BigDecimal("3000.00"), metrics.monthlyProfit)
        assertEquals(1, metrics.pendingJobsCount)
        assertEquals(BigDecimal("2400.00"), metrics.totalPendingDebt)
        assertEquals(6, metrics.lowStockCategoriesCount)

        // Daily count adjustment: system has 8 units of HOMBRE_METAL, physical count is 5
        val adjustments = repository.applyDailyCount(
            listOf(DailyCountInput(FrameCategory.HOMBRE_METAL, systemStock = 8, countedStock = 5)),
            nowMillis = now,
        )
        assertEquals(1, adjustments)
        val newStock = repository.categoryStocksFlow.first()
            .first { it.category == FrameCategory.HOMBRE_METAL }.stock
        assertEquals(5, newStock)
        assertEquals(activeJobId, repository.allJobsFlow.first().first { it.trashedAtMillis == null }.id)
    }

    @Test
    fun `home screen allows setting initial exchange rate and navigating across all 4 tabs`() {
        composeTestRule.setContent {
            OptiVisionTheme {
                OptiVisionAppRoot(repository = repository)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("initial_rate_input").performTextInput("325.00")
        composeTestRule.onNodeWithTag("save_initial_rate_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("1 USD = 325.00 CUP").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("1 USD = 325.00 CUP").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_jobs").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("jobs_search_input").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_inventory").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inventory_add_stock_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_exchange_rate_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_export_backup_button"))
        composeTestRule.onNodeWithTag("settings_export_backup_button").assertIsDisplayed()
    }
}
