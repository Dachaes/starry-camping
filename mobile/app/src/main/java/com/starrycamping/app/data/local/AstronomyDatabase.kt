package com.starrycamping.app.data.local

import android.content.Context
import androidx.room.*

// ── Entities ──────────────────────────────────────────────────────────────────

@Entity(tableName = "local_star")
data class LocalStarEntity(
    @PrimaryKey val hipId: Int,
    val raDeg: Double,
    val decDeg: Double,
    val magnitude: Float?,
    val bvIndex: Float?,
    val properName: String?,
    val properNameKo: String?
)

@Entity(tableName = "local_constellation")
data class LocalConstellationEntity(
    @PrimaryKey val code: String,
    val koreanName: String,
    val englishName: String?,
    val latinName: String?,
    val bestSeason: String?,
    val bestMonthsJson: String,
    val descriptionKo: String?,
    val observationTipKo: String?,
    val audioUrl: String?,
    val featured: Boolean,
    val labelRaDeg: Double?,
    val labelDecDeg: Double?
)

@Entity(
    tableName = "local_constellation_line_point",
    primaryKeys = ["constellationCode", "lineNo", "pointNo"]
)
data class LocalConstellationLinePointEntity(
    val constellationCode: String,
    val lineNo: Int,
    val pointNo: Int,
    val hipId: Int?,
    val raDeg: Double,
    val decDeg: Double
)

@Entity(tableName = "astronomy_catalog_meta")
data class AstronomyCatalogMetaEntity(
    @PrimaryKey val id: Int = 1,
    val version: String,
    val downloadedAtEpochMillis: Long,
    val maxMagnitude: Float
)

// ── DAO ───────────────────────────────────────────────────────────────────────

@Dao
interface AstronomyDao {

    @Query("SELECT * FROM local_star WHERE magnitude IS NULL OR magnitude <= :maxMag ORDER BY magnitude ASC")
    suspend fun getStars(maxMag: Float): List<LocalStarEntity>

    @Query("SELECT * FROM local_constellation ORDER BY koreanName ASC")
    suspend fun getConstellations(): List<LocalConstellationEntity>

    @Query("SELECT * FROM local_constellation_line_point ORDER BY constellationCode, lineNo, pointNo")
    suspend fun getLinePoints(): List<LocalConstellationLinePointEntity>

    @Query("SELECT * FROM astronomy_catalog_meta WHERE id = 1")
    suspend fun getMeta(): AstronomyCatalogMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStars(items: List<LocalStarEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConstellations(items: List<LocalConstellationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinePoints(items: List<LocalConstellationLinePointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeta(meta: AstronomyCatalogMetaEntity)

    @Query("DELETE FROM local_star")
    suspend fun deleteStars()

    @Query("DELETE FROM local_constellation")
    suspend fun deleteConstellations()

    @Query("DELETE FROM local_constellation_line_point")
    suspend fun deleteLinePoints()
}

// ── Database ──────────────────────────────────────────────────────────────────

@Database(
    entities = [
        LocalStarEntity::class,
        LocalConstellationEntity::class,
        LocalConstellationLinePointEntity::class,
        AstronomyCatalogMetaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AstronomyDatabase : RoomDatabase() {

    abstract fun astronomyDao(): AstronomyDao

    companion object {
        @Volatile private var INSTANCE: AstronomyDatabase? = null

        fun getInstance(context: Context): AstronomyDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AstronomyDatabase::class.java,
                    "astronomy.db"
                ).build().also { INSTANCE = it }
            }
    }
}
