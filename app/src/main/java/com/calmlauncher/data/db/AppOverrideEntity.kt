package com.calmlauncher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_overrides")
data class AppOverrideEntity(
    @PrimaryKey
    val uniqueKey: String, // packageName/activityName/userSerialNumber
    val packageName: String,
    val activityName: String,
    val userSerialNumber: Long,
    val cachedLabel: String,
    val customLabel: String? = null,
    val customIconKey: String? = null,
    val isHidden: Boolean = false,
    val launchCount: Int = 0,
    val isWorkProfile: Boolean = false,
    val isPrivateSpace: Boolean = false
)
