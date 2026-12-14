package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.OnboardingState

@Entity(tableName = "onboarding_state")
data class OnboardingStateEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val completed: Boolean,
    val lastViewedStep: Int,
    val completedAtEpochMillis: Long?
) {
    fun toDomain(): OnboardingState = OnboardingState(
        completed = completed,
        lastViewedStep = lastViewedStep,
        completedAtEpochMillis = completedAtEpochMillis
    )

    companion object {
        const val SINGLETON_ID = 1

        fun defaultEntity(): OnboardingStateEntity = OnboardingStateEntity(
            id = SINGLETON_ID,
            completed = false,
            lastViewedStep = 0,
            completedAtEpochMillis = null
        )
    }
}
