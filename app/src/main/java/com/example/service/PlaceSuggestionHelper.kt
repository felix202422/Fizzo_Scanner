package com.example.service

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class PlaceItem(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val type: String = "Place" // "City", "Landmark", "Airport", "Park", "Place"
)

object PlaceSuggestionHelper {

    // Comprehensive built-in catalog for instant zero-latency autocomplete
    val POPULAR_PLACES = listOf(
        // Tanzania & East Africa
        PlaceItem("Dar es Salaam", "Tanzania", -6.7924, 39.2083, "City"),
        PlaceItem("Dodoma", "Capital of Tanzania", -6.1630, 35.7516, "City"),
        PlaceItem("Arusha", "Tanzania", -3.3869, 36.6830, "City"),
        PlaceItem("Zanzibar (Stone Town)", "Tanzania", -6.1659, 39.1994, "City"),
        PlaceItem("Mount Kilimanjaro", "Kilimanjaro National Park, Tanzania", -3.0674, 37.3556, "Landmark"),
        PlaceItem("Serengeti National Park", "Mara / Simiyu, Tanzania", -2.3333, 34.8333, "Park"),
        PlaceItem("Ngorongoro Crater", "Arusha, Tanzania", -3.2417, 35.4875, "Park"),
        PlaceItem("Julius Nyerere Intl Airport (DAR)", "Dar es Salaam, Tanzania", -6.8781, 39.2026, "Airport"),
        PlaceItem("Kilimanjaro Intl Airport (JRO)", "Hai District, Tanzania", -3.4294, 37.0745, "Airport"),
        PlaceItem("Mwanza", "Lake Victoria, Tanzania", -2.5167, 32.9000, "City"),
        PlaceItem("Mbeya", "Southern Highlands, Tanzania", -8.9000, 33.4500, "City"),
        PlaceItem("Tanga", "Tanzania", -5.0689, 39.0988, "City"),
        PlaceItem("Morogoro", "Tanzania", -6.8278, 37.6639, "City"),
        PlaceItem("Nairobi", "Kenya", -1.2921, 36.8219, "City"),
        PlaceItem("Mombasa", "Kenya", -4.0435, 39.6682, "City"),
        PlaceItem("Maasai Mara National Reserve", "Narok, Kenya", -1.4833, 35.1333, "Park"),
        PlaceItem("Jomo Kenyatta Intl Airport (NBO)", "Nairobi, Kenya", -1.3192, 36.9278, "Airport"),
        PlaceItem("Kampala", "Uganda", 0.3476, 32.5825, "City"),
        PlaceItem("Kigali", "Rwanda", -1.9441, 30.0619, "City"),
        PlaceItem("Addis Ababa", "Ethiopia", 9.0300, 38.7400, "City"),

        // Africa Major Hubs
        PlaceItem("Johannesburg", "South Africa", -26.2041, 28.0473, "City"),
        PlaceItem("Cape Town", "South Africa", -33.9249, 18.4241, "City"),
        PlaceItem("Table Mountain", "Cape Town, South Africa", -33.9628, 18.4098, "Landmark"),
        PlaceItem("Victoria Falls", "Livingstone / Victoria Falls, Zimbabwe/Zambia", -17.9243, 25.8572, "Landmark"),
        PlaceItem("Cairo", "Egypt", 30.0444, 31.2357, "City"),
        PlaceItem("Pyramids of Giza", "Al Giza, Egypt", 29.9792, 31.1342, "Landmark"),
        PlaceItem("Lagos", "Nigeria", 6.5244, 3.3792, "City"),
        PlaceItem("Accra", "Ghana", 5.6037, -0.1870, "City"),
        PlaceItem("Casablanca", "Morocco", 33.5731, -7.5898, "City"),
        PlaceItem("Marrakech", "Morocco", 31.6295, -7.9811, "City"),

        // Middle East & Asia
        PlaceItem("Dubai", "United Arab Emirates", 25.2048, 55.2708, "City"),
        PlaceItem("Burj Khalifa", "Downtown Dubai, UAE", 25.1972, 55.2744, "Landmark"),
        PlaceItem("Dubai Mall", "Dubai, UAE", 25.1995, 55.2774, "Place"),
        PlaceItem("Abu Dhabi", "United Arab Emirates", 24.4539, 54.3773, "City"),
        PlaceItem("Sheikh Zayed Grand Mosque", "Abu Dhabi, UAE", 24.4128, 54.4744, "Landmark"),
        PlaceItem("Doha", "Qatar", 25.2854, 51.5310, "City"),
        PlaceItem("Riyadh", "Saudi Arabia", 24.7136, 46.6753, "City"),
        PlaceItem("Mecca (Makkah)", "Saudi Arabia", 21.3891, 39.8579, "Place"),
        PlaceItem("Medina (Madinah)", "Saudi Arabia", 24.5247, 39.5692, "Place"),
        PlaceItem("Mumbai", "Maharashtra, India", 19.0760, 72.8777, "City"),
        PlaceItem("Taj Mahal", "Agra, India", 27.1751, 78.0421, "Landmark"),
        PlaceItem("New Delhi", "India", 28.6139, 77.2090, "City"),
        PlaceItem("Bengaluru", "Karnataka, India", 12.9716, 77.5946, "City"),
        PlaceItem("Singapore", "Singapore", 1.3521, 103.8198, "City"),
        PlaceItem("Marina Bay Sands", "Singapore", 1.2838, 103.8591, "Landmark"),
        PlaceItem("Changi Airport (SIN)", "Singapore", 1.3644, 103.9915, "Airport"),
        PlaceItem("Tokyo", "Japan", 35.6762, 139.6503, "City"),
        PlaceItem("Mount Fuji", "Honshu, Japan", 35.3606, 138.7274, "Landmark"),
        PlaceItem("Seoul", "South Korea", 37.5665, 126.9780, "City"),
        PlaceItem("Bangkok", "Thailand", 13.7563, 100.5018, "City"),
        PlaceItem("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, "City"),
        PlaceItem("Petronas Twin Towers", "Kuala Lumpur, Malaysia", 3.1578, 101.7119, "Landmark"),
        PlaceItem("Beijing", "China", 39.9042, 116.4074, "City"),
        PlaceItem("Great Wall of China", "Huairou, Beijing, China", 40.4319, 116.5704, "Landmark"),
        PlaceItem("Shanghai", "China", 31.2304, 121.4737, "City"),
        PlaceItem("Hong Kong", "China", 22.3193, 114.1694, "City"),
        PlaceItem("Istanbul", "Turkey", 41.0082, 28.9784, "City"),

        // Europe
        PlaceItem("London", "United Kingdom", 51.5074, -0.1278, "City"),
        PlaceItem("Big Ben & Westminster", "London, UK", 51.5007, -0.1246, "Landmark"),
        PlaceItem("Heathrow Airport (LHR)", "London, UK", 51.4700, -0.4543, "Airport"),
        PlaceItem("Paris", "France", 48.8566, 2.3522, "City"),
        PlaceItem("Eiffel Tower", "Champ de Mars, Paris, France", 48.8584, 2.2945, "Landmark"),
        PlaceItem("Louvre Museum", "Paris, France", 48.8606, 2.3376, "Landmark"),
        PlaceItem("Charles de Gaulle Airport (CDG)", "Paris, France", 49.0097, 2.5479, "Airport"),
        PlaceItem("Rome", "Italy", 41.9028, 12.4964, "City"),
        PlaceItem("Colosseum", "Rome, Italy", 41.8902, 12.4922, "Landmark"),
        PlaceItem("Berlin", "Germany", 52.5200, 13.4050, "City"),
        PlaceItem("Amsterdam", "Netherlands", 52.3676, 4.9041, "City"),
        PlaceItem("Barcelona", "Catalonia, Spain", 41.3879, 2.1699, "City"),
        PlaceItem("Sagrada Familia", "Barcelona, Spain", 41.4036, 2.1744, "Landmark"),
        PlaceItem("Madrid", "Spain", 40.4168, -3.7038, "City"),
        PlaceItem("Vienna", "Austria", 48.2082, 16.3738, "City"),
        PlaceItem("Zurich", "Switzerland", 47.3769, 8.5417, "City"),
        PlaceItem("Stockholm", "Sweden", 59.3293, 18.0686, "City"),
        PlaceItem("Oslo", "Norway", 59.9139, 10.7522, "City"),

        // Americas & Australia
        PlaceItem("New York City", "New York, USA", 40.7128, -74.0060, "City"),
        PlaceItem("Times Square", "Manhattan, New York, USA", 40.7580, -73.9855, "Landmark"),
        PlaceItem("Statue of Liberty", "New York Harbor, USA", 40.6892, -74.0445, "Landmark"),
        PlaceItem("Central Park", "Manhattan, New York, USA", 40.7851, -73.9683, "Park"),
        PlaceItem("JFK Intl Airport (JFK)", "Queens, New York, USA", 40.6413, -73.7781, "Airport"),
        PlaceItem("Los Angeles", "California, USA", 34.0522, -118.2437, "City"),
        PlaceItem("Hollywood Walk of Fame", "Los Angeles, CA, USA", 34.1016, -118.3268, "Landmark"),
        PlaceItem("San Francisco", "California, USA", 37.7749, -122.4194, "City"),
        PlaceItem("Golden Gate Bridge", "San Francisco, CA, USA", 37.8199, -122.4783, "Landmark"),
        PlaceItem("Silicon Valley", "Palo Alto / Mountain View, CA, USA", 37.4419, -122.1430, "Place"),
        PlaceItem("Washington D.C.", "USA", 38.9072, -77.0369, "City"),
        PlaceItem("The White House", "Washington D.C., USA", 38.8977, -77.0365, "Landmark"),
        PlaceItem("Chicago", "Illinois, USA", 41.8781, -87.6298, "City"),
        PlaceItem("Miami", "Florida, USA", 25.7617, -80.1918, "City"),
        PlaceItem("Las Vegas", "Nevada, USA", 36.1699, -115.1398, "City"),
        PlaceItem("Grand Canyon", "Arizona, USA", 36.1069, -112.1129, "Landmark"),
        PlaceItem("Niagara Falls", "New York / Ontario, USA/Canada", 43.0962, -79.0377, "Landmark"),
        PlaceItem("Toronto", "Ontario, Canada", 43.6532, -79.3832, "City"),
        PlaceItem("Vancouver", "British Columbia, Canada", 49.2827, -123.1207, "City"),
        PlaceItem("Mexico City", "Mexico", 19.4326, -99.1332, "City"),
        PlaceItem("São Paulo", "Brazil", -23.5505, -46.6333, "City"),
        PlaceItem("Rio de Janeiro", "Brazil", -22.9068, -43.1729, "City"),
        PlaceItem("Christ the Redeemer", "Rio de Janeiro, Brazil", -22.9519, -43.2105, "Landmark"),
        PlaceItem("Buenos Aires", "Argentina", -34.6037, -58.3816, "City"),
        PlaceItem("Sydney", "New South Wales, Australia", -33.8688, 151.2093, "City"),
        PlaceItem("Sydney Opera House", "Sydney, Australia", -33.8568, 151.2153, "Landmark"),
        PlaceItem("Melbourne", "Victoria, Australia", -37.8136, 144.9631, "City"),
        PlaceItem("Auckland", "New Zealand", -36.8485, 174.7633, "City")
    )

    /**
     * Searches places by matching against the built-in database first (instant),
     * and asynchronously enriches with Android system Geocoder for arbitrary addresses.
     */
    suspend fun searchPlaces(context: Context, query: String): List<PlaceItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@withContext POPULAR_PLACES.take(12)
        }

