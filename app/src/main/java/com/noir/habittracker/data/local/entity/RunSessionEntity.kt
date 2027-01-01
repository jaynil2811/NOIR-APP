package com.noir.habittracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "runs")
data class RunSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mode: String = RunMode.OUTDOOR.key,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val durationSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val caloriesKcal: Int = 0,
    val steps: Int = 0,
    val avgPaceSecPerKm: Int = 0,
    val routeJson: String = "[]",
    val note: String = ""
) {
    fun toDomain(): RunSession = RunSession(
        id = id,
        mode = RunMode.fromKey(mode),
        startedAtMillis = startedAtMillis,
        durationSeconds = durationSeconds,
        distanceMeters = distanceMeters,
        caloriesKcal = caloriesKcal,
        steps = steps,
        avgPaceSecPerKm = avgPaceSecPerKm,
        routePoints = decodeRoute(routeJson),
        note = note
    )

    companion object {
        fun fromDomain(run: RunSession): RunSessionEntity = RunSessionEntity(
            id = run.id,
            mode = run.mode.key,
            startedAtMillis = run.startedAtMillis,
            durationSeconds = run.durationSeconds,
            distanceMeters = run.distanceMeters,
            caloriesKcal = run.caloriesKcal,
            steps = run.steps,
            avgPaceSecPerKm = run.avgPaceSecPerKm,
            routeJson = encodeRoute(run.routePoints),
            note = run.note
        )

        private fun encodeRoute(points: List<RoutePoint>): String {
            if (points.isEmpty()) return "[]"
            val arr = JSONArray()
            for (pt in points) {
                arr.put(
                    JSONObject()
                        .put("a", pt.lat)
                        .put("o", pt.lng)
                )
            }
            return arr.toString()
        }

        private fun decodeRoute(raw: String): List<RoutePoint> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(RoutePoint(obj.getDouble("a"), obj.getDouble("o")))
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
