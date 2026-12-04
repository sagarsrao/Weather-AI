package com.example.myapplication.model

import java.util.Locale

/**
 * Friendly, offline knowledge about an Indian state or union territory.
 *
 * The voice assistant uses this for non-weather questions, and the detail screen renders the same
 * profile so the spoken answer always has matching UI.
 */
data class StateProfile(
    val stateName: String,
    val capital: String,
    val region: String,
    val knownFor: String,
    val cuisine: String,
    val languages: String,
    val festivals: String,
    val bestTime: String,
    val places: List<String>,
    val funFact: String
) {
    val placesText: String
        get() = places.joinToString(", ")

    /**
     * Calendar months (1 = January) covered by [bestTime], used for seasonal recommendations.
     */
    val bestMonths: Set<Int>
        get() = StateKnowledge.monthsIn(bestTime)
}

/**
 * Holiday styles the assistant can recommend states for.
 */
enum class DestinationCategory(val label: String) {
    BEACH("beach"),
    HILL_STATION("hill station"),
    HERITAGE("heritage"),
    WILDLIFE("wildlife"),
    SPIRITUAL("spiritual"),
    ADVENTURE("adventure"),
    FOOD("food")
}

/**
 * Curated profiles for every state and union territory supported by the app.
 */
object StateKnowledge {

