package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.OptiVisionDatabase
import com.example.data.repository.JobDraft
import com.example.data.repository.OptiVisionRepository
import com.example.models.FrameCategory
import com.example.models.JobStatus
import com.example.models.LensIndication
import com.example.utils.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OptiVisionRepositoryTest {

    private lateinit var context: Context
    private lateinit var database: OptiVisionDatabase
    private lateinit var repository: OptiVisionRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, OptiVisionDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = OptiVisionRepository(database)
        runBlocking {
            repository.initializeAppData(nowMillis = 1_700_000_000_000L)
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `initial exchange rate is null and must be configured manually`() = runBlocking {
        val settings = repository.settingsFlow.first()
        assertNull(settings.exchangeRate)
        assertEquals(BigDecimal("18.00"), settings.metalBasePriceUsd)
        assertEquals(BigDecimal("17.00"), settings.plasticBasePriceUsd)
        assertEquals(50, settings.lowStockThreshold)
    }

    @Test
    fun `1 and 3 - add stock increases inventory and creating job deducts exactly one frame`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("300.00"))
        repository.addStock(FrameCategory.HOMBRE_METAL, 5, "Compra inicial")

        val stockBefore = repository.categoryStocksFlow.first()
            .first { it.category == FrameCategory.HOMBRE_METAL }.stock
        assertEquals(5, stockBefore)

        val jobId = repository.createJob(
            JobDraft(
                clientName = "Carlos Pérez",
                clientPhone = "55512345",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.HOMBRE_METAL,
                indication = LensIndication.LEJOS,
                otherIndicationText = "",
                frameCost = BigDecimal("1000.00"),
                lensCost = BigDecimal("800.00"),
                cuttingAndMountingCost = BigDecimal("200.00"),
                amountPaid = BigDecimal("2000.00"),
            )
        )

        val stockAfter = repository.categoryStocksFlow.first()
            .first { it.category == FrameCategory.HOMBRE_METAL }.stock
        assertEquals(4, stockAfter)

        val job = repository.getJobById(jobId)!!
        // 18.00 USD * 300.00 CUP = 5400.00 CUP
        assertEquals(BigDecimal("5400.00"), job.salePrice)
        assertEquals(BigDecimal("2000.00"), job.investment)
        assertEquals(BigDecimal("3400.00"), job.profit)
        assertEquals(BigDecimal("3400.00"), job.pendingDebt)
    }

    @Test
    fun `2 - cannot sell a frame without stock`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("300.00"))

        try {
            repository.createJob(
                JobDraft(
                    clientName = "Sin Stock",
                    clientPhone = "55500000",
                    entryDateMillis = 1_700_000_000_000L,
                    workshopDateMillis = 1_700_000_000_000L,
                    frameCategory = FrameCategory.MUJER_PASTA,
                    indication = LensIndication.CERCA,
                    otherIndicationText = "",
                    frameCost = BigDecimal.ZERO,
                    lensCost = BigDecimal.ZERO,
                    cuttingAndMountingCost = BigDecimal.ZERO,
                    amountPaid = BigDecimal.ZERO,
                )
            )
            fail("Expected exception when stock is zero")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("No hay stock"))
        }

        assertEquals(0, repository.allJobsFlow.first().size)
    }

    @Test
    fun `4 - changing exchange rate does not alter previous jobs`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("300.00"))
        repository.addStock(FrameCategory.MUJER_PASTA, 10, null)

        val jobId = repository.createJob(
            JobDraft(
                clientName = "Ana Gómez",
                clientPhone = "55567890",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.MUJER_PASTA,
                indication = LensIndication.BIFOCAL,
                otherIndicationText = "",
                frameCost = BigDecimal("1000.00"),
                lensCost = BigDecimal("500.00"),
                cuttingAndMountingCost = BigDecimal("100.00"),
                amountPaid = BigDecimal("5100.00"),
            )
        )

        repository.updateExchangeRate(BigDecimal("400.00"))
        val historicalJob = repository.getJobById(jobId)!!
        assertEquals(BigDecimal("300.00"), historicalJob.appliedExchangeRate)
        assertEquals(BigDecimal("5100.00"), historicalJob.salePrice)
        assertEquals(2, repository.exchangeRateHistoryFlow.first().size)
    }

    @Test
    fun `5 - editing a job does not duplicate inventory movements and category change compensates properly`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("300.00"))
        repository.addStock(FrameCategory.HOMBRE_PASTA, 5, null)
        repository.addStock(FrameCategory.NINO_METAL, 3, null)

        val jobId = repository.createJob(
            JobDraft(
                clientName = "Luis",
                clientPhone = "55511111",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.HOMBRE_PASTA,
                indication = LensIndication.PERMANENTE,
                otherIndicationText = "",
                frameCost = BigDecimal("500.00"),
                lensCost = BigDecimal("500.00"),
                cuttingAndMountingCost = BigDecimal("200.00"),
                amountPaid = BigDecimal("1000.00"),
            )
        )
        val movementsCountAfterCreate = repository.inventoryMovementsFlow.first().size

        // Edit without changing category
        repository.updatePendingJob(
            jobId,
            JobDraft(
                clientName = "Luis Modificado",
                clientPhone = "55522222",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.HOMBRE_PASTA,
                indication = LensIndication.OTROS,
                otherIndicationText = "Filtro azul",
                frameCost = BigDecimal("500.00"),
                lensCost = BigDecimal("500.00"),
                cuttingAndMountingCost = BigDecimal("200.00"),
                amountPaid = BigDecimal("2000.00"),
            )
        )
        assertEquals(movementsCountAfterCreate, repository.inventoryMovementsFlow.first().size)
        assertEquals(4, repository.categoryStocksFlow.first().first { it.category == FrameCategory.HOMBRE_PASTA }.stock)

        // Edit changing category to NINO_METAL
        repository.updatePendingJob(
            jobId,
            JobDraft(
                clientName = "Luis Modificado",
                clientPhone = "55522222",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.NINO_METAL,
                indication = LensIndication.OTROS,
                otherIndicationText = "Filtro azul",
                frameCost = BigDecimal("500.00"),
                lensCost = BigDecimal("500.00"),
                cuttingAndMountingCost = BigDecimal("200.00"),
                amountPaid = BigDecimal("2000.00"),
            )
        )

        val stocks = repository.categoryStocksFlow.first().associateBy { it.category }
        assertEquals(5, stocks[FrameCategory.HOMBRE_PASTA]!!.stock)
        assertEquals(2, stocks[FrameCategory.NINO_METAL]!!.stock)
        // Recalculated with job's original rate (300) and Metal base price (18 USD) = 5400 CUP
        assertEquals(BigDecimal("5400.00"), repository.getJobById(jobId)!!.salePrice)
    }

    @Test
    fun `6 and 7 - delivering and restoring job does not deduct inventory again`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("300.00"))
        repository.addStock(FrameCategory.MUJER_METAL, 4, null)

        val jobId = repository.createJob(
            JobDraft(
                clientName = "María",
                clientPhone = "55533333",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.MUJER_METAL,
                indication = LensIndication.PROGRESIVO,
                otherIndicationText = "",
                frameCost = BigDecimal("1000.00"),
                lensCost = BigDecimal("1000.00"),
                cuttingAndMountingCost = BigDecimal("300.00"),
                amountPaid = BigDecimal("5400.00"),
            )
        )
        assertEquals(3, repository.categoryStocksFlow.first().first { it.category == FrameCategory.MUJER_METAL }.stock)
        val movementsBeforeDelivery = repository.inventoryMovementsFlow.first().size

        repository.markJobAsDelivered(jobId, nowMillis = 1_700_100_000_000L)
        val delivered = repository.getJobById(jobId)!!
        assertEquals(JobStatus.ENTREGADO, delivered.status)
        assertNotNull(delivered.trashedAtMillis)
        assertEquals(3, repository.categoryStocksFlow.first().first { it.category == FrameCategory.MUJER_METAL }.stock)
        assertEquals(movementsBeforeDelivery, repository.inventoryMovementsFlow.first().size)

        repository.restoreJobFromTrash(jobId)
        val restored = repository.getJobById(jobId)!!
        assertEquals(JobStatus.PENDIENTE, restored.status)
        assertNull(restored.trashedAtMillis)
        assertNull(restored.deliveryDateMillis)
        assertEquals(3, repository.categoryStocksFlow.first().first { it.category == FrameCategory.MUJER_METAL }.stock)
        assertEquals(movementsBeforeDelivery, repository.inventoryMovementsFlow.first().size)
    }

    @Test
    fun `8 - deleting pending job returns one unit to inventory`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("300.00"))
        repository.addStock(FrameCategory.NINO_PASTA, 2, null)

        val jobId = repository.createJob(
            JobDraft(
                clientName = "Pedro",
                clientPhone = "55544444",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.NINO_PASTA,
                indication = LensIndication.LEJOS,
                otherIndicationText = "",
                frameCost = BigDecimal.ZERO,
                lensCost = BigDecimal.ZERO,
                cuttingAndMountingCost = BigDecimal.ZERO,
                amountPaid = BigDecimal.ZERO,
            )
        )
        assertEquals(1, repository.categoryStocksFlow.first().first { it.category == FrameCategory.NINO_PASTA }.stock)

        repository.deletePendingJob(jobId)
        assertNull(repository.getJobById(jobId))
        assertEquals(2, repository.categoryStocksFlow.first().first { it.category == FrameCategory.NINO_PASTA }.stock)
    }

    @Test
    fun `9 - trash auto-purges jobs older than 30 days without changing inventory`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("300.00"))
        repository.addStock(FrameCategory.HOMBRE_METAL, 10, null)

        val t0 = 1_700_000_000_000L
        val oldJobId = repository.createJob(
            JobDraft(
                clientName = "Antiguo",
                clientPhone = "55599999",
                entryDateMillis = t0,
                workshopDateMillis = t0,
                frameCategory = FrameCategory.HOMBRE_METAL,
                indication = LensIndication.CERCA,
                otherIndicationText = "",
                frameCost = BigDecimal("500.00"),
                lensCost = BigDecimal("500.00"),
                cuttingAndMountingCost = BigDecimal("100.00"),
                amountPaid = BigDecimal("5400.00"),
            ),
            nowMillis = t0,
        )
        repository.markJobAsDelivered(oldJobId, nowMillis = t0)

        val recentJobId = repository.createJob(
            JobDraft(
                clientName = "Reciente",
                clientPhone = "55588888",
                entryDateMillis = t0,
                workshopDateMillis = t0,
                frameCategory = FrameCategory.HOMBRE_METAL,
                indication = LensIndication.LEJOS,
                otherIndicationText = "",
                frameCost = BigDecimal("500.00"),
                lensCost = BigDecimal("500.00"),
                cuttingAndMountingCost = BigDecimal("100.00"),
                amountPaid = BigDecimal("5400.00"),
            ),
            nowMillis = t0,
        )
        val recentTrashTime = t0 + 10L * 24L * 60L * 60L * 1000L
        repository.markJobAsDelivered(recentJobId, nowMillis = recentTrashTime)

        val checkTime = t0 + DateUtils.THIRTY_DAYS_MILLIS + 60_000L
        val purgedCount = repository.purgeExpiredTrash(nowMillis = checkTime)
        assertEquals(1, purgedCount)
        assertNull(repository.getJobById(oldJobId))
        assertNotNull(repository.getJobById(recentJobId))
        // Inventory remains 8 (10 - 2 sold) even after purge
        assertEquals(8, repository.categoryStocksFlow.first().first { it.category == FrameCategory.HOMBRE_METAL }.stock)
    }

    @Test
    fun `10 - export and import JSON restores all data and invalid JSON keeps current data intact`() = runBlocking {
        repository.updateExchangeRate(BigDecimal("350.00"))
        repository.updateBasePrices(BigDecimal("20.00"), BigDecimal("18.50"))
        repository.addStock(FrameCategory.HOMBRE_PASTA, 60, "Lote A")
        val jobId = repository.createJob(
            JobDraft(
                clientName = "Elena",
                clientPhone = "55577777",
                entryDateMillis = 1_700_000_000_000L,
                workshopDateMillis = 1_700_000_000_000L,
                frameCategory = FrameCategory.HOMBRE_PASTA,
                indication = LensIndication.LEJOS,
                otherIndicationText = "",
                frameCost = BigDecimal("1200.00"),
                lensCost = BigDecimal("800.00"),
                cuttingAndMountingCost = BigDecimal("300.00"),
                amountPaid = BigDecimal("3000.00"),
            )
        )

        val exportedJson = repository.exportBackupJson()

        // Mutate database after export
        repository.updateExchangeRate(BigDecimal("500.00"))
        repository.deletePendingJob(jobId)
        assertNull(repository.getJobById(jobId))

        // Invalid import must fail and leave current DB intact
        try {
            repository.importBackupJson("{ invalid json }")
            fail("Expected invalid JSON import to throw")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
        assertEquals(BigDecimal("500.00"), repository.settingsFlow.first().exchangeRate)

        // Valid import restores exact exported state
        repository.importBackupJson(exportedJson)
        val restoredSettings = repository.settingsFlow.first()
        assertEquals(BigDecimal("350.00"), restoredSettings.exchangeRate)
        assertEquals(BigDecimal("20.00"), restoredSettings.metalBasePriceUsd)
        assertEquals(BigDecimal("18.50"), restoredSettings.plasticBasePriceUsd)
        assertNotNull(repository.getJobById(jobId))
        assertEquals(59, repository.categoryStocksFlow.first().first { it.category == FrameCategory.HOMBRE_PASTA }.stock)
    }

    @Test
    fun `11 - file-backed SQLite database persists data across close and reopen`() = runBlocking {
        val dbName = "test_persistent_optivision.db"
        context.deleteDatabase(dbName)

        val db1 = Room.databaseBuilder(context, OptiVisionDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo1 = OptiVisionRepository(db1)
        repo1.initializeAppData()
        repo1.updateExchangeRate(BigDecimal("315.00"))
        repo1.addStock(FrameCategory.MUJER_METAL, 12, "Stock persistente")
        db1.close()

        val db2 = Room.databaseBuilder(context, OptiVisionDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo2 = OptiVisionRepository(db2)
        val settings = repo2.settingsFlow.first()
        val stock = repo2.categoryStocksFlow.first().first { it.category == FrameCategory.MUJER_METAL }.stock
        db2.close()
        context.deleteDatabase(dbName)

        assertEquals(BigDecimal("315.00"), settings.exchangeRate)
        assertEquals(12, stock)
    }
}
