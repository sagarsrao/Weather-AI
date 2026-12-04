package com.example.myapplication.voice

import com.example.myapplication.appfunctions.CurrentWeatherResult
import com.example.myapplication.appfunctions.DailyForecast
import com.example.myapplication.appfunctions.WeatherComparisonResult
import com.example.myapplication.appfunctions.WeatherForecastResult
import com.example.myapplication.model.DestinationCategory
import com.example.myapplication.model.StateKnowledge
import com.example.myapplication.model.StateProfile
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Builds short, friendly, conversational English replies.
 *
 * Replies stay at two to four sentences so text-to-speech remains easy to follow. The class is
 * intentionally a single home for reply wording so the in-app voice and future surfaces sound
 * consistent.
 */
@Suppress("TooManyFunctions")
class ResponseComposer {

    fun currentWeather(result: CurrentWeatherResult): String {
        val phrase = conditionPhrase(result.condition)
        return "Here's the latest for ${result.stateName}. It's " +
            "${result.temperatureCelsius.spoken()} degrees Celsius with $phrase right now. " +
            "Humidity is ${result.humidityPercent} percent, with winds around " +
            "${result.windSpeedKmh.spoken()} kilometres per hour. " +
            weatherTip(result.condition)
    }

    fun forecast(result: WeatherForecastResult, startOffset: Int): String {
        val selected = result.days.drop(startOffset).take(MAX_SPOKEN_DAYS)
        return when {
            selected.isEmpty() ->
                "I don't have a forecast for ${result.stateName} yet. Please try again later."
            selected.size == 1 -> daySentence(
                stateName = result.stateName,
                day = selected.first(),
                dayOffset = startOffset,
                includeState = true
            )
            else -> {
                val sentences = selected.mapIndexed { index, day ->
                    daySentence(
                        stateName = result.stateName,
                        day = day,
                        dayOffset = startOffset + index,
                        includeState = false
                    )
                }
                "Here's the forecast for ${result.stateName}. ${sentences.joinToString(" ")}"
            }
        }
    }

    fun comparison(result: WeatherComparisonResult, metric: ComparisonMetric): String {
        val first = result.first
        val second = result.second
        val difference = result.temperatureDifferenceCelsius.roundToInt()
        val intro = "Right now it's ${first.temperatureCelsius.spoken()} degrees with " +
            "${conditionPhrase(first.condition)} in ${first.stateName}, and " +
            "${second.temperatureCelsius.spoken()} degrees with " +
            "${conditionPhrase(second.condition)} in ${second.stateName}."

        val verdict = when (metric) {
            ComparisonMetric.WARMER -> warmerVerdict(result, difference)
            ComparisonMetric.COOLER -> coolerVerdict(result, difference)
            ComparisonMetric.WETTER -> humidityVerdict(result, wetter = true)
            ComparisonMetric.DRIER -> humidityVerdict(result, wetter = false)
            ComparisonMetric.GENERAL -> warmerVerdict(result, difference)
        }

        return "$intro $verdict"
    }

    fun advice(
        result: CurrentWeatherResult,
        profile: StateProfile?,
        topic: AdviceTopic,
        month: Int
    ): String {
        val temperature = result.temperatureCelsius.spoken()
        val condition = conditionPhrase(result.condition)
        val wet = isWet(result.condition)

        return when (topic) {
            AdviceTopic.RAIN -> rainAdvice(result, temperature, condition, wet)
            AdviceTopic.HEAT -> heatAdvice(result, temperature, condition)
            AdviceTopic.COLD -> coldAdvice(result, temperature, condition)
            AdviceTopic.PACKING -> packingAdvice(result, profile, temperature, condition)
            AdviceTopic.OUTDOOR -> outdoorAdvice(result, temperature, condition, wet)
            AdviceTopic.TRAVEL -> travelAdvice(result, profile, temperature, condition, month)
        }
    }

    fun recommendations(
        profiles: List<StateProfile>,
        category: DestinationCategory?,
        month: Int
    ): String {
        if (profiles.isEmpty()) {
            return "I couldn't find a match for that just now. Try asking for a beach, hill " +
                "station, heritage, wildlife, spiritual, adventure, or food trip."
        }

        val names = profiles.map { it.stateName }
        val joined = when (names.size) {
            1 -> names.first()
            2 -> "${names[0]} or ${names[1]}"
            else -> names.dropLast(1).joinToString(", ") + ", or " + names.last()
        }
        val categoryText = category?.let { " for a ${it.label} trip" } ?: ""
        val monthText = StateKnowledge.monthName(month)
        val first = profiles.first()
        val seasonText = if (month in first.bestMonths) {
            "$monthText is a great time for ${first.stateName}, whose best season runs " +
                "${first.bestTime}."
        } else {
            "${first.stateName} is always a treat, though its classic season is " +
                "${first.bestTime}."
        }

        return "Ooh, lovely question! For $monthText$categoryText, I'd suggest $joined. " +
            "$seasonText ${first.stateName} is known for ${first.knownFor}. " +
            "Ask me for the weather in any of them and I'll pull it up."
    }

