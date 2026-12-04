package com.example.myapplication.voice

import com.example.myapplication.appfunctions.StateResolver
import com.example.myapplication.model.DestinationCategory
import java.util.Locale

/**
 * Turns a short English (India) transcript into a [VoiceIntent] using deterministic rules.
 *
 * The parser is deliberately offline and dependency-free so it can be unit-tested on the JVM and
 * used as the fast path before any future LLM fallback.
 */
@Suppress("TooManyFunctions")
class VoiceCommandParser {

    fun parse(transcript: String): VoiceIntent {
        val normalized = normalize(transcript)
        if (normalized.isEmpty()) {
            return VoiceIntent.Unknown
        }

        return parseWeatherRequest(normalized)
    }

    private fun parseWeatherRequest(normalized: String): VoiceIntent {
        return when {
            REPEAT.containsMatchIn(normalized) -> VoiceIntent.Repeat
            RESET.containsMatchIn(normalized) -> VoiceIntent.Reset
            isListStates(normalized) -> VoiceIntent.ListStates
            isCompare(normalized) -> compareIntent(normalized)
            isAdvice(normalized) -> adviceIntent(normalized)
            isForecast(normalized) -> forecastIntent(normalized)
            isCurrentWeather(normalized) -> VoiceIntent.CurrentWeather(locationFrom(normalized))
            else -> parseSmallTalk(normalized)
        }
    }

    private fun parseSmallTalk(normalized: String): VoiceIntent {
        return when {
            isIdentity(normalized) -> VoiceIntent.Identity
            isHowAreYou(normalized) -> VoiceIntent.HowAreYou
            isGreeting(normalized) -> VoiceIntent.Greeting
            isThanks(normalized) -> VoiceIntent.Thanks
            isGoodbye(normalized) -> VoiceIntent.Goodbye
            isCompliment(normalized) -> VoiceIntent.Compliment
            isJoke(normalized) -> VoiceIntent.Joke
            isHelp(normalized) -> VoiceIntent.Help
            else -> parseStateGuide(normalized)
        }
    }

    private fun parseStateGuide(normalized: String): VoiceIntent {
        return when {
            isMoreAboutState(normalized) -> VoiceIntent.MoreAboutState
            isRecommend(normalized) -> recommendIntent(normalized)
            isAboutState(normalized) -> aboutIntent(normalized)
            else -> {
                val location = locationFrom(normalized)
                if (location == null) VoiceIntent.Unknown else VoiceIntent.ResolveLocation(location)
            }
        }
    }

    private fun isForecast(normalized: String): Boolean {
        return FORECAST.containsMatchIn(normalized) ||
            TOMORROW.containsMatchIn(normalized) ||
            WEEK.containsMatchIn(normalized) ||
            dayCount(normalized) != null
    }

    private fun forecastIntent(normalized: String): VoiceIntent.Forecast {
        val startOffset = when {
            DAY_AFTER_TOMORROW.containsMatchIn(normalized) -> 2
            TOMORROW.containsMatchIn(normalized) -> 1
            else -> 0
        }

        val explicitDays = dayCount(normalized)
        val days = if (startOffset > 0 && explicitDays == null) {
            1
        } else {
            explicitDays ?: DEFAULT_FORECAST_DAYS
        }

        return VoiceIntent.Forecast(
            location = locationFrom(normalized),
            days = days.coerceIn(1, MAX_FORECAST_DAYS),
            startOffset = startOffset
        )
    }

    private fun isCurrentWeather(normalized: String): Boolean {
        return CURRENT.containsMatchIn(normalized)
    }

    private fun isListStates(normalized: String): Boolean {
        return STATES.containsMatchIn(normalized) && LIST_SIGNAL.containsMatchIn(normalized)
    }

    private fun isCompare(normalized: String): Boolean {
        return COMPARE_CUE.containsMatchIn(normalized) ||
            COMPARE_METRIC.containsMatchIn(normalized)
    }

    private fun compareIntent(normalized: String): VoiceIntent.CompareWeather {
        val places = StateResolver.findAllIn(normalized)
        return VoiceIntent.CompareWeather(
            firstLocation = places.getOrNull(0)?.name,
            secondLocation = places.getOrNull(1)?.name,
            metric = comparisonMetric(normalized)
        )
    }

