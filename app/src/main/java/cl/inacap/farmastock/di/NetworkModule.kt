package cl.inacap.farmastock.di

import cl.inacap.farmastock.BuildConfig
import cl.inacap.farmastock.data.remote.AuthInterceptor
import cl.inacap.farmastock.data.remote.AuthRemoteDataSource
import cl.inacap.farmastock.data.remote.FakeAuthRemoteDataSource
import cl.inacap.farmastock.data.remote.FakeMovementSyncRemote
import cl.inacap.farmastock.data.remote.FarmaStockApi
import cl.inacap.farmastock.data.remote.RetrofitMovementSyncRemote
import cl.inacap.farmastock.domain.repository.MovementSyncRemote
import cl.inacap.farmastock.data.remote.RetrofitAuthRemoteDataSource
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttp(authInterceptor: AuthInterceptor): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            // Render (plan gratis) duerme el servicio tras 15 min sin tráfico y tarda ~1 min en despertar.
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
        if (BuildConfig.DEBUG) {
            // BASIC: solo método, URL y código. Nunca el cuerpo ni el token.
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                }
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideApi(retrofit: Retrofit): FarmaStockApi = retrofit.create(FarmaStockApi::class.java)

    @Provides
    @Singleton
    fun provideAuthRemote(api: FarmaStockApi): AuthRemoteDataSource =
        if (BuildConfig.USE_FAKE_BACKEND) FakeAuthRemoteDataSource() else RetrofitAuthRemoteDataSource(api)

    @Provides
    @Singleton
    fun provideMovementSyncRemote(api: FarmaStockApi): MovementSyncRemote =
        if (BuildConfig.USE_FAKE_BACKEND) FakeMovementSyncRemote() else RetrofitMovementSyncRemote(api)
}