    private val profiles: List<StateProfile> = listOf(
        StateProfile(
            stateName = "Andhra Pradesh",
            capital = "Amaravati",
            region = "southern",
            knownFor = "the sacred Tirupati temple, long coastlines, Kuchipudi dance, and spicy Andhra food",
            cuisine = "Andhra meals, pulihora, gongura pachadi, and pesara punugulu",
            languages = "Telugu",
            festivals = "Sankranti, Ugadi, and the Tirupati Brahmotsavam",
            bestTime = "October to March",
            places = listOf("Tirupati", "Visakhapatnam", "Araku Valley", "Lepakshi"),
            funFact = "it has one of the longest coastlines of any Indian state"
        ),
        StateProfile(
            stateName = "Arunachal Pradesh",
            capital = "Itanagar",
            region = "north-eastern",
            knownFor = "Himalayan landscapes, Tawang Monastery, the Ziro Valley, and warm tribal hospitality",
            cuisine = "thukpa, momos, bamboo-shoot dishes, and apong rice beer",
            languages = "Nyishi, Adi, Monpa, English, and Hindi",
            festivals = "Losar, Nyokum, Dree, and the Ziro Music Festival",
            bestTime = "October to April",
            places = listOf("Tawang", "Ziro Valley", "Namdapha National Park", "Bomdila"),
            funFact = "it is the first Indian state to see the sunrise every morning"
        ),
        StateProfile(
            stateName = "Assam",
            capital = "Dispur",
            region = "north-eastern",
            knownFor = "tea gardens, the one-horned rhinoceros of Kaziranga, the Brahmaputra river, and silk",
            cuisine = "masor tenga, pitha, khar, and a steaming cup of Assam tea",
            languages = "Assamese, Bodo, Bengali, and Hindi",
            festivals = "Bihu, Durga Puja, Me-Dam-Me-Phi, and the Ambubachi Mela",
            bestTime = "October to April",
            places = listOf("Kaziranga National Park", "Majuli", "Guwahati", "Tezpur"),
            funFact = "it is India's largest tea-growing region and produces about half the country's tea"
        ),
        StateProfile(
            stateName = "Bihar",
            capital = "Patna",
            region = "eastern",
            knownFor = "Bodh Gaya, ancient Nalanda, Madhubani painting, and the birthplace of Buddhism",
            cuisine = "litti chokha, sattu paratha, thekua, and khaja",
            languages = "Hindi, Maithili, Bhojpuri, and Magahi",
            festivals = "Chhath Puja, Sonepur Mela, Rajgir Mahotsav, and Pitru Paksha",
            bestTime = "October to March",
            places = listOf("Bodh Gaya", "Nalanda", "Rajgir", "Patna Sahib"),
            funFact = "Nalanda is home to the ruins of one of the world's oldest universities"
        ),
        StateProfile(
            stateName = "Chhattisgarh",
            capital = "Raipur",
            region = "central",
            knownFor = "the dramatic Chitrakote Falls, Bastar tribal culture, forests, and ancient temples",
            cuisine = "chila, faraa, aamat, and muthia",
            languages = "Hindi and Chhattisgarhi",
            festivals = "Bastar Dussehra, Hareli, and the Rajim Kumbh Mela",
            bestTime = "October to March",
            places = listOf("Chitrakote Falls", "Kanger Valley", "Jagdalpur", "Sirpur"),
            funFact = "Chitrakote Falls is often called the Niagara Falls of India"
        ),
        StateProfile(
            stateName = "Goa",
            capital = "Panaji",
            region = "western",
            knownFor = "sunny beaches, Portuguese-era churches, vibrant nightlife, and relaxed coastal charm",
            cuisine = "fish curry rice, vindaloo, xacuti, and bebinca",
            languages = "Konkani, Marathi, and English",
            festivals = "Carnival, Shigmo, the Feast of St Francis Xavier, and Diwali",
            bestTime = "November to February",
            places = listOf("Baga Beach", "Old Goa", "Dudhsagar Falls", "Palolem"),
            funFact = "it is the smallest Indian state by area, but it packs in a whole lot of coastline"
        ),
        StateProfile(
            stateName = "Gujarat",
            capital = "Gandhinagar",
            region = "western",
            knownFor = "Asiatic lions in Gir, the white salt desert of the Rann of Kutch, and colourful Garba nights",
            cuisine = "dhokla, thepla, fafda-jalebi, and undhiyu",
            languages = "Gujarati and Hindi",
            festivals = "Navratri, Uttarayan, Rann Utsav, and Janmashtami",
            bestTime = "November to February",
            places = listOf("Gir National Park", "Rann of Kutch", "Somnath", "Dwarka"),
            funFact = "it is the only place in the wild where Asiatic lions still live"
        ),
        StateProfile(
            stateName = "Haryana",
            capital = "Chandigarh",
            region = "northern",
            knownFor = "the Mahabharata heritage of Kurukshetra, fertile farmlands, and the Surajkund crafts fair",
            cuisine = "bajra khichdi, kachri ki sabzi, hara cholia, and sweet lassi",
            languages = "Hindi and Haryanvi",
            festivals = "Baisakhi, Teej, Surajkund Mela, and Karva Chauth",
            bestTime = "October to March",
            places = listOf("Kurukshetra", "Surajkund", "Sultanpur Bird Sanctuary", "Pinjore Gardens"),
            funFact = "Chandigarh is the shared capital of both Punjab and Haryana"
        ),
        StateProfile(
            stateName = "Himachal Pradesh",
            capital = "Shimla",
            region = "northern",
            knownFor = "snowy Himalayan hill stations, apple orchards, trekking trails, and Buddhist monasteries",
            cuisine = "chana madra, siddu, Himachali dham, and babru",
            languages = "Hindi and Pahari dialects",
            festivals = "Kullu Dussehra, Shivratri, Losar, and the Minjar Fair",
            bestTime = "March to June and September to November",
            places = listOf("Shimla", "Manali", "Spiti Valley", "Dharamshala"),
            funFact = "it is called Dev Bhoomi, the land of the gods, and is dotted with temples and monasteries"
        ),
        StateProfile(
            stateName = "Jharkhand",
            capital = "Ranchi",
            region = "eastern",
            knownFor = "waterfalls, sal forests, tribal traditions, and the industrial city of Jamshedpur",
            cuisine = "litti, dhuska, rugra, and malpua",
            languages = "Hindi, Santali, Mundari, and Kharia",
            festivals = "Sarhul, Karma, Tusu Parab, and Sohrai",
            bestTime = "October to March",
            places = listOf("Netarhat", "Betla National Park", "Dassam Falls", "Deoghar"),
            funFact = "its name means forest tract, and forests cover a large part of the state"
        ),
        StateProfile(
            stateName = "Karnataka",
            capital = "Bengaluru",
            region = "southern",
            knownFor = "the tech hub of Bengaluru, the ruins of Hampi, Mysore Palace, and fragrant coffee estates",
            cuisine = "bisi bele bath, masala dosa, Mysore pak, and filter coffee",
            languages = "Kannada",
            festivals = "Mysuru Dasara, Ugadi, Kambala, and the Pattadakal Dance Festival",
            bestTime = "October to March",
            places = listOf("Bengaluru", "Mysuru", "Hampi", "Coorg"),
            funFact = "Bengaluru is known as India's Silicon Valley, and Hampi is a UNESCO World Heritage Site"
        ),
        StateProfile(
            stateName = "Kerala",
            capital = "Thiruvananthapuram",
            region = "southern",
            knownFor = "backwaters, palm-lined beaches, Ayurveda, tea hills, and lush green landscapes",
            cuisine = "appam with stew, fish moilee, puttu, and a traditional Onam sadya",
            languages = "Malayalam",
            festivals = "Onam, Vishu, Thrissur Pooram, and the Attukal Pongala",
            bestTime = "September to March",
            places = listOf("Munnar", "Alleppey", "Kochi", "Wayanad"),
            funFact = "it is called God's Own Country and was the first Indian state to achieve full literacy"
        ),
        StateProfile(
            stateName = "Madhya Pradesh",
            capital = "Bhopal",
            region = "central",
            knownFor = "the temples of Khajuraho, tiger reserves, Sanchi's Buddhist stupas, and the Narmada river",
            cuisine = "poha-jalebi, bhutte ka kees, dal bafla, and mawa bati",
            languages = "Hindi",
            festivals = "Khajuraho Dance Festival, Lokrang, Narmada Jayanti, and Diwali",
            bestTime = "October to March",
            places = listOf("Khajuraho", "Bandhavgarh", "Sanchi", "Pachmarhi"),
            funFact = "it is called the Heart of India and is famous as the Tiger State"
        ),
        StateProfile(
            stateName = "Maharashtra",
            capital = "Mumbai",
            region = "western",
            knownFor = "Bollywood, the Ajanta and Ellora caves, Mumbai's energy, and grand " +
                "Ganesh Chaturthi celebrations",
            cuisine = "vada pav, misal pav, puran poli, and bombil fry",
            languages = "Marathi",
            festivals = "Ganesh Chaturthi, Gudi Padwa, Ganesh Visarjan, and the Ellora Ajanta Festival",
            bestTime = "October to March",
            places = listOf("Mumbai", "Ajanta and Ellora", "Lonavala", "Mahabaleshwar"),
            funFact = "Mumbai is India's financial capital, and the Ajanta caves are over 2,000 years old"
        ),
        StateProfile(
            stateName = "Manipur",
            capital = "Imphal",
            region = "north-eastern",
            knownFor = "Loktak Lake's floating islands, Manipuri dance, lush hills, and the game of polo",
            cuisine = "eromba, chamthong, ngari, and singju",
            languages = "Meitei (Manipuri) and English",
            festivals = "Yaoshang, Ningol Chakouba, and the Sangai Festival",
            bestTime = "October to March",
            places = listOf("Imphal", "Loktak Lake", "Ukhrul", "Keibul Lamjao"),
            funFact = "Manipur is believed to be the birthplace of modern polo"
        ),
        StateProfile(
            stateName = "Meghalaya",
            capital = "Shillong",
            region = "north-eastern",
            knownFor = "living root bridges, misty hills, caves, and some of the wettest places on Earth",
            cuisine = "jadoh, dohneiiong, pukhlein, and bamboo-shoot dishes",
            languages = "Khasi, Garo, and English",
            festivals = "Nongkrem, Wangala, Shad Suk Mynsiem, and the Cherry Blossom Festival",
            bestTime = "September to May",
            places = listOf("Shillong", "Cherrapunji", "Dawki", "Mawlynnong"),
            funFact = "its living root bridges are grown from tree roots and can take decades to form"
        ),
        StateProfile(
            stateName = "Mizoram",
            capital = "Aizawl",
            region = "north-eastern",
            knownFor = "rolling green hills, bamboo forests, Mizo music, and a strong community culture",
            cuisine = "bai, vawksa rep, koat pitha, and bamboo-shoot curry",
            languages = "Mizo and English",
            festivals = "Chapchar Kut, Mim Kut, Pawl Kut, and the Anthurium Festival",
            bestTime = "October to March",
            places = listOf("Aizawl", "Reiek", "Vantawng Falls", "Phawngpui"),
            funFact = "it consistently ranks among India's most literate states"
        ),
        StateProfile(
            stateName = "Nagaland",
            capital = "Kohima",
            region = "north-eastern",
            knownFor = "the Hornbill Festival, vibrant Naga tribes, misty hills, and dramatic folk traditions",
            cuisine = "smoked pork, axone, bamboo-shoot curry, and rice beer",
            languages = "English, Nagamese, and many Naga tribal languages",
            festivals = "Hornbill Festival, Sekrenyi, Moatsu, and Tuluni",
            bestTime = "October to May",
            places = listOf("Kohima", "Mokokchung", "Dzukou Valley", "Khonoma"),
            funFact = "the Hornbill Festival is proudly called the Festival of Festivals"
        ),
        StateProfile(
            stateName = "Odisha",
            capital = "Bhubaneswar",
            region = "eastern",
            knownFor = "the Jagannath Temple, Konark Sun Temple, Chilika Lake, and intricate Pattachitra art",
            cuisine = "dalma, pakhala, rasagola, and chhena poda",
            languages = "Odia",
            festivals = "Rath Yatra, Durga Puja, Konark Dance Festival, and Raja Parba",
            bestTime = "October to February",
            places = listOf("Puri", "Konark", "Bhubaneswar", "Chilika Lake"),
            funFact = "the soft, syrupy rasagola is believed to have originated in Odisha"
        ),
        StateProfile(
            stateName = "Punjab",
            capital = "Chandigarh",
            region = "northern",
            knownFor = "the Golden Temple, warm hospitality, bhangra music, and rich agricultural fields",
            cuisine = "sarson da saag, makki di roti, butter chicken, and amritsari kulcha",
            languages = "Punjabi",
            festivals = "Baisakhi, Lohri, Hola Mohalla, and Guru Purab",
            bestTime = "October to March",
            places = listOf("Amritsar", "Chandigarh", "Patiala", "Anandpur Sahib"),
            funFact = "its name means Land of Five Rivers, and the Golden Temple serves free " +
                "meals to thousands every day"
        ),
        StateProfile(
            stateName = "Rajasthan",
            capital = "Jaipur",
            region = "northern",
            knownFor = "royal palaces, desert forts, colourful markets, and the Thar Desert",
            cuisine = "dal baati churma, gatte ki sabzi, laal maas, and ker sangri",
            languages = "Hindi and Rajasthani dialects",
            festivals = "Pushkar Camel Fair, Desert Festival, Teej, and Gangaur",
            bestTime = "October to March",
            places = listOf("Jaipur", "Udaipur", "Jaisalmer", "Pushkar"),
            funFact = "it is the largest Indian state by area and is called the Land of Kings"
        ),
        StateProfile(
            stateName = "Sikkim",
            capital = "Gangtok",
            region = "north-eastern",
            knownFor = "Kanchenjunga views, peaceful monasteries, alpine lakes, and organic farming",
            cuisine = "momos, thukpa, gundruk, and sel roti",
            languages = "Nepali, Sikkimese, and English",
            festivals = "Losar, Saga Dawa, Pang Lhabsol, and the Sikkim Wine Festival",
            bestTime = "March to June and September to December",
            places = listOf("Gangtok", "Tsomgo Lake", "Pelling", "Yumthang Valley"),
            funFact = "it became India's first fully organic state"
        ),
        StateProfile(
            stateName = "Tamil Nadu",
            capital = "Chennai",
            region = "southern",
            knownFor = "magnificent temples, Bharatanatyam, Chettinad food, and the hill stations of the Nilgiris",
            cuisine = "idli, dosa, sambar, Chettinad chicken, and filter coffee",
            languages = "Tamil",
            festivals = "Pongal, Natyanjali, Karthigai Deepam, and the Chennai Music Season",
            bestTime = "November to February",
            places = listOf("Chennai", "Madurai", "Ooty", "Rameswaram"),
            funFact = "it is often called the Land of Temples, with thousands of ancient shrines across the state"
        ),
        StateProfile(
            stateName = "Telangana",
            capital = "Hyderabad",
            region = "southern",
            knownFor = "the Charminar, Hyderabadi biryani, Nizami heritage, and a booming tech scene",
            cuisine = "Hyderabadi biryani, haleem, mirchi ka salan, and double ka meetha",
            languages = "Telugu and Urdu",
            festivals = "Bathukamma, Bonalu, Ugadi, and the Deccan Festival",
            bestTime = "October to February",
            places = listOf("Hyderabad", "Warangal", "Ramappa Temple", "Nagarjuna Sagar"),
            funFact = "the Charminar was built in 1591 and the Ramappa Temple is a UNESCO World Heritage Site"
        ),
        StateProfile(
            stateName = "Tripura",
            capital = "Agartala",
            region = "north-eastern",
            knownFor = "the Ujjayanta Palace, Neermahal, bamboo craft, and green hills",
            cuisine = "mui borok, bamboo-shoot curry, berma, and chakhwi",
            languages = "Bengali and Kokborok",
            festivals = "Kharchi Puja, Neermahal Water Festival, Durga Puja, and Garia Puja",
            bestTime = "October to March",
            places = listOf("Agartala", "Neermahal", "Unakoti", "Udaipur"),
            funFact = "Neermahal is a royal palace built in the middle of a lake"
        ),
        StateProfile(
            stateName = "Uttar Pradesh",
            capital = "Lucknow",
            region = "northern",
            knownFor = "the Taj Mahal, the ghats of Varanasi, Awadhi cuisine, and deep spiritual history",
            cuisine = "galouti kebab, Awadhi biryani, petha, and lucknowi chaat",
            languages = "Hindi and Urdu",
            festivals = "Kumbh Mela, Diwali, Holi, and the Lucknow Mahotsav",
            bestTime = "October to March",
            places = listOf("Agra", "Varanasi", "Lucknow", "Ayodhya"),
            funFact = "it is India's most populous state and home to the Taj Mahal, one of the New Seven Wonders"
        ),
        StateProfile(
            stateName = "Uttarakhand",
            capital = "Dehradun",
            region = "northern",
            knownFor = "Himalayan pilgrimage routes, Rishikesh's yoga scene, wildlife, and the source of the Ganga",
            cuisine = "aloo ke gutke, kafuli, bal mithai, and bhatt ki churkani",
            languages = "Hindi, Garhwali, and Kumaoni",
            festivals = "Nanda Devi Raj Jat, Haridwar Kumbh, Harela, and Phool Dei",
            bestTime = "March to June and September to November",
            places = listOf("Rishikesh", "Nainital", "Kedarnath", "Jim Corbett National Park"),
            funFact = "it is called Dev Bhoomi, and the Ganga begins here at Gangotri"
        ),
        StateProfile(
            stateName = "West Bengal",
            capital = "Kolkata",
            region = "eastern",
            knownFor = "Durga Puja, Darjeeling tea, the Sundarbans, and a rich literary and artistic heritage",
            cuisine = "macher jhol, rasgulla, mishti doi, and kathi rolls",
            languages = "Bengali",
            festivals = "Durga Puja, Kali Puja, Poila Boishakh, and the Gangasagar Mela",
            bestTime = "October to March",
            places = listOf("Kolkata", "Darjeeling", "Sundarbans", "Shantiniketan"),
            funFact = "Kolkata's Durga Puja is a UNESCO Intangible Cultural Heritage, and India's first metro ran here"
        ),
        StateProfile(
            stateName = "Delhi",
            capital = "New Delhi",
            region = "northern",
            knownFor = "Mughal monuments, India Gate, Chandni Chowk street food, and the energy of the capital",
            cuisine = "chole bhature, butter chicken, chaat, and parathas",
            languages = "Hindi, English, Punjabi, and Urdu",
            festivals = "Diwali, Holi, Eid, Republic Day, and the Qutub Festival",
            bestTime = "October to March",
            places = listOf("Red Fort", "India Gate", "Qutub Minar", "Humayun's Tomb"),
            funFact = "Delhi has three UNESCO World Heritage Sites: Red Fort, Qutub Minar, and Humayun's Tomb"
        ),
        StateProfile(
            stateName = "Jammu & Kashmir",
            capital = "Srinagar and Jammu",
            region = "northern",
            knownFor = "Dal Lake houseboats, Mughal gardens, saffron fields, and snow-covered mountains",
            cuisine = "rogan josh, dum aloo, kahwa, and gushtaba",
            languages = "Kashmiri, Dogri, Urdu, and Hindi",
            festivals = "Shikara Festival, Tulip Festival, Eid, and Lohri",
            bestTime = "March to October",
            places = listOf("Srinagar", "Gulmarg", "Pahalgam", "Jammu"),
            funFact = "it is often called Paradise on Earth, and Pampore is famous for its saffron fields"
        ),
        StateProfile(
            stateName = "Ladakh",
            capital = "Leh",
            region = "northern",
            knownFor = "Pangong Lake, high mountain passes, ancient monasteries, and brilliant stargazing",
            cuisine = "thukpa, momos, skyu, and butter tea",
            languages = "Ladakhi, Tibetan, Hindi, and English",
            festivals = "Hemis Festival, Losar, Ladakh Festival, and Sindhu Darshan",
            bestTime = "June to September",
            places = listOf("Leh", "Pangong Lake", "Nubra Valley", "Hemis Monastery"),
            funFact = "it is a high-altitude cold desert and became a union territory in 2019"
        )
    )

