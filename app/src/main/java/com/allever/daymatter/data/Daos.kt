package com.allever.daymatter.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MatterDao {
    @Query("SELECT * FROM matters ORDER BY pinned DESC, targetDate ASC")
    fun observeAll(): Flow<List<Matter>>

    @Query("SELECT * FROM matters WHERE remindEnabled = 1 ORDER BY updatedAt DESC")
    fun observeReminded(): Flow<List<Matter>>

    @Query("SELECT * FROM matters WHERE sortId = :sortId ORDER BY pinned DESC, targetDate ASC")
    fun observeBySort(sortId: Int): Flow<List<Matter>>

    @Query("SELECT * FROM matters WHERE id = :id")
    suspend fun getById(id: Int): Matter?

    @Query("SELECT * FROM matters")
    suspend fun getAllOnce(): List<Matter>

    /** 同步查询（供小组件 RemoteViewsFactory 在 binder 线程调用） */
    @Query("SELECT * FROM matters ORDER BY pinned DESC, targetDate ASC")
    fun getAllSync(): List<Matter>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(matter: Matter): Long

    @Update
    suspend fun update(matter: Matter)

    @Delete
    suspend fun delete(matter: Matter)

    @Query("DELETE FROM matters WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface SortDao {
    @Query("SELECT * FROM sorts ORDER BY orderIndex ASC, id ASC")
    fun observeAll(): Flow<List<Sort>>

    @Query("SELECT * FROM sorts ORDER BY orderIndex ASC, id ASC")
    suspend fun getAll(): List<Sort>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sort: Sort): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sorts: List<Sort>)

    @Update
    suspend fun update(sort: Sort)

    @Delete
    suspend fun delete(sort: Sort)

    @Query("SELECT COUNT(*) FROM matters WHERE sortId = :sortId")
    suspend fun countMattersInSort(sortId: Int): Int
}
