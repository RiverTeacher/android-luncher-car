package com.example.data.weather

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    @Json(name = "current") val current: OpenMeteoCurrent?
)

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrent(
    @Json(name = "temperature_2m") val temperature2m: Double?,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int?,
    @Json(name = "weather_code") val weatherCode: Int?,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double?,
    @Json(name = "is_day") val isDay: Int?
)

enum class WeatherConditionType {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM,
    UNKNOWN
}

data class WeatherState(
    val temperatureC: Double? = null,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Double? = null,
    val weatherCode: Int? = null,
    val conditionLabel: String = "",
    val conditionType: WeatherConditionType = WeatherConditionType.UNKNOWN,
    val lastUpdatedText: String? = null,
    val isLoading: Boolean = false,
    val hasError: Boolean = false
)

object WmoWeatherMapper {
    fun map(code: Int?, isDay: Boolean): Pair<String, WeatherConditionType> = when (code) {
        0 -> (if (isDay) "快晴" else "快晴（夜）") to (if (isDay) WeatherConditionType.CLEAR_DAY else WeatherConditionType.CLEAR_NIGHT)
        1 -> "晴れ" to (if (isDay) WeatherConditionType.CLEAR_DAY else WeatherConditionType.CLEAR_NIGHT)
        2 -> "一部曇り" to WeatherConditionType.PARTLY_CLOUDY
        3 -> "曇り" to WeatherConditionType.CLOUDY
        45, 48 -> "霧" to WeatherConditionType.FOG
        51, 53, 55 -> "霧雨" to WeatherConditionType.RAIN
        56, 57 -> "着氷性霧雨" to WeatherConditionType.RAIN
        61 -> "小雨" to WeatherConditionType.RAIN
        63 -> "雨" to WeatherConditionType.RAIN
        65 -> "強い雨" to WeatherConditionType.RAIN
        66, 67 -> "氷雨" to WeatherConditionType.RAIN
        71 -> "小雪" to WeatherConditionType.SNOW
        73 -> "雪" to WeatherConditionType.SNOW
        75, 77 -> "大雪" to WeatherConditionType.SNOW
        80, 81, 82 -> "にわか雨" to WeatherConditionType.RAIN
        85, 86 -> "にわか雪" to WeatherConditionType.SNOW
        95, 96, 99 -> "雷雨" to WeatherConditionType.THUNDERSTORM
        else -> "不明" to WeatherConditionType.UNKNOWN
    }
}
