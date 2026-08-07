package com.starrycamping.app.data.model

// ── Remote DTOs (Gson-mapped from backend) ────────────────────────────────────

data class AstronomyCatalogDto(
    val version: String?,
    val generatedAt: String?,
    val constellations: List<ConstellationDto>,
    val stars: List<StarDto>,
    val constellationLines: List<ConstellationLineGroupDto>
)

data class StarDto(
    val hipId: Int,
    val raDeg: Double,
    val decDeg: Double,
    val magnitude: Float?,
    val bvIndex: Float?,
    val properName: String?,
    val properNameKo: String?
)

data class ConstellationDto(
    val code: String,
    val koreanName: String,
    val englishName: String?,
    val latinName: String?,
    val bestSeason: String?,
    val bestMonths: List<Int>?,
    val descriptionKo: String?,
    val observationTipKo: String?,
    val audioUrl: String?,
    val featured: Boolean,
    val labelRaDeg: Double?,
    val labelDecDeg: Double?
)

data class ConstellationLineGroupDto(
    val constellationCode: String,
    val lines: List<ConstellationLineDto>
)

data class ConstellationLineDto(
    val lineNo: Int,
    val points: List<ConstellationLinePointDto>
)

data class ConstellationLinePointDto(
    val pointNo: Int,
    val hipId: Int?,
    val raDeg: Double,
    val decDeg: Double
)

// ── Domain Models ─────────────────────────────────────────────────────────────

data class ObserverLocation(val latitude: Double, val longitude: Double)

data class HorizontalCoord(val altDeg: Double, val azimuthDeg: Double)

data class StarAltAz(
    val hipId: Int,
    val altDeg: Double,
    val azimuthDeg: Double,
    val magnitude: Float,
    val bvIndex: Float?,
    val nameKo: String?
)

data class AltAzPoint(val altDeg: Double, val azimuthDeg: Double)

data class ConstellationLineAltAz(
    val constellationCode: String,
    val lineNo: Int,
    val points: List<AltAzPoint>
)

data class ConstellationVisibility(
    val code: String,
    val koreanName: String,
    val englishName: String?,
    val maxAltDeg: Double,
    val centroidAzDeg: Double,
    val bestSeason: String?,
    val descriptionKo: String?,
    val observationTipKo: String?,
    val labelRaDeg: Double?,
    val labelDecDeg: Double?
)
