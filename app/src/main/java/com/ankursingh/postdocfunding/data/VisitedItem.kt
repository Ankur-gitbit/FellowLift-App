package com.ankursingh.postdocfunding.data

/**
 * Tracks recently viewed Fellowships, Positions, Labs, and Countries
 * so users can jump back to previously visited entries in 1 tap.
 */
data class VisitedItem(
    val key: String,       // "prog_<id>" | "pos_<id>" | "lab_<id>" | "country_<code>"
    val kind: String,      // "Fellowship" | "Position" | "Lab" | "Country"
    val title: String,
    val subtitle: String,
    val timestamp: String, // "HH:mm • dd MMM"
)