        val qLower = trimmed.lowercase(Locale.ROOT)

        // 1. Instant local matching
        val localMatches = POPULAR_PLACES.filter {
            it.title.lowercase(Locale.ROOT).contains(qLower) ||
            it.subtitle.lowercase(Locale.ROOT).contains(qLower) ||
            it.type.lowercase(Locale.ROOT).contains(qLower)
        }.sortedBy {
            // Prioritize titles that start with the query
            val titleLower = it.title.lowercase(Locale.ROOT)
            if (titleLower.startsWith(qLower)) 0
            else if (titleLower.contains(qLower)) 1
            else 2
        }

        // 2. Query Geocoder if query is >= 3 chars and local matches are few
        val geocoderMatches = if (trimmed.length >= 3 && localMatches.size < 6) {
            fetchFromGeocoder(context, trimmed)
        } else {
            emptyList()
        }

        // Combine deduplicated
        val combined = mutableListOf<PlaceItem>()
        combined.addAll(localMatches)

        for (geo in geocoderMatches) {
            val isDuplicate = combined.any { existing ->
                existing.title.equals(geo.title, ignoreCase = true) ||
                (Math.abs(existing.latitude - geo.latitude) < 0.001 && Math.abs(existing.longitude - geo.longitude) < 0.001)
            }
            if (!isDuplicate) {
                combined.add(geo)
            }
        }

