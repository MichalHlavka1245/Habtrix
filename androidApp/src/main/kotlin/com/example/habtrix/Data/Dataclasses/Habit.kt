package com.example.habtrix.Data.Dataclasses

import org.json.JSONObject

data class Habit(
    val name: String,
    val optionalquest: String? = null,
    val optionalquest1: String? = null,
    val optionalquest2: String? = null,
    val optionalquest3: String? = null,
    val optionalquest4: String? = null,
    val type: String,
    val elo: Int = 0,
    val profileEloContribution: Int = 0
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("optionalquest", optionalquest)
            put("optionalquest1", optionalquest1)
            put("optionalquest2", optionalquest2)
            put("optionalquest3", optionalquest3)
            put("optionalquest4", optionalquest4)
            put("type", type)
            put("elo", elo)
            put("profileEloContribution", profileEloContribution)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): Habit {
            val habitElo = json.optInt("elo", 0)
            return Habit(
                name = json.optString("name", ""),
                optionalquest = json.optString("optionalquest").ifEmpty { null },
                optionalquest1 = json.optString("optionalquest1").ifEmpty { null },
                optionalquest2 = json.optString("optionalquest2").ifEmpty { null },
                optionalquest3 = json.optString("optionalquest3").ifEmpty { null },
                optionalquest4 = json.optString("optionalquest4").ifEmpty { null },
                type = json.optString("type", ""),
                elo = habitElo,
                profileEloContribution = json.optInt("profileEloContribution", habitElo)
            )
        }
    }
}