    private fun comparisonMetric(normalized: String): ComparisonMetric {
        return when {
            COOLER.containsMatchIn(normalized) -> ComparisonMetric.COOLER
            WARMER.containsMatchIn(normalized) -> ComparisonMetric.WARMER
            DRIER.containsMatchIn(normalized) -> ComparisonMetric.DRIER
            WETTER.containsMatchIn(normalized) -> ComparisonMetric.WETTER
            else -> ComparisonMetric.GENERAL
        }
    }

    private fun isAdvice(normalized: String): Boolean {
        return UMBRELLA.containsMatchIn(normalized) ||
            HEAT_ADVICE.containsMatchIn(normalized) ||
            COLD_ADVICE.containsMatchIn(normalized) ||
            PACKING.containsMatchIn(normalized) ||
            OUTDOOR.containsMatchIn(normalized) ||
            TRAVEL_ADVICE.containsMatchIn(normalized)
    }

    private fun adviceIntent(normalized: String): VoiceIntent.WeatherAdvice {
        val topic = when {
            UMBRELLA.containsMatchIn(normalized) -> AdviceTopic.RAIN
            HEAT_ADVICE.containsMatchIn(normalized) -> AdviceTopic.HEAT
            COLD_ADVICE.containsMatchIn(normalized) -> AdviceTopic.COLD
            PACKING.containsMatchIn(normalized) -> AdviceTopic.PACKING
            OUTDOOR.containsMatchIn(normalized) -> AdviceTopic.OUTDOOR
            else -> AdviceTopic.TRAVEL
        }

        return VoiceIntent.WeatherAdvice(location = locationFrom(normalized), topic = topic)
    }

    private fun isMoreAboutState(normalized: String): Boolean {
        return MORE.containsMatchIn(normalized) &&
            StateResolver.findIn(normalized) == null &&
            topicFor(normalized) == StateTopic.OVERVIEW
    }

    private fun isRecommend(normalized: String): Boolean {
        return RECOMMEND.containsMatchIn(normalized) &&
            StateResolver.findIn(normalized) == null
    }

    private fun recommendIntent(normalized: String): VoiceIntent.RecommendDestinations {
        return VoiceIntent.RecommendDestinations(
            category = categoryFor(normalized),
            month = monthFor(normalized)
        )
    }

    private fun categoryFor(normalized: String): DestinationCategory? {
        return when {
            BEACH.containsMatchIn(normalized) -> DestinationCategory.BEACH
            HILL.containsMatchIn(normalized) -> DestinationCategory.HILL_STATION
            WILDLIFE.containsMatchIn(normalized) -> DestinationCategory.WILDLIFE
            HERITAGE.containsMatchIn(normalized) -> DestinationCategory.HERITAGE
            SPIRITUAL.containsMatchIn(normalized) -> DestinationCategory.SPIRITUAL
            ADVENTURE.containsMatchIn(normalized) -> DestinationCategory.ADVENTURE
            FOOD_DESTINATION.containsMatchIn(normalized) -> DestinationCategory.FOOD
            else -> null
        }
    }

    private fun monthFor(normalized: String): Int? {
        val name = MONTH_PATTERN.find(normalized)?.groupValues?.getOrNull(1) ?: return null
        return MONTH_NUMBERS[name]
    }

    private fun isAboutState(normalized: String): Boolean {
        return ABOUT_CUE.containsMatchIn(normalized) ||
            topicFor(normalized) != StateTopic.OVERVIEW
    }

    private fun aboutIntent(normalized: String): VoiceIntent.AboutState {
        return VoiceIntent.AboutState(
            location = locationFrom(normalized),
            topic = topicFor(normalized)
        )
    }

    private fun topicFor(normalized: String): StateTopic {
        return when {
            BEST_TIME.containsMatchIn(normalized) -> StateTopic.BEST_TIME
            FOOD.containsMatchIn(normalized) -> StateTopic.FOOD
            CAPITAL.containsMatchIn(normalized) -> StateTopic.CAPITAL
            LANGUAGES.containsMatchIn(normalized) -> StateTopic.LANGUAGES
            FESTIVALS.containsMatchIn(normalized) -> StateTopic.FESTIVALS
            PLACES.containsMatchIn(normalized) -> StateTopic.PLACES
            REGION.containsMatchIn(normalized) -> StateTopic.REGION
            FAMOUS.containsMatchIn(normalized) -> StateTopic.FAMOUS
            FUN_FACT.containsMatchIn(normalized) -> StateTopic.FUN_FACT
            else -> StateTopic.OVERVIEW
        }
    }

