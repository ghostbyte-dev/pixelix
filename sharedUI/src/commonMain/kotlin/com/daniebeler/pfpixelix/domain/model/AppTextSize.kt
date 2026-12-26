package com.daniebeler.pfpixelix.domain.model

object AppTextSize {
    const val SMALL = 0
    const val NORMAL = 1
    const val LARGE = 2
    const val EXTRA_LARGE = 3

    fun getScale(textSize: Int): Float = when (textSize) {
        SMALL -> 0.90f
        NORMAL -> 1.0f
        LARGE -> 1.1f
        EXTRA_LARGE -> 1.2f
        else -> 1.0f
    }
}
