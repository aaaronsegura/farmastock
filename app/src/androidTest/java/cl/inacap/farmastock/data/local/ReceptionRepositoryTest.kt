package cl.inacap.farmastock.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.inacap.farmastock.data.local.entity.ProductEntity
import cl.inacap.farmastock.data.local.entity.UserEntity
import cl.inacap.farmastock.data.repository.ReceptionRepositoryImpl
import cl.inacap.farmastock.domain.model.NewReception
import cl.inacap.farmastock.domain.model.NewReceptionLine
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.ReceptionError
import cl.inacap.farmastock.domain.model.RegisterReceptionResult
import cl.inacap.farmastock.domain.model.Role
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** La recepción es "todo o nada" y respeta lote único por producto. */
@RunWith(AndroidJUnit4::class)
class ReceptionRepositoryTest {

    private lateinit var db: FarmaStockDatabase
    private lateinit var repo: ReceptionRepositoryImpl
    private var productA = 0L
    private var providerId = 0L
    private val expiry = LocalDate.of(2027, 12, 31)

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), FarmaStockDatabase::class.java).build()
        repo = ReceptionRepositoryImpl(db, db.providerDao(), db.receptionDao(), db.productDao(), db.lotDao(), db.stockDao())
        db.userDao().upsert(UserEntity(1, "Bodeguero", "b@x.cl", Role.BODEGUERO))
        productA = db.productDao().insert(ProductEntity(sku = "A", barcode = "7800000000011", internalCode = null, name = "A", description = null, type = ProductType.BE, minStock = 1))
        repo.ensureDefaultProviders()
        providerId = repo.observeProviders().first().first().id
    }

    @After
    fun tearDown() = db.close()

    private fun line(productId: Long, lot: String, qty: Int, exp: LocalDate = expiry) =
        NewReceptionLine(productId, lot, exp, qty, 1000)

    private suspend fun stockOf(lot: String) = db.lotDao().findByProductAndNumber(productA, lot)?.stock

    @Test
    fun siembraLosCuatroProveedoresSinDuplicar() = runBlocking {
        repo.ensureDefaultProviders()
        assertEquals(listOf("CENABAST", "MEDIVEN", "PROVEFARMA", "ÑUÑOA"), repo.observeProviders().first().map { it.name }.sorted())
    }

    @Test
    fun recepcionValidaCreaLoteYSumaStock_yUnSegundoIngresoDelMismoLoteAcumula() = runBlocking {
        val first = repo.register(NewReception(providerId, "GD-1", listOf(line(productA, "L1", 10))), 1)
        assertTrue(first is RegisterReceptionResult.Success)
        repo.register(NewReception(providerId, null, listOf(line(productA, "L1", 5))), 1)
        assertEquals(15, stockOf("L1"))
    }

    @Test
    fun siUnaLineaFallaNoQuedaNingunCambio() = runBlocking {
        val result = repo.register(
            NewReception(providerId, null, listOf(line(productA, "L1", 10), line(productId = 9999, lot = "X", qty = 1))),
            1
        )
        assertEquals(RegisterReceptionResult.Failure(ReceptionError.PRODUCT_NOT_FOUND), result)
        assertNull(stockOf("L1")) // el lote de la primera línea se revirtió
    }

    @Test
    fun mismoLoteConOtroVencimientoSeRechaza() = runBlocking {
        repo.register(NewReception(providerId, null, listOf(line(productA, "L1", 10))), 1)
        val result = repo.register(NewReception(providerId, null, listOf(line(productA, "L1", 3, exp = expiry.plusDays(1)))), 1)
        assertEquals(RegisterReceptionResult.Failure(ReceptionError.LOT_EXPIRY_MISMATCH, "L1"), result)
        assertEquals(10, stockOf("L1"))
    }
}
