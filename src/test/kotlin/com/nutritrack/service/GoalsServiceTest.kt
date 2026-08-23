package com.nutritrack.service

import com.nutritrack.dto.GoalsRequest
import com.nutritrack.model.UserGoalHistory
import com.nutritrack.model.UserGoals
import com.nutritrack.repository.NutritionGoalPeriodRepository
import com.nutritrack.repository.UserGoalHistoryRepository
import com.nutritrack.repository.UserGoalsRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.time.LocalDate
import java.util.UUID

class GoalsServiceTest {
    private val repo: UserGoalsRepository = mock(UserGoalsRepository::class.java)
    private val historyRepo: UserGoalHistoryRepository = mock(UserGoalHistoryRepository::class.java)
    private val periodRepo: NutritionGoalPeriodRepository = mock(NutritionGoalPeriodRepository::class.java)
    private val service = GoalsService(repo, historyRepo, periodRepo)

    @Test
    fun `gets goal history effective for selected date`() {
        val userId = UUID.randomUUID()
        val selectedDate = LocalDate.parse("2026-08-20")
        val effectiveDate = LocalDate.parse("2026-08-18")
        val history = UserGoalHistory(
            userId = userId,
            effectiveDate = effectiveDate,
            kcal = 2100.0,
            protein = 140.0,
            carbs = 250.0,
            fats = 70.0,
            water = 3000.0,
            fiber = 30.0
        )
        `when`(
            historyRepo.findTopByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId, selectedDate)
        ).thenReturn(history)

        val response = service.get(userId, selectedDate)

        assertEquals(effectiveDate, response.effectiveDate)
        assertEquals(2100.0, response.kcal)
        assertEquals(140.0, response.protein)
    }

    @Test
    fun `falls back to current goals when no history exists`() {
        val userId = UUID.randomUUID()
        val selectedDate = LocalDate.parse("2026-08-20")
        `when`(
            historyRepo.findTopByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId, selectedDate)
        ).thenReturn(null)
        `when`(repo.findByUserId(userId)).thenReturn(UserGoals(userId = userId, kcal = 2273.0, protein = 140.0, carbs = 302.0, fats = 56.0))

        val response = service.get(userId, selectedDate)

        assertEquals(null, response.effectiveDate)
        assertEquals(2273.0, response.kcal)
        assertEquals(302.0, response.carbs)
    }

    @Test
    fun `updates current goals and upserts dated history`() {
        val userId = UUID.randomUUID()
        val effectiveDate = LocalDate.parse("2026-08-21")
        val current = UserGoals(userId = userId)
        `when`(repo.findByUserId(userId)).thenReturn(current)
        `when`(historyRepo.findByUserIdAndEffectiveDate(userId, effectiveDate)).thenReturn(null)
        `when`(historyRepo.save(any(UserGoalHistory::class.java))).thenAnswer { it.arguments[0] }

        val response = service.update(userId, request(effectiveDate = effectiveDate, kcal = 2050.0))

        assertEquals(effectiveDate, response.effectiveDate)
        assertEquals(2050.0, current.kcal)
        assertEquals(2050.0, response.kcal)
        verify(repo).save(current)
        verify(historyRepo).save(any(UserGoalHistory::class.java))
    }

    @Test
    fun `validates positive calorie target`() {
        val userId = UUID.randomUUID()

        assertThrows(IllegalArgumentException::class.java) {
            service.update(userId, request(kcal = 0.0))
        }
    }

    private fun request(
        effectiveDate: LocalDate? = null,
        kcal: Double = 2200.0
    ) = GoalsRequest(
        effectiveDate = effectiveDate,
        kcal = kcal,
        maintenanceKcal = 2400.0,
        deficitKcal = 200.0,
        targetWeight = 72.0,
        protein = 140.0,
        carbs = 260.0,
        fats = 65.0,
        water = 3000.0,
        fiber = 30.0
    )
}
