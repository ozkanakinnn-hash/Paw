package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.OnboardingStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OnboardingStateDao {
    @Query("SELECT * FROM onboarding_state WHERE id = 1 LIMIT 1")
    fun observeOnboardingState(): Flow<OnboardingStateEntity?>

    @Query("SELECT * FROM onboarding_state WHERE id = 1 LIMIT 1")
    suspend fun getOnboardingState(): OnboardingStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOnboardingState(entity: OnboardingStateEntity)

    @Query("DELETE FROM onboarding_state")
    suspend fun deleteOnboardingState()
}
