package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import com.example.edu_prac_3.data.local.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GradeAnalyticsTest {
    @Test fun averagesUseEveryGradeWithoutWeights() {
        assertEquals(4.25, GradeAnalytics.average(listOf(5, 4, 3, 5))!!, 0.0001)
        assertNull(GradeAnalytics.average(emptyList()))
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
