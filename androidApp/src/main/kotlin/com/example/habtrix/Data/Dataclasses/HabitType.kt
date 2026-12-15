package com.example.habtrix.Data.Dataclasses

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.habtrix.R

/**
 * Typ návyku sa ukladá ako jazykovo neutrálny kľúč (ADDICTION / HABIT)
 * a preloží sa až pri zobrazení – podľa aktuálneho jazyka appky.
 */
enum class HabitType(val key: String) {
    ADDICTION("ADDICTION"),
    HABIT("HABIT");

    companion object {
        /** Staršie záznamy obsahujú preložený text – rozpoznáme ho vo všetkých jazykoch appky. */
        private val legacyLabels = mapOf(
            ADDICTION to setOf("závislosť", "závislost", "addiction", "sucht"),
            HABIT to setOf("návyk", "zvyk", "habit", "gewohnheit")
        )

        fun fromStored(raw: String?): HabitType? {
            val value = raw?.trim().orEmpty()
            if (value.isEmpty()) return null
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) }?.let { return it }
            val lower = value.lowercase()
            return legacyLabels.entries.firstOrNull { lower in it.value }?.key
        }

        /** Hodnota na uloženie: kľúč, ak typ poznáme, inak pôvodný text. */
        fun normalize(raw: String): String = fromStored(raw)?.key ?: raw
    }
}

@Composable
fun HabitType.label(): String = when (this) {
    HabitType.ADDICTION -> stringResource(R.string.adding_type_addiction)
    HabitType.HABIT -> stringResource(R.string.adding_type_habit)
}

/** Preložený názov typu; neznámy (vlastný) typ sa zobrazí tak, ako je. */
@Composable
fun habitTypeLabel(raw: String?): String =
    HabitType.fromStored(raw)?.label() ?: raw.orEmpty()
