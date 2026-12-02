package com.example.habtrix.UI

import androidx.compose.runtime.Composable

var rank = ""

@Composable
fun EloCounter(Elo: Int) {
    if (Elo <= 0) rank = "Unranked"
    if (Elo > 0 && Elo < 200) rank = "Bronze 1"
    if (Elo >= 200 && Elo < 700) rank = "Bronze 2"
    if (Elo >= 700 && Elo < 1000) rank = "Bronze 3"
    if (Elo >= 1000 && Elo < 2500) rank = "Silver 1"
    if (Elo >= 2500 && Elo < 4500) rank = "Silver 2"
    if (Elo >= 4500 && Elo < 6000) rank = "Silver 3"
    if (Elo >= 6000 && Elo < 8500) rank = "Gold 1"
    if (Elo >= 8500 && Elo < 11500) rank = "Gold 2"
    if (Elo >= 11500 && Elo < 14000) rank = "Gold 3"
    if (Elo >= 14000 && Elo < 17000) rank = "Diamond 1"
    if (Elo >= 17000 && Elo < 20000) rank = "Diamond 2"
    if (Elo >= 20000 && Elo < 23000) rank = "Diamond 3"
    if (Elo >= 23000 && Elo < 26000) rank = "Chalenger 1"
    if (Elo >= 26000 && Elo < 29000) rank = "Chalenger 2"
    if (Elo >= 29000 && Elo < 31500) rank = "Chalenger 3"
    if (Elo >= 31500 && Elo < 33500) rank = "Champion 1"
    if (Elo >= 33500 && Elo < 35000) rank = "Champion 2"
    if (Elo >= 35000 && Elo < 36500) rank = "Champion 3"
    if (Elo >= 36500 && Elo < 54700) rank = "Master 1"
    if (Elo >= 54700 && Elo < 72900) rank = "Master 2"
    if (Elo >= 72900 && Elo < 91000) rank = "Master 3"
    if (Elo >= 91100 && Elo < 100000) rank = "Pro"
    if (Elo >= 100000) rank = "Paragon"
}
