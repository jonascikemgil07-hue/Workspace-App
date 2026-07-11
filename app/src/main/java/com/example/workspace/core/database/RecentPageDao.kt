package com.example.workspace.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy

@Dao
interface RecentPageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recentPage: RecentPageEntity)
}