        combined.take(10)
    }

    private suspend fun fetchFromGeocoder(context: Context, query: String): List<PlaceItem> {
        return try {
            if (!Geocoder.isPresent()) return emptyList()

            val geocoder = Geocoder(context, Locale.getDefault())

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 5, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val items = addresses.mapNotNull { addressToPlaceItem(it) }
                            cont.resume(items)
                        }

                        override fun onError(errorMessage: String?) {
                            cont.resume(emptyList())
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName(query, 5) ?: emptyList()
                addresses.mapNotNull { addressToPlaceItem(it) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun reverseGeocode(context: Context, latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val addr = addresses.firstOrNull()
                            if (addr != null) {
                                val parts = listOfNotNull(
                                    addr.featureName.takeIf { it != addr.locality },
                                    addr.locality ?: addr.subAdminArea,
                                    addr.adminArea,
                                    addr.countryName
                                ).distinct()
                                cont.resume(if (parts.isNotEmpty()) parts.joinToString(", ") else null)
                            } else {
                                cont.resume(null)
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            cont.resume(null)
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1) ?: emptyList()
                val addr = addresses.firstOrNull()
                if (addr != null) {
                    val parts = listOfNotNull(
                        addr.featureName.takeIf { it != addr.locality },
                        addr.locality ?: addr.subAdminArea,
                        addr.adminArea,
                        addr.countryName
                    ).distinct()
                    if (parts.isNotEmpty()) parts.joinToString(", ") else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun addressToPlaceItem(address: Address): PlaceItem? {
        val lat = address.latitude
        val lng = address.longitude
        if (lat == 0.0 && lng == 0.0) return null

        val featureName = address.featureName ?: address.locality ?: address.subAdminArea ?: address.adminArea ?: "Location"
        val subtitleParts = listOfNotNull(
            address.locality.takeIf { it != featureName },
            address.adminArea,
            address.countryName
        )
        val subtitle = if (subtitleParts.isNotEmpty()) subtitleParts.joinToString(", ") else address.countryName ?: "Map Location"

        return PlaceItem(
            title = featureName,
            subtitle = subtitle,
            latitude = lat,
            longitude = lng,
            type = if (address.featureName != null && address.featureName != address.locality) "Address" else "Place"
        )
    }
}
