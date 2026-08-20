package com.nutritrack.service

import com.nutritrack.dto.WorkoutIntervalRequest
import com.nutritrack.dto.WorkoutPlanRequest
import com.nutritrack.model.WorkoutPlan
import com.nutritrack.repository.WorkoutPlanRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.util.NoSuchElementException
import java.util.UUID

class WorkoutPlanServiceTest {
    private val repo: WorkoutPlanRepository = mock(WorkoutPlanRepository::class.java)
    private val service = WorkoutPlanService(repo)

    @Test
    fun `creates workout plan with intervals`() {
        val userId = UUID.randomUUID()
        `when`(repo.save(any(WorkoutPlan::class.java))).thenAnswer { it.arguments[0] }

        val response = service.create(userId, planRequest())

        assertEquals("Starter", response.name)
        assertEquals(2, response.intervals.size)
        assertEquals("RUN", response.intervals[0].activity)
        verify(repo).save(any(WorkoutPlan::class.java))
    }

    @Test
    fun `lists only active plans for current user`() {
        val userId = UUID.randomUUID()
        `when`(repo.findByUserIdAndArchivedAtIsNullOrderByUpdatedAtDesc(userId))
            .thenReturn(listOf(WorkoutPlan(userId = userId, name = "Mine")))

        val response = service.getAll(userId)

        assertEquals(1, response.size)
        assertEquals("Mine", response[0].name)
        verify(repo).findByUserIdAndArchivedAtIsNullOrderByUpdatedAtDesc(userId)
    }

    @Test
    fun `updates own workout plan replacing intervals`() {
        val userId = UUID.randomUUID()
        val plan = WorkoutPlan(userId = userId, name = "Old")
        `when`(repo.findByIdAndUserIdAndArchivedAtIsNull(plan.id, userId)).thenReturn(plan)
        `when`(repo.save(any(WorkoutPlan::class.java))).thenAnswer { it.arguments[0] }

        val response = service.update(userId, plan.id, planRequest(name = "New"))

        assertEquals("New", response.name)
        assertEquals(2, response.intervals.size)
        assertEquals("WALK", response.intervals[1].activity)
    }

    @Test
    fun `does not update another user's workout plan`() {
        val userId = UUID.randomUUID()
        val planId = UUID.randomUUID()
        `when`(repo.findByIdAndUserIdAndArchivedAtIsNull(planId, userId)).thenReturn(null)

        assertThrows(NoSuchElementException::class.java) {
            service.update(userId, planId, planRequest())
        }
        verify(repo, never()).save(any(WorkoutPlan::class.java))
    }

    @Test
    fun `archives workout plan instead of deleting it`() {
        val userId = UUID.randomUUID()
        val plan = WorkoutPlan(userId = userId, name = "Archive me")
        `when`(repo.findByIdAndUserIdAndArchivedAtIsNull(plan.id, userId)).thenReturn(plan)
        `when`(repo.save(any(WorkoutPlan::class.java))).thenAnswer { it.arguments[0] }

        service.archive(userId, plan.id)

        assertNotNull(plan.archivedAt)
        verify(repo).save(plan)
    }

    @Test
    fun `validates workout plan input`() {
        val userId = UUID.randomUUID()

        assertThrows(IllegalArgumentException::class.java) {
            service.create(userId, WorkoutPlanRequest(name = " ", intervals = listOf(interval())))
        }
        assertThrows(IllegalArgumentException::class.java) {
            service.create(userId, WorkoutPlanRequest(name = "Empty", intervals = emptyList()))
        }
        assertThrows(IllegalArgumentException::class.java) {
            service.create(userId, WorkoutPlanRequest(name = "Bad", intervals = listOf(interval(targetValue = 0.0))))
        }
        assertTrue(true)
    }

    private fun planRequest(name: String = "Starter") = WorkoutPlanRequest(
        name = name,
        intervals = listOf(
            interval(position = 0, activity = "RUN", targetKind = "DISTANCE", targetValue = 700.0),
            interval(position = 1, activity = "WALK", targetKind = "TIME", targetValue = 120.0)
        )
    )

    private fun interval(
        position: Int = 0,
        activity: String = "RUN",
        targetKind: String = "DISTANCE",
        targetValue: Double = 100.0
    ) = WorkoutIntervalRequest(
        position = position,
        activity = activity,
        targetKind = targetKind,
        targetValue = targetValue
    )
}
