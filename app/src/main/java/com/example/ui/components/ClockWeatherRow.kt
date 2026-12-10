package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.weather.WeatherConditionType
import com.example.data.weather.WeatherState
import com.example.ui.ClockState
import kotlin.math.roundToInt

@Composable
fun ClockWeatherRow(
    clock: ClockState,
    weather: WeatherState,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Digital Clock Panel
        CockpitPanel(
            modifier = Modifier
                .weight(1f)
                .testTag("clock_panel"),
            accentGlow = MaterialTheme.colorScheme.primary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = clock.timeText,
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 38.sp, lineHeight = 40.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = clock.secondsText,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 5.dp),
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = clock.dateText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Current Weather Panel (auto-refreshed periodically + manual tap)
        val (weatherIcon, iconTint) = weatherIconAndTint(weather.conditionType)
        CockpitPanel(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onRefreshWeather)
                .testTag("weather_panel"),
            accentGlow = iconTint
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = weather.conditionLabel.ifEmpty {
                                stringResource(R.string.weather_title)
                            },
                            tint = iconTint,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = weather.temperatureC?.let { "${it.roundToInt()}°" } ?: "--°",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 32.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    if (weather.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.weather_tap_refresh),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                val subtitle = when {
                    weather.temperatureC != null -> {
                        val updated = weather.lastUpdatedText?.let { "・$it" }.orEmpty()
                        "${weather.conditionLabel}$updated"
                    }
                    weather.isLoading -> stringResource(R.string.weather_loading)
                    else -> stringResource(R.string.weather_unavailable)
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun weatherIconAndTint(type: WeatherConditionType): Pair<ImageVector, Color> = when (type) {
    WeatherConditionType.CLEAR_DAY -> Icons.Rounded.WbSunny to MaterialTheme.colorScheme.secondary
    WeatherConditionType.CLEAR_NIGHT -> Icons.Rounded.NightsStay to MaterialTheme.colorScheme.primary
    WeatherConditionType.PARTLY_CLOUDY -> Icons.Rounded.FilterDrama to MaterialTheme.colorScheme.secondary
    WeatherConditionType.CLOUDY -> Icons.Rounded.WbCloudy to MaterialTheme.colorScheme.onSurfaceVariant
    WeatherConditionType.FOG -> Icons.Rounded.Grain to MaterialTheme.colorScheme.onSurfaceVariant
    WeatherConditionType.RAIN -> Icons.Rounded.WaterDrop to MaterialTheme.colorScheme.primary
    WeatherConditionType.SNOW -> Icons.Rounded.AcUnit to Color(0xFFBAE6FD)
    WeatherConditionType.THUNDERSTORM -> Icons.Rounded.Thunderstorm to MaterialTheme.colorScheme.error
    WeatherConditionType.UNKNOWN -> Icons.Rounded.Cloud to MaterialTheme.colorScheme.onSurfaceVariant
}
