package com.fileflow.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Data text: sizes, dates, paths, counts and section eyebrows. */
@Composable
fun monoStyle(
    size: TextUnit = 13.sp,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: TextUnit = 0.sp,
    lineHeight: TextUnit = 17.sp,
): TextStyle = TextStyle(
    fontFamily = LocalMonoFamily.current,
    fontSize = size,
    fontWeight = weight,
    letterSpacing = letterSpacing,
    lineHeight = lineHeight,
)

@Composable
fun sectionLabelStyle() = monoStyle(
    size = 12.sp,
    weight = FontWeight.Medium,
    letterSpacing = 1.0.sp,
    lineHeight = 17.sp,
)
