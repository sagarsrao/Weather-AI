package com.example.myapplication.voice

import com.example.myapplication.appfunctions.StateResolver
import com.example.myapplication.appfunctions.WeatherAppFunctions
import com.example.myapplication.appfunctions.WeatherComparisonResult
import com.example.myapplication.appfunctions.WeatherQueryException
import com.example.myapplication.model.DestinationCategory
import com.example.myapplication.model.StateInfo
import com.example.myapplication.model.StateKnowledge
import java.util.Calendar

/**
 * Resolves a spoken request to weather data or a friendly state guide, keeps short conversation
 * context, and composes the reply.
 *
 * Both the in-app microphone and (indirectly) future UI actions can use this class, so validation
 * and reply wording stay consistent.
 */
@Suppress("TooManyFunctions")
class VoiceCommandHandler(
    private val weatherFunctions: WeatherAppFunctions,
    private val parser: VoiceCommandParser = VoiceCommandParser(),
    private val composer: ResponseComposer = ResponseComposer(),
    private val monthProvider: () -> Int = { Calendar.getInstance().get(Calendar.MONTH) + 1 }
) {

    private var context = ConversationContext()
    private var jokeIndex = 0

    suspend fun handle(transcript: String): VoiceOutcome {
        return dispatch(parser.parse(transcript))
    }

    private suspend fun dispatch(intent: VoiceIntent): VoiceOutcome {
        return when (intent) {
            VoiceIntent.Repeat -> repeatLast()
            VoiceIntent.Reset -> reset()
            VoiceIntent.ListStates -> listStates()
            is VoiceIntent.CurrentWeather -> currentWeather(intent.location)
            is VoiceIntent.Forecast -> forecast(intent.location, intent.days, intent.startOffset)
            is VoiceIntent.CompareWeather -> compareWeather(
                firstLocation = intent.firstLocation,
                secondLocation = intent.secondLocation,
                metric = intent.metric
            )
            is VoiceIntent.WeatherAdvice -> weatherAdvice(intent.location, intent.topic)
            is VoiceIntent.RecommendDestinations -> recommend(intent.category, intent.month)
            is VoiceIntent.AboutState -> aboutState(intent.location, intent.topic)
            VoiceIntent.MoreAboutState -> moreAboutState()
            is VoiceIntent.ResolveLocation -> resolveLocation(intent.location)
            else -> socialIntent(intent)
        }
    }

    private suspend fun socialIntent(intent: VoiceIntent): VoiceOutcome {
        return when (intent) {
            VoiceIntent.Greeting -> social(composer.greeting())
            VoiceIntent.HowAreYou -> social(composer.howAreYou())
            VoiceIntent.Thanks -> social(composer.thanks())
            VoiceIntent.Goodbye -> social(composer.goodbye)
            VoiceIntent.Help -> social(composer.help())
            VoiceIntent.Identity -> social(composer.identity())
            VoiceIntent.Compliment -> social(composer.compliment)
            VoiceIntent.Joke -> social(composer.joke(jokeIndex++))
            else -> VoiceOutcome.Clarification(VoiceMessages.UNKNOWN)
        }
    }

    private suspend fun currentWeather(location: String?): VoiceOutcome {
        val state = stateFor(location) ?: return stateProblem(location)

        return try {
            val text = composer.currentWeather(weatherFunctions.getCurrentWeather(state.name))
            context = context.copy(
                lastStateName = state.name,
                lastStateInfo = state,
                lastRequest = ConversationContext.WeatherRequest.Current,
                lastTopic = null,
                lastSpokenText = text
            )
            VoiceOutcome.Answer(text, state.name)
        } catch (exception: WeatherQueryException) {
            failure(exception, state.name)
        }
    }

    private suspend fun forecast(
        location: String?,
        days: Int,
        startOffset: Int
    ): VoiceOutcome {
        val state = stateFor(location) ?: return stateProblem(location)
        val requestDays = (startOffset + days).coerceIn(1, MAX_FORECAST_DAYS)

        return try {
            val result = weatherFunctions.getForecast(state.name, requestDays)
            val text = composer.forecast(result, startOffset)
            context = context.copy(
                lastStateName = state.name,
                lastStateInfo = state,
                lastRequest = ConversationContext.WeatherRequest.Forecast(days, startOffset),
                lastTopic = null,
                lastSpokenText = text
            )
            VoiceOutcome.Answer(text, state.name)
        } catch (exception: WeatherQueryException) {
            failure(exception, state.name)
        }
    }

    private suspend fun compareWeather(
        firstLocation: String?,
        secondLocation: String?,
        metric: ComparisonMetric
    ): VoiceOutcome {
        val first = firstLocation?.let(StateResolver::resolve)
        val second = secondLocation?.let(StateResolver::resolve)

        return when {
            firstLocation == null || secondLocation == null ->
                VoiceOutcome.Clarification(composer.missingComparison())
            first == null ->
                VoiceOutcome.Clarification(composer.stateNotFound(firstLocation))
            second == null ->
                VoiceOutcome.Clarification(composer.stateNotFound(secondLocation))
            first.name == second.name ->
                VoiceOutcome.Clarification(composer.sameStateComparison())
            else -> compareResolved(first, second, metric)
        }
    }

    private suspend fun compareResolved(
        first: StateInfo,
        second: StateInfo,
        metric: ComparisonMetric
    ): VoiceOutcome {
        return try {
            val result = weatherFunctions.compareWeather(first.name, second.name)
            val text = composer.comparison(result, metric)
            val target = comparisonTarget(result, metric)
            val targetState = StateResolver.resolve(target) ?: first

            context = context.copy(
                lastStateName = targetState.name,
                lastStateInfo = targetState,
                lastRequest = ConversationContext.WeatherRequest.Current,
                lastTopic = null,
                lastSpokenText = text
            )
            VoiceOutcome.Answer(text, targetState.name)
        } catch (exception: WeatherQueryException) {
            failure(exception, first.name)
        }
    }

    private fun comparisonTarget(
        result: WeatherComparisonResult,
        metric: ComparisonMetric
    ): String {
        val first = result.first
        val second = result.second
        return when (metric) {
            ComparisonMetric.WARMER, ComparisonMetric.GENERAL -> result.warmerState
            ComparisonMetric.COOLER -> if (result.warmerState == first.stateName) {
                second.stateName
            } else {
                first.stateName
            }
            ComparisonMetric.WETTER ->
                if (first.humidityPercent >= second.humidityPercent) {
                    first.stateName
                } else {
                    second.stateName
                }
            ComparisonMetric.DRIER ->
                if (first.humidityPercent <= second.humidityPercent) {
                    first.stateName
                } else {
                    second.stateName
                }
        }
    }

    private suspend fun weatherAdvice(
        location: String?,
        topic: AdviceTopic
    ): VoiceOutcome {
        val state = stateFor(location) ?: return stateProblem(location)

        return try {
            val result = weatherFunctions.getCurrentWeather(state.name)
            val text = composer.advice(
                result = result,
                profile = StateKnowledge.profileFor(state.name),
                topic = topic,
                month = monthProvider()
            )
            context = context.copy(
                lastStateName = state.name,
                lastStateInfo = state,
                lastRequest = ConversationContext.WeatherRequest.Current,
                lastTopic = null,
                lastSpokenText = text
            )
            VoiceOutcome.Answer(text, state.name)
        } catch (exception: WeatherQueryException) {
            failure(exception, state.name)
        }
    }

    private fun recommend(category: DestinationCategory?, month: Int?): VoiceOutcome {
        val chosenMonth = (month ?: monthProvider()).coerceIn(1, MAX_MONTH)
        val profiles = StateKnowledge.recommendations(category, chosenMonth)
        val text = composer.recommendations(profiles, category, chosenMonth)

        val first = profiles.firstOrNull()
            ?: return VoiceOutcome.Clarification(text)
        val stateInfo = StateResolver.resolve(first.stateName)

        context = context.copy(
            lastStateName = first.stateName,
            lastStateInfo = stateInfo,
            lastRequest = ConversationContext.WeatherRequest.Current,
            lastTopic = null,
            lastSpokenText = text
        )
        return VoiceOutcome.Answer(text, first.stateName)
    }

    private fun moreAboutState(): VoiceOutcome {
        val state = context.lastStateInfo
        val profile = state?.let { StateKnowledge.profileFor(it.name) }

        return when {
            state == null -> VoiceOutcome.Clarification(composer.missingStateForInfo())
            profile == null -> VoiceOutcome.Clarification(composer.dataUnavailable(state.name))
            else -> {
                val topic = nextTopic(context.lastTopic)
                val text = composer.aboutState(profile, topic)
                context = context.copy(
                    lastStateName = state.name,
                    lastStateInfo = state,
                    lastTopic = topic,
                    lastSpokenText = text
                )
                VoiceOutcome.Answer(text, state.name)
            }
        }
    }

    private fun nextTopic(previous: StateTopic?): StateTopic {
        val index = TOPIC_ORDER.indexOf(previous)
        return TOPIC_ORDER[(index + 1) % TOPIC_ORDER.size]
    }

    private suspend fun resolveLocation(location: String?): VoiceOutcome {
        return when (val request = context.lastRequest) {
            null -> aboutState(location, StateTopic.OVERVIEW)
            ConversationContext.WeatherRequest.Current -> currentWeather(location)
            is ConversationContext.WeatherRequest.Forecast -> forecast(
                location = location,
                days = request.days,
                startOffset = request.startOffset
            )
        }
    }

    private fun aboutState(location: String?, topic: StateTopic): VoiceOutcome {
        val state = stateFor(location)
        val profile = state?.let { StateKnowledge.profileFor(it.name) }

        return when {
            state == null -> VoiceOutcome.Clarification(
                if (location == null) {
                    composer.missingStateForInfo()
                } else {
                    composer.stateNotFound(location)
                }
            )
            profile == null -> VoiceOutcome.Clarification(composer.dataUnavailable(state.name))
            else -> {
                val text = composer.aboutState(profile, topic)
                context = context.copy(
                    lastStateName = state.name,
                    lastStateInfo = state,
                    lastTopic = topic,
                    lastSpokenText = text
                )
                VoiceOutcome.Answer(text, state.name)
            }
        }
    }

    private fun social(text: String): VoiceOutcome {
        context = context.copy(lastSpokenText = text)
        return VoiceOutcome.Answer(text, stateName = null)
    }

    private suspend fun listStates(): VoiceOutcome {
        val text = composer.listStates(weatherFunctions.listSupportedStates())
        context = context.copy(lastSpokenText = text)
        return VoiceOutcome.Answer(text, stateName = null)
    }

    private fun repeatLast(): VoiceOutcome {
        val previous = context.lastSpokenText
            ?: return VoiceOutcome.Clarification(VoiceMessages.NOTHING_TO_REPEAT)
        return VoiceOutcome.Answer(previous, stateName = null)
    }

    private fun reset(): VoiceOutcome {
        context = ConversationContext()
        return VoiceOutcome.Clarification(VoiceMessages.RESET)
    }

    private fun stateFor(location: String?): StateInfo? {
        return if (location == null) {
            context.lastStateInfo
        } else {
            StateResolver.resolve(location)
        }
    }

    private fun stateProblem(location: String?): VoiceOutcome {
        val text = if (location == null) {
            VoiceMessages.MISSING_STATE
        } else {
            composer.stateNotFound(location)
        }
        return VoiceOutcome.Clarification(text)
    }

    private fun failure(
        exception: WeatherQueryException,
        stateName: String
    ): VoiceOutcome {
        val text = when (exception) {
            is WeatherQueryException.InvalidRequest -> VoiceMessages.MISSING_STATE
            is WeatherQueryException.StateNotFound -> composer.stateNotFound(stateName)
            is WeatherQueryException.DataUnavailable -> composer.dataUnavailable(stateName)
            is WeatherQueryException.ServiceFailure -> VoiceMessages.SERVICE_UNAVAILABLE
        }
        return VoiceOutcome.Clarification(text)
    }

    private companion object {
        const val MAX_FORECAST_DAYS = 7
        const val MAX_MONTH = 12

        val TOPIC_ORDER = listOf(
            StateTopic.CAPITAL,
            StateTopic.FAMOUS,
            StateTopic.FOOD,
            StateTopic.BEST_TIME,
            StateTopic.PLACES,
            StateTopic.LANGUAGES,
            StateTopic.FESTIVALS,
            StateTopic.REGION,
            StateTopic.FUN_FACT,
            StateTopic.OVERVIEW
        )
    }
}
