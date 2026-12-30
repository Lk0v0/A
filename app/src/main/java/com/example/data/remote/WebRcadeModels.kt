package com.example.data.remote

import com.example.data.model.ConsoleSystem

data class WebRcadeFeed(
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val backgroundUrl: String,
    val sourceUrl: String,
    val categories: List<WebRcadeCategory>,
    val totalItems: Int
)

data class WebRcadeCategory(
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val items: List<WebRcadeItem>
)

data class WebRcadeItem(
    val uniqueKey: String,
    val title: String,
    val longTitle: String,
    val description: String,
    val rawType: String,
    val system: ConsoleSystem,
    val thumbnailUrl: String,
    val backgroundUrl: String,
    val romUrl: String,
    val categoryTitle: String,
    val feedTitle: String
)
