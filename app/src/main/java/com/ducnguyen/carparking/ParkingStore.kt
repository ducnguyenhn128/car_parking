package com.ducnguyen.carparking

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class VehicleType(val label: String) {
    CAR("Ô tô"),
    MOTORBIKE("Xe máy")
}

data class Vehicle(
    val id: String,
    val name: String,
    val plate: String,
    val type: VehicleType
)

data class ParkingLocation(
    val building: String,
    val floor: String,
    val zone: String,
    val updatedAt: Long
)

data class HistoryEntry(
    val id: String,
    val vehicleId: String,
    val vehicleName: String,
    val plate: String,
    val type: VehicleType,
    val building: String,
    val floor: String,
    val zone: String,
    val timestamp: Long,
    val cleared: Boolean
)

data class AppState(
    val vehicles: List<Vehicle>,
    val locations: Map<String, ParkingLocation>,
    val history: List<HistoryEntry>
)

object ParkingConstants {
    val BUILDINGS = listOf("RIVER A", "RIVER B", "PARK 1", "PARK 2", "PARK 3")
    val FLOORS = listOf("B1", "B2", "B3")
}

/**
 * Local persistence only (SharedPreferences + JSON). No network / backend,
 * so the app works fully offline and data never leaves the phone.
 */
class ParkingStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppState {
        if (!prefs.contains(KEY_VEHICLES)) {
            val seeded = seedState()
            save(seeded)
            return seeded
        }
        return AppState(
            vehicles = parseVehicles(prefs.getString(KEY_VEHICLES, "[]") ?: "[]"),
            locations = parseLocations(prefs.getString(KEY_LOCATIONS, "{}") ?: "{}"),
            history = parseHistory(prefs.getString(KEY_HISTORY, "[]") ?: "[]")
        )
    }

    fun save(state: AppState) {
        prefs.edit()
            .putString(KEY_VEHICLES, vehiclesToJson(state.vehicles).toString())
            .putString(KEY_LOCATIONS, locationsToJson(state.locations).toString())
            .putString(KEY_HISTORY, historyToJson(state.history).toString())
            .apply()
    }

    private fun seedState(): AppState = AppState(
        vehicles = listOf(
            Vehicle(UUID.randomUUID().toString(), "Ô tô 1", "", VehicleType.CAR),
            Vehicle(UUID.randomUUID().toString(), "Ô tô 2", "", VehicleType.CAR),
            Vehicle(UUID.randomUUID().toString(), "Xe máy 1", "", VehicleType.MOTORBIKE),
            Vehicle(UUID.randomUUID().toString(), "Xe máy 2", "", VehicleType.MOTORBIKE)
        ),
        locations = emptyMap(),
        history = emptyList()
    )

    private fun vehiclesToJson(vehicles: List<Vehicle>): JSONArray {
        val arr = JSONArray()
        vehicles.forEach { v ->
            arr.put(
                JSONObject()
                    .put("id", v.id)
                    .put("name", v.name)
                    .put("plate", v.plate)
                    .put("type", v.type.name)
            )
        }
        return arr
    }

    private fun parseVehicles(json: String): List<Vehicle> = try {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Vehicle(
                id = o.optString("id"),
                name = o.optString("name"),
                plate = o.optString("plate"),
                type = runCatching { VehicleType.valueOf(o.optString("type")) }
                    .getOrDefault(VehicleType.CAR)
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun locationsToJson(locations: Map<String, ParkingLocation>): JSONObject {
        val obj = JSONObject()
        locations.forEach { (vehicleId, loc) ->
            obj.put(
                vehicleId,
                JSONObject()
                    .put("building", loc.building)
                    .put("floor", loc.floor)
                    .put("zone", loc.zone)
                    .put("updatedAt", loc.updatedAt)
            )
        }
        return obj
    }

    private fun parseLocations(json: String): Map<String, ParkingLocation> = try {
        val obj = JSONObject(json)
        val result = mutableMapOf<String, ParkingLocation>()
        obj.keys().forEach { key ->
            val o = obj.getJSONObject(key)
            result[key] = ParkingLocation(
                building = o.optString("building"),
                floor = o.optString("floor"),
                zone = o.optString("zone"),
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }
        result
    } catch (e: Exception) {
        emptyMap()
    }

    private fun historyToJson(history: List<HistoryEntry>): JSONArray {
        val arr = JSONArray()
        history.forEach { h ->
            arr.put(
                JSONObject()
                    .put("id", h.id)
                    .put("vehicleId", h.vehicleId)
                    .put("vehicleName", h.vehicleName)
                    .put("plate", h.plate)
                    .put("type", h.type.name)
                    .put("building", h.building)
                    .put("floor", h.floor)
                    .put("zone", h.zone)
                    .put("timestamp", h.timestamp)
                    .put("cleared", h.cleared)
            )
        }
        return arr
    }

    private fun parseHistory(json: String): List<HistoryEntry> = try {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            HistoryEntry(
                id = o.optString("id"),
                vehicleId = o.optString("vehicleId"),
                vehicleName = o.optString("vehicleName"),
                plate = o.optString("plate"),
                type = runCatching { VehicleType.valueOf(o.optString("type")) }
                    .getOrDefault(VehicleType.CAR),
                building = o.optString("building"),
                floor = o.optString("floor"),
                zone = o.optString("zone"),
                timestamp = o.optLong("timestamp", 0L),
                cleared = o.optBoolean("cleared", false)
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    private companion object {
        const val PREFS_NAME = "car_parking"
        const val KEY_VEHICLES = "vehicles_json"
        const val KEY_LOCATIONS = "locations_json"
        const val KEY_HISTORY = "history_json"
    }
}
