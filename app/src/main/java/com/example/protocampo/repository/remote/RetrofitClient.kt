package com.example.protocampo.repository.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente Retrofit (patrón Singleton: un solo objeto para toda la app).
 * Crea las dos conexiones: el microservicio propio y la API externa de clima.
 */
object RetrofitClient {

    /**
     * Microservicio Spring Boot corriendo en el computador.
     * 10.0.2.2 es la forma en que el EMULADOR ve el "localhost" del computador.
     * (En un celular físico se usa la IP del computador, ej: http://192.168.1.10:8080/)
     */
    const val BASE_URL_API = "http://10.0.2.2:8080/"

    /** API externa pública de clima (Open-Meteo). */
    const val BASE_URL_CLIMA = "https://api.open-meteo.com/"

    // Muestra en el Logcat cada petición y respuesta (útil para la defensa)
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // Tiempos máximos de espera: si el servidor no responde, no se queda colgado
    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Conexión al microservicio propio. "by lazy" = se crea la primera vez que se usa. */
    val protoCampoApi: ProtoCampoApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_API)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create()) // JSON <-> data class
            .build()
            .create(ProtoCampoApi::class.java)
    }

    /** Conexión a la API externa de clima. */
    val climaApi: ClimaApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_CLIMA)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApi::class.java)
    }
}
