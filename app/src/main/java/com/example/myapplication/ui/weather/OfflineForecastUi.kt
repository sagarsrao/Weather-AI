package com.example.myapplication.ui.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.WeatherCache
import com.example.myapplication.model.StateInfo
import com.example.myapplication.model.indianStates
import com.example.myapplication.model.toWeatherDescription
import java.text.DateFormat
import java.util.Date
import kotlin.math.round

internal fun findLastSavedForecast(
    cache: WeatherCache
): Pair<StateInfo, WeatherCache.CachedWeather>? {
    return cache.getLastCached()?.let { cached ->
        val stateInfo = indianStates.firstOrNull { state ->
            round(state.latitude * 1000) / 1000 == cached.latitude &&
                round(state.longitude * 1000) / 1000 == cached.longitude
        }
        stateInfo?.let { it to cached.cachedWeather }
    }
}

@Composable
internal fun LastSavedForecastCard(
    state: StateInfo,
    cached: WeatherCache.CachedWeather,
    onClick: () -> Unit
) {
    val current = cached.weather.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Last saved forecast · ${state.name}", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${current?.temperature?.toInt() ?: "--"}°C · " +
                    (current?.weatherCode?.toWeatherDescription() ?: "Forecast available offline")
            )
            Text(
                text = "Updated ${
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(cached.storedAt))
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
internal fun ForecastFreshnessLabel(isStale: Boolean, updatedAt: Long) {
    val updatedText = DateFormat.getDateTimeInstance(
        DateFormat.MEDIUM,
        DateFormat.SHORT
    ).format(Date(updatedAt))
    Text(
        text = if (isStale) {
            "Offline forecast · Last updated $updatedText"
        } else {
            "Forecast updated $updatedText"
        },
        color = if (isStale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth()
    )
}
