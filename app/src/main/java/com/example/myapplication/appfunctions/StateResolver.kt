package com.example.myapplication.appfunctions

import com.example.myapplication.model.StateInfo
import com.example.myapplication.model.indianStates
import java.util.Locale

/**
 * Resolves free-form state and city names to a supported [StateInfo].
 *
 * Resolution order is exact match, known alias, then a small edit-distance match so typos such as
 * "Kerela" or "Rajastan" still work for voice input.
 */
object StateResolver {

    private val NON_ALPHANUMERIC = Regex("[^a-z0-9 ]")
    private val WHITESPACE = Regex("\\s+")
    private const val MIN_FUZZY_LENGTH = 5
    private const val MAX_EDIT_DISTANCE = 2

    private val aliases: Map<String, String> = mapOf(
        "jammu and kashmir" to "Jammu & Kashmir",
        "j&k" to "Jammu & Kashmir",
        "orissa" to "Odisha",
        "uttaranchal" to "Uttarakhand",
        "nct of delhi" to "Delhi",
        "new delhi" to "Delhi",
        // Tourist towns and landmarks. These resolve to the state that contains them.
        "agra" to "Uttar Pradesh",
        "ayodhya" to "Uttar Pradesh",
        "mathura" to "Uttar Pradesh",
        "vrindavan" to "Uttar Pradesh",
        "amritsar" to "Punjab",
        "ludhiana" to "Punjab",
        "udaipur" to "Rajasthan",
        "jaisalmer" to "Rajasthan",
        "pushkar" to "Rajasthan",
        "mount abu" to "Rajasthan",
        "ranthambore" to "Rajasthan",
        "manali" to "Himachal Pradesh",
        "dharamshala" to "Himachal Pradesh",
        "kullu" to "Himachal Pradesh",
        "kasol" to "Himachal Pradesh",
        "spiti" to "Himachal Pradesh",
        "nainital" to "Uttarakhand",
        "mussoorie" to "Uttarakhand",
        "rishikesh" to "Uttarakhand",
        "haridwar" to "Uttarakhand",
        "kedarnath" to "Uttarakhand",
        "badrinath" to "Uttarakhand",
        "auli" to "Uttarakhand",
        "jim corbett" to "Uttarakhand",
        "darjeeling" to "West Bengal",
        "siliguri" to "West Bengal",
        "shantiniketan" to "West Bengal",
        "ooty" to "Tamil Nadu",
        "kodaikanal" to "Tamil Nadu",
        "madurai" to "Tamil Nadu",
        "rameswaram" to "Tamil Nadu",
        "kanyakumari" to "Tamil Nadu",
        "puri" to "Odisha",
        "konark" to "Odisha",
        "cuttack" to "Odisha",
        "chilika" to "Odisha",
        "mahabaleshwar" to "Maharashtra",
        "lonavala" to "Maharashtra",
        "nagpur" to "Maharashtra",
        "nashik" to "Maharashtra",
        "hampi" to "Karnataka",
        "coorg" to "Karnataka",
        "mangaluru" to "Karnataka",
        "munnar" to "Kerala",
        "alleppey" to "Kerala",
        "alappuzha" to "Kerala",
        "wayanad" to "Kerala",
        "kozhikode" to "Kerala",
        "cherrapunji" to "Meghalaya",
        "dawki" to "Meghalaya",
        "mawlynnong" to "Meghalaya",
        "tawang" to "Arunachal Pradesh",
        "ziro" to "Arunachal Pradesh",
        "ziro valley" to "Arunachal Pradesh",
        "kaziranga" to "Assam",
        "majuli" to "Assam",
        "tezpur" to "Assam",
        "bodh gaya" to "Bihar",
        "nalanda" to "Bihar",
        "gaya" to "Bihar",
        "khajuraho" to "Madhya Pradesh",
        "gwalior" to "Madhya Pradesh",
        "ujjain" to "Madhya Pradesh",
        "jabalpur" to "Madhya Pradesh",
        "bandhavgarh" to "Madhya Pradesh",
        "sanchi" to "Madhya Pradesh",
        "pachmarhi" to "Madhya Pradesh",
        "bhuj" to "Gujarat",
        "somnath" to "Gujarat",
        "dwarka" to "Gujarat",
        "gir" to "Gujarat",
        "tirupati" to "Andhra Pradesh",
        "araku" to "Andhra Pradesh",
        "lepakshi" to "Andhra Pradesh",
        "gulmarg" to "Jammu & Kashmir",
        "pahalgam" to "Jammu & Kashmir",
        "nubra" to "Ladakh",
        "pangong" to "Ladakh",
        "hemis" to "Ladakh",
        "pelling" to "Sikkim",
        "tsomgo" to "Sikkim",
        "yumthang" to "Sikkim",
        "loktak" to "Manipur",
        "dzukou" to "Nagaland",
        "reiek" to "Mizoram",
        "neermahal" to "Tripura",
        "unakoti" to "Tripura",
        "warangal" to "Telangana",
        // Well-known cities. These resolve to the state that contains them.
        "mumbai" to "Maharashtra",
        "pune" to "Maharashtra",
        "bengaluru" to "Karnataka",
        "bangalore" to "Karnataka",
        "mysuru" to "Karnataka",
        "chennai" to "Tamil Nadu",
        "coimbatore" to "Tamil Nadu",
        "kolkata" to "West Bengal",
        "hyderabad" to "Telangana",
        "ahmedabad" to "Gujarat",
        "surat" to "Gujarat",
        "jaipur" to "Rajasthan",
        "jodhpur" to "Rajasthan",
        "lucknow" to "Uttar Pradesh",
        "varanasi" to "Uttar Pradesh",
        "bhopal" to "Madhya Pradesh",
        "indore" to "Madhya Pradesh",
        "patna" to "Bihar",
        "kochi" to "Kerala",
        "cochin" to "Kerala",
        "thiruvananthapuram" to "Kerala",
        "visakhapatnam" to "Andhra Pradesh",
        "vijayawada" to "Andhra Pradesh",
        "guwahati" to "Assam",
        "bhubaneswar" to "Odisha",
        "srinagar" to "Jammu & Kashmir",
        "leh" to "Ladakh",
        "shimla" to "Himachal Pradesh",
        "dehradun" to "Uttarakhand",
        "ranchi" to "Jharkhand",
        "raipur" to "Chhattisgarh",
        "panaji" to "Goa",
        "gandhinagar" to "Gujarat",
        "gangtok" to "Sikkim",
        "shillong" to "Meghalaya",
        "imphal" to "Manipur",
        "aizawl" to "Mizoram",
        "kohima" to "Nagaland",
        "agartala" to "Tripura",
        "itanagar" to "Arunachal Pradesh"
    )

