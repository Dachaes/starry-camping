package com.starrycamping.app.data.api

import com.starrycamping.app.data.model.*
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @GET("/api/v1/weather/current")
    suspend fun getCurrentWeather(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): ApiResponse<CurrentWeather>

    @GET("/api/v1/weather/hourly")
    suspend fun getHourlyWeather(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("days") days: Int = 1
    ): ApiResponse<List<HourlyWeather>>

    @GET("/api/v1/light-pollution")
    suspend fun getLightPollution(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): ApiResponse<LightPollution>

    @GET("/api/v1/campings/nearby")
    suspend fun getNearbyCampings(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radiusKm") radiusKm: Double = 30.0,
        @Query("size") size: Int = 5
    ): ApiResponse<List<CampingListItem>>

    @GET("/api/v1/moon")
    suspend fun getMoonCalendar(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): MoonCalendarResponse

    @GET("/api/v1/campings/{id}")
    suspend fun getCampingDetail(
        @Path("id") id: Long
    ): ApiResponse<CampingDetail>

    @GET("/api/v1/wellness")
    suspend fun getWellness(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius") radius: Int = 30000,
        @Query("numOfRows") numOfRows: Int = 8
    ): List<WellnessItem>

    @GET("/api/v1/star-index")
    suspend fun getStarIndex(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): StarIndexResponse

    @GET("/api/v1/star-index/top")
    suspend fun getStarIndexTop(
        @Query("n") n: Int = 5
    ): List<StarRankItem>

    @GET("/api/astronomy/catalog")
    suspend fun getAstronomyCatalog(
        @Query("maxMagnitude") maxMagnitude: Float = 5.0f
    ): ApiResponse<AstronomyCatalogDto>
}