    fun missingComparison(): String {
        return "I'd love to compare two places! Try saying, compare the weather in Kerala " +
            "and Goa, or which is hotter, Delhi or Mumbai?"
    }

    fun sameStateComparison(): String {
        return "Those are the same place! Pick two different states, like Kerala and Goa, " +
            "and I'll compare them for you."
    }

    fun aboutState(profile: StateProfile, topic: StateTopic): String {
        return when (topic) {
            StateTopic.CAPITAL ->
                "The capital of ${profile.stateName} is ${profile.capital}. " +
                    "${profile.stateName} is best known for ${profile.knownFor}."
            StateTopic.FAMOUS ->
                "${profile.stateName} is famous for ${profile.knownFor}. " +
                    "Must-see spots include ${profile.placesText}."
            StateTopic.FOOD ->
                "If you're hungry in ${profile.stateName}, try ${profile.cuisine}. " +
                    "You'll also love the festive energy of ${profile.festivals}."
            StateTopic.BEST_TIME ->
                "The best time to visit ${profile.stateName} is ${profile.bestTime}. " +
                    "Must-see spots include ${profile.placesText}."
            StateTopic.LANGUAGES ->
                "The main languages spoken in ${profile.stateName} are ${profile.languages}. " +
                    "It's also a wonderful place to experience ${profile.festivals}."
            StateTopic.FESTIVALS ->
                "${profile.stateName} comes alive during ${profile.festivals}. " +
                    "The best time to visit is ${profile.bestTime}."
            StateTopic.PLACES ->
                "In ${profile.stateName}, don't miss ${profile.placesText}. " +
                    "The best time to visit is ${profile.bestTime}."
            StateTopic.REGION ->
                "${profile.stateName} is in ${profile.region} India, with " +
                    "${profile.capital} as its capital. It's best known for ${profile.knownFor}."
            StateTopic.FUN_FACT ->
                "Here's a fun fact about ${profile.stateName}: ${profile.funFact}. " +
                    "Want to hear about its food or must-see places too?"
            StateTopic.OVERVIEW ->
                "${profile.stateName} is in ${profile.region} India and is best known for " +
                    "${profile.knownFor}. Its capital is ${profile.capital}, and food lovers " +
                    "should try ${profile.cuisine}. The best time to visit is " +
                    "${profile.bestTime}. Here's a fun fact: ${profile.funFact}."
        }
    }

    fun listStates(states: List<String>): String {
        val examples = states.take(MAX_LISTED_STATES).joinToString(", ")
        val unit = if (states.size == 1) {
            "state or union territory"
        } else {
            "states and union territories"
        }
        return "I know all ${states.size} $unit, including $examples. " +
            "Which one would you like to explore?"
    }

    fun stateNotFound(query: String): String {
        return "I couldn't find $query. I know all 31 Indian states and union territories, " +
            "including Kerala, Delhi, and Maharashtra. Try asking about the weather in one of " +
            "them, or say, tell me about Goa."
    }

    fun missingStateForInfo(): String {
        return "I'd love to tell you about a state! Which one are you curious about? " +
            "Try Kerala, Rajasthan, or Goa."
    }

    fun dataUnavailable(stateName: String): String {
        return "Oh no, I couldn't get weather data for $stateName right now. " +
            "Please try again in a moment."
    }

    fun greeting(): String {
        return "Hello! I'm Weather Mitra, your friendly weather and travel buddy for India. " +
            "What would you like to explore today?"
    }

    fun howAreYou(): String {
        return "I'm doing wonderfully, thank you for asking! I'm all set to help you explore " +
            "India's weather, food, festivals, and beautiful places. What's on your mind?"
    }

    fun thanks(): String {
        return "You're very welcome! I'm really glad I could help. " +
            "Ask me anything else about India's states whenever you like."
    }

    val goodbye: String =
        "Goodbye! Stay safe, enjoy the weather, and come back soon."

    fun identity(): String {
        return "I'm Weather Mitra, your friendly in-app weather and travel guide for India. " +
            "I can talk about the weather and share little guides for every state and " +
            "union territory."
    }

    fun help(): String {
        return "I'd be happy to help! I can give you the current weather or a one to seven day " +
            "forecast for any Indian state or union territory, and compare two places side by " +
            "side. I can also share a state's capital, famous places, food, languages, " +
            "festivals, best time to visit, and a fun fact. Ask me what to pack, whether you " +
            "need an umbrella, or where to go for a beach or hill-station break. Try saying, " +
            "compare Kerala and Goa, or what should I pack for Rajasthan?"
    }

