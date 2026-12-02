package com.benyamin.quill.ui.format

import java.util.Locale
import kotlin.math.abs

private const val RIALS_PER_T = 10_000L

private fun thousands(t: Long): String = String.format(Locale.US, "%,d", t)

/** 15_264_896 -> "1,526 T" (floor, so false precision never shows). */
fun formatT(rial: Long): String = "${thousands(Math.floorDiv(abs(rial), RIALS_PER_T))} T"

/** -2_360_000 -> "−236 T"; 2_360_000 -> "+236 T". */
fun formatSignedT(rial: Long): String {
    val t = thousands(Math.floorDiv(abs(rial), RIALS_PER_T))
    return when {
        rial < 0 -> "\u2212$t T"
        rial > 0 -> "+$t T"
        else -> "0 T"
    }
}
