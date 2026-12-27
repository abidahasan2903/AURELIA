package com.example.data.local

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class TravelMood(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeColorHex: Long,
    val searchKeywords: String,
    val focusType: String
) {
    RELAXED_PEACEFUL(
        id = "relaxed_peaceful",
        title = "Relaxed & Peaceful",
        subtitle = "Calm retreats & slow mornings",
        icon = Icons.Default.Spa,
        badgeColorHex = 0xFFB8E6D1,
        searchKeywords = "peaceful relaxing quiet retreat resorts nature escapes",
        focusType = "Relaxation & Wellness"
    ),
    ADVENTURE_SEEKER(
        id = "adventure_seeker",
        title = "Adventure Seeker",
        subtitle = "Treks, thrills & active exploration",
        icon = Icons.Default.Terrain,
        badgeColorHex = 0xFFFAD0B4,
        searchKeywords = "adventure trekking outdoor activities hiking thrills",
        focusType = "Outdoor Adventure"
    ),
    ROMANTIC_ESCAPE(
        id = "romantic_escape",
        title = "Romantic Escape",
        subtitle = "Sunsets & dreamy getaways",
        icon = Icons.Default.Favorite,
        badgeColorHex = 0xFFF7C5D8,
        searchKeywords = "romantic getaway honeymoon scenic sunset resorts",
        focusType = "Romantic Escapes"
    ),
    NATURE_LOVER(
        id = "nature_lover",
        title = "Nature Lover",
        subtitle = "Forests, waterfalls & green valleys",
        icon = Icons.Default.Forest,
        badgeColorHex = 0xFFA3D4BC,
        searchKeywords = "eco nature valleys waterfalls forests wildlife scenic trails",
        focusType = "Nature & Wildlife"
    ),
    BEACH_LOVER(
        id = "beach_lover",
        title = "Beach Lover",
        subtitle = "Ocean waves & golden shores",
        icon = Icons.Default.BeachAccess,
        badgeColorHex = 0xFFA4CBE8,
        searchKeywords = "best sea beaches coastal islands turquoise water resorts",
        focusType = "Coastal & Islands"
    ),
    MOUNTAIN_EXPLORER(
        id = "mountain_explorer",
        title = "Mountain Explorer",
        subtitle = "Cloud peaks & highland trails",
        icon = Icons.Default.Landscape,
        badgeColorHex = 0xFFCDE1D0,
        searchKeywords = "mountain hills cloud viewpoints highland peaks trekking",
        focusType = "Hills & Highlands"
    ),
    LUXURY_COMFORT(
        id = "luxury_comfort",
        title = "Luxury & Comfort",
        subtitle = "Five-star resorts & serene pampering",
        icon = Icons.Default.Diamond,
        badgeColorHex = 0xFFF4B6C2,
        searchKeywords = "luxury five star resorts boutique hotels fine dining",
        focusType = "Luxury Stays"
    ),
    CULTURAL_EXPLORER(
        id = "cultural_explorer",
        title = "Cultural Explorer",
        subtitle = "Local traditions, arts & heritage",
        icon = Icons.Default.Museum,
        badgeColorHex = 0xFFEADBC0,
        searchKeywords = "cultural heritage local traditions arts festivals cuisine",
        focusType = "Culture & Arts"
    ),
    HISTORICAL_DISCOVERY(
        id = "historical_discovery",
        title = "Historical Discovery",
        subtitle = "Ancient ruins, forts & monuments",
        icon = Icons.Default.AccountBalance,
        badgeColorHex = 0xFFE8D1B5,
        searchKeywords = "historical places ancient monuments heritage architecture museums",
        focusType = "History & Architecture"
    ),
    SPIRITUAL_PEACEFUL(
        id = "spiritual_peaceful",
        title = "Spiritual & Peaceful",
        subtitle = "Sacred shrines & mindful serenity",
        icon = Icons.Default.SelfImprovement,
        badgeColorHex = 0xFFE9D8FC,
        searchKeywords = "spiritual sacred shrines temples peaceful meditation sanctuaries",
        focusType = "Spiritual & Reflection"
    ),
    FUN_ENTERTAINMENT(
        id = "fun_entertainment",
        title = "Fun & Entertainment",
        subtitle = "Lively attractions & vibrant spots",
        icon = Icons.Default.Celebration,
        badgeColorHex = 0xFFFDF0B8,
        searchKeywords = "fun theme parks entertainment lively attractions night markets",
        focusType = "Fun & Activities"
    ),
    PHOTOGRAPHY_SCENIC(
        id = "photography_scenic",
        title = "Photography & Scenic Views",
        subtitle = "Sunrise frames & iconic panoramas",
        icon = Icons.Default.CameraAlt,
        badgeColorHex = 0xFFD2E4F8,
        searchKeywords = "scenic photography viewpoints aesthetic sunrise sunset spots",
        focusType = "Scenic Photography"
    ),
    SHOPPING_CITY(
        id = "shopping_city",
        title = "Shopping & City Life",
        subtitle = "Markets, cafes & urban buzz",
        icon = Icons.Default.ShoppingBag,
        badgeColorHex = 0xFFF8CCE0,
        searchKeywords = "city life shopping malls street markets cafes urban attractions",
        focusType = "City & Shopping"
    ),
    SOLO_JOURNEY(
        id = "solo_journey",
        title = "Solo Journey",
        subtitle = "Safe, easy & independent travel",
        icon = Icons.Default.Explore,
        badgeColorHex = 0xFFCDB4F6,
        searchKeywords = "safe solo travel friendly destinations easy transport itinerary",
        focusType = "Solo Travel"
    ),
    FAMILY_VACATION(
        id = "family_vacation",
        title = "Family Vacation",
        subtitle = "Comfort & joy for every age",
        icon = Icons.Default.FamilyRestroom,
        badgeColorHex = 0xFFFFE0B2,
        searchKeywords = "family friendly vacation spots kid friendly resorts easy trips",
        focusType = "Family Trips"
    ),
    FRIENDS_TRIP(
        id = "friends_trip",
        title = "Friends Trip",
        subtitle = "Group road trips & shared stories",
        icon = Icons.Default.Groups,
        badgeColorHex = 0xFFBDE8E2,
        searchKeywords = "group trip with friends road trip camping hangout destinations",
        focusType = "Friends & Group"
    ),
    BUDGET_TRAVEL(
        id = "budget_travel",
        title = "Budget Travel",
        subtitle = "Memorable trips at low cost",
        icon = Icons.Default.Savings,
        badgeColorHex = 0xFFD6F0C2,
        searchKeywords = "affordable budget friendly travel destinations cheap itinerary",
        focusType = "Budget-Friendly"
    ),
    REFRESH_MIND(
        id = "refresh_mind",
        title = "Refresh My Mind",
        subtitle = "Fresh air & a gentle reset",
        icon = Icons.Default.WbSunny,
        badgeColorHex = 0xFFC7E2F6,
        searchKeywords = "stress relief refreshing calm nature places peaceful escape",
        focusType = "Mental Reset"
    )
}