    val compliment: String =
        "Aw, thank you! That made my day. Let's find something lovely to explore together."

    fun joke(index: Int): String {
        val joke = JOKES[index % JOKES.size]
        return "Here's a little weather joke for you: $joke Hope that brought a smile!"
    }

    private fun warmerVerdict(result: WeatherComparisonResult, difference: Int): String {
        return if (difference == 0) {
            "They're exactly tied on temperature — take your pick!"
        } else {
            "${result.warmerState} is the warmer pick, by about $difference degrees."
        }
    }

    private fun coolerVerdict(result: WeatherComparisonResult, difference: Int): String {
        if (difference == 0) {
            return "They're exactly tied on temperature — take your pick!"
        }

        val cooler = if (result.warmerState == result.first.stateName) {
            result.second.stateName
        } else {
            result.first.stateName
        }
        return "$cooler is the cooler pick, by about $difference degrees."
    }

    private fun humidityVerdict(result: WeatherComparisonResult, wetter: Boolean): String {
        val first = result.first
        val second = result.second
        if (first.humidityPercent == second.humidityPercent) {
            return "They're both sitting at ${first.humidityPercent} percent humidity."
        }

        val moreHumid = if (first.humidityPercent > second.humidityPercent) first else second
        val lessHumid = if (moreHumid.stateName == first.stateName) second else first
        return if (wetter) {
            "${moreHumid.stateName} feels more humid at ${moreHumid.humidityPercent} percent, " +
                "compared with ${lessHumid.humidityPercent} percent in ${lessHumid.stateName}."
        } else {
            "${lessHumid.stateName} is drier at ${lessHumid.humidityPercent} percent, while " +
                "${moreHumid.stateName} sits at ${moreHumid.humidityPercent} percent."
        }
    }

    private fun rainAdvice(
        result: CurrentWeatherResult,
        temperature: Int,
        condition: String,
        wet: Boolean
    ): String {
        return if (wet) {
            "Yes, definitely pop an umbrella or raincoat in your bag. It's $condition in " +
                "${result.stateName} at $temperature degrees right now, so a waterproof layer " +
                "will keep you comfortable."
        } else {
            "It's $condition and around $temperature degrees in ${result.stateName}, so you " +
                "probably don't need an umbrella today. A light one never hurts if you're " +
                "heading out for long, though."
        }
    }

    private fun heatAdvice(
        result: CurrentWeatherResult,
        temperature: Int,
        condition: String
    ): String {
        return when {
            temperature >= HOT_TEMPERATURE -> "Yes, it's properly hot — $temperature degrees " +
                "with $condition in ${result.stateName}. Drink plenty of water, seek shade in " +
                "the afternoon, and save the sightseeing for early morning or evening."
            temperature >= WARM_TEMPERATURE -> "It's quite warm in ${result.stateName} at " +
                "$temperature degrees with $condition. Carry water, wear a hat, and take it " +
                "easy during the hottest part of the day."
            else -> "Good news — ${result.stateName} is a comfortable $temperature degrees with " +
                "$condition right now. You can enjoy the day without worrying much about the heat."
        }
    }

    private fun coldAdvice(
        result: CurrentWeatherResult,
        temperature: Int,
        condition: String
    ): String {
        return when {
            temperature <= CHILLY_TEMPERATURE -> "Brr, it's really chilly — $temperature degrees " +
                "with $condition in ${result.stateName}. Layer up with a warm jacket, and keep " +
                "your hands and ears covered if you're out for long."
            temperature <= COOL_TEMPERATURE -> "It's on the cool side in ${result.stateName} at " +
                "$temperature degrees with $condition. A jacket or sweater should keep you cosy."
            else -> "It's not especially cold in ${result.stateName} right now — $temperature " +
                "degrees with $condition. A light layer will be plenty."
        }
    }

    private fun packingAdvice(
        result: CurrentWeatherResult,
        profile: StateProfile?,
        temperature: Int,
        condition: String
    ): String {
        val items = mutableListOf<String>()
        if (isWet(result.condition)) {
            items += "a compact umbrella or raincoat"
        }
        when {
            temperature >= LIGHT_COTTON_TEMPERATURE ->
                items += "light cottons, sunscreen, and a water bottle"
            temperature <= WARM_LAYERS_TEMPERATURE ->
                items += "warm layers, a jacket, and something for the wind"
            else -> items += "comfortable layers and good walking shoes"
        }

        val place = profile?.places?.firstOrNull()
        val placeHint = place?.let { " You'll be glad of those shoes in $it." } ?: ""
        return "For ${result.stateName} right now — $temperature degrees with $condition — " +
            "pack ${items.joinToString(", ")}.$placeHint"
    }