    private fun isIdentity(normalized: String): Boolean {
        return IDENTITY.containsMatchIn(normalized)
    }

    private fun isHelp(normalized: String): Boolean {
        return HELP.containsMatchIn(normalized)
    }

    private fun isHowAreYou(normalized: String): Boolean {
        return HOW_ARE_YOU.containsMatchIn(normalized)
    }

    private fun isGreeting(normalized: String): Boolean {
        return GREETING.containsMatchIn(normalized)
    }

    private fun isThanks(normalized: String): Boolean {
        return THANKS.containsMatchIn(normalized)
    }

    private fun isGoodbye(normalized: String): Boolean {
        return GOODBYE.containsMatchIn(normalized)
    }

    private fun isCompliment(normalized: String): Boolean {
        return COMPLIMENT.containsMatchIn(normalized)
    }

    private fun isJoke(normalized: String): Boolean {
        return JOKE.containsMatchIn(normalized)
    }

    private fun dayCount(normalized: String): Int? {
        val match = DAY_COUNT.find(normalized) ?: DAY_HYPHEN.find(normalized)
        if (match != null) {
            val token = match.groupValues[1]
            return token.toIntOrNull() ?: DAY_WORDS[token]
        }

        return if (WEEK.containsMatchIn(normalized)) MAX_FORECAST_DAYS else null
    }

    private fun locationFrom(normalized: String): String? {
        val knownState = StateResolver.findIn(normalized)?.name
        if (knownState != null) {
            return knownState
        }

        val captured = PREPOSITION.find(normalized)?.groupValues?.getOrNull(1)
        return cleanLocation(captured ?: normalized)
    }

    private fun cleanLocation(raw: String): String? {
        val words = normalize(raw)
            .split(' ')
            .filter { word -> word.isNotEmpty() && word !in STOP_WORDS }

        val cleaned = words.joinToString(" ").trim()
        val hasLetter = cleaned.any { it.isLetter() }
        return cleaned.takeIf { it.length >= MIN_LOCATION_LENGTH && hasLetter }
    }

    private fun normalize(value: String): String {
        return value
            .lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace(NON_ALPHANUMERIC, " ")
            .replace(WHITESPACE, " ")
            .trim()
    }

