package com.example.myapplication.di

import android.content.Context
import com.example.myapplication.api.WeatherApiService
import com.example.myapplication.data.WeatherCache
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object NetworkModule {

    private const val BASE_URL = "https://api.open-meteo.com/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    @Volatile
    private var persistentWeatherCache: WeatherCache? = null

    fun weatherCache(context: Context): WeatherCache = persistentWeatherCache
        ?: synchronized(this) {
            persistentWeatherCache ?: WeatherCache(
                preferences = context.applicationContext.getSharedPreferences(
                    WEATHER_CACHE_PREFERENCES,
                    Context.MODE_PRIVATE
                )
            ).also { persistentWeatherCache = it }
        }

    val weatherApiService: WeatherApiService by lazy {
        retrofit.create(WeatherApiService::class.java)
    }

    private const val WEATHER_CACHE_PREFERENCES = "weather_forecast_cache"
}
