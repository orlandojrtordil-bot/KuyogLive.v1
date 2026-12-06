package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_users",
    indices = [Index(value = ["usernameOrEmail"], unique = true)]
)
data class LocalUserEntity(
    @PrimaryKey val id: String,
    val usernameOrEmail: String,
    val displayName: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mood_check_ins",
    indices = [Index(value = ["ownerUserId"])]
)
data class MoodCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val emotion: String,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["ownerUserId", "scope", "sessionId"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val scope: String, // HOME, EXPLORE
    val sessionId: Long = 0L,
    val role: String,  // USER, MODEL
    val text: String,
    val structuredJson: String? = null,
    val sourcesJson: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "place_bookmarks",
    indices = [Index(value = ["ownerUserId"])]
)
data class PlaceBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val osmId: String,
    val name: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int,
    val hours: String,
    val knowBeforeYouGo: String,
    val directionsJson: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_overpass")
data class CachedOverpassEntity(
    @PrimaryKey val queryKey: String,
    val responseJson: String,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workout_logs",
    indices = [Index(value = ["ownerUserId"])]
)
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val routineTitle: String,
    val exercisesSummary: String,
    val targetSeconds: Int,
    val completedSeconds: Int,
    val status: String, // COMPLETED, STOPPED_EARLY
    val caloriesBurned: Int,
    val hydrationMlAdded: Int,
    val restMinutes: Int,
    val typedRequest: String = "",
    val exerciseName: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scan_history",
    indices = [Index(value = ["ownerUserId"])]
)
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val mode: String, // IDENTIFY, DIAGNOSE, COOK
    val title: String,
    val summaryJson: String,
    val totalCalories: Int = 0,
    val proteinGrams: Int = 0,
    val carbsGrams: Int = 0,
    val fatGrams: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)