data class TravelDestination(
    val id: String,
    val name: String,
    val country: String,
    val isBangladesh: Boolean,
    val categoryLabel: String,
    val moods: Set<TravelMood>,
    val whyByMood: Map<TravelMood, String>,
    val defaultWhy: String,
    val mainAttractions: List<String>,
    val recommendedActivities: List<String>,
    val bestTimeToVisit: String,
    val estimatedBudgetNote: String,
    val suitableDuration: String,
    val travelTips: String,
    val latitude: Double,
    val longitude: Double,
    val wikiTitle: String,
    val mapQuery: String,
    val searchQuery: String
) {
    fun reasonForMood(mood: TravelMood?): String =
        mood?.let { whyByMood[it] } ?: defaultWhy
}

object TravelCatalog {

    val allDestinations: List<TravelDestination> = listOf(
        // ================= INSIDE COUNTRY (BANGLADESH) =================
        TravelDestination(
            id = "bd_coxs_bazar",
            name = "Cox's Bazar",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Coastal Sea Beach",
            moods = setOf(
                TravelMood.BEACH_LOVER, TravelMood.RELAXED_PEACEFUL, TravelMood.FAMILY_VACATION,
                TravelMood.FUN_ENTERTAINMENT, TravelMood.ROMANTIC_ESCAPE, TravelMood.REFRESH_MIND,
                TravelMood.LUXURY_COMFORT, TravelMood.FRIENDS_TRIP, TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.BEACH_LOVER to "Longest unbroken natural sandy beach with endless Bay of Bengal waves.",
                TravelMood.RELAXED_PEACEFUL to "Soothing tides and Marine Drive resorts let you slow down naturally.",
                TravelMood.LUXURY_COMFORT to "Oceanfront boutique and five-star resorts line Kalatoli and Inani."
            ),
            defaultWhy = "Classic Bangladeshi coastal escape combining long ocean shores, scenic Marine Drive, and hillside views.",
            mainAttractions = listOf("Laboni & Sugandha Beach", "Inani Coral Beach", "Himchari National Park", "Marine Drive Scenic Road", "Teknaf Peninsula"),
            recommendedActivities = listOf("Sunrise & sunset shoreline walks", "Scenic Marine Drive ride", "Exploring Himchari waterfall trails", "Sampling coastal seafood"),
            bestTimeToVisit = "November to March (pleasant dry winter)",
            estimatedBudgetNote = "Estimate only: ~BDT 6,000 – 18,000+ per person depending on transport and hotel tier.",
            suitableDuration = "2 – 4 days",
            travelTips = "Book seaside stays along Marine Drive for quieter mornings and carry sun protection year-round.",
            latitude = 21.4272,
            longitude = 92.0058,
            wikiTitle = "Cox's_Bazar",
            mapQuery = "Cox's Bazar Beach, Bangladesh",
            searchQuery = "Cox's Bazar Bangladesh travel guide"
        ),
        TravelDestination(
            id = "bd_sajek",
            name = "Sajek Valley",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Cloud Highlands",
            moods = setOf(
                TravelMood.MOUNTAIN_EXPLORER, TravelMood.NATURE_LOVER, TravelMood.ROMANTIC_ESCAPE,
                TravelMood.ADVENTURE_SEEKER, TravelMood.PHOTOGRAPHY_SCENIC, TravelMood.FRIENDS_TRIP,
                TravelMood.REFRESH_MIND
            ),
            whyByMood = mapOf(
                TravelMood.MOUNTAIN_EXPLORER to "Highland ridges sit above drifting morning clouds in Rangamati.",
                TravelMood.PHOTOGRAPHY_SCENIC to "Golden sunrises over floating cloud blankets from Ruilui & Konglak Para.",
                TravelMood.FRIENDS_TRIP to "Chander Gari jeep rides and hilltop wooden cottages make epic group trips."
            ),
            defaultWhy = "Peaceful hill-top valley famous for morning cloud seas, bamboo cottages, and panoramic ridge sunrises.",
            mainAttractions = listOf("Ruilui Para", "Konglak Hilltop", "Helipad Sunrise Viewpoint", "Lushai Heritage Village"),
            recommendedActivities = listOf("Early morning cloud-watching", "Short hike up to Konglak Para", "Stargazing from wooden resort decks", "Tasting local bamboo-cooked dishes"),
            bestTimeToVisit = "October to March (clear skies & dramatic clouds; monsoon brings thick mist)",
            estimatedBudgetNote = "Estimate only: ~BDT 5,500 – 12,000 per person including Chander Gari transport from Khagrachhari.",
            suitableDuration = "2 – 3 days",
            travelTips = "Travel via Khagrachhari escort schedule, carry a warm layer for breezy nights, and keep offline cash handy.",
            latitude = 23.3820,
            longitude = 92.2938,
            wikiTitle = "Sajek_Valley",
            mapQuery = "Sajek Valley, Rangamati, Bangladesh",
            searchQuery = "Sajek Valley Bangladesh travel guide"
        ),
        TravelDestination(
            id = "bd_sylhet",
            name = "Sylhet & Ratargul",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Swamp Forest, Rivers & Shrines",
            moods = setOf(
                TravelMood.NATURE_LOVER, TravelMood.SPIRITUAL_PEACEFUL, TravelMood.FAMILY_VACATION,
                TravelMood.RELAXED_PEACEFUL, TravelMood.CULTURAL_EXPLORER, TravelMood.PHOTOGRAPHY_SCENIC,
                TravelMood.BUDGET_TRAVEL
            ),
            whyByMood = mapOf(
                TravelMood.SPIRITUAL_PEACEFUL to "Serene shrines and peaceful river valleys invite calm reflection.",
                TravelMood.NATURE_LOVER to "Freshwater swamp forest at Ratargul, emerald Lalakhal, and terraced tea hills."
            ),
            defaultWhy = "Lush green northern valley blending spiritual heritage, serene rivers, and iconic tea gardens.",
            mainAttractions = listOf("Ratargul Swamp Forest", "Jaflong & Lalakhal", "Bichnakandi", "Malnicherra Tea Estate", "Hazrat Shahjalal Mazar Sharif"),
            recommendedActivities = listOf("Country boat ride through Ratargul", "Tea garden photography walks", "Visiting tranquil shrines", "Sailing along Lalakhal"),
            bestTimeToVisit = "June to September for flooded swamp forest; November to February for cool weather",
            estimatedBudgetNote = "Estimate only: ~BDT 5,000 – 14,000 per person for a weekend trip.",
            suitableDuration = "2 – 3 days",
            travelTips = "Wear water-friendly footwear if visiting Ratargul or Jaflong during rainy months.",
            latitude = 24.8949,
            longitude = 91.8687,
            wikiTitle = "Sylhet",
            mapQuery = "Sylhet, Bangladesh",
            searchQuery = "Sylhet Bangladesh tourism attractions"
        ),
        TravelDestination(
            id = "bd_sreemangal",
            name = "Sreemangal",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Tea Capital & Eco-Retreat",
            moods = setOf(
                TravelMood.RELAXED_PEACEFUL, TravelMood.NATURE_LOVER, TravelMood.SOLO_JOURNEY,
                TravelMood.LUXURY_COMFORT, TravelMood.REFRESH_MIND, TravelMood.SPIRITUAL_PEACEFUL,
                TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.RELAXED_PEACEFUL to "Quiet eco-resorts tucked inside misty tea estates make unwinding effortless.",
                TravelMood.SOLO_JOURNEY to "Calm cycling paths and peaceful resorts suit safe solo retreats.",
                TravelMood.LUXURY_COMFORT to "Upscale tea-estate resorts offer spa comfort surrounded by greenery."
            ),
            defaultWhy = "Bangladesh's tranquil tea capital featuring rainforest trails, wetlands, and famous seven-layer tea.",
            mainAttractions = listOf("Lawachara National Park", "Baikka Beel Wetland Sanctuary", "Madhabpur Lake", "Finlay Tea Estates"),
            recommendedActivities = listOf("Morning walk through Lawachara rainforest", "Birdwatching at Baikka Beel", "Cycling past undulating tea hills", "Tasting Seven-Layer Tea"),
            bestTimeToVisit = "October to March",
            estimatedBudgetNote = "Estimate only: ~BDT 4,500 – 16,000 per person depending on eco-resort choice.",
            suitableDuration = "2 – 3 days",
            travelTips = "Start Lawachara walks around sunrise to spot wildlife quietly and stay on marked forest paths.",
            latitude = 24.3065,
            longitude = 91.7296,
            wikiTitle = "Sreemangal_Upazila",
            mapQuery = "Sreemangal, Moulvibazar, Bangladesh",
            searchQuery = "Sreemangal Bangladesh travel guide"
        ),
        TravelDestination(
            id = "bd_bandarban",
            name = "Bandarban",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Mountains & Tribal Culture",
            moods = setOf(
                TravelMood.ADVENTURE_SEEKER, TravelMood.MOUNTAIN_EXPLORER, TravelMood.NATURE_LOVER,
                TravelMood.SPIRITUAL_PEACEFUL, TravelMood.SOLO_JOURNEY, TravelMood.FRIENDS_TRIP,
                TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.ADVENTURE_SEEKER to "Waterfalls, ridge treks, and Boga Lake trails reward explorers.",
                TravelMood.MOUNTAIN_EXPLORER to "Nilgiri, Nilachal, and Keokradong showcase Bangladesh's highest peaks."
            ),
            defaultWhy = "Dramatic Chittagong Hill Tracts peaks offering waterfalls, hilltop temples, and misty overlooks.",
            mainAttractions = listOf("Nilgiri & Nilachal Viewpoints", "Buddha Dhatu Jadi (Golden Temple)", "Boga Lake", "Nafakhum & Amiakhum Waterfalls"),
            recommendedActivities = listOf("Sunrise above Nilgiri clouds", "Cultural visit to Golden Temple", "Boat ride on Sangu River", "Guided trek to Boga Lake"),
            bestTimeToVisit = "October to February for mountain views; July to September for full waterfalls",
            estimatedBudgetNote = "Estimate only: ~BDT 6,000 – 15,000 per person depending on trekking vs resort itinerary.",
            suitableDuration = "3 – 5 days",
            travelTips = "Hire registered local guides for remote waterfall treks and check Hill Tracts checkpoints.",
            latitude = 22.1953,
            longitude = 92.2184,
            wikiTitle = "Bandarban_District",
            mapQuery = "Bandarban, Bangladesh",
            searchQuery = "Bandarban Bangladesh travel places"
        ),
        TravelDestination(
            id = "bd_rangamati",
            name = "Rangamati",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Lake & Hills",
            moods = setOf(
                TravelMood.RELAXED_PEACEFUL, TravelMood.NATURE_LOVER, TravelMood.FAMILY_VACATION,
                TravelMood.ROMANTIC_ESCAPE, TravelMood.CULTURAL_EXPLORER, TravelMood.BUDGET_TRAVEL
            ),
            whyByMood = mapOf(
                TravelMood.RELAXED_PEACEFUL to "Slow boat cruises across glassy Kaptai Lake calm every hurried thought.",
                TravelMood.FAMILY_VACATION to "Gentle boat trips, hanging bridge walks, and hillside crafts delight all ages."
            ),
            defaultWhy = "Serene lakeside hill town known for emerald Kaptai Lake cruises, tribal handloom crafts, and island pagodas.",
            mainAttractions = listOf("Kaptai Lake", "Hanging Bridge (Jhulonto Bridge)", "Shuvolong Waterfall", "Rajban Vihara Buddhist Monastery"),
            recommendedActivities = listOf("Wooden boat cruise on Kaptai Lake", "Visiting Rajban Vihara", "Exploring traditional Chakma textiles"),
            bestTimeToVisit = "October to March",
            estimatedBudgetNote = "Estimate only: ~BDT 4,500 – 11,000 per person for a 2-day lakeside getaway.",
            suitableDuration = "2 – 3 days",
            travelTips = "Plan your Kaptai Lake boat loop early morning for soft light and calm reflections.",
            latitude = 22.6533,
            longitude = 92.1789,
            wikiTitle = "Rangamati",
            mapQuery = "Kaptai Lake, Rangamati, Bangladesh",
            searchQuery = "Rangamati Kaptai Lake Bangladesh travel"
        ),
        TravelDestination(
            id = "bd_kuakata",
            name = "Kuakata",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Sunrise & Sunset Beach",
            moods = setOf(
                TravelMood.BEACH_LOVER, TravelMood.SPIRITUAL_PEACEFUL, TravelMood.RELAXED_PEACEFUL,
                TravelMood.REFRESH_MIND, TravelMood.BUDGET_TRAVEL, TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.BEACH_LOVER to "A rare coastline where both sunrise and sunset unfold right over the sea.",
                TravelMood.BUDGET_TRAVEL to "Easy overnight highway access via Padma Bridge keeps costs modest."
            ),
            defaultWhy = "Serene southern beach famed as Sagar Kannya, offering rare unobstructed ocean sunrises and sunsets.",
            mainAttractions = listOf("Kuakata Main Beach", "Gangamati Reserved Forest", "Fatrar Char Mangrove", "Rakhine Village & Misripara Temple"),
            recommendedActivities = listOf("Watching sunrise and sunset on the shore", "Boat excursion to Fatrar Char", "Exploring Rakhine heritage crafts"),
            bestTimeToVisit = "November to March",
            estimatedBudgetNote = "Estimate only: ~BDT 4,500 – 10,000 per person via Padma Bridge highway routes.",
            suitableDuration = "2 – 3 days",
            travelTips = "Visit Gangamati Char before dawn for the clearest sunrise angle over the sea.",
            latitude = 21.8167,
            longitude = 90.1197,
            wikiTitle = "Kuakata",
            mapQuery = "Kuakata Sea Beach, Bangladesh",
            searchQuery = "Kuakata Bangladesh travel guide"
        ),
        TravelDestination(
            id = "bd_saint_martin",
            name = "Saint Martin's Island",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Coral Island",
            moods = setOf(
                TravelMood.BEACH_LOVER, TravelMood.ROMANTIC_ESCAPE, TravelMood.FRIENDS_TRIP,
                TravelMood.ADVENTURE_SEEKER, TravelMood.SOLO_JOURNEY, TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.BEACH_LOVER to "Turquoise coral waters, coconut palms, and barefoot island trails.",
                TravelMood.FRIENDS_TRIP to "Night stargazing by the surf and island cycling create unforgettable memories."
            ),
            defaultWhy = "Bangladesh's coral island, celebrated for clear turquoise coves, coconut groves, and Chera Dwip.",
            mainAttractions = listOf("West Beach Coral Shore", "Chera Dwip", "Coconut Groves Trail", "Stargazing Coastline"),
            recommendedActivities = listOf("Cycling or walking around the island", "Exploring Chera Dwip tidal pools", "Stargazing away from city lights"),
            bestTimeToVisit = "November to February (when tourist vessels typically operate)",
            estimatedBudgetNote = "Estimate only: ~BDT 7,000 – 16,000 per person including Teknaf/Cox's Bazar vessel transfer.",
            suitableDuration = "2 – 3 days",
            travelTips = "Verify seasonal vessel schedules and ecological visitor guidelines before planning transport.",
            latitude = 20.6275,
            longitude = 92.3234,
            wikiTitle = "St._Martin's_Island",
            mapQuery = "Saint Martin's Island, Bangladesh",
            searchQuery = "Saint Martin's Island Bangladesh travel tips"
        ),
        TravelDestination(
            id = "bd_sundarbans",
            name = "Sundarbans",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "UNESCO Mangrove Forest",
            moods = setOf(
                TravelMood.NATURE_LOVER, TravelMood.ADVENTURE_SEEKER, TravelMood.FAMILY_VACATION,
                TravelMood.PHOTOGRAPHY_SCENIC, TravelMood.FRIENDS_TRIP
            ),
            whyByMood = mapOf(
                TravelMood.NATURE_LOVER to "World's largest mangrove forest teeming with rivers, deer, kingfishers, and ancient Sundari trees."
            ),
            defaultWhy = "A UNESCO World Heritage mangrove wilderness explored peacefully by guided riverboat from Khulna.",
            mainAttractions = listOf("Karamjal Eco-Park", "Kotka & Kochikhali", "Harbaria Eco-Tourism Center", "Dublar Char"),
            recommendedActivities = listOf("Quiet morning creek rowing", "Spotting spotted deer and kingfishers", "Mangrove boardwalk strolls"),
            bestTimeToVisit = "November to February",
            estimatedBudgetNote = "Estimate only: ~BDT 9,000 – 22,000 per person for guided 2–3 night vessel tours.",
            suitableDuration = "2 – 4 days",
            travelTips = "Book forest-department-approved boat operators and avoid single-use plastics onboard.",
            latitude = 22.0200,
            longitude = 89.6200,
            wikiTitle = "Sundarbans",
            mapQuery = "Sundarbans, Khulna, Bangladesh",
            searchQuery = "Sundarbans Bangladesh eco tour guide"
        ),
        TravelDestination(
            id = "bd_paharpur",
            name = "Paharpur & Mahasthangarh",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Ancient Archaeological Heritage",
            moods = setOf(
                TravelMood.HISTORICAL_DISCOVERY, TravelMood.CULTURAL_EXPLORER,
                TravelMood.SPIRITUAL_PEACEFUL, TravelMood.SOLO_JOURNEY, TravelMood.BUDGET_TRAVEL
            ),
            whyByMood = mapOf(
                TravelMood.HISTORICAL_DISCOVERY to "Explore the 8th-century UNESCO Somapura Mahavihara and ancient citadel of Pundranagara.",
                TravelMood.CULTURAL_EXPLORER to "Rich terracotta Pala dynasty ruins and regional heritage museums."
            ),
            defaultWhy = "Northern Bangladesh heritage circuit showcasing Somapura Mahavihara (UNESCO) and ancient Pundranagara.",
            mainAttractions = listOf("Somapura Mahavihara (Paharpur)", "Mahasthangarh Citadel", "Behula Lakshindar Basor Ghar", "Varendra Research Museum"),
            recommendedActivities = listOf("Walking the terracotta monastery courtyard", "Touring archaeological museums", "Sampling Bogura's traditional Doi"),
            bestTimeToVisit = "November to February",
            estimatedBudgetNote = "Estimate only: ~BDT 4,000 – 9,500 per person for a 2-day heritage loop.",
            suitableDuration = "2 days",
            travelTips = "Pair Paharpur with a stop in Bogura or Rajshahi for comfortable heritage stays.",
            latitude = 25.0311,
            longitude = 88.9767,
            wikiTitle = "Somapura_Mahavihara",
            mapQuery = "Somapura Mahavihara, Paharpur, Bangladesh",
            searchQuery = "Paharpur Mahasthangarh Bangladesh heritage travel"
        ),
        TravelDestination(
            id = "bd_sonargaon",
            name = "Sonargaon & Panam City",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Historic Capital & Folk Art",
            moods = setOf(
                TravelMood.HISTORICAL_DISCOVERY, TravelMood.CULTURAL_EXPLORER, TravelMood.PHOTOGRAPHY_SCENIC,
                TravelMood.FAMILY_VACATION, TravelMood.SOLO_JOURNEY, TravelMood.BUDGET_TRAVEL, TravelMood.REFRESH_MIND
            ),
            whyByMood = mapOf(
                TravelMood.HISTORICAL_DISCOVERY to "Walk through centuries-old merchant mansions along Panam Nagar street and Goaldi Mosque.",
                TravelMood.PHOTOGRAPHY_SCENIC to "Ornate brick arches, quiet courtyards, and Folk Art Museum grounds."
            ),
            defaultWhy = "Accessible historic escape near Dhaka with ornate colonial-era mansions, Goaldi Mosque, and Folk Art Museum.",
            mainAttractions = listOf("Panam Nagar Street", "Folk Arts & Crafts Museum (Sardar Bari)", "Goaldi Mosque", "Meghna Riverfront"),
            recommendedActivities = listOf("Architectural photography along Panam City", "Exploring Bangladeshi folk crafts", "Evening tea near Meghna river"),
            bestTimeToVisit = "Year-round mornings (best October to March)",
            estimatedBudgetNote = "Estimate only: ~BDT 1,200 – 3,500 per person for a day excursion from Dhaka.",
            suitableDuration = "Half-day to 1 day",
            travelTips = "Arrive early around morning opening hours for softer light and fewer crowds.",
            latitude = 23.6475,
            longitude = 90.5983,
            wikiTitle = "Sonargaon",
            mapQuery = "Panam City, Sonargaon, Bangladesh",
            searchQuery = "Sonargaon Panam City Bangladesh travel"
        ),
        TravelDestination(
            id = "bd_old_dhaka",
            name = "Old Dhaka & Hatirjheel",
            country = "Bangladesh",
            isBangladesh = true,
            categoryLabel = "Heritage Landmarks & Urban Markets",
            moods = setOf(
                TravelMood.SHOPPING_CITY, TravelMood.HISTORICAL_DISCOVERY, TravelMood.CULTURAL_EXPLORER,
                TravelMood.FUN_ENTERTAINMENT, TravelMood.FRIENDS_TRIP, TravelMood.BUDGET_TRAVEL
            ),
            whyByMood = mapOf(
                TravelMood.SHOPPING_CITY to "Bustling silk, Jamdani, craft boutiques in Banani/Dhanmondi and vibrant traditional bazaars.",
                TravelMood.HISTORICAL_DISCOVERY to "Lalbagh Fort, Ahsan Manzil Pink Palace, and Tara Masjid showcase Mughal & Nawabi architecture."
            ),
            defaultWhy = "Lively capital blending Mughal forts, riverside Pink Palace architecture, artisan bazaars, and modern cafes.",
            mainAttractions = listOf("Lalbagh Fort", "Ahsan Manzil", "National Parliament Complex", "Aarong & Local Artisan Markets", "Hatirjheel Lakefront"),
            recommendedActivities = listOf("Mughal heritage fort walk", "Traditional heritage cuisine trail", "Shopping for Jamdani & handicrafts", "Evening lakeside walk"),
            bestTimeToVisit = "November to March",
            estimatedBudgetNote = "Estimate only: ~BDT 1,500 – 5,000+ per day depending on transport and shopping.",
            suitableDuration = "1 – 2 days",
            travelTips = "Check monument off-days before planning Lalbagh Fort or Ahsan Manzil visits.",
            latitude = 23.7086,
            longitude = 90.4060,
            wikiTitle = "Ahsan_Manzil",
            mapQuery = "Ahsan Manzil, Dhaka, Bangladesh",
            searchQuery = "Old Dhaka Lalbagh Fort Ahsan Manzil shopping markets"
        ),

        // ================= OUTSIDE COUNTRY (INTERNATIONAL) =================
        TravelDestination(
            id = "intl_bali",
            name = "Bali (Ubud & Uluwatu)",
            country = "Indonesia",
            isBangladesh = false,
            categoryLabel = "Tropical Island & Wellness",
            moods = setOf(
                TravelMood.RELAXED_PEACEFUL, TravelMood.ROMANTIC_ESCAPE, TravelMood.BEACH_LOVER,
                TravelMood.SPIRITUAL_PEACEFUL, TravelMood.NATURE_LOVER, TravelMood.LUXURY_COMFORT,
                TravelMood.REFRESH_MIND, TravelMood.PHOTOGRAPHY_SCENIC, TravelMood.SOLO_JOURNEY
            ),
            whyByMood = mapOf(
                TravelMood.RELAXED_PEACEFUL to "Ubud rice terraces, yoga pavilions, and flower-bath spas create restorative peace.",
                TravelMood.ROMANTIC_ESCAPE to "Cliffside ocean sunsets at Uluwatu and private bamboo villas feel magical.",
                TravelMood.SPIRITUAL_PEACEFUL to "Ancient water temples and serene island rituals inspire mindfulness."
            ),
            defaultWhy = "Lush island paradise blending emerald rice terraces, soulful temples, coastal cliffs, and world-class spas.",
            mainAttractions = listOf("Tegallalang Rice Terraces", "Uluwatu Cliff Temple", "Ubud Sacred Monkey Forest", "Nusa Penida Coast"),
            recommendedActivities = listOf("Sunrise rice-terrace walk", "Balinese wellness spa session", "Sunset watching at cliffside beaches", "Exploring artisan markets in Ubud"),
            bestTimeToVisit = "April to October (dry sunny season)",
            estimatedBudgetNote = "Estimate only: ~$900 – $2,200 USD for 5–7 days.",
            suitableDuration = "5 – 7 days",
            travelTips = "Split your stay between lush Ubud inland and coastal Seminyak/Uluwatu to save travel time.",
            latitude = -8.4095,
            longitude = 115.1889,
            wikiTitle = "Bali",
            mapQuery = "Bali, Indonesia",
            searchQuery = "Bali Indonesia travel guide itinerary"
        ),
        TravelDestination(
            id = "intl_maldives",
            name = "Maldives",
            country = "Maldives",
            isBangladesh = false,
            categoryLabel = "Turquoise Coral Atolls",
            moods = setOf(
                TravelMood.BEACH_LOVER, TravelMood.ROMANTIC_ESCAPE, TravelMood.LUXURY_COMFORT,
                TravelMood.RELAXED_PEACEFUL, TravelMood.REFRESH_MIND
            ),
            whyByMood = mapOf(
                TravelMood.LUXURY_COMFORT to "Overwater bungalows and crystal lagoon decks deliver unmatched serenity.",
                TravelMood.BEACH_LOVER to "Powder-white sandbanks and vibrant coral reefs right off the shoreline."
            ),
            defaultWhy = "Idyllic Indian Ocean archipelago offering calm turquoise lagoons, reef snorkeling, and peaceful island stays.",
            mainAttractions = listOf("Maafushi & Local Reef Islands", "Ari Atoll Coral Lagoons", "Vaadhoo Bioluminescent Shores", "Sandbank Picnics"),
            recommendedActivities = listOf("Snorkeling with sea turtles", "Sunset dhoni cruise", "Quiet lagoon swimming", "Candlelit shoreline dining"),
            bestTimeToVisit = "November to April",
            estimatedBudgetNote = "Estimate only: ~$850 – $3,500+ USD depending on local guesthouse islands vs private resorts.",
            suitableDuration = "4 – 5 days",
            travelTips = "Local islands like Maafushi offer vibrant beaches on a friendlier budget than private atoll resorts.",
            latitude = 3.2028,
            longitude = 73.2207,
            wikiTitle = "Maldives",
            mapQuery = "Maldives",
            searchQuery = "Maldives travel guide local islands and resorts"
        ),
        TravelDestination(
            id = "intl_switzerland",
            name = "Interlaken & Lucerne",
            country = "Switzerland",
            isBangladesh = false,
            categoryLabel = "Alpine Peaks & Emerald Lakes",
            moods = setOf(
                TravelMood.MOUNTAIN_EXPLORER, TravelMood.NATURE_LOVER, TravelMood.ROMANTIC_ESCAPE,
                TravelMood.ADVENTURE_SEEKER, TravelMood.LUXURY_COMFORT, TravelMood.SOLO_JOURNEY,
                TravelMood.FAMILY_VACATION, TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.MOUNTAIN_EXPLORER to "Snow-dusted Alpine summits, cable cars, and Lauterbrunnen waterfall valleys.",
                TravelMood.PHOTOGRAPHY_SCENIC to "Every train curve and emerald lake mirrors postcard mountain peaks."
            ),
            defaultWhy = "Postcard Alpine wonderland uniting fairytale lakes, panoramic mountain railways, and crisp mountain air.",
            mainAttractions = listOf("Lauterbrunnen Valley", "Lake Brienz & Lake Thun", "Jungfraujoch Peak", "Chapel Bridge in Lucerne"),
            recommendedActivities = listOf("Scenic Swiss train ride", "Lake steamer boat cruise", "Easy meadow walking in Grindelwald", "Artisan Swiss chocolate tasting"),
            bestTimeToVisit = "May to September for green valleys; December to February for winter snow",
            estimatedBudgetNote = "Estimate only: ~$1,800 – $3,800+ USD for a week including rail pass.",
            suitableDuration = "5 – 8 days",
            travelTips = "Compare Swiss Travel Pass vs Half Fare Card based on how many mountain cable cars you ride.",
            latitude = 46.6863,
            longitude = 7.8632,
            wikiTitle = "Interlaken",
            mapQuery = "Interlaken, Switzerland",
            searchQuery = "Interlaken Lucerne Switzerland travel guide"
        ),
        TravelDestination(
            id = "intl_japan",
            name = "Kyoto & Tokyo",
            country = "Japan",
            isBangladesh = false,
            categoryLabel = "Temples, Cherry Blossoms & City Life",
            moods = setOf(
                TravelMood.CULTURAL_EXPLORER, TravelMood.HISTORICAL_DISCOVERY, TravelMood.SHOPPING_CITY,
                TravelMood.SOLO_JOURNEY, TravelMood.FUN_ENTERTAINMENT, TravelMood.SPIRITUAL_PEACEFUL,
                TravelMood.FAMILY_VACATION, TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.SOLO_JOURNEY to "Remarkably safe, punctual trains and serene neighborhoods make solo travel joyful.",
                TravelMood.SHOPPING_CITY to "Shibuya, Ginza, and Harajuku lead global fashion, stationery, and cafe culture."
            ),
            defaultWhy = "Harmonious blend of peaceful bamboo groves, timeless wooden temples, blossom parks, and modern artistry.",
            mainAttractions = listOf("Arashiyama Bamboo Grove", "Fushimi Inari Shrine", "Gion Historic District", "Asakusa Senso-ji & Shibuya"),
            recommendedActivities = listOf("Early morning temple garden stroll", "Traditional matcha tea ceremony", "Bullet train scenic journey", "Evening lantern walks in Gion"),
            bestTimeToVisit = "March–April (cherry blossoms) or October–November (autumn foliage)",
            estimatedBudgetNote = "Estimate only: ~$1,500 – $3,200 USD for 7–10 days.",
            suitableDuration = "7 – 10 days",
            travelTips = "Carry slip-off walking shoes for temple interiors and load an IC transit card on arrival.",
            latitude = 35.0116,
            longitude = 135.7681,
            wikiTitle = "Kyoto",
            mapQuery = "Kyoto, Japan",
            searchQuery = "Kyoto Tokyo Japan travel itinerary"
        ),
        TravelDestination(
            id = "intl_thailand",
            name = "Bangkok, Krabi & Chiang Mai",
            country = "Thailand",
            isBangladesh = false,
            categoryLabel = "Islands, Shopping & Culture",
            moods = setOf(
                TravelMood.FUN_ENTERTAINMENT, TravelMood.SHOPPING_CITY, TravelMood.BEACH_LOVER,
                TravelMood.ADVENTURE_SEEKER, TravelMood.FRIENDS_TRIP, TravelMood.BUDGET_TRAVEL,
                TravelMood.FAMILY_VACATION
            ),
            whyByMood = mapOf(
                TravelMood.SHOPPING_CITY to "Chatuchak Weekend Market, Platinum Fashion Mall, and lively Bangkok cafes.",
                TravelMood.FRIENDS_TRIP to "Island-hopping longtail boats, night bazaars, and bustling street food scenes."
            ),
            defaultWhy = "Welcoming Southeast Asian favorite combining golden temples, lively city markets, and turquoise bays.",
            mainAttractions = listOf("Railay Beach", "Doi Suthep Temple (Chiang Mai)", "Phi Phi Islands", "Chatuchak & Night Bazaars"),
            recommendedActivities = listOf("Longtail boat island tour", "Night market browsing", "Thai cooking class", "Exploring mountain temples"),
            bestTimeToVisit = "November to February (cool dry season)",
            estimatedBudgetNote = "Estimate only: ~$650 – $1,500 USD for 5–6 days from Dhaka.",
            suitableDuration = "5 – 7 days",
            travelTips = "Pack modest shoulder-covering scarves for temple visits and hydrate well in tropical humidity.",
            latitude = 8.0863,
            longitude = 98.9063,
            wikiTitle = "Krabi",
            mapQuery = "Krabi, Thailand",
            searchQuery = "Bangkok Krabi Chiang Mai Thailand travel guide"
        ),
        TravelDestination(
            id = "intl_malaysia",
            name = "Kuala Lumpur & Langkawi",
            country = "Malaysia",
            isBangladesh = false,
            categoryLabel = "Skyline Shopping & Island Escape",
            moods = setOf(
                TravelMood.FAMILY_VACATION, TravelMood.SHOPPING_CITY, TravelMood.FUN_ENTERTAINMENT,
                TravelMood.RELAXED_PEACEFUL, TravelMood.BEACH_LOVER, TravelMood.BUDGET_TRAVEL
            ),
            whyByMood = mapOf(
                TravelMood.FAMILY_VACATION to "Halal-friendly dining, cable cars, aquariums, and easy city-to-island flights fit every age.",
                TravelMood.SHOPPING_CITY to "Bukit Bintang malls, KLCC skyline views, and charming Penang heritage streets."
            ),
            defaultWhy = "Seamless Southeast Asian getaway pairing vibrant Kuala Lumpur city life with Langkawi's beaches.",
            mainAttractions = listOf("Langkawi Sky Bridge", "Petronas Twin Towers & KLCC", "Bukit Bintang", "Batu Caves"),
            recommendedActivities = listOf("SkyCab mountain cable ride", "Sunset cruise in Langkawi", "Shopping in Bukit Bintang", "Family park visits"),
            bestTimeToVisit = "December to April for Langkawi; pleasant year-round in KL",
            estimatedBudgetNote = "Estimate only: ~$600 – $1,400 USD for 4–6 days.",
            suitableDuration = "4 – 6 days",
            travelTips = "Use Kuala Lumpur as an easy hub for a short domestic hop to Langkawi or Penang.",
            latitude = 6.3500,
            longitude = 99.8000,
            wikiTitle = "Langkawi",
            mapQuery = "Langkawi, Malaysia",
            searchQuery = "Kuala Lumpur Langkawi Malaysia travel guide"
        ),
        TravelDestination(
            id = "intl_turkey",
            name = "Istanbul & Cappadocia",
            country = "Turkey",
            isBangladesh = false,
            categoryLabel = "Historic Crossroads & Balloons",
            moods = setOf(
                TravelMood.ROMANTIC_ESCAPE, TravelMood.HISTORICAL_DISCOVERY, TravelMood.CULTURAL_EXPLORER,
                TravelMood.ADVENTURE_SEEKER, TravelMood.PHOTOGRAPHY_SCENIC, TravelMood.LUXURY_COMFORT
            ),
            whyByMood = mapOf(
                TravelMood.ROMANTIC_ESCAPE to "Hundreds of hot-air balloons drifting above Cappadocia's rose valleys at dawn.",
                TravelMood.HISTORICAL_DISCOVERY to "Hagia Sophia, Topkapi Palace, and Grand Bazaar span millennia of history."
            ),
            defaultWhy = "Bridging Europe and Asia with storied mosques, Bosphorus sunsets, and surreal Cappadocia balloon valleys.",
            mainAttractions = listOf("Göreme Balloon Valleys", "Hagia Sophia & Blue Mosque", "Grand Bazaar", "Bosphorus Strait", "Uçhisar Castle"),
            recommendedActivities = listOf("Sunrise terrace balloon viewing", "Bosphorus ferry cruise", "Pottery workshop in Avanos", "Turkish tea in historic courtyards"),
            bestTimeToVisit = "April–May and September–October",
            estimatedBudgetNote = "Estimate only: ~$1,300 – $2,600 USD for 7 days.",
            suitableDuration = "6 – 8 days",
            travelTips = "Stay 2–3 mornings in Cappadocia because balloon flights depend on daily wind safety.",
            latitude = 38.6431,
            longitude = 34.8289,
            wikiTitle = "Cappadocia",
            mapQuery = "Goreme, Cappadocia, Turkey",
            searchQuery = "Istanbul Cappadocia Turkey travel guide"
        ),
        TravelDestination(
            id = "intl_nepal",
            name = "Pokhara & Kathmandu",
            country = "Nepal",
            isBangladesh = false,
            categoryLabel = "Himalayan Lakes & Peaks",
            moods = setOf(
                TravelMood.MOUNTAIN_EXPLORER, TravelMood.ADVENTURE_SEEKER, TravelMood.NATURE_LOVER,
                TravelMood.SPIRITUAL_PEACEFUL, TravelMood.SOLO_JOURNEY, TravelMood.BUDGET_TRAVEL,
                TravelMood.FRIENDS_TRIP, TravelMood.REFRESH_MIND
            ),
            whyByMood = mapOf(
                TravelMood.BUDGET_TRAVEL to "Short flights from Dhaka and cozy lakeside stays make Himalayan trips affordable.",
                TravelMood.MOUNTAIN_EXPLORER to "Crisp Annapurna sunrise views at Sarangkot and Poon Hill treks."
            ),
            defaultWhy = "Peaceful Himalayan neighbor combining serene lakeside cafés in Pokhara with centuries-old mountain shrines.",
            mainAttractions = listOf("Phewa Lake & Tal Barahi", "Sarangkot Sunrise Viewpoint", "World Peace Pagoda", "Patan Durbar Square"),
            recommendedActivities = listOf("Rowing across Phewa Lake", "Sunrise Himalayan panorama", "Gentle day hikes in Pokhara hills", "Browsing cozy lakeside cafes"),
            bestTimeToVisit = "October–November and March–April (crisp mountain visibility)",
            estimatedBudgetNote = "Estimate only: ~$450 – $1,050 USD for 4–6 days from Dhaka.",
            suitableDuration = "4 – 6 days",
            travelTips = "Pack layered clothing for cool mornings and sunny midday mountain walks.",
            latitude = 28.2096,
            longitude = 83.9856,
            wikiTitle = "Pokhara",
            mapQuery = "Pokhara, Nepal",
            searchQuery = "Pokhara Nepal travel guide"
        ),
        TravelDestination(
            id = "intl_dubai",
            name = "Dubai",
            country = "United Arab Emirates",
            isBangladesh = false,
            categoryLabel = "Luxury Skyline, Shopping & Desert",
            moods = setOf(
                TravelMood.LUXURY_COMFORT, TravelMood.SHOPPING_CITY, TravelMood.FUN_ENTERTAINMENT,
                TravelMood.FAMILY_VACATION, TravelMood.ADVENTURE_SEEKER, TravelMood.FRIENDS_TRIP
            ),
            whyByMood = mapOf(
                TravelMood.SHOPPING_CITY to "Iconic Dubai Mall, Gold & Spice Souks, and glamorous marina promenades.",
                TravelMood.LUXURY_COMFORT to "Iconic architecture, waterfront dining, and tranquil desert luxury resorts."
            ),
            defaultWhy = "Futuristic desert metropolis offering world-class shopping, golden dune sunsets, and historic Al Fahidi lanes.",
            mainAttractions = listOf("Burj Khalifa & Dubai Mall", "Al Fahidi Historical Neighbourhood", "Jumeirah Coastline", "Red Dunes Desert Reserve"),
            recommendedActivities = listOf("Golden hour desert dune drive", "Abra boat ride across Dubai Creek", "Evening fountain promenade", "Shopping & cafe hopping"),
            bestTimeToVisit = "November to March (warm sunny winter)",
            estimatedBudgetNote = "Estimate only: ~$1,100 – $2,800+ USD for 4–5 days.",
            suitableDuration = "4 – 5 days",
            travelTips = "Combine modern Downtown stops with old Dubai Creek souks using the driverless Metro.",
            latitude = 25.2048,
            longitude = 55.2708,
            wikiTitle = "Dubai",
            mapQuery = "Dubai, United Arab Emirates",
            searchQuery = "Dubai UAE travel itinerary attractions"
        ),
        TravelDestination(
            id = "intl_italy",
            name = "Amalfi Coast & Rome",
            country = "Italy",
            isBangladesh = false,
            categoryLabel = "Mediterranean Cliffs & Ancient Art",
            moods = setOf(
                TravelMood.ROMANTIC_ESCAPE, TravelMood.HISTORICAL_DISCOVERY, TravelMood.CULTURAL_EXPLORER,
                TravelMood.LUXURY_COMFORT, TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.HISTORICAL_DISCOVERY to "Walk beside the Colosseum, Roman Forum, and Renaissance piazzas.",
                TravelMood.ROMANTIC_ESCAPE to "Pastel cliffside villages above cobalt seas and sunset terraces."
            ),
            defaultWhy = "Sun-drenched Italian romance blending historic piazzas, lemon-grove coastlines, and timeless art.",
            mainAttractions = listOf("Positano & Ravello", "Colosseum & Trevi Fountain", "Villa Cimbrone Gardens", "Capri Island"),
            recommendedActivities = listOf("Coastal ferry hopping along Amalfi", "Evening piazza gelato walks", "Art & history exploration in Rome"),
            bestTimeToVisit = "May–June and September–October",
            estimatedBudgetNote = "Estimate only: ~$1,900 – $3,600+ USD for 7 days.",
            suitableDuration = "6 – 8 days",
            travelTips = "Travel along the Amalfi Coast by ferry rather than narrow buses for smoother sea views.",
            latitude = 40.6333,
            longitude = 14.6029,
            wikiTitle = "Amalfi_Coast",
            mapQuery = "Amalfi Coast, Italy",
            searchQuery = "Amalfi Coast Rome Italy travel guide"
        ),
        TravelDestination(
            id = "intl_france",
            name = "Paris & Annecy",
            country = "France",
            isBangladesh = false,
            categoryLabel = "Art, Boutiques & Alpine Canals",
            moods = setOf(
                TravelMood.ROMANTIC_ESCAPE, TravelMood.CULTURAL_EXPLORER, TravelMood.SHOPPING_CITY,
                TravelMood.SOLO_JOURNEY, TravelMood.LUXURY_COMFORT, TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.ROMANTIC_ESCAPE to "Seine riverbanks, Eiffel Tower sparkle, and flower-lined cafés.",
                TravelMood.SHOPPING_CITY to "Champs-Élysées, Le Marais boutiques, and artisan patisseries."
            ),
            defaultWhy = "Timeless elegance combining Parisian art museums and patisseries with serene lakeside charm in Annecy.",
            mainAttractions = listOf("Louvre & Musée d'Orsay", "Montmartre", "Seine River Promenade", "Lake Annecy Old Town"),
            recommendedActivities = listOf("Morning pastry walk in Le Marais", "Sunset boat cruise on the Seine", "Museum afternoons", "Lakeside cycling in Annecy"),
            bestTimeToVisit = "April–June and September–October",
            estimatedBudgetNote = "Estimate only: ~$1,800 – $3,500+ USD for 6–7 days.",
            suitableDuration = "5 – 7 days",
            travelTips = "Start museum days early and leave unscheduled afternoons for cozy neighborhood cafés.",
            latitude = 48.8566,
            longitude = 2.3522,
            wikiTitle = "Paris",
            mapQuery = "Paris, France",
            searchQuery = "Paris France travel guide tips"
        ),
        TravelDestination(
            id = "intl_sri_lanka",
            name = "Ella & Galle",
            country = "Sri Lanka",
            isBangladesh = false,
            categoryLabel = "Misty Highlands & Ocean Fort",
            moods = setOf(
                TravelMood.NATURE_LOVER, TravelMood.RELAXED_PEACEFUL, TravelMood.BEACH_LOVER,
                TravelMood.SOLO_JOURNEY, TravelMood.REFRESH_MIND, TravelMood.BUDGET_TRAVEL,
                TravelMood.PHOTOGRAPHY_SCENIC
            ),
            whyByMood = mapOf(
                TravelMood.PHOTOGRAPHY_SCENIC to "Nine Arch Bridge highland trains winding past emerald tea hills.",
                TravelMood.REFRESH_MIND to "Warm coastal forts, gentle greenery, and welcoming island pace soothe tired minds."
            ),
            defaultWhy = "Compact emerald island blending scenic highland train journeys, tea valleys, and historic coastal forts.",
            mainAttractions = listOf("Nine Arch Bridge in Ella", "Galle Dutch Fort", "Mirissa Coast", "Kandy Lake & Temple"),
            recommendedActivities = listOf("Kandy-to-Ella scenic hill train", "Sunset walk along Galle Fort ramparts", "Waterfall hikes near Ella"),
            bestTimeToVisit = "December to April for south/hill regions",
            estimatedBudgetNote = "Estimate only: ~$650 – $1,350 USD for 5–7 days.",
            suitableDuration = "5 – 7 days",
            travelTips = "Reserve window seats on the Kandy-to-Ella train and pair hills with a relaxing south-coast finish.",
            latitude = 6.8667,
            longitude = 81.0466,
            wikiTitle = "Ella,_Sri_Lanka",
            mapQuery = "Ella, Sri Lanka",
            searchQuery = "Ella Galle Sri Lanka travel guide"
        )
    )

    fun recommendFor(mood: TravelMood?, withinBangladesh: Boolean): List<TravelDestination> {
        val scoped = allDestinations.filter { it.isBangladesh == withinBangladesh }
        if (mood == null) return scoped
        val exact = scoped.filter { mood in it.moods }
        return if (exact.isNotEmpty()) exact else scoped
    }
}
