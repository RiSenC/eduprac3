package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import kotlin.math.ceil

/** Calculates the smallest permitted integer grade that reaches a requested mean. */
object GoalCalculator {
    sealed interface Result {
        data object NoGrades : Result
        data object InvalidTarget : Result
        data class AlreadyReached(val currentAverage: Double) : Result
        data class Unreachable(val bestAverage: Double) : Result
        data class MinimumSufficient(val averageAfterTwo: Double) : Result
        data class Required(val grade: Int, val averageAfter: Double) : Result
    }

    fun calculate(grades: List<Grade>, target: Double): Result {
        if (target !in 2.0..5.0) return Result.InvalidTarget
        if (grades.isEmpty()) return Result.NoGrades
        val total = grades.sumOf { it.value }
        val average = total.toDouble() / grades.size
        if (average >= target) return Result.AlreadyReached(average)
        val exactNext = target * (grades.size + 1) - total
        if (exactNext > 5.0) return Result.Unreachable((total + 5.0) / grades.size)
        if (exactNext < 2.0) {
            return Result.MinimumSufficient((total + 2.0) / (grades.size + 1))
        }
        val required = ceil(exactNext).toInt()
        return Result.Required(required, (total + required).toDouble() / (grades.size + 1))
    }
}
