package com.calmlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppOverrideDao {
    @Query("SELECT * FROM app_overrides")
    fun observeAll(): Flow<List<AppOverrideEntity>>

    @Query("SELECT * FROM app_overrides")
    suspend fun getAllSync(): List<AppOverrideEntity>

    @Query("SELECT * FROM app_overrides WHERE uniqueKey = :key LIMIT 1")
    suspend fun getByKey(key: String): AppOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AppOverrideEntity>)

    @Query("UPDATE app_overrides SET isHidden = :hidden WHERE uniqueKey = :key")
    suspend fun setHidden(key: String, hidden: Boolean)

    @Query("UPDATE app_overrides SET customLabel = :customLabel WHERE uniqueKey = :key")
    suspend fun setCustomLabel(key: String, customLabel: String?)

    @Query("UPDATE app_overrides SET customIconKey = :customIconKey WHERE uniqueKey = :key")
    suspend fun setCustomIcon(key: String, customIconKey: String?)

    @Query("UPDATE app_overrides SET launchCount = launchCount + 1 WHERE uniqueKey = :key")
    suspend fun incrementLaunchCount(key: String)

    @Query("DELETE FROM app_overrides WHERE uniqueKey NOT IN (:activeKeys)")
    suspend fun deleteRemovedApps(activeKeys: List<String>)

    @Query("UPDATE app_overrides SET isHidden = 0, customLabel = NULL, customIconKey = NULL")
    suspend fun resetAllOverrides()
}
