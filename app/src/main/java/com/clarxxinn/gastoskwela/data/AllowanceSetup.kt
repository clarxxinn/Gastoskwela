package com.clarxxinn.gastoskwela.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Independent of the allowance row so deleting that row never reopens setup. */
@Entity(tableName = "allowance_setup")
data class AllowanceSetup(
    @PrimaryKey val id: Int = 1,
    val frequency: String
)
