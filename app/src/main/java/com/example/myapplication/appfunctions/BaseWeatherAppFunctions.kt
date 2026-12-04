package com.example.myapplication.appfunctions

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.example.myapplication.data.WeatherCache
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.di.NetworkModule

/**
 * AppFunctions entry point that lets system agents query weather for Indian states and union
 * territories.
 *
 * Only one [AppFunctionService] may be active per app, so future agent-facing features should be
 * added to this class rather than a second service.
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@AppFunctionServiceEntryPoint(
    serviceName = "WeatherAppFunctionService",
    appFunctionXmlFileName = "weather_app_functions"
)
abstract class BaseWeatherAppFunctions : AppFunctionService() {

    private val weatherFunctions by lazy {
        WeatherAppFunctions(
            repository = WeatherRepository(NetworkModule.weatherApiService),
            cache = sharedCache
        )
    }

    /**
     * Lists every Indian state and union territory supported by this app.
     *
     * @return Canonical names that can be passed to [getCurrentWeather] or [getForecast].
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun listSupportedStates(): List<String> = mapErrors {
        weatherFunctions.listSupportedStates()
    }

    /**
     * Returns the current weather for an Indian state or union territory.
     *
     * @param state Canonical state name such as "Kerala", or a common alias or city such as
     * "Kochi" or "Orissa".
     * @return Current temperature, condition, humidity, wind speed, and observation time.
     * @throws AppFunctionInvalidArgumentException If [state] is blank.
     * @throws AppFunctionElementNotFoundException If [state] is not supported or current weather is
     * unavailable.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getCurrentWeather(state: String): CurrentWeatherResult = mapErrors {
        weatherFunctions.getCurrentWeather(state)
    }

    /**
     * Returns a daily weather forecast for an Indian state or union territory.
     *
     * @param state Canonical state name such as "Delhi", or a common alias or city such as
     * "Bengaluru".
     * @param days Number of forecast days to return, from 1 to 7. Omit or pass null for 7 days.
     * @return Ordered daily forecasts with condition and minimum/maximum temperatures.
     * @throws AppFunctionInvalidArgumentException If [state] is blank.
     * @throws AppFunctionElementNotFoundException If [state] is not supported or forecast data is
     * unavailable.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getForecast(
        state: String,
        days: Int? = null
    ): WeatherForecastResult = mapErrors {
        weatherFunctions.getForecast(state = state, days = days)
    }

    /**
     * Returns a friendly offline guide to an Indian state or union territory.
     *
     * Use this for questions about a state's capital, food, languages, festivals, best time to
     * visit, must-see places, or a fun fact.
     *
     * @param state Canonical state name such as "Rajasthan", or a common alias or city such as
     * "Jaipur".
     * @return Capital, region, highlights, food, languages, festivals, best season, places, and a
     * fun fact for the state.
     * @throws AppFunctionInvalidArgumentException If [state] is blank.
     * @throws AppFunctionElementNotFoundException If [state] is not supported.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getStateGuide(state: String): StateGuideResult = mapErrors {
        weatherFunctions.getStateGuide(state)
    }

    /**
     * Compares current weather between two Indian states or union territories.
     *
     * @param firstState Canonical state name, alias, or city for the first place.
     * @param secondState Canonical state name, alias, or city for the second place.
     * @return Both current weather readings, the warmer state, and their temperature difference.
     * @throws AppFunctionInvalidArgumentException If either state is blank.
     * @throws AppFunctionElementNotFoundException If either state is not supported or current
     * weather is unavailable.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun compareWeather(
        firstState: String,
        secondState: String
    ): WeatherComparisonResult = mapErrors {
        weatherFunctions.compareWeather(firstState, secondState)
    }

    private suspend fun <T> mapErrors(block: suspend () -> T): T {
        return try {
            block()
        } catch (exception: WeatherQueryException) {
            throw exception.toAppFunctionException()
        }
    }

    private fun WeatherQueryException.toAppFunctionException(): Exception {
        return when (this) {
            is WeatherQueryException.InvalidRequest -> AppFunctionInvalidArgumentException(
                message ?: "The request was invalid."
            )
            is WeatherQueryException.StateNotFound -> AppFunctionElementNotFoundException(
                message ?: "The requested state was not found."
            )
            is WeatherQueryException.DataUnavailable -> AppFunctionElementNotFoundException(
                message ?: "The requested weather data is unavailable."
            )
            is WeatherQueryException.ServiceFailure -> AppFunctionAppUnknownException(
                message ?: "The weather service failed."
            )
        }
    }

    private companion object {
        val sharedCache = WeatherCache()
    }
}
