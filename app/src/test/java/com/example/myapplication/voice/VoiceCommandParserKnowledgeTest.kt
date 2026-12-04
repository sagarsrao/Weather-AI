package com.example.myapplication.voice

import com.example.myapplication.model.DestinationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserKnowledgeTest {

    private val parser = VoiceCommandParser()

    @Test
    fun aboutState_overview() {
        val intent = parser.parse("tell me about Kerala") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.OVERVIEW, intent.topic)
    }

    @Test
    fun aboutState_capital() {
        val intent = parser.parse("what is the capital of Kerala") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.CAPITAL, intent.topic)
    }

    @Test
    fun aboutState_bestTime() {
        val intent = parser.parse("when is the best time to visit Rajasthan") as
            VoiceIntent.AboutState

        assertEquals("Rajasthan", intent.location)
        assertEquals(StateTopic.BEST_TIME, intent.topic)
    }

    @Test
    fun aboutState_foodWinsOverFamous() {
        val intent = parser.parse("what food is Kerala famous for") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.FOOD, intent.topic)
    }

    @Test
    fun aboutState_languages() {
        val intent = parser.parse("which languages are spoken in Kerala") as
            VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.LANGUAGES, intent.topic)
    }

    @Test
    fun aboutState_festivals() {
        val intent = parser.parse("festivals in Kerala") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.FESTIVALS, intent.topic)
    }

    @Test
    fun aboutState_places() {
        val intent = parser.parse("places to visit in Kerala") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.PLACES, intent.topic)
    }

    @Test
    fun aboutState_region() {
        val intent = parser.parse("where is Kerala") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.REGION, intent.topic)
    }

    @Test
    fun aboutState_famous() {
        val intent = parser.parse("what is Kerala famous for") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.FAMOUS, intent.topic)
    }

    @Test
    fun aboutState_funFact() {
        val intent = parser.parse("tell me a fun fact about Kerala") as VoiceIntent.AboutState

        assertEquals("Kerala", intent.location)
        assertEquals(StateTopic.FUN_FACT, intent.topic)
    }

    @Test
    fun aboutState_withoutLocationUsesContextLater() {
        val intent = parser.parse("what is the capital") as VoiceIntent.AboutState

        assertEquals(null, intent.location)
        assertEquals(StateTopic.CAPITAL, intent.topic)
    }

    @Test
    fun identity_beatsAboutYourself() {
        assertEquals(VoiceIntent.Identity, parser.parse("tell me about yourself"))
        assertEquals(VoiceIntent.Identity, parser.parse("who are you?"))
        assertEquals(VoiceIntent.Identity, parser.parse("what's your name?"))
    }

    @Test
    fun socialPhrasesAreRecognized() {
        assertEquals(VoiceIntent.Greeting, parser.parse("hello"))
        assertEquals(VoiceIntent.Greeting, parser.parse("good morning"))
        assertEquals(VoiceIntent.Greeting, parser.parse("namaste"))
        assertEquals(VoiceIntent.HowAreYou, parser.parse("how are you?"))
        assertEquals(VoiceIntent.Thanks, parser.parse("thanks for the help"))
        assertEquals(VoiceIntent.Goodbye, parser.parse("bye"))
        assertEquals(VoiceIntent.Goodbye, parser.parse("good night"))
        assertEquals(VoiceIntent.Compliment, parser.parse("you are awesome"))
        assertEquals(VoiceIntent.Joke, parser.parse("tell me a joke"))
        assertEquals(VoiceIntent.Help, parser.parse("what can you do?"))
    }

    @Test
    fun weatherStillWinsWhenBothAreRequested() {
        val current = parser.parse("tell me about the weather in Kerala")
        assertTrue(current is VoiceIntent.CurrentWeather)

        val forecast = parser.parse("forecast and food in Kerala")
        assertTrue(forecast is VoiceIntent.Forecast)
    }

    @Test
    fun compare_parsesTwoStates() {
        val intent = parser.parse("compare the weather in Kerala and Goa") as
            VoiceIntent.CompareWeather

        assertEquals("Kerala", intent.firstLocation)
        assertEquals("Goa", intent.secondLocation)
        assertEquals(ComparisonMetric.GENERAL, intent.metric)
    }

    @Test
    fun compare_parsesHotterMetricAndCityAliases() {
        val intent = parser.parse("which is hotter, Mumbai or Bengaluru?") as
            VoiceIntent.CompareWeather

        assertEquals("Maharashtra", intent.firstLocation)
        assertEquals("Karnataka", intent.secondLocation)
        assertEquals(ComparisonMetric.WARMER, intent.metric)
    }

    @Test
    fun compare_parsesCoolerAndHumidityMetrics() {
        assertEquals(
            ComparisonMetric.COOLER,
            (parser.parse("which is cooler, Delhi or Shimla") as VoiceIntent.CompareWeather).metric
        )
        assertEquals(
            ComparisonMetric.WETTER,
            (parser.parse("is it wetter in Kerala or Goa") as VoiceIntent.CompareWeather).metric
        )
        assertEquals(
            ComparisonMetric.DRIER,
            (parser.parse("which is drier, Rajasthan or Kerala") as VoiceIntent.CompareWeather).metric
        )
    }

    @Test
    fun compare_withOnePlaceLeavesTheOtherMissing() {
        val intent = parser.parse("compare Kerala and Atlantis") as VoiceIntent.CompareWeather

        assertEquals("Kerala", intent.firstLocation)
        assertEquals(null, intent.secondLocation)
    }

    @Test
    fun advice_parsesUmbrellaHeatColdAndPacking() {
        assertEquals(
            AdviceTopic.RAIN,
            (parser.parse("should I carry an umbrella in Kerala?") as
                VoiceIntent.WeatherAdvice).topic
        )
        assertEquals(
            AdviceTopic.HEAT,
            (parser.parse("is it too hot in Delhi?") as VoiceIntent.WeatherAdvice).topic
        )
        assertEquals(
            AdviceTopic.COLD,
            (parser.parse("is it too cold in Shimla?") as VoiceIntent.WeatherAdvice).topic
        )
        assertEquals(
            AdviceTopic.PACKING,
            (parser.parse("what should I pack for Rajasthan?") as
                VoiceIntent.WeatherAdvice).topic
        )
    }

    @Test
    fun advice_parsesOutdoorAndTravelQuestions() {
        val outdoor = parser.parse("can I go outside in Goa?") as VoiceIntent.WeatherAdvice
        val travel = parser.parse("is it a good time to visit Kerala?") as
            VoiceIntent.WeatherAdvice

        assertEquals(AdviceTopic.OUTDOOR, outdoor.topic)
        assertEquals("Goa", outdoor.location)
        assertEquals(AdviceTopic.TRAVEL, travel.topic)
        assertEquals("Kerala", travel.location)
    }

    @Test
    fun recommendation_parsesCategoryAndMonth() {
        val december = parser.parse("where should I go in December?") as
            VoiceIntent.RecommendDestinations
        val beach = parser.parse("suggest a beach destination") as
            VoiceIntent.RecommendDestinations
        val hills = parser.parse("recommend a hill station for January") as
            VoiceIntent.RecommendDestinations

        assertEquals(12, december.month)
        assertEquals(null, december.category)
        assertEquals(DestinationCategory.BEACH, beach.category)
        assertEquals(DestinationCategory.HILL_STATION, hills.category)
        assertEquals(1, hills.month)
    }

    @Test
    fun recommendation_coversRemainingCategories() {
        val cases = mapOf(
            "suggest a heritage trip" to DestinationCategory.HERITAGE,
            "recommend a wildlife holiday" to DestinationCategory.WILDLIFE,
            "somewhere spiritual please" to DestinationCategory.SPIRITUAL,
            "suggest an adventure trip" to DestinationCategory.ADVENTURE,
            "recommend a food holiday" to DestinationCategory.FOOD
        )

        cases.forEach { (transcript, expected) ->
            val intent = parser.parse(transcript) as VoiceIntent.RecommendDestinations
            assertEquals(transcript, expected, intent.category)
        }
    }

    @Test
    fun moreAboutState_parsesFollowUps() {
        assertEquals(VoiceIntent.MoreAboutState, parser.parse("tell me more"))
        assertEquals(VoiceIntent.MoreAboutState, parser.parse("what else?"))
        assertEquals(VoiceIntent.MoreAboutState, parser.parse("more about it"))
    }

    @Test
    fun moreAboutState_doesNotStealTopicOrLocationQuestions() {
        assertTrue(parser.parse("tell me more about its food") is VoiceIntent.AboutState)
        assertTrue(parser.parse("tell me more about Kerala") is VoiceIntent.AboutState)
        assertEquals(VoiceIntent.Help, parser.parse("what else can you do?"))
    }

    @Test
    fun recommendation_doesNotStealStatePlaceQuestions() {
        val intent = parser.parse("suggest places to visit in Kerala")

        assertTrue(intent is VoiceIntent.AboutState)
        assertEquals(StateTopic.PLACES, (intent as VoiceIntent.AboutState).topic)
    }
}
