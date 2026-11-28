package com.example.edu_prac_3.util

import com.example.edu_prac_3.data.local.Grade
import com.example.edu_prac_3.data.local.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalCalculatorTest {
    private fun grades(vararg values: Int) = values.mapIndexed { index, value ->
        Grade(disciplineId = 1, value = value, date = "2026-0${index + 1}-15", workType = WorkType.CONTROL)
    }

    @Test fun targetUsesCeilingToRequireAWholeGrade() {
        val result = GoalCalculator.calculate(grades(5, 4, 3, 5), 4.3)
        assertTrue(result is GoalCalculator.Result.Required)
        result as GoalCalculator.Result.Required
        assertEquals(5, result.grade)
    }

    @Test fun targetReportsUnreachableAndAlreadyReachedCases() {
        assertTrue(GoalCalculator.calculate(grades(2, 2, 2), 4.5) is GoalCalculator.Result.Unreachable)
        assertTrue(GoalCalculator.calculate(grades(5, 5), 4.5) is GoalCalculator.Result.AlreadyReached)
    }
}
