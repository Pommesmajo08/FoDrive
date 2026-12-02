package de.fodrive.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long = 0,
    val name: String? = null,
    val distanceM: Double = 0.0,
    val durationMs: Long = 0,
    val movingTimeMs: Long = 0,
    val maxSpeedMs: Double = 0.0,
    val maxAccelG: Double = 0.0,
    val maxBrakeG: Double = 0.0,
    val maxLatG: Double = 0.0,
    val best0to50Ms: Long? = null,
    val best0to100Ms: Long? = null,
    val harshAccel: Int = 0,
    val harshBrake: Int = 0,
    val harshCorner: Int = 0,
    val elevationGainM: Double = 0.0,
    val minAltM: Double? = null,
    val maxAltM: Double? = null,
    val speedingMs: Long = 0,
    val score: Int = 100,
    val pointCount: Int = 0,
    val finished: Boolean = false,
) {
    val avgSpeedMs: Double get() = if (durationMs > 0) distanceM / (durationMs / 1000.0) else 0.0
    val movingAvgSpeedMs: Double get() = if (movingTimeMs > 0) distanceM / (movingTimeMs / 1000.0) else 0.0
    val harshTotal: Int get() = harshAccel + harshBrake + harshCorner
}

@Entity(tableName = "track_points", indices = [Index("tripId")])
data class TrackPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val time: Long,
    val lat: Double,
    val lon: Double,
    val alt: Double?,
    val speedMs: Double,
    val bearing: Float?,
    val accuracy: Float,
    /** Längsbeschleunigung in g (+ = beschleunigen, - = bremsen) */
    val gLong: Double,
    /** Querbeschleunigung in g (+ = Rechtskurve, - = Linkskurve) */
    val gLat: Double,
)

@Dao
interface TripDao {
    @Insert
    suspend fun insertTrip(trip: Trip): Long

    @Update
    suspend fun updateTrip(trip: Trip)

    @Insert
    suspend fun insertPoints(points: List<TrackPoint>)

    @Query("SELECT * FROM trips WHERE finished = 1 ORDER BY startTime DESC")
    fun observeTrips(): Flow<List<Trip>>

    @Query("SELECT * FROM trips WHERE id = :id")
    fun observeTrip(id: Long): Flow<Trip?>

    @Query("SELECT * FROM track_points WHERE tripId = :id ORDER BY time")
    suspend fun points(id: Long): List<TrackPoint>

    @Query("SELECT * FROM trips WHERE finished = 0")
    suspend fun unfinished(): List<Trip>

    @Query("SELECT MAX(time) FROM track_points WHERE tripId = :id")
    suspend fun lastPointTime(id: Long): Long?

    @Query("SELECT COUNT(*) FROM track_points WHERE tripId = :id")
    suspend fun pointCount(id: Long): Int

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTripRow(id: Long)

    @Query("DELETE FROM track_points WHERE tripId = :id")
    suspend fun deletePoints(id: Long)

    @Transaction
    suspend fun deleteTrip(id: Long) {
        deletePoints(id)
        deleteTripRow(id)
    }

    @Query("UPDATE trips SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String?)

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun getTrip(id: Long): Trip?

    @Query("SELECT * FROM trips WHERE finished = 1 ORDER BY startTime")
    suspend fun allFinished(): List<Trip>

    @Query("SELECT * FROM trips WHERE finished = 1 ORDER BY startTime DESC LIMIT 1")
    suspend fun lastTrip(): Trip?

    @Query("SELECT COUNT(*) FROM trips WHERE finished = 1")
    fun observeFinishedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM trips WHERE startTime = :start")
    suspend fun countByStart(start: Long): Int

    /** Fahrt samt Messpunkten mit neuen IDs einfügen (Backup-Import) */
    @Transaction
    suspend fun insertTripWithPoints(trip: Trip, points: List<TrackPoint>): Long {
        val id = insertTrip(trip.copy(id = 0))
        points.chunked(500).forEach { chunk -> insertPoints(chunk.map { it.copy(id = 0, tripId = id) }) }
        return id
    }
}

@Database(entities = [Trip::class, TrackPoint::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "fodrive.db").build()
    }
}