    private val profilesByState: Map<String, StateProfile> =
        profiles.associateBy { it.stateName }

    /**
     * Curated state names for each holiday style. Every supported state appears at least once.
     */
    private val categoryStateNames: Map<DestinationCategory, List<String>> = mapOf(
        DestinationCategory.BEACH to listOf(
            "Goa", "Kerala", "Tamil Nadu", "Andhra Pradesh", "Odisha", "Gujarat",
            "Maharashtra", "Karnataka", "West Bengal"
        ),
        DestinationCategory.HILL_STATION to listOf(
            "Himachal Pradesh", "Uttarakhand", "Sikkim", "Meghalaya", "Jammu & Kashmir",
            "Ladakh", "Arunachal Pradesh", "Mizoram", "Nagaland", "Tamil Nadu", "Kerala",
            "West Bengal", "Karnataka", "Maharashtra", "Rajasthan"
        ),
        DestinationCategory.HERITAGE to listOf(
            "Uttar Pradesh", "Rajasthan", "Delhi", "Karnataka", "Maharashtra",
            "Madhya Pradesh", "Bihar", "Odisha", "Gujarat", "Telangana", "Punjab",
            "Tamil Nadu", "Andhra Pradesh", "Haryana", "West Bengal", "Tripura",
            "Jammu & Kashmir", "Ladakh"
        ),
        DestinationCategory.WILDLIFE to listOf(
            "Madhya Pradesh", "Assam", "Karnataka", "Kerala", "Rajasthan", "West Bengal",
            "Uttarakhand", "Gujarat", "Odisha", "Chhattisgarh", "Jharkhand",
            "Arunachal Pradesh", "Maharashtra", "Telangana", "Tamil Nadu", "Manipur",
            "Tripura", "Mizoram"
        ),
        DestinationCategory.SPIRITUAL to listOf(
            "Uttar Pradesh", "Bihar", "Uttarakhand", "Jammu & Kashmir", "Punjab",
            "Tamil Nadu", "Andhra Pradesh", "Odisha", "Gujarat", "Kerala", "Karnataka",
            "Maharashtra", "Madhya Pradesh", "Sikkim", "Ladakh", "Delhi", "Rajasthan",
            "West Bengal", "Assam", "Haryana", "Manipur", "Tripura"
        ),
        DestinationCategory.ADVENTURE to listOf(
            "Ladakh", "Himachal Pradesh", "Uttarakhand", "Sikkim", "Arunachal Pradesh",
            "Meghalaya", "Kerala", "Karnataka", "Goa", "Rajasthan", "Maharashtra",
            "Jammu & Kashmir", "Tamil Nadu", "Manipur", "Mizoram", "Nagaland"
        ),
        DestinationCategory.FOOD to listOf(
            "Punjab", "West Bengal", "Tamil Nadu", "Kerala", "Telangana", "Delhi",
            "Maharashtra", "Gujarat", "Rajasthan", "Bihar", "Goa", "Uttar Pradesh",
            "Karnataka", "Assam", "Odisha", "Madhya Pradesh"
        )
    )

