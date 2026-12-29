package com.tracker2027.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
enum class AppTab {
    TODAY, MONTH, YEAR, AI
}

enum class MonthSubView(val label: String) {
    MATRIX("Matrix"),
    WEEKS("Weeks"),
    PACE("Pace")
}

enum class AiFilter(val label: String) {
    MONTH("Month"),
    TESTING("Testing"),
    ARSENAL("Arsenal")
}
