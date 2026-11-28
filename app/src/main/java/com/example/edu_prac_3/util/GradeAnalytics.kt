package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import java.util.Locale

/** Pure calculations used by the summary, history, dynamics and target screens. */
object GradeAnalytics {
    data class MonthlyAverage(val month: String, val count: Int, val average: Double)

    sealed interface TargetResult {
        data object NoGrades : TargetResult
        data object InvalidTarget : TargetResult
        data class AlreadyReached(val currentAverage: Double) : TargetResult
        data class Unreachable(val bestAverage: Double) : TargetResult
        data class MinimumSufficient(val averageAfterTwo: Double) : TargetResult
        data class Required(val grade: Int, val averageAfter: Double) : TargetResult
    }

    fun average(values: Iterable<Int>): Double? {
        val list = values.toList()
        return if (list.isEmpty()) null else list.average()
    }

    fun monthlyAverages(grades: Iterable<Grade>): List<MonthlyAverage> = grades
        .groupBy { it.date.take(7) }
        .map { (month, values) -> MonthlyAverage(month, values.size, values.map { it.value }.average()) }
        .sortedBy { it.month }

    /** Calculates the next integer grade (2..5) needed to meet a target. */
    fun target(grades: List<Grade>, target: Double): TargetResult {
        if (target !in 2.0..5.0) return TargetResult.InvalidTarget
        if (grades.isEmpty()) return TargetResult.NoGrades
        val total = grades.sumOf { it.value }
        val average = total.toDouble() / grades.size
        if (average >= target) return TargetResult.AlreadyReached(average)
        val exactNext = target * (grades.size + 1) - total
        if (exactNext > 5.0) return TargetResult.Unreachable((total + 5.0) / grades.size)
        if (exactNext < 2.0) {
            val afterTwo = (total + 2.0) / (grades.size + 1)
            return TargetResult.MinimumSufficient(afterTwo)
        }
        val required = kotlin.math.ceil(exactNext).toInt()
        return TargetResult.Required(required, (total + required).toDouble() / (grades.size + 1))
    }

    fun format(value: Double): String = String.format(Locale.forLanguageTag("ru-RU"), "%.2f", value)
}
