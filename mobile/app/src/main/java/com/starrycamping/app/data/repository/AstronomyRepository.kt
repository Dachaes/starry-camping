package com.starrycamping.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.starrycamping.app.data.api.NetworkModule
import com.starrycamping.app.data.local.*
import com.starrycamping.app.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CatalogData(
    val stars: List<LocalStarEntity>,
    val constellations: List<LocalConstellationEntity>,
    val linePoints: List<LocalConstellationLinePointEntity>
)

class AstronomyRepository private constructor(context: Context) {

    private val api = NetworkModule.apiService
    private val gson = Gson()
    private val db by lazy { AstronomyDatabase.getInstance(context) }
    private val dao by lazy { db.astronomyDao() }

    companion object {
        private const val CACHE_TTL_MILLIS = 24 * 60 * 60 * 1000L
        private const val MAX_MAGNITUDE = 5.0f

        @Volatile private var INSTANCE: AstronomyRepository? = null

        fun getInstance(context: Context): AstronomyRepository =
            INSTANCE ?: synchronized(this) {
                AstronomyRepository(context.applicationContext).also { INSTANCE = it }
            }
    }

    suspend fun loadFromCache(): CatalogData? = withContext(Dispatchers.IO) {
        val meta = dao.getMeta() ?: return@withContext null
        val stars = dao.getStars(meta.maxMagnitude)
        if (stars.isEmpty()) return@withContext null
        CatalogData(
            stars = stars,
            constellations = dao.getConstellations(),
            linePoints = dao.getLinePoints()
        )
    }

    suspend fun isCacheStale(): Boolean = withContext(Dispatchers.IO) {
        val meta = dao.getMeta() ?: return@withContext true
        (System.currentTimeMillis() - meta.downloadedAtEpochMillis) > CACHE_TTL_MILLIS
    }

    suspend fun refreshFromServer(): Result<CatalogData> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getAstronomyCatalog(MAX_MAGNITUDE)
            val dto = response.data ?: error("서버 응답 데이터가 없습니다")
            replaceCatalog(dto)
            CatalogData(
                stars = dao.getStars(MAX_MAGNITUDE),
                constellations = dao.getConstellations(),
                linePoints = dao.getLinePoints()
            )
        }
    }

    private suspend fun replaceCatalog(dto: AstronomyCatalogDto) = withContext(Dispatchers.IO) {
        dao.deleteStars()
        dao.deleteConstellations()
        dao.deleteLinePoints()

        dao.insertStars(dto.stars.map { s ->
            LocalStarEntity(
                hipId = s.hipId,
                raDeg = s.raDeg,
                decDeg = s.decDeg,
                magnitude = s.magnitude,
                bvIndex = s.bvIndex,
                properName = s.properName,
                properNameKo = s.properNameKo
            )
        })

        val listType = object : TypeToken<List<Int>>() {}.type
        dao.insertConstellations(dto.constellations.map { c ->
            LocalConstellationEntity(
                code = c.code,
                koreanName = c.koreanName,
                englishName = c.englishName,
                latinName = c.latinName,
                bestSeason = c.bestSeason,
                bestMonthsJson = gson.toJson(c.bestMonths ?: emptyList<Int>()),
                descriptionKo = c.descriptionKo,
                observationTipKo = c.observationTipKo,
                audioUrl = c.audioUrl,
                featured = c.featured,
                labelRaDeg = c.labelRaDeg,
                labelDecDeg = c.labelDecDeg
            )
        })

        dao.insertLinePoints(dto.constellationLines.flatMap { group ->
            group.lines.flatMap { line ->
                line.points.map { pt ->
                    LocalConstellationLinePointEntity(
                        constellationCode = group.constellationCode,
                        lineNo = line.lineNo,
                        pointNo = pt.pointNo,
                        hipId = pt.hipId,
                        raDeg = pt.raDeg,
                        decDeg = pt.decDeg
                    )
                }
            }
        })

        dao.insertMeta(
            AstronomyCatalogMetaEntity(
                version = dto.version ?: "1",
                downloadedAtEpochMillis = System.currentTimeMillis(),
                maxMagnitude = MAX_MAGNITUDE
            )
        )
    }
}
