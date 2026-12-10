package com.example.data.weather

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

interface OpenMeteoService {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,is_day",
        @Query("timezone") timezone: String = "auto"
    ): OpenMeteoResponse
}

class WeatherRepository {
    private val service: OpenMeteoService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoService::class.java)
    }

    suspend fun fetchCurrentWeather(latitude: Double, longitude: Double): Result<WeatherState> =
        runCatching {
            val response = service.getCurrentWeather(latitude = latitude, longitude = longitude)
            val current = response.current ?: error("Empty weather payload")
            val isDay = (current.isDay ?: 1) == 1
            val (label, type) = WmoWeatherMapper.map(current.weatherCode, isDay)
            val timeText = SimpleDateFormat("HH:mm", Locale.JAPAN).format(Date())

            WeatherState(
                temperatureC = current.temperature2m,
                humidityPercent = current.relativeHumidity2m,
                windSpeedKmh = current.windSpeed10m,
                weatherCode = current.weatherCode,
                conditionLabel = label,
                conditionType = type,
                lastUpdatedText = timeText,
                isLoading = false,
                hasError = false
            )
        }
}
