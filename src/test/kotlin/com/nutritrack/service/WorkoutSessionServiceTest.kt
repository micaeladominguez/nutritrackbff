package com.nutritrack.service

import com.nutritrack.dto.WorkoutIntervalResultRequest
import com.nutritrack.dto.WorkoutSessionRequest
import com.nutritrack.model.WorkoutSession
import com.nutritrack.model.WorkoutSessionStatus
import com.nutritrack.repository.WorkoutPlanRepository
import com.nutritrack.repository.WorkoutSessionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.time.LocalDateTime
import java.util.NoSuchElementException
import java.util.UUID

class WorkoutSessionServiceTest {
    private val sessionRepo: WorkoutSessionRepository = mock(WorkoutSessionRepository::class.java)
    private val planRepo: WorkoutPlanRepository = mock(WorkoutPlanRepository::class.java)
    private val service = WorkoutSessionService(sessionRepo, planRepo)

    @Test
    fun `creates completed session with interval results`() {
        val userId = UUID.randomUUID()
        val planId = UUID.randomUUID()
        `when`(planRepo.existsByIdAndUserId(planId, userId)).thenReturn(true)
        `when`(sessionRepo.findByUserIdAndLocalId(userId, request(planId).localId)).thenReturn(null)
        `when`(sessionRepo.save(any(WorkoutSession::class.java))).thenAnswer { it.arguments[0] }

        val response = service.create(userId, request(planId))

        assertEquals(planId, response.workoutPlanId)
        assertEquals("COMPLETED", response.status)
        assertEquals(2, response.intervals.size)
        assertEquals("EASY_RUN", response.intervals[0].activity)
        verify(sessionRepo).save(any(WorkoutSession::class.java))
    }

    @Test
    fun `lists sessions only through current user repository query`() {
        val userId = UUID.randomUUID()
        `when`(sessionRepo.findByUserIdOrderByStartedAtDesc(userId))
            .thenReturn(listOf(existingSession(userId = userId)))

        val response = service.getAll(userId)

        assertEquals(1, response.size)
        assertEquals(userId, existingSession(userId).userId)
        verify(sessionRepo).findByUserIdOrderByStartedAtDesc(userId)
    }

    @Test
    fun `gets own session detail`() {
        val userId = UUID.randomUUID()
        val session = existingSession(userId = userId)
        `when`(sessionRepo.findByIdAndUserId(session.id, userId)).thenReturn(session)

        val response = service.get(userId, session.id)

        assertEquals(session.id, response.id)
        assertEquals(session.localId, response.localId)
    }

    @Test
    fun `does not access another user's session`() {
        val userId = UUID.randomUUID()
        val sessionId = UUID.randomUUID()
        `when`(sessionRepo.findByIdAndUserId(sessionId, userId)).thenReturn(null)

        assertThrows(NoSuchElementException::class.java) {
            service.get(userId, sessionId)
        }
    }

    @Test
    fun `retry with same localId returns existing session and does not duplicate`() {
        val userId = UUID.randomUUID()
        val req = request(workoutPlanId = null)
        val existing = existingSession(userId = userId, localId = req.localId)
        `when`(sessionRepo.findByUserIdAndLocalId(userId, req.localId)).thenReturn(existing)

        val response = service.create(userId, req)

        assertEquals(existing.id, response.id)
        verify(sessionRepo, never()).save(any(WorkoutSession::class.java))
    }

    @Test
    fun `validates completed session input`() {
        val userId = UUID.randomUUID()
        val invalidTime = request(
            workoutPlanId = null,
            startedAt = LocalDateTime.parse("2026-08-19T11:00:00"),
            endedAt = LocalDateTime.parse("2026-08-19T10:00:00")
        )

        assertThrows(IllegalArgumentException::class.java) {
            service.create(userId, invalidTime)
        }
        assertThrows(IllegalArgumentException::class.java) {
            service.create(userId, request(workoutPlanId = null, totalDistanceMeters = -1.0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            service.create(userId, request(workoutPlanId = null, intervals = listOf(interval(targetValue = 0.0))))
        }
    }

    private fun request(
        workoutPlanId: UUID? = UUID.randomUUID(),
        startedAt: LocalDateTime = LocalDateTime.parse("2026-08-19T10:00:00"),
        endedAt: LocalDateTime = LocalDateTime.parse("2026-08-19T10:30:00"),
        totalDistanceMeters: Double = 3800.4,
        intervals: List<WorkoutIntervalResultRequest> = listOf(
            interval(index = 0, activity = "EASY_RUN"),
            interval(index = 1, activity = "RUN", completedDistanceMeters = 200.0, elapsedSeconds = 58.0)
        )
    ) = WorkoutSessionRequest(
        localId = UUID.randomUUID(),
        workoutPlanId = workoutPlanId,
        startedAt = startedAt,
        endedAt = endedAt,
        totalDurationSeconds = 1800.0,
        totalDistanceMeters = totalDistanceMeters,
        status = "COMPLETED",
        intervals = intervals
    )

    private fun interval(
        index: Int = 0,
        activity: String = "RUN",
        targetKind: String = "DISTANCE",
        targetValue: Double = 700.0,
        completedDistanceMeters: Double = 704.2,
        elapsedSeconds: Double = 340.0
    ) = WorkoutIntervalResultRequest(
        intervalIndex = index,
        activity = activity,
        targetKind = targetKind,
        targetValue = targetValue,
        completedDistanceMeters = completedDistanceMeters,
        elapsedSeconds = elapsedSeconds,
        completed = true
    )

    private fun existingSession(
        userId: UUID,
        localId: UUID = UUID.randomUUID()
    ) = WorkoutSession(
        userId = userId,
        workoutPlanId = null,
        localId = localId,
        startedAt = LocalDateTime.parse("2026-08-19T10:00:00"),
        endedAt = LocalDateTime.parse("2026-08-19T10:30:00"),
        totalDurationSeconds = 1800.0,
        totalDistanceMeters = 3800.4,
        status = WorkoutSessionStatus.COMPLETED
    )
}
