package com.example.myapplication.ui.weather

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.myapplication.R
import com.example.myapplication.appfunctions.WeatherAppFunctions
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.data.WeatherCache
import com.example.myapplication.di.NetworkModule
import com.example.myapplication.model.StateInfo
import com.example.myapplication.model.StateKnowledge
import com.example.myapplication.model.WeatherResponse
import com.example.myapplication.model.indianStates
import com.example.myapplication.model.toWeatherDescription
import com.example.myapplication.voice.VoiceEvent

@Composable
fun WeatherApp() {
    val navController = rememberNavController()
    val appContext = LocalContext.current.applicationContext
    val weatherCache = NetworkModule.weatherCache(appContext)
    val weatherRepository = remember {
        WeatherRepository(
            apiService = NetworkModule.weatherApiService,
            cache = weatherCache
        )
    }
    val weatherViewModel: WeatherViewModel = viewModel(
        factory = WeatherViewModelFactory(
            weatherRepository = weatherRepository
        )
    )
    val weatherFunctions = remember {
        WeatherAppFunctions(
            repository = weatherRepository,
            cache = weatherCache
        )
    }
    val voice = rememberVoiceUi(weatherFunctions)

    LaunchedEffect(Unit) {
        voice.events.collect { event ->
            when (event) {
                is VoiceEvent.NavigateToState -> {
                    navController.navigate("detail/${Uri.encode(event.stateName)}") {
                        popUpTo("home")
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WeatherNavHost(
            navController = navController,
            weatherViewModel = weatherViewModel,
            onMicClick = voice.requestMic,
            lastSavedForecast = findLastSavedForecast(weatherCache)
        )

        if (voice.state.isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                VoiceSheet(
                    state = voice.state,
                    onStartListening = voice.requestMic,
                    onStopListening = voice.stopListening,
                    onDismiss = voice.dismiss,
                    onSubmitText = voice.submitText
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStateSelected: (String) -> Unit,
    onMicClick: () -> Unit,
    lastSavedForecast: Pair<StateInfo, WeatherCache.CachedWeather>? = null
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Weather AI") })
        },
        floatingActionButton = {
            MicFab(onClick = onMicClick)
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.padding(padding),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            lastSavedForecast?.let { (state, cached) ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LastSavedForecastCard(state, cached) {
                        onStateSelected(state.name)
                    }
                }
            }
            items(indianStates) { state ->
                StateCard(state = state, onClick = { onStateSelected(state.name) })
            }
        }
    }
}

@Composable
fun StateCard(state: StateInfo, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clickable { onClick() }
    ) {
        Box {
            AsyncImage(
                model = state.imageUrl,
                placeholder = painterResource(id = R.drawable.state_placeholder),
                error = painterResource(id = R.drawable.state_placeholder),
                contentDescription = state.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxSize()
            ) {}
            Text(
                text = state.name,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                fontSize = 18.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    stateInfo: StateInfo,
    viewModel: WeatherViewModel,
    onBack: () -> Unit,
    onMicClick: () -> Unit
) {
    val weatherState by viewModel.weatherState.collectAsState()

    LaunchedEffect(stateInfo) {
        viewModel.fetchWeather(stateInfo.latitude, stateInfo.longitude)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stateInfo.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            MicFab(onClick = onMicClick)
        }
    ) { padding ->
        val profile = StateKnowledge.profileFor(stateInfo.name)
        Box(modifier = Modifier.padding(padding)) {
            when (val state = weatherState) {
                is WeatherViewModel.WeatherState.Loading -> DetailStatusContent(null, profile)
                is WeatherViewModel.WeatherState.Success -> {
                    WeatherDetailContent(
                        stateInfo,
                        state.weatherData,
                        isStale = state.isStale,
                        updatedAt = state.updatedAt
                    )
                }
                is WeatherViewModel.WeatherState.Error ->
                    DetailStatusContent(state.message, profile)
            }
        }
    }
}

@Composable
fun WeatherDetailContent(
    stateInfo: StateInfo,
    weatherData: WeatherResponse,
    isStale: Boolean = false,
    updatedAt: Long? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            updatedAt?.let { ForecastFreshnessLabel(isStale, it) }
        }

        item {
            CurrentWeatherCard(stateInfo = stateInfo, weatherData = weatherData)
        }

        item {
            WeatherInfoTiles(weatherData = weatherData)
        }

        StateKnowledge.profileFor(stateInfo.name)?.let { profile ->
            item {
                StateProfileSection(profile = profile)
            }
        }

        item {
            HourlyForecastSection(weatherData = weatherData)
        }

        item {
            Text("7-Day Forecast", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }

        val daily = weatherData.daily
        if (daily != null) {
            items(daily.time.size) { index ->
                DailyItem(
                    date = daily.time[index],
                    maxTemp = daily.maxTemps[index],
                    minTemp = daily.minTemps[index],
                    code = daily.weatherCodes[index]
                )
            }
        }
    }
}

@Composable
fun CurrentWeatherCard(stateInfo: StateInfo, weatherData: WeatherResponse) {
    Card(shape = RoundedCornerShape(24.dp)) {
        Box(modifier = Modifier.height(250.dp)) {
            AsyncImage(
                model = stateInfo.imageUrl,
                placeholder = painterResource(id = R.drawable.state_placeholder),
                error = painterResource(id = R.drawable.state_placeholder),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxSize()
            ) {}
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${weatherData.current?.temperature ?: "--"}°C",
                    color = Color.White,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = weatherData.current?.weatherCode?.toWeatherDescription() ?: "Unknown",
                    color = Color.White,
                    fontSize = 24.sp
                )
            }
        }
    }
}

@Composable
fun WeatherInfoTiles(weatherData: WeatherResponse) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        InfoTile("Humidity", "${weatherData.current?.humidity ?: "--"}%")
        InfoTile("Wind", "${weatherData.current?.windSpeed ?: "--"} km/h")
    }
}

@Composable
fun HourlyForecastSection(weatherData: WeatherResponse) {
    Text("Hourly Forecast", fontWeight = FontWeight.Bold, fontSize = 20.sp)
    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val hourly = weatherData.hourly
        if (hourly != null) {
            val itemCount = if (hourly.time.size > 24) 24 else hourly.time.size
            items(itemCount) { index ->
                HourlyItem(
                    time = hourly.time[index].substringAfter("T"),
                    temp = hourly.temperatures[index],
                    code = hourly.weatherCodes[index]
                )
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
class WeatherViewModelFactory(private val weatherRepository: WeatherRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WeatherViewModel::class.java)) {
            return WeatherViewModel(weatherRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

private val INFO_TILE_WIDTH = 150.dp

@Composable
fun InfoTile(label: String, value: String) {
    Card(modifier = Modifier.width(INFO_TILE_WIDTH)) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 14.sp, color = Color.Gray)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun HourlyItem(time: String, temp: Double, code: Int) {
    Card {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(time, fontSize = 12.sp)
            Text("${temp}°", fontWeight = FontWeight.Bold)
            Text(code.toWeatherDescription(), fontSize = 10.sp)
        }
    }
}

private const val DESCRIPTION_WEIGHT = 1.5f

@Composable
fun DailyItem(date: String, maxTemp: Double, minTemp: Double, code: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(date, modifier = Modifier.weight(1f))
            Text(code.toWeatherDescription(), modifier = Modifier.weight(DESCRIPTION_WEIGHT), fontSize = 14.sp)
            Text("${maxTemp.toInt()}° / ${minTemp.toInt()}°", fontWeight = FontWeight.Bold)
        }
    }
}
