package com.example.habtrix.UI

import androidx.compose.runtime.Composable

var rank = ""

fun getRankFromElo(elo: Int): String {
    return when {
        elo <= 0 -> "Unranked"
        elo in 1..199 -> "Bronze 1"
        elo in 200..699 -> "Bronze 2"
        elo in 700..999 -> "Bronze 3"
        elo in 1000..2499 -> "Silver 1"
        elo in 2500..4499 -> "Silver 2"
        elo in 4500..5999 -> "Silver 3"
        elo in 6000..8499 -> "Gold 1"
        elo in 8500..11499 -> "Gold 2"
        elo in 11500..13999 -> "Gold 3"
        elo in 14000..16999 -> "Diamond 1"
        elo in 17000..19999 -> "Diamond 2"
        elo in 20000..22999 -> "Diamond 3"
        elo in 23000..25999 -> "Chalenger 1"
        elo in 26000..28999 -> "Chalenger 2"
        elo in 29000..31499 -> "Chalenger 3"
        elo in 31500..33499 -> "Champion 1"
        elo in 33500..34999 -> "Champion 2"
        elo in 35000..36499 -> "Champion 3"
        elo in 36500..54699 -> "Master 1"
        elo in 54700..72899 -> "Master 2"
        elo in 72900..91099 -> "Master 3"
        elo in 91100..99999 -> "Pro"
        else -> "Paragon"
    }
}

@Composable
fun EloCounter(Elo: Int) {
    rank = getRankFromElo(Elo)
}
