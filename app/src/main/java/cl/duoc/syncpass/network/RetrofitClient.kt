package cl.duoc.syncpass.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // 10.0.2.2 = el PC visto desde el emulador.
    // Cambiar por tu IP local si usas un dispositivo físico (ejemplo: "192.168.1.15")
    private const val IP = "10.0.2.2"

    private const val AUTENTICACION_URL = "http://$IP:8081/"
    private const val ACTIVIDADES_URL = "http://$IP:8082/"
    private const val SINCRONIZACION_URL = "http://$IP:8083/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun crearRetrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    val autenticacionService: AutenticacionApiService by lazy {
        crearRetrofit(AUTENTICACION_URL).create(AutenticacionApiService::class.java)
    }

    val actividadesService: ActividadesApiService by lazy {
        crearRetrofit(ACTIVIDADES_URL).create(ActividadesApiService::class.java)
    }

    val sincronizacionService: SincronizacionApiService by lazy {
        crearRetrofit(SINCRONIZACION_URL).create(SincronizacionApiService::class.java)
    }
}