    /**
     * Evergreen picks used when the caller has no particular holiday style in mind.
     */
    private val highlightNames: List<String> = listOf(
        "Kerala", "Rajasthan", "Goa", "Himachal Pradesh", "Uttar Pradesh", "Ladakh",
        "Tamil Nadu", "Meghalaya", "Gujarat", "West Bengal", "Karnataka", "Sikkim"
    )

    fun profileFor(stateName: String): StateProfile? = profilesByState[stateName]

    fun all(): List<StateProfile> = profiles

    /**
     * Returns at most [limit] states for [category], preferring places whose best season covers
     * [month]. When no state is in season, the curated list is used so the answer stays useful.
     */
    fun recommendations(
        category: DestinationCategory?,
        month: Int?,
        limit: Int = MAX_RECOMMENDATIONS
    ): List<StateProfile> {
        val names = category?.let { categoryStateNames[it] } ?: highlightNames
        val pool = names.mapNotNull(::profileFor)
        val inSeason = month?.let { value ->
            pool.filter { value in it.bestMonths }
        }.orEmpty()

        val chosen = if (inSeason.isNotEmpty()) inSeason else pool
        return chosen.take(limit)
    }

    fun statesFor(category: DestinationCategory): List<StateProfile> {
        return categoryStateNames[category].orEmpty().mapNotNull(::profileFor)
    }

