package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import com.example.edu_prac_3.data.local.WorkType
import org.junit.Assert.assertEquals
import org.junit.Test

class GradeFilterTest {
    private val grades = listOf(
        Grade(id = 1, disciplineId = 1, value = 5, date = "2026-10-01", workType = WorkType.CONTROL),
        Grade(id = 2, disciplineId = 1, value = 3, date = "2026-10-12", workType = WorkType.LAB),
        Grade(id = 3, disciplineId = 1, value = 4, date = "2026-11-02", workType = WorkType.CONTROL)
    )

    @Test fun filtersTypeAndInclusiveDatesTogether() {
        val result = GradeFilter.apply(grades, WorkType.CONTROL, "2026-10-01", "2026-10-31")
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test fun sortsByDateAndValueInBothDirections() {
        assertEquals(listOf(3L, 2L, 1L), GradeFilter.apply(grades).map { it.id })
        assertEquals(listOf(3L, 1L, 2L), GradeFilter.apply(grades, sortMode = 2).map { it.id })
        assertEquals(listOf(2L, 3L, 1L), GradeFilter.apply(grades, sortMode = 3).map { it.id })
    }

    @Test fun filtersMayReturnAnEmptyList() {
        assertEquals(emptyList<Grade>(), GradeFilter.apply(grades, WorkType.ANSWER))
    }
}