    private fun outdoorAdvice(
        result: CurrentWeatherResult,
        temperature: Int,
        condition: String,
        wet: Boolean
    ): String {
        return when {
            wet -> "I'd plan something indoors if you can. It's $condition in " +
                "${result.stateName} at $temperature degrees, so keep an umbrella close if " +
                "you do head out."
            temperature >= HOT_TEMPERATURE -> "It's a scorcher in ${result.stateName} at " +
                "$temperature degrees with $condition. If you go out, keep it short and stay " +
                "hydrated."
            temperature <= CHILLY_TEMPERATURE -> "It's a cold one in ${result.stateName} at " +
                "$temperature degrees with $condition. A brisk walk is lovely if you wrap up " +
                "warmly."
            else -> "Yes, it looks like a lovely day to get outside! ${result.stateName} is at " +
                "$temperature degrees with $condition right now."
        }
    }

    private fun travelAdvice(
        result: CurrentWeatherResult,
        profile: StateProfile?,
        temperature: Int,
        condition: String,
        month: Int
    ): String {
        if (profile == null) {
            return "It's $temperature degrees with $condition in ${result.stateName} right now. " +
                "Tell me a little more about what you enjoy and I'll help you plan."
        }

        val monthText = StateKnowledge.monthName(month)
        val place = profile.places.firstOrNull()
        val placeText = place?.let { " Don't miss $it while you're there." } ?: ""

        return if (month in profile.bestMonths) {
            "$monthText is a lovely time to visit ${profile.stateName} — its best season is " +
                "${profile.bestTime}. You can expect $temperature degrees with $condition right " +
                "now.$placeText"
        } else {
            "The ideal window for ${profile.stateName} is ${profile.bestTime}, so $monthText " +
                "is a little outside it. If you go now, expect $temperature degrees with " +
                "$condition, and keep some flexibility around the weather.$placeText"
        }
    }

    private fun isWet(condition: String): Boolean {
        return condition.lowercase(Locale.ROOT) in WET_CONDITIONS
    }

    private fun daySentence(
        stateName: String,
        day: DailyForecast,
        dayOffset: Int,
        includeState: Boolean
    ): String {
        val place = if (includeState) " in $stateName" else ""
        val range = "a high of ${day.maxTemperatureCelsius.spoken()} and a low of " +
            "${day.minTemperatureCelsius.spoken()}"
        return "${dayLabel(dayOffset)}$place, expect $range, with ${conditionPhrase(day.condition)}."
    }

    private fun dayLabel(dayOffset: Int): String {
        return when (dayOffset) {
            0 -> "Today"
            1 -> "Tomorrow"
            2 -> "The day after tomorrow"
            else -> "Day ${dayOffset + 1}"
        }
    }

    private fun conditionPhrase(condition: String): String {
        return when (condition.lowercase(Locale.ROOT)) {
            "clear sky" -> "clear skies"
            "partly cloudy" -> "partly cloudy skies"
            "foggy" -> "fog"
            "drizzle" -> "light drizzle"
            "rainy" -> "rain"
            "snowy" -> "snow"
            "rain showers" -> "rain showers"
            "thunderstorm" -> "thunderstorms"
            else -> condition.lowercase(Locale.ROOT)
        }
    }

    private fun weatherTip(condition: String): String {
        return when (condition.lowercase(Locale.ROOT)) {
            "rainy", "drizzle", "rain showers", "thunderstorm" ->
                "You may want to keep an umbrella handy."
            "clear sky" -> "It looks like a lovely day to step outside."
            "foggy" -> "Take it slow on the roads, as visibility may be low."
            "snowy" -> "Bundle up if you're heading out."
            else -> "A pleasant day to get out and explore."
        }
    }

    private fun Double.spoken(): Int = roundToInt()

    private companion object {
        const val MAX_SPOKEN_DAYS = 3
        const val MAX_LISTED_STATES = 3
        const val HOT_TEMPERATURE = 38
        const val WARM_TEMPERATURE = 32
        const val CHILLY_TEMPERATURE = 8
        const val COOL_TEMPERATURE = 16
        const val LIGHT_COTTON_TEMPERATURE = 30
        const val WARM_LAYERS_TEMPERATURE = 12

        val WET_CONDITIONS = setOf(
            "rainy",
            "drizzle",
            "rain showers",
            "thunderstorm"
        )

        val JOKES = listOf(
            "Why did the cloud break up with the sun? It needed a little space.",
            "What did one raindrop say to the other? Two's company, but three's a cloud.",
            "Why did the weather forecaster bring a ladder? To check the high pressure!"
        )
    }
}