    /**
     * Extracts the months covered by text such as "October to March" or
     * "March to June and September to November". Ranges that cross New Year wrap around.
     */
    fun monthsIn(bestTime: String): Set<Int> {
        val months = linkedSetOf<Int>()

        BEST_TIME_RANGE.findAll(bestTime).forEach { match ->
            val start = MONTH_NUMBERS[match.groupValues[1].lowercase(Locale.ROOT)] ?: return@forEach
            val end = MONTH_NUMBERS[match.groupValues[2].lowercase(Locale.ROOT)] ?: return@forEach

            var month = start
            while (true) {
                months += month
                if (month == end) break
                month = month % MONTHS_IN_YEAR + 1
            }
        }

        return months
    }

    fun monthName(month: Int): String {
        return MONTH_NAMES[(month - 1).coerceIn(0, MONTH_NAMES.lastIndex)]
    }

    private const val MAX_RECOMMENDATIONS = 3
    private const val MONTHS_IN_YEAR = 12

    private val BEST_TIME_RANGE = Regex("([A-Za-z]+)\\s+to\\s+([A-Za-z]+)")

    private val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val MONTH_NUMBERS: Map<String, Int> = MONTH_NAMES
        .mapIndexed { index, name -> name.lowercase(Locale.ROOT) to index + 1 }
        .toMap()
}
