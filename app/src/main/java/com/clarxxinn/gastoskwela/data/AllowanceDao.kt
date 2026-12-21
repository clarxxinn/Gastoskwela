package com.clarxxinn.gastoskwela.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AllowanceDao {

    @Query("SELECT * FROM allowances ORDER BY date DESC, id DESC")
    fun getAllAllowances(): Flow<List<Allowance>>

    @Query("SELECT frequency FROM allowance_setup WHERE id = 1")
    suspend fun setupFrequency(): String?

    @Insert
    suspend fun insertSetup(setup: AllowanceSetup)

    @Transaction
    suspend fun completeSetup(allowance: Allowance, frequency: String): String {
        setupFrequency()?.let { return it }
        insertSetup(AllowanceSetup(frequency = frequency))
        insertAllowance(allowance)
        return frequency
    }

    @Insert
    suspend fun insertAllowance(allowance: Allowance)

    @Update
    suspend fun updateAllowance(allowance: Allowance)

    @Delete
    suspend fun deleteAllowance(allowance: Allowance)
}
