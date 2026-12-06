package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KuyogDao {
    // Users
    @Query("SELECT * FROM local_users WHERE usernameOrEmail = :login LIMIT 1")
    suspend fun getUserByLogin(login: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): LocalUserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: LocalUserEntity)

    @Query("UPDATE local_users SET displayName = :name WHERE id = :id")
    suspend fun updateUserDisplayName(id: String, name: String)

    // Mood check-ins
    @Query("SELECT * FROM mood_check_ins WHERE ownerUserId = :ownerId ORDER BY timestamp DESC LIMIT 15")
    fun observeMoodCheckIns(ownerId: String): Flow<List<MoodCheckInEntity>>

    @Insert
    suspend fun insertMoodCheckIn(entry: MoodCheckInEntity)

    // Chats
    @Query("SELECT * FROM chat_messages WHERE ownerUserId = :ownerId AND scope = :scope ORDER BY timestamp ASC")
    fun observeChats(ownerId: String, scope: String): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertChatMessage(msg: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET text = :text, structuredJson = :structuredJson, sourcesJson = :sourcesJson WHERE id = :id")
    suspend fun updateChatMessageContent(id: Long, text: String, structuredJson: String?, sourcesJson: String?)

    @Query("DELETE FROM chat_messages WHERE ownerUserId = :ownerId AND scope = :scope")
    suspend fun clearChatScope(ownerId: String, scope: String)

    // Place bookmarks & Overpass cache
    @Query("SELECT * FROM place_bookmarks WHERE ownerUserId = :ownerId ORDER BY savedAt DESC")
    fun observeBookmarks(ownerId: String): Flow<List<PlaceBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: PlaceBookmarkEntity)

    @Query("DELETE FROM place_bookmarks WHERE ownerUserId = :ownerId AND osmId = :osmId")
    suspend fun deleteBookmark(ownerId: String, osmId: String)

    @Query("SELECT * FROM cached_overpass WHERE queryKey = :key LIMIT 1")
    suspend fun getCachedOverpass(key: String): CachedOverpassEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedOverpass(entry: CachedOverpassEntity)

    // Workouts
    @Query("SELECT * FROM workout_logs WHERE ownerUserId = :ownerId ORDER BY timestamp DESC")
    fun observeWorkouts(ownerId: String): Flow<List<WorkoutLogEntity>>

    @Insert
    suspend fun insertWorkout(log: WorkoutLogEntity)

    // Scan history
    @Query("SELECT * FROM scan_history WHERE ownerUserId = :ownerId ORDER BY timestamp DESC")
    fun observeScans(ownerId: String): Flow<List<ScanHistoryEntity>>

    @Insert
    suspend fun insertScan(scan: ScanHistoryEntity)

    // Counts & Cleanup per ownerUserId
    @Query("SELECT COUNT(*) FROM chat_messages WHERE ownerUserId = :ownerId")
    fun observeChatCount(ownerId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM workout_logs WHERE ownerUserId = :ownerId")
    fun observeWorkoutCount(ownerId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM scan_history WHERE ownerUserId = :ownerId")
    fun observeScanCount(ownerId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM place_bookmarks WHERE ownerUserId = :ownerId")
    fun observeBookmarkCount(ownerId: String): Flow<Int>

    @Query("DELETE FROM mood_check_ins WHERE ownerUserId = :ownerId")
    suspend fun deleteMoodsForUser(ownerId: String)

    @Query("DELETE FROM chat_messages WHERE ownerUserId = :ownerId")
    suspend fun deleteChatsForUser(ownerId: String)

    @Query("DELETE FROM place_bookmarks WHERE ownerUserId = :ownerId")
    suspend fun deleteBookmarksForUser(ownerId: String)

    @Query("DELETE FROM workout_logs WHERE ownerUserId = :ownerId")
    suspend fun deleteWorkoutsForUser(ownerId: String)

    @Query("DELETE FROM scan_history WHERE ownerUserId = :ownerId")
    suspend fun deleteScansForUser(ownerId: String)

    @Query("DELETE FROM local_users WHERE id = :ownerId")
    suspend fun deleteUserRecord(ownerId: String)
}
