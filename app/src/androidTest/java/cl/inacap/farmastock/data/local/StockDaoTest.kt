package cl.inacap.farmastock.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.inacap.farmastock.data.local.dao.ApplyResult
import cl.inacap.farmastock.data.local.entity.LotEntity
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.data.local.entity.ProductEntity
import cl.inacap.farmastock.data.local.entity.UserEntity
import cl.inacap.farmastock.domain.error.InsufficientStockException
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.Role
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

/** Verifica las reglas críticas del informe: stock nunca negativo e idempotencia por uuid (RNF-08). */
@RunWith(AndroidJUnit4::class)
class StockDaoTest {

    private lateinit var db: FarmaStockDatabase
    private var lotId = 0L

    @Before
    fun setUp() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FarmaStockDatabase::class.java).build()
        db.userDao().upsert(UserEntity(1, "Bodeguero", "b@x.cl", Role.BODEGUERO))
        val productId = db.productDao().insert(
            ProductEntity(
                sku = "SKU-1", barcode = "7800000000011", internalCode = null, name = "Aciclovir 200 mg",
                description = null, type = ProductType.BE, minStock = 5
            )
        )
        lotId = db.lotDao().insert(
            LotEntity(productId = productId, lotNumber = "L-001", expiryDate = LocalDate.of(2027, 6, 30), unitPrice = 1500, stock = 0)
        )
    }

    @After
    fun tearDown() = db.close()

    private fun movement(uuid: String, type: MovementType, qty: Int) = MovementEntity(
        clientUuid = uuid, lotId = lotId, type = type,
        reason = if (type == MovementType.ENTRADA) MovementReason.RECEPCION_PROVEEDOR else MovementReason.VENTA_LIBRE,
        quantity = qty, timestamp = Instant.now(), registeredById = 1
    )

    private suspend fun stock() = db.stockDao().currentStock(lotId)

    @Test
    fun entradaSumaYSalidaRestaStock() = runTest {
        db.stockDao().applyMovement(movement("u1", MovementType.ENTRADA, 10))
        db.stockDao().applyMovement(movement("u2", MovementType.SALIDA, 4))
        assertEquals(6, stock())
    }

    @Test
    fun salidaMayorAlStockSeRechazaYNoDejaRastro() = runTest {
        db.stockDao().applyMovement(movement("u1", MovementType.ENTRADA, 3))

        assertThrows(InsufficientStockException::class.java) {
            kotlinx.coroutines.runBlocking { db.stockDao().applyMovement(movement("u2", MovementType.SALIDA, 5)) }
        }

        assertEquals(3, stock()) // el stock no cambió
        assertEquals(1, db.movementDao().getPending(10).size) // el movimiento rechazado se revirtió
    }

    @Test
    fun mismoUuidNoSeAplicaDosVeces() = runTest {
        assertEquals(ApplyResult.APPLIED, db.stockDao().applyMovement(movement("dup", MovementType.ENTRADA, 10)))
        assertEquals(ApplyResult.DUPLICATE, db.stockDao().applyMovement(movement("dup", MovementType.ENTRADA, 10)))
        assertEquals(10, stock())
    }
}
