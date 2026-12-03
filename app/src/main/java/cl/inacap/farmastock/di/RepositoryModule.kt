package cl.inacap.farmastock.di

import cl.inacap.farmastock.data.report.ReportExporterImpl
import cl.inacap.farmastock.data.repository.AlertRepositoryImpl
import cl.inacap.farmastock.data.repository.AlternativeRepositoryImpl
import cl.inacap.farmastock.data.repository.AuthRepositoryImpl
import cl.inacap.farmastock.data.repository.PendingMovementsStoreImpl
import cl.inacap.farmastock.data.repository.ReportRepositoryImpl
import cl.inacap.farmastock.data.work.WorkManagerSyncScheduler
import cl.inacap.farmastock.data.repository.ContentResolverTextFileReader
import cl.inacap.farmastock.data.repository.ProductRepositoryImpl
import cl.inacap.farmastock.data.repository.ReceptionRepositoryImpl
import cl.inacap.farmastock.data.repository.StockRepositoryImpl
import cl.inacap.farmastock.data.repository.UserRepositoryImpl
import cl.inacap.farmastock.domain.repository.AlertRepository
import cl.inacap.farmastock.domain.repository.AlternativeRepository
import cl.inacap.farmastock.domain.repository.AuthRepository
import cl.inacap.farmastock.domain.repository.PendingMovementsStore
import cl.inacap.farmastock.domain.repository.ReportExporter
import cl.inacap.farmastock.domain.repository.ReportRepository
import cl.inacap.farmastock.domain.repository.SyncScheduler
import cl.inacap.farmastock.domain.repository.ProductRepository
import cl.inacap.farmastock.domain.repository.ReceptionRepository
import cl.inacap.farmastock.domain.repository.StockRepository
import cl.inacap.farmastock.domain.repository.UserRepository
import cl.inacap.farmastock.domain.repository.TextFileReader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository
    @Binds @Singleton abstract fun bindReceptionRepository(impl: ReceptionRepositoryImpl): ReceptionRepository
    @Binds @Singleton abstract fun bindStockRepository(impl: StockRepositoryImpl): StockRepository
    @Binds @Singleton abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository
    @Binds @Singleton abstract fun bindAlertRepository(impl: AlertRepositoryImpl): AlertRepository
    @Binds @Singleton abstract fun bindAlternativeRepository(impl: AlternativeRepositoryImpl): AlternativeRepository
    @Binds @Singleton abstract fun bindPendingStore(impl: PendingMovementsStoreImpl): PendingMovementsStore
    @Binds abstract fun bindReportRepository(impl: ReportRepositoryImpl): ReportRepository
    @Binds abstract fun bindReportExporter(impl: ReportExporterImpl): ReportExporter
    @Binds @Singleton abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler
    @Binds abstract fun bindTextFileReader(impl: ContentResolverTextFileReader): TextFileReader
}
