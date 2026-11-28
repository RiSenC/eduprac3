package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import com.example.edu_prac_3.data.local.WorkType

/** Applies the journal filters first and then the selected stable sort order. */
object GradeFilter {
    fun apply(
        grades: List<Grade>,
        workType: WorkType? = null,
        from: String? = null,
        to: String? = null,
        sortMode: Int = 0
    ): List<Grade> {
        val filtered = grades.filter { grade ->
            (workType == null || grade.workType == workType) &&
                (from == null || grade.date >= from) &&
                (to == null || grade.date <= to)
        }
        return when (sortMode) {
            1 -> filtered.sortedWith(compareBy<Grade> { it.date }.thenBy { it.id })
            2 -> filtered.sortedWith(compareByDescending<Grade> { it.value }.thenByDescending { it.date }.thenByDescending { it.id })
            3 -> filtered.sortedWith(compareBy<Grade> { it.value }.thenByDescending { it.date }.thenBy { it.id })
            else -> filtered.sortedWith(compareByDescending<Grade> { it.date }.thenByDescending { it.id })
        }
    }
}