    private companion object {
        const val DEFAULT_FORECAST_DAYS = 3
        const val MAX_FORECAST_DAYS = 7
        const val MIN_LOCATION_LENGTH = 2

        val REPEAT = Regex("\\b(repeat|say that again|say it again|what did you say|come again)\\b")
        val RESET = Regex("\\b(start over|new question|reset|forget that|forget it|clear that|clear it)\\b")
        val STATES = Regex("\\b(states?|union territories|territories)\\b")
        val LIST_SIGNAL = Regex("\\b(list|which|what|supported|available|support|show)\\b")
        val FORECAST = Regex("\\b(forecast|outlook)\\b")
        val TOMORROW = Regex("\\btomorrow\\b")
        val DAY_AFTER_TOMORROW = Regex("\\bday after tomorrow\\b")
        val WEEK = Regex("\\bweek\\b")
        val CURRENT = Regex(
            "\\b(weather|temperature|temp|humidity|wind|winds|rain|rainy|raining|hot|cold|" +
                "climate|conditions?)\\b"
        )
        val ABOUT_CUE = Regex(
            "\\b(tell me about|know about|describe|introduce|overview|information|info|about)\\b"
        )
        val BEST_TIME = Regex(
            "\\b(best time|right time|when to visit|season to visit|which month)\\b"
        )
        val FOOD = Regex(
            "\\b(foods?|cuisine|eat|dishes?|breakfast|lunch|dinner|sweets?|snacks?)\\b"
        )
        val CAPITAL = Regex("\\bcapital\\b")
        val LANGUAGES = Regex("\\b(languages?|speak|spoken|dialects?)\\b")
        val FESTIVALS = Regex("\\b(festivals?|celebrate|celebrations?|fairs?)\\b")
        val PLACES = Regex(
            "\\b(places?|see|tourist|attractions?|sightseeing|must-see|explore)\\b"
        )
        val REGION = Regex("\\b(where is|region|located|location)\\b")
        val FAMOUS = Regex("\\b(famous|known for|speciality|specialty|special|popular)\\b")
        val FUN_FACT = Regex("\\b(fun fact|interesting|facts?)\\b")
        val IDENTITY = Regex(
            "\\b(who are you|what are you|your name|about yourself|about you)\\b"
        )
        val HELP = Regex(
            "\\b(help|what can you do|capabilities|features|what do you do|how do you work|" +
                "what else can you do|what else do you do)\\b"
        )
        val HOW_ARE_YOU = Regex(
            "\\b(how are you|how is it going|how is everything|what is up|whats up)\\b"
        )
        val GREETING = Regex(
            "^(hi|hello|hey|namaste|namaskar|greetings|good morning|good afternoon|" +
                "good evening)\\b"
        )
        val THANKS = Regex(
            "\\b(thanks|thank you|thankyou|thx|appreciate it|much appreciated)\\b"
        )
        val GOODBYE = Regex(
            "\\b(bye|goodbye|good bye|see you|good night|take care)\\b"
        )
        val COMPLIMENT = Regex(
            "\\b(you are (great|awesome|amazing|cool|smart|helpful|lovely|the best)|" +
                "good job|well done|nice work|i like you)\\b"
        )
        val JOKE = Regex("\\b(joke|make me laugh|something funny)\\b")
        val COMPARE_CUE = Regex("\\b(compare|comparison|versus|vs|between|difference)\\b")
        val COMPARE_METRIC = Regex(
            "\\b(hotter|cooler|colder|warmer|wetter|wettest|rainier|drier|dryer|" +
                "more humid|less humid|humidity difference)\\b"
        )
        val COOLER = Regex("\\b(cooler|colder|lowest|minimum)\\b")
        val WARMER = Regex("\\b(warmer|hotter|warmest|hottest|highest)\\b")
        val WETTER = Regex("\\b(wetter|wettest|more humid|rainier|rainiest)\\b")
        val DRIER = Regex("\\b(drier|dryer|driest|less humid)\\b")
        val UMBRELLA = Regex("\\b(umbrella|raincoat|rain coat)\\b")
        val HEAT_ADVICE = Regex("\\b(too hot|heat|sunstroke|sunburn|sunscreen)\\b")
        val COLD_ADVICE = Regex("\\b(too cold|chilly|jacket|sweater|warm clothes|snow gear)\\b")
        val PACKING = Regex("\\b(pack|packing|wear|clothing|clothes|carry|bring)\\b")
        val OUTDOOR = Regex("\\b(go outside|go out|good day for|good day to|picnic|outing)\\b")
        val TRAVEL_ADVICE = Regex(
            "\\b(should i (visit|travel)|is it a good time|worth visiting|good time to visit)\\b"
        )
        val MORE = Regex(
            "\\b(tell me more|more about (it|that|this)|what else|anything else|go on|" +
                "keep going|continue)\\b"
        )
        val RECOMMEND = Regex(
            "\\b(where should i (go|visit|travel)|where to (go|visit|travel)|suggest|" +
                "recommend|destination|holiday|vacation|weekend trip|trip idea|somewhere)\\b"
        )
        val BEACH = Regex("\\b(beach|beaches|coastal|coast|island|seaside)\\b")
        val HILL = Regex("\\b(hill station|hill stations|hills|mountain|mountains|snowy|snow)\\b")
        val WILDLIFE = Regex("\\b(wildlife|safari|national park|tiger|jungle)\\b")
        val HERITAGE = Regex(
            "\\b(heritage|history|historic|fort|forts|palace|palaces|monuments?)\\b"
        )
        val SPIRITUAL = Regex("\\b(spiritual|pilgrimage|temple|temples|religious)\\b")
        val ADVENTURE = Regex("\\b(adventure|trek|trekking|hiking|rafting|paragliding)\\b")
        val FOOD_DESTINATION = Regex("\\b(food|foodie|cuisine|culinary)\\b")
        val MONTH_PATTERN = Regex(
            "\\b(january|february|march|april|may|june|july|august|september|october|" +
                "november|december)\\b"
        )
        val DAY_COUNT = Regex(
            "\\b(\\d+|one|two|three|four|five|six|seven)\\s+days?\\b"
        )
        val DAY_HYPHEN = Regex(
            "\\b(\\d+|one|two|three|four|five|six|seven)[ -]day\\b"
        )
        val PREPOSITION = Regex("\\b(?:in|for|at|about)\\s+([a-z0-9 &]+)$")
        val NON_ALPHANUMERIC = Regex("[^a-z0-9 ]")
        val WHITESPACE = Regex("\\s+")

        val DAY_WORDS = mapOf(
            "one" to 1,
            "two" to 2,
            "three" to 3,
            "four" to 4,
            "five" to 5,
            "six" to 6,
            "seven" to 7
        )

        val MONTH_NUMBERS = mapOf(
            "january" to 1,
            "february" to 2,
            "march" to 3,
            "april" to 4,
            "may" to 5,
            "june" to 6,
            "july" to 7,
            "august" to 8,
            "september" to 9,
            "october" to 10,
            "november" to 11,
            "december" to 12
        )

        val STOP_WORDS = setOf(
            "a", "about", "advice", "afternoon", "again", "am", "an", "and", "anything", "at",
            "appreciate", "april", "attraction", "attractions", "august", "available",
            "awesome", "be", "beach", "beaches", "best", "between", "bring", "bye", "can",
            "capital", "care", "carry", "celebrate", "celebration", "celebrations", "check",
            "chilly", "climate", "clothes", "clothing", "coast", "coastal", "cold", "colder",
            "compare", "comparison", "condition", "conditions", "cooler", "could", "cuisine",
            "current", "currently", "day", "days", "december", "describe", "destination",
            "dialect", "dialects", "difference", "dinner", "dishes", "do", "does", "drier",
            "dryer", "eat", "evening", "explore", "fact", "facts", "fair", "fairs", "famous",
            "features", "february", "festival", "festivals", "food", "foods", "for",
            "forecast", "forget", "fort", "forts", "friday", "get", "give", "go", "good",
            "goodbye", "greetings", "heat", "hello", "help", "heritage", "hey", "hi", "hike",
            "hiking", "hill", "hills", "historic", "history", "holiday", "hot", "hotter",
            "how", "humid", "humidity", "i", "in", "info", "information", "interesting",
            "introduce", "is", "island", "it", "its", "jacket", "january", "joke", "july",
            "june", "jungle", "know", "known", "language", "languages", "like", "list",
            "located", "location", "lunch", "march", "may", "me", "monday", "monsoon", "monuments",
            "morning", "mountain", "mountains", "much", "must", "my", "name", "namaskar",
            "namaste", "national", "new", "next", "nice", "night", "november", "now", "of",
            "or", "outlook", "outside", "over", "overview", "pack", "packing", "palace",
            "palaces", "park", "picnic", "pilgrimage", "place", "places", "please", "popular",
            "question", "rain", "raincoat", "rainier", "raining", "rainy", "rafting",
            "recommend", "region", "religious", "repeat", "reset", "right", "s", "safari",
            "saturday", "say", "seaside", "see", "september", "should", "show", "sightseeing",
            "smart", "snack", "snacks", "snow", "snowy", "something", "speak", "special",
            "speciality", "specialty", "spiritual", "spoken", "start", "state", "states",
            "suggest", "sunday", "sunburn", "sunscreen", "support", "supported", "sweater",
            "sweet", "sweets", "take", "tell", "temperature", "temp", "temple", "temples",
            "territories", "territory", "thank", "thanks", "thankyou", "that", "the", "there",
            "things", "this", "thursday", "thx", "tiger", "time", "to", "today", "tomorrow",
            "tonight", "tourist", "travel", "trek", "trekking", "trip", "tuesday", "umbrella",
            "union", "up", "us", "vacation", "versus", "visit", "vs", "warmer", "weather",
            "wear", "wednesday", "week", "weekend", "well", "what", "whats", "when", "where",
            "which", "wildlife", "will", "wind", "winds", "work", "worth", "would", "you",
            "your", "yourself"
        )
    }
}
