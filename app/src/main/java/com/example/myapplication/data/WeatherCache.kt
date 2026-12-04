package com.example.myapplication.data

import com.example.myapplication.model.WeatherResponse
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Small in-memory cache that keeps repeated agent or UI requests from hitting Open-Meteo.
 *
 * Entries are keyed by rounded coordinates so the same location always maps to one entry.
 */
class WeatherCache(
    private val ttlMillis: Long = DEFAULT_TTL_MILLIS,
    private val clock: () -> Long = System::currentTimeMillis
) {

    private data class Entry(
        val weather: WeatherResponse,
        val storedAt: Long
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    fun get(lat: Double, lon: Double): WeatherResponse? {
        val key = keyFor(lat, lon)
        val entry = entries[key] ?: return null

        val expired = clock() - entry.storedAt > ttlMillis
        if (expired) {
            entries.remove(key)
        }

        return if (expired) null else entry.weather
    }

    fun put(lat: Double, lon: Double, weather: WeatherResponse) {
        entries[keyFor(lat, lon)] = Entry(weather = weather, storedAt = clock())
    }

    fun clear() {
        entries.clear()
    }

    private fun keyFor(lat: Double, lon: Double): String {
        return String.format(Locale.US, "%.3f,%.3f", lat, lon)
    }

    companion object {
        const val DEFAULT_TTL_MILLIS: Long = 10 * 60 * 1000L
    }
}
