package com.example.foodbill.core.domain.model

import kotlin.math.max
import kotlin.math.roundToLong

@JvmInline
value class Portion private constructor(val value: Double) {

    val canDecrease: Boolean get() = value > STEP

    fun increased(step: Double = STEP): Portion = of(value + step)

    fun decreased(step: Double = STEP): Portion = if (canDecrease) of(max(value - step, STEP)) else this

    companion object {
        private const val MIN_VALUE = 0.25
        private const val STEP = 0.5
        private const val PRECISION = 100.0

        val Default = Portion(1.0)
        val Half = Portion(STEP)
        const val WHOLE_STEP = 1.0

        fun of(value: Double): Portion {
            if (!value.isFinite() || value <= 0.0) return Default
            val rounded = (value * PRECISION).roundToLong() / PRECISION
            return Portion(max(rounded, MIN_VALUE))
        }
    }
}
