/* * Copyright (c) 2026 Niraj Sharma (@XuperUzer). All rights reserved.
 * Licensed under the Apache License, Version 2.0.
 */
 package com.tap.counter.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tap.counter.R // <-- यह लाइन R.font वाले एरर को ठीक करेगी

// 1. अपना कस्टम फॉन्ट डिफाइन करें (TT Rounds)
val TTRounds = FontFamily(
    Font(R.font.tt_rounds, FontWeight.Normal),
    Font(R.font.tt_rounds, FontWeight.Bold)
)

// 2. Material 3 Typography को अपने फॉन्ट के साथ सेटअप करें
val Typography = Typography(
    // बड़े नंबर्स और काउंट्स के लिए (जैसे आपका सेंटर बटन)
    displayLarge = TextStyle(
        fontFamily = TTRounds,
        fontWeight = FontWeight.Bold,
        fontSize = 80.sp,
        lineHeight = 80.sp,
        letterSpacing = 0.sp
    ),
    // ऐप बार और बड़ी टाइटल्स के लिए
    titleLarge = TextStyle(
        fontFamily = TTRounds,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    // नॉर्मल टेक्स्ट के लिए
    bodyLarge = TextStyle(
        fontFamily = TTRounds,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    // बटन्स के टेक्स्ट के लिए (जैसे Lock, Reverse, Reset)
    labelLarge = TextStyle(
        fontFamily = TTRounds,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
)