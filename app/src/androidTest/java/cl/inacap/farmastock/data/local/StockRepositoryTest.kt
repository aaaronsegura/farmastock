package cl.inacap.farmastock.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.inacap.farmastock.data.local.entity.LotEntity
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.data.local.entity.ProductEntity
import cl.inacap.farmastock.data.local.entity.UserEntity
import cl.inacap.farmastock.data.repository.StockRepositoryImpl
import cl.inacap.farmastock.domain.model.Allocation
import cl.inacap.farmastock.domain.model.ExitError
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.RegisterExitResult
import cl.inacap.farmastock.domain.model.Role
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

/** Salidas en varios lotes: todo o nada, historial con nombres y búsqueda por número de lote. */
@RunWith(AndroidJUnit4::class)
class StockRepositoryTest {

    private lateinit var db: FarmaStockDatabase
    private lateinit var repo: StockRepositoryImpl
    private var productId = 0L
    private var lotA = 0L
    private var lotB = 0L

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), FarmaStockDatabase::class.java).build()
        repo = StockRepositoryImpl(db, db.lotDao(), db.productDao(), db.movementDao(), db.stockDao())
        db.userDao().upsert(UserEntity(1, "Bodeguero Demo", "b@x.cl", Role.BODEGUERO))
        db.userDao().upsert(UserEntity(2, "Químico Demo", "q@x.cl", Role.QUIMICO_FARMACEUTICO))
        productId = db.productDao().insert(
            ProductEntity(sku = "S", barcode = "7800000000011", internalCode = null, name = "Aciclovir", description = null, type = ProductType.BE, minStock = 10)
        )
        lotA = db.lotDao().insert(LotEntity(productId = productId, lotNumber = "LA", expiryDate = LocalDate.of(2027, 1, 31), unitPrice = 100, stock = 0))
        lotB = db.lotDao().insert(LotEntity(productId = productId, lotNumber = "LB", expiryDate = LocalDate.of(2027, 8, 31), unitPrice = 100, stock = 0))
        // Deja 6 en A y 20 en B usando entradas reales
        listOf(lotA to 6, lotB to 20).forEachIndexed { i, (lot, qty) ->
            db.stockDao().applyMovement(
                MovementEntity(
                    clientUuid = "seed-$i", lotId = lot, type = MovementType.ENTRADA, reason = MovementReason.RECEPCION_PROVEEDOR,
                    quantity = qty, timestamp = Instant.now(), registeredById = 1
                )
            )
        }
    }

    @After
    fun tearDown() = db.close()

    private suspend fun stock(lot: Long) = db.stockDao().currentStock(lot)

    private suspend fun exit(vararg allocations: Allocation) = repo.registerExit(
        productId, allocations.toList(), MovementReason.RECETA_SIMPLE, registeredById = 1, withdrawnById = 2, notes = null
    )

    @Test
    fun salidaEnDosLotesDescuentaAmbos_yAvisaStockMinimo() = runBlocking {
        val result = exit(Allocation(lotA, "LA", 6), Allocation(lotB, "LB", 10)) as RegisterExitResult.Success
        assertEquals(0, stock(lotA))
        assertEquals(10, stock(lotB))
        assertEquals(2, result.movementCount)
        assertEquals(10, result.remainingStock)
        assertTrue(result.belowMinimum) // quedan 10 y el mínimo es 10
    }

    @Test
    fun siUnLoteNoAlcanzaNoSeDescuentaNada() = runBlocking {
        val result = exit(Allocation(lotB, "LB", 5), Allocation(lotA, "LA", 99))
        assertEquals(RegisterExitResult.Failure(ExitError.INSUFFICIENT_STOCK, 6), result)
        assertEquals(6, stock(lotA))
        assertEquals(20, stock(lotB)) // la primera línea se revirtió
    }

    @Test
    fun elHistorialMuestraQuienRegistraYQuienRetira() = runBlocking {
        exit(Allocation(lotB, "LB", 4))
        val history = repo.observeLotHistory(lotB).first()
        val salida = history.first { it.movement.type == MovementType.SALIDA }
        assertEquals("Bodeguero Demo", salida.registeredByName)
        assertEquals("Químico Demo", salida.withdrawnByName)
        assertEquals(2, history.size) // la entrada y la salida
    }

    @Test
    fun buscaLotesPorNumeroParcial() = runBlocking {
        assertEquals(listOf("LA", "LB"), repo.searchLots("L").first().map { it.lot.lotNumber }.sorted())
        assertEquals(listOf("LB"), repo.searchLots("LB").first().map { it.lot.lotNumber })
        assertTrue(repo.searchLots("").first().isEmpty())
    }
}
