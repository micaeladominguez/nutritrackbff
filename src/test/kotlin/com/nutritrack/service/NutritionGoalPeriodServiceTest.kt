package com.nutritrack.service

import com.nutritrack.dto.GoalValuesRequest
import com.nutritrack.dto.NutritionGoalPeriodRequest
import com.nutritrack.model.NutritionGoalPeriod
import com.nutritrack.repository.NutritionGoalPeriodRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.time.LocalDate
import java.util.UUID

class NutritionGoalPeriodServiceTest {
    private val repo: NutritionGoalPeriodRepository = mock(NutritionGoalPeriodRepository::class.java)
    private val service = NutritionGoalPeriodService(repo)

    @Test
    fun `creates non-overlapping period`() {
        val userId = UUID.randomUUID()
        val req = periodRequest()
        `when`(repo.findOverlapping(userId, req.startDate, req.endDate)).thenReturn(emptyList())
        `when`(repo.save(any(NutritionGoalPeriod::class.java))).thenAnswer { it.arguments[0] }

        val response = service.create(userId, req)

        assertEquals("Deficit", response.name)
        assertEquals(listOf(1, 2, 3), response.trainingWeekdays)
        assertEquals(2274.0, response.training.kcal)
        verify(repo).save(any(NutritionGoalPeriod::class.java))
    }

    @Test
    fun `rejects overlapping period for same user`() {
        val userId = UUID.randomUUID()
        val req = periodRequest()
        `when`(repo.findOverlapping(userId, req.startDate, req.endDate)).thenReturn(
            listOf(
                existingPeriod(
                    userId = userId,
                    name = "Actual",
                    startDate = LocalDate.parse("2026-08-20"),
                    endDate = LocalDate.parse("2026-09-01")
                )
            )
        )

        assertThrows(IllegalArgumentException::class.java) {
            service.create(userId, req)
        }
    }

    @Test
    fun `deletes only owned period`() {
        val userId = UUID.randomUUID()
        val period = existingPeriod(userId = userId)
        `when`(repo.findByIdAndUserId(period.id, userId)).thenReturn(period)

        service.delete(userId, period.id)

        verify(repo).delete(period)
    }

    private fun periodRequest() = NutritionGoalPeriodRequest(
        name = "Deficit",
        startDate = LocalDate.parse("2026-08-20"),
        endDate = LocalDate.parse("2026-09-01"),
        trainingWeekdays = listOf(3, 1, 2, 1),
        training = goalValues(kcal = 2274.0),
        base = goalValues(kcal = 1924.0)
    )

    private fun existingPeriod(
        userId: UUID,
        name: String = "Deficit",
        startDate: LocalDate = LocalDate.parse("2026-08-20"),
        endDate: LocalDate = LocalDate.parse("2026-09-01")
    ) = NutritionGoalPeriod(
        userId = userId,
        name = name,
        startDate = startDate,
        endDate = endDate
    )

    private fun goalValues(kcal: Double) = GoalValuesRequest(
        kcal = kcal,
        maintenanceKcal = 2674.0,
        deficitKcal = kcal,
        targetWeight = 70.0,
        protein = 162.0,
        carbs = 302.0,
        fats = 56.0,
        water = 3325.0,
        fiber = 30.0
    )
}
