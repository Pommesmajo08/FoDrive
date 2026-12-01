package de.fodrive.app.tracking

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LiveSnapshot(
    val recording: Boolean = false,
    val tripId: Long? = null,
    val startTime: Long = 0,
    val elapsedMs: Long = 0,
    val hasFix: Boolean = false,
    val accuracy: Float? = null,
    val satellitesUsed: Int = 0,
    val satellitesTotal: Int = 0,
    val speedMs: Double = 0.0,
    val maxSpeedMs: Double = 0.0,
    val distanceM: Double = 0.0,
    val movingTimeMs: Long = 0,
    val altitude: Double? = null,
    val bearing: Float? = null,
    val elevationGain: Double = 0.0,
    val gLong: Double = 0.0,
    val gLat: Double = 0.0,
    val gCalibrated: Boolean = false,
    val gCalibrationProgress: Float = 0f,
    val gTrail: List<Pair<Float, Float>> = emptyList(),
    val maxAccelG: Double = 0.0,
    val maxBrakeG: Double = 0.0,
    val maxLatG: Double = 0.0,
    val best50: Long? = null,
    val best100: Long? = null,
    val runningLaunchMs: Long? = null,
    val harshAccel: Int = 0,
    val harshBrake: Int = 0,
    val harshCorner: Int = 0,
    val speeding: Boolean = false,
    val score: Int = 100,
    val lastFinishedTripId: Long? = null,
) {
    val avgSpeedMs: Double get() = if (elapsedMs > 0) distanceM / (elapsedMs / 1000.0) else 0.0
    val movingAvgSpeedMs: Double get() = if (movingTimeMs > 0) distanceM / (movingTimeMs / 1000.0) else 0.0
}

object LiveState {
    private val _state = MutableStateFlow(LiveSnapshot())
    val state: StateFlow<LiveSnapshot> = _state.asStateFlow()

    fun update(block: (LiveSnapshot) -> LiveSnapshot) = _state.update(block)
}
