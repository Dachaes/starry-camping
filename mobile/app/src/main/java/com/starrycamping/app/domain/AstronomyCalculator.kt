package com.starrycamping.app.domain

import com.starrycamping.app.data.model.*
import com.starrycamping.app.data.local.*
import kotlin.math.*
import java.time.Instant

object AstronomyCalculator {

    // ── Coordinate Transform: RA/Dec → Alt/Az ────────────────────────────────

    fun toHorizontal(raDeg: Double, decDeg: Double, observer: ObserverLocation, instant: Instant): HorizontalCoord {
        val jd = instant.toEpochMilli() / 86400000.0 + 2440587.5
        val T = (jd - 2451545.0) / 36525.0

        // Greenwich Mean Sidereal Time (degrees)
        var gmst = 280.46061837 + 360.98564736629 * (jd - 2451545.0) +
                0.000387933 * T * T - T * T * T / 38710000.0
        gmst = ((gmst % 360.0) + 360.0) % 360.0

        // Local Sidereal Time
        val lst = ((gmst + observer.longitude) % 360.0 + 360.0) % 360.0

        // Hour Angle
        val ha = ((lst - raDeg) % 360.0 + 360.0) % 360.0
        val haRad = Math.toRadians(ha)
        val decRad = Math.toRadians(decDeg)
        val latRad = Math.toRadians(observer.latitude)

        // Altitude
        val sinAlt = sin(decRad) * sin(latRad) + cos(decRad) * cos(latRad) * cos(haRad)
        val altRad = asin(sinAlt.coerceIn(-1.0, 1.0))

        // Azimuth (North=0, East=90, South=180, West=270)
        val cosAlt = cos(altRad).coerceAtLeast(1e-10)
        val cosAz = (sin(decRad) - sin(latRad) * sinAlt) / (cosAlt * cos(latRad))
        var azDeg = Math.toDegrees(acos(cosAz.coerceIn(-1.0, 1.0)))
        if (sin(haRad) > 0) azDeg = 360.0 - azDeg

        return HorizontalCoord(Math.toDegrees(altRad), azDeg)
    }

    // ── Sky Map Projection (North=up, East=left) ──────────────────────────────

    fun project(altDeg: Double, azimuthDeg: Double, cx: Float, cy: Float, skyRadius: Float): Pair<Float, Float>? {
        if (altDeg <= 0.0) return null
        val r = skyRadius * ((90.0 - altDeg) / 90.0).toFloat()
        val azRad = Math.toRadians(azimuthDeg)
        val x = cx - (sin(azRad) * r).toFloat()
        val y = cy - (cos(azRad) * r).toFloat()
        return x to y
    }

    // ── Magnitude → Visual Properties ─────────────────────────────────────────

    fun magnitudeToRadius(mag: Float): Float = ((5.5f - mag * 0.75f).coerceIn(1.0f, 7.0f))

    fun magnitudeToAlpha(mag: Float): Float = ((1.0f - mag / 7.0f).coerceIn(0.2f, 1.0f))

    // ── BV Color Index → Star Color (hex ARGB) ────────────────────────────────

    fun bvToColorArgb(bv: Float?): Long {
        val b = bv ?: 0.0f
        return when {
            b < -0.3f -> 0xFFB0C4FF  // blue-white
            b < 0.0f  -> 0xFFD0DCFF  // white-blue
            b < 0.3f  -> 0xFFEEEEFF  // white
            b < 0.6f  -> 0xFFFFFFCC  // yellow-white
            b < 1.0f  -> 0xFFFFDD66  // yellow
            b < 1.4f  -> 0xFFFFAA44  // orange
            else      -> 0xFFFF6644  // red-orange
        }
    }

    // ── Azimuth → Direction String ────────────────────────────────────────────

