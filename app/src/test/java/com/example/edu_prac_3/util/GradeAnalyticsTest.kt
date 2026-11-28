package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import com.example.edu_prac_3.data.local.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GradeAnalyticsTest {
    private fun grades(vararg values: Int) = values.mapIndexed { index, value ->
        Grade(disciplineId = 1, value = value, date = "2026-0${index + 1}-15", workType = WorkType.CONTROL)
    }

    @Test fun averagesUseEveryGradeWithoutWeights() {
        assertEquals(4.25, GradeAnalytics.average(listOf(5, 4, 3, 5))!!, 0.0001)
        assertNull(GradeAnalytics.average(emptyList()))
    }

    @Test fun targetUsesCeilingToRequireAWholeGrade() {
        val result = GradeAnalytics.target(grades(5, 4, 3, 5), 4.3)
        assertTrue(result is GradeAnalytics.TargetResult.Required)
        result as GradeAnalytics.TargetResult.Required
        assertEquals(5, result.grade)
    }

    @Test fun targetReportsUnreachableAndAlreadyReachedCases() {
        assertTrue(GradeAnalytics.target(grades(2, 2, 2), 4.5) is GradeAnalytics.TargetResult.Unreachable)
        assertTrue(GradeAnalytics.target(grades(5, 5), 4.5) is GradeAnalytics.TargetResult.AlreadyReached)
    }

    @Test fun monthlyAveragesAreSortedAndIgnoreMissingMonths() {
        val result = GradeAnalytics.monthlyAverages(
            listOf(
                Grade(disciplineId = 1, value = 3, date = "2026-10-02", workType = WorkType.LAB),
                Grade(disciplineId = 1, value = 5, date = "2026-08-02", workType = WorkType.LAB),
                Grade(disciplineId = 1, value = 5, date = "2026-10-20", workType = WorkType.LAB)
            )
        )
        assertEquals(listOf("2026-08", "2026-10"), result.map { it.month })
        assertEquals(4.0, result.last().average, 0.0001)
    }
}
