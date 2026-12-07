package com.example.proektpraktika1.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestDao {
    @Query("SELECT * FROM requests ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RequestEntity>>

    @Query("SELECT * FROM requests WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<RequestEntity?>

    @Query("SELECT * FROM requests WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RequestEntity?

    @Insert
    suspend fun insert(request: RequestEntity): Long

    @Update
    suspend fun update(request: RequestEntity)

    @Delete
    suspend fun delete(request: RequestEntity)
}