    fun azToDirectionKo(az: Double): String {
        val n = ((az % 360.0) + 360.0) % 360.0
        return when {
            n < 22.5 || n >= 337.5 -> "북"
            n < 67.5  -> "북동"
            n < 112.5 -> "동"
            n < 157.5 -> "남동"
            n < 202.5 -> "남"
            n < 247.5 -> "남서"
            n < 292.5 -> "서"
            else      -> "북서"
        }
    }

    // ── Full Catalog Calculation ──────────────────────────────────────────────

    data class SkyMapResult(
        val stars: List<StarAltAz>,
        val lines: List<ConstellationLineAltAz>,
        val visibleConstellations: List<ConstellationVisibility>
    )

    fun calculateSkyMap(
        stars: List<LocalStarEntity>,
        constellations: List<LocalConstellationEntity>,
        linePoints: List<LocalConstellationLinePointEntity>,
        observer: ObserverLocation,
        instant: Instant
    ): SkyMapResult {
        // Map hipId → HorizontalCoord
        val hipCoordMap = stars.associate { s ->
            s.hipId to toHorizontal(s.raDeg, s.decDeg, observer, instant)
        }

        // Star list with Alt/Az
        val starAltAzList = stars.map { s ->
            val coord = hipCoordMap[s.hipId] ?: HorizontalCoord(0.0, 0.0)
            StarAltAz(
                hipId = s.hipId,
                altDeg = coord.altDeg,
                azimuthDeg = coord.azimuthDeg,
                magnitude = s.magnitude ?: 5.0f,
                bvIndex = s.bvIndex,
                nameKo = s.properNameKo
            )
        }

        // Constellation lines grouped
        val linesGrouped = linePoints
            .groupBy { it.constellationCode }
            .mapValues { (_, pts) ->
                pts.groupBy { it.lineNo }
                    .entries.sortedBy { it.key }
                    .map { (lineNo, linePts) ->
                        ConstellationLineAltAz(
                            constellationCode = linePts.first().constellationCode,
                            lineNo = lineNo,
                            points = linePts.sortedBy { it.pointNo }.map { pt ->
                                val coord = if (pt.hipId != null) {
                                    hipCoordMap[pt.hipId] ?: toHorizontal(pt.raDeg, pt.decDeg, observer, instant)
                                } else {
                                    toHorizontal(pt.raDeg, pt.decDeg, observer, instant)
                                }
                                AltAzPoint(coord.altDeg, coord.azimuthDeg)
                            }
                        )
                    }
            }

        val allLines = linesGrouped.values.flatten()

        // Visible constellations
        val constellationMap = constellations.associateBy { it.code }
        val linesByCode = linesGrouped.keys

        val visibleConstellations = linesByCode.mapNotNull { code ->
            val cLines = linesGrouped[code] ?: return@mapNotNull null
            val allPts = cLines.flatMap { it.points }
            val visiblePts = allPts.filter { it.altDeg > 5.0 }
            if (visiblePts.isEmpty()) return@mapNotNull null

            val maxAlt = allPts.maxOf { it.altDeg }
            val centroidAz = visiblePts.map { it.azimuthDeg }.average()
            val meta = constellationMap[code]

            // Fallback: if no label coord, use first visible point
            val labelCoord = if (meta?.labelRaDeg != null && meta.labelDecDeg != null) {
                toHorizontal(meta.labelRaDeg, meta.labelDecDeg, observer, instant)
            } else null

            ConstellationVisibility(
                code = code,
                koreanName = meta?.koreanName ?: code,
                englishName = meta?.englishName,
                maxAltDeg = maxAlt,
                centroidAzDeg = centroidAz,
                bestSeason = meta?.bestSeason,
                descriptionKo = meta?.descriptionKo,
                observationTipKo = meta?.observationTipKo,
                labelRaDeg = meta?.labelRaDeg,
                labelDecDeg = meta?.labelDecDeg
            )
        }.sortedByDescending { it.maxAltDeg }

        return SkyMapResult(starAltAzList, allLines, visibleConstellations)
    }
}
