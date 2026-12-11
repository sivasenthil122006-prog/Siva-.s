package com.example.data.places

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class PlacesNearbyResponse(
    val status: String = "",
    val results: List<PlaceResultDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PlaceResultDto(
    val place_id: String = "",
    val name: String = "",
    val vicinity: String = "",
    val rating: Double? = null,
    val user_ratings_total: Int? = null,
    val geometry: PlaceGeometryDto? = null
)

@JsonClass(generateAdapter = true)
data class PlaceGeometryDto(
    val location: PlaceLatLngDto? = null
)

@JsonClass(generateAdapter = true)
data class PlaceLatLngDto(
    val lat: Double = 0.0,
    val lng: Double = 0.0
)

data class NearbyPlaceClinic(
    val placeId: String,
    val name: String,
    val address: String,
    val rating: Double?,
    val ratingCount: Int,
    val latitude: Double,
    val longitude: Double
)

interface GooglePlacesApi {
    @GET("maps/api/place/nearbysearch/json")
    suspend fun getNearbyDoctors(
        @Query("location") location: String,
        @Query("radius") radiusMeters: Int = 5000,
        @Query("type") type: String = "doctor",
        @Query("key") apiKey: String
    ): PlacesNearbyResponse
}

class GooglePlacesClient {
    private val api: GooglePlacesApi by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        Retrofit.Builder()
            .baseUrl("https://maps.googleapis.com/")
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GooglePlacesApi::class.java)
    }

    fun isConfigured(): Boolean =
        BuildConfig.GOOGLE_PLACES_API_KEY.isNotBlank() &&
            BuildConfig.GOOGLE_PLACES_API_KEY != "MY_GOOGLE_PLACES_API_KEY"

    suspend fun fetchNearbyClinics(lat: Double, lng: Double): List<NearbyPlaceClinic> {
        if (!isConfigured()) return emptyList()
        val key = BuildConfig.GOOGLE_PLACES_API_KEY
        return runCatching {
            val response = api.getNearbyDoctors(location = "$lat,$lng", apiKey = key)
            if (response.status != "OK" && response.status != "ZERO_RESULTS") {
                emptyList()
            } else {
                response.results.mapNotNull { dto ->
                    val coords = dto.geometry?.location ?: return@mapNotNull null
                    NearbyPlaceClinic(
                        placeId = dto.place_id,
                        name = dto.name,
                        address = dto.vicinity,
                        rating = dto.rating,
                        ratingCount = dto.user_ratings_total ?: 0,
                        latitude = coords.lat,
                        longitude = coords.lng
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
