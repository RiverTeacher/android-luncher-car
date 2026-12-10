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
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val horizontalPad = if (compact) 12.dp else 16.dp
    val verticalPad = if (compact) 8.dp else 14.dp
    val clockFontSize = if (compact) 28.sp else 38.sp
    val clockLineHeight = if (compact) 30.sp else 40.sp
    val tempFontSize = if (compact) 24.sp else 32.sp
    val tempLineHeight = if (compact) 26.sp else 36.sp
    val weatherIconSize = if (compact) 22.dp else 30.dp
    val gap = if (compact) 8.dp else 12.dp
    val corner = if (compact) 18.dp else 22.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        // Digital Clock Panel
        CockpitPanel(
            modifier = Modifier
                .weight(1f)
                .testTag("clock_panel"),
            cornerRadius = corner,
            accentGlow = MaterialTheme.colorScheme.primary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = clock.timeText,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = clockFontSize,
                            lineHeight = clockLineHeight
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = clock.secondsText,
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = if (compact) 2.dp else 5.dp),
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                Text(
                    text = clock.dateText,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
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
            cornerRadius = corner,
            accentGlow = iconTint
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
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
                            modifier = Modifier.size(weatherIconSize)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = weather.temperatureC?.let { "${it.roundToInt()}°" } ?: "--°",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = tempFontSize,
                                lineHeight = tempLineHeight,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    if (weather.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.weather_tap_refresh),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(Modifier.height(if (compact) 2.dp else 6.dp))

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
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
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
