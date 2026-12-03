package cl.inacap.farmastock.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.inacap.farmastock.data.local.FarmaStockDatabase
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FarmaStockDatabase =
        Room.databaseBuilder(context, FarmaStockDatabase::class.java, FarmaStockDatabase.NAME)
            .addMigrations(FarmaStockDatabase.MIGRATION_1_2)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Parámetro por defecto: anticipación de alertas de vencimiento (días).
                    db.execSQL("INSERT INTO parametro (clave, valor) VALUES ('dias_alerta_vencimiento', '90')")
                }
            })
            .build()

    @Provides fun provideUserDao(db: FarmaStockDatabase): UserDao = db.userDao()
    @Provides fun provideProductDao(db: FarmaStockDatabase): ProductDao = db.productDao()
    @Provides fun provideLotDao(db: FarmaStockDatabase): LotDao = db.lotDao()
    @Provides fun provideMovementDao(db: FarmaStockDatabase): MovementDao = db.movementDao()
    @Provides fun provideStockDao(db: FarmaStockDatabase): StockDao = db.stockDao()
    @Provides fun provideParameterDao(db: FarmaStockDatabase): ParameterDao = db.parameterDao()
    @Provides fun provideProviderDao(db: FarmaStockDatabase): ProviderDao = db.providerDao()
    @Provides fun provideAlertDao(db: FarmaStockDatabase): AlertDao = db.alertDao()
    @Provides fun provideAlternativeDao(db: FarmaStockDatabase): AlternativeDao = db.alternativeDao()
    @Provides fun provideReceptionDao(db: FarmaStockDatabase): ReceptionDao = db.receptionDao()
}