    private val canonicalByNormalizedName: Map<String, StateInfo> =
        indianStates.associateBy { normalize(it.name) }

    private val canonicalByAlias: Map<String, StateInfo> =
        aliases.mapNotNull { (alias, canonical) ->
            canonicalByNormalizedName[normalize(canonical)]?.let { normalize(alias) to it }
        }.toMap()

    private val searchableTerms: List<Pair<String, StateInfo>> by lazy {
        val terms = mutableListOf<Pair<String, StateInfo>>()
        canonicalByNormalizedName.forEach { (name, state) -> terms += name to state }
        canonicalByAlias.forEach { (alias, state) -> terms += alias to state }
        terms.sortedByDescending { (term, _) -> term.length }
    }

    fun allNames(): List<String> = indianStates.map { it.name }

    /**
     * Finds the first supported state or city mentioned anywhere in [text].
     *
     * Longer names win over shorter ones so "Jammu and Kashmir" is not read as "Kashmir".
     */
    fun findIn(text: String): StateInfo? = findAllIn(text).firstOrNull()

    /**
     * Finds every supported state or city mention in [text], in spoken order.
     *
     * Used by comparisons such as "compare Kerala and Goa" and by destination questions. Mentions
     * that overlap are collapsed so "New Delhi" is not also read as "Delhi".
     */
    fun findAllIn(text: String): List<StateInfo> {
        val normalized = normalize(text)
        if (normalized.isEmpty()) {
            return emptyList()
        }

        val matches = searchableTerms
            .mapNotNull { (term, state) ->
                val start = wordIndex(normalized, term) ?: return@mapNotNull null
                TermMatch(start, start + term.length, state)
            }
            .sortedWith(compareBy({ it.start }, { it.start - it.end }))

        val selected = mutableListOf<TermMatch>()
        matches.forEach { candidate ->
            val overlaps = selected.any { existing ->
                candidate.start < existing.end && existing.start < candidate.end
            }
            if (!overlaps) {
                selected += candidate
            }
        }

        return selected.sortedBy { it.start }.map { it.state }
    }

    fun resolve(query: String): StateInfo? {
        val normalized = normalize(query)
        return if (normalized.isEmpty()) {
            null
        } else {
            canonicalByAlias[normalized]
                ?: canonicalByNormalizedName[normalized]
                ?: closestMatch(normalized)
        }
    }

    private fun closestMatch(normalized: String): StateInfo? {
        if (normalized.length < MIN_FUZZY_LENGTH) {
            return null
        }

        return canonicalByNormalizedName
            .asSequence()
            .filter { (name, _) ->
                name.length >= MIN_FUZZY_LENGTH &&
                    kotlin.math.abs(name.length - normalized.length) <= MAX_EDIT_DISTANCE
            }
            .map { (name, state) -> editDistance(normalized, name) to state }
            .filter { (distance, _) -> distance <= MAX_EDIT_DISTANCE }
            .minByOrNull { (distance, _) -> distance }
            ?.second
    }

    private fun wordIndex(text: String, term: String): Int? {
        val lastStart = text.length - term.length
        return (0..lastStart)
            .asSequence()
            .filter { index ->
                text.startsWith(term, index) &&
                    (index == 0 || text[index - 1] == ' ') &&
                    (index + term.length == text.length || text[index + term.length] == ' ')
            }
            .firstOrNull()
    }

    private fun normalize(value: String): String {
        return value
            .lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace(NON_ALPHANUMERIC, " ")
            .replace(WHITESPACE, " ")
            .trim()
    }

    private fun editDistance(left: String, right: String): Int {
        if (left == right) {
            return 0
        }

        var previous = IntArray(right.length + 1) { it }
        var current = IntArray(right.length + 1)

        left.forEachIndexed { leftIndex, leftChar ->
            current[0] = leftIndex + 1

            right.forEachIndexed { rightIndex, rightChar ->
                val substitutionCost = if (leftChar == rightChar) 0 else 1
                current[rightIndex + 1] = minOf(
                    current[rightIndex] + 1,
                    previous[rightIndex + 1] + 1,
                    previous[rightIndex] + substitutionCost
                )
            }

            val swap = previous
            previous = current
            current = swap
        }

        return previous[right.length]
    }

    private data class TermMatch(
        val start: Int,
        val end: Int,
        val state: StateInfo
    )
}
