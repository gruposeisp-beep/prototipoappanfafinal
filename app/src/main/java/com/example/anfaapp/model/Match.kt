package com.example.anfaapp.model

data class Match(
    val id: String = "",
    val team1: String = "",
    val score1: Int = 0,
    val team2: String = "",
    val score2: Int = 0,
    val time: String = "",
    val updates: Map<String, LiveUpdate> = emptyMap()
) {
    constructor() : this("", "", 0, "", 0, "", emptyMap())
}
