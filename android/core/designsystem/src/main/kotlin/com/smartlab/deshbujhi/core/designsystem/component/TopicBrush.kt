package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The gradient behind the picture of each topic, in the order of the topics. */
private val TOPIC_COLORS = listOf(
    Color(0xFFFF8A7A) to Color(0xFFE0453A), // emergency
    Color(0xFF8F7BFF) to Color(0xFF4B32D6), // documents
    Color(0xFFFFD666) to Color(0xFFDE9A00), // utilities
    Color(0xFF4FD6A0) to Color(0xFF12925A), // local government
    Color(0xFF5CC8FF) to Color(0xFF1A86D6), // rights and laws
    Color(0xFFFFB15C) to Color(0xFFF06A1F), // how the state works
    Color(0xFFB9A8FF) to Color(0xFF6A4BFF), // mixed
)

/** The gradient of the topic a level belongs to, from the top left to the bottom right. */
fun topicBrush(levelNumber: Int): Brush {
    val (from, to) = TOPIC_COLORS[topicIndex(levelNumber).coerceAtMost(TOPIC_COLORS.lastIndex)]
    return Brush.linearGradient(listOf(from, to), start = Offset.Zero, end = Offset.Infinite)
}
