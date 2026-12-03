package cl.inacap.farmastock.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import cl.inacap.farmastock.data.local.dao.AlertDao
import cl.inacap.farmastock.data.local.dao.AlternativeDao
import cl.inacap.farmastock.data.local.dao.LotDao
import cl.inacap.farmastock.data.local.dao.MovementDao
import cl.inacap.farmastock.data.local.dao.ParameterDao
import cl.inacap.farmastock.data.local.dao.ProductDao
import cl.inacap.farmastock.data.local.dao.ProviderDao
import cl.inacap.farmastock.data.local.dao.ReceptionDao
import cl.inacap.farmastock.data.local.dao.StockDao
import cl.inacap.farmastock.data.local.dao.UserDao
import cl.inacap.farmastock.data.local.entity.AlertEntity
import cl.inacap.farmastock.data.local.entity.LotEntity
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.data.local.entity.ParameterEntity
import cl.inacap.farmastock.data.local.entity.ProductEntity
import cl.inacap.farmastock.data.local.entity.ProviderEntity
import cl.inacap.farmastock.data.local.entity.ReceptionEntity
import cl.inacap.farmastock.data.local.entity.TherapeuticAlternativeEntity
import cl.inacap.farmastock.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        ProviderEntity::class,
        ProductEntity::class,
        LotEntity::class,
        ReceptionEntity::class,
        MovementEntity::class,
        AlertEntity::class,
        TherapeuticAlternativeEntity::class,
        ParameterEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FarmaStockDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun lotDao(): LotDao
    abstract fun movementDao(): MovementDao
    abstract fun stockDao(): StockDao
    abstract fun parameterDao(): ParameterDao
    abstract fun providerDao(): ProviderDao
    abstract fun receptionDao(): ReceptionDao
    abstract fun alertDao(): AlertDao
    abstract fun alternativeDao(): AlternativeDao

    companion object {
        const val NAME = "farmastock.db"

        /** v1 -> v2: permite anular un movimiento rechazado por el servidor con un movimiento de corrección. */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE movimiento ADD COLUMN corrige_uuid TEXT")
            }
        }
    }
}
