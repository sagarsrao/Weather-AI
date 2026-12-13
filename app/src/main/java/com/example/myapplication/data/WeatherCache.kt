package com.example.myapplication.data

import android.content.SharedPreferences
import com.example.myapplication.model.WeatherResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Forecast cache that keeps recent requests fast and retains the last result across app restarts.
 *
 * Entries are keyed by rounded coordinates so the same location always maps to one entry.
 */
class WeatherCache(
    private val ttlMillis: Long = DEFAULT_TTL_MILLIS,
    private val clock: () -> Long = System::currentTimeMillis,
    private val preferences: SharedPreferences? = null
) {

    data class CachedWeather(
        val weather: WeatherResponse,
        val storedAt: Long
    )

    data class CachedLocationWeather(
        val latitude: Double,
        val longitude: Double,
        val cachedWeather: CachedWeather
    )

    private val entries = ConcurrentHashMap<String, CachedWeather>()
    private val adapter by lazy {
        Moshi.Builder().add(KotlinJsonAdapterFactory()).build().adapter(WeatherResponse::class.java)
    }

    fun get(lat: Double, lon: Double): WeatherResponse? {
        val cached = getCached(lat, lon) ?: return null
        return if (clock() - cached.storedAt <= ttlMillis) cached.weather else null
    }

    /** Returns the last saved forecast, including entries older than the freshness window. */
    fun getCached(lat: Double, lon: Double): CachedWeather? {
        val key = keyFor(lat, lon)
        return entries[key] ?: readPersisted(key)
    }

    private fun readPersisted(key: String): CachedWeather? {
        val storedAt = preferences?.getLong(timestampKey(key), -1L) ?: -1L
        val json = preferences?.getString(key, null)
        if (storedAt < 0L || json == null) return null

        return runCatching { adapter.fromJson(json) }
            .getOrNull()
            ?.let { CachedWeather(it, storedAt) }
            ?.also { entries[key] = it }
    }

    fun isFresh(cached: CachedWeather): Boolean = clock() - cached.storedAt <= ttlMillis

    fun put(lat: Double, lon: Double, weather: WeatherResponse) {
        val key = keyFor(lat, lon)
        val cached = CachedWeather(weather = weather, storedAt = clock())
        entries[key] = cached
        preferences?.edit()
            ?.putString(key, adapter.toJson(weather))
            ?.putLong(timestampKey(key), cached.storedAt)
            ?.putString(LAST_LOCATION_KEY, key)
            ?.apply()
    }

    fun getLastCached(): CachedLocationWeather? {
        val key = preferences?.getString(LAST_LOCATION_KEY, null)
            ?: entries.keys.lastOrNull()
        return key?.let { readCachedLocation(it) }
    }

    private fun readCachedLocation(key: String): CachedLocationWeather? {
        val coordinates = key.split(",").mapNotNull { it.toDoubleOrNull() }
        if (coordinates.size != 2) return null
        return getCached(coordinates[0], coordinates[1])?.let { cached ->
            CachedLocationWeather(coordinates[0], coordinates[1], cached)
        }
    }

    fun clear() {
        entries.clear()
        preferences?.edit()?.clear()?.apply()
    }

    private fun timestampKey(key: String) = "$key.updated_at"

    private fun keyFor(lat: Double, lon: Double): String {
        return String.format(Locale.US, "%.3f,%.3f", lat, lon)
    }

    companion object {
        const val DEFAULT_TTL_MILLIS: Long = 10 * 60 * 1000L
        private const val LAST_LOCATION_KEY = "last_location"
    }
}
