package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import java.util.Locale

/** Pure calculations used by the summary, history, dynamics and target screens. */
object GradeAnalytics {
    data class MonthlyAverage(val month: String, val count: Int, val average: Double)

    fun average(values: Iterable<Int>): Double? {
        val list = values.toList()
        return if (list.isEmpty()) null else list.average()
    }

    fun monthlyAverages(grades: Iterable<Grade>): List<MonthlyAverage> = grades
        .groupBy { it.date.take(7) }
        .map { (month, values) -> MonthlyAverage(month, values.size, values.map { it.value }.average()) }
        .sortedBy { it.month }

    fun format(value: Double): String = String.format(Locale.forLanguageTag("ru-RU"), "%.2f", value)
}
