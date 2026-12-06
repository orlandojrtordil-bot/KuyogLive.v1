package com.example.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class StorageCounts(
    val chats: Int = 0,
    val workouts: Int = 0,
    val scans: Int = 0,
    val bookmarks: Int = 0
) {
    val total: Int get() = chats + workouts + scans + bookmarks
}

sealed interface AuthResult {
    data class Success(val user: LocalUserEntity) : AuthResult
    data class Error(val message: String) : AuthResult
}

class LocalDataRepository(private val dao: KuyogDao) {

    suspend fun ensureGuestUser(): LocalUserEntity = withContext(Dispatchers.IO) {
        val existing = dao.getUserById(GUEST_USER_ID)
        if (existing != null) return@withContext existing
        val guest = LocalUserEntity(
            id = GUEST_USER_ID,
            usernameOrEmail = "guest@local",
            displayName = "Guest Learner",
            passwordHash = "",
            salt = ""
        )
        dao.insertUser(guest)
        guest
    }

    suspend fun signInLocal(login: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanLogin = login.trim().lowercase()
        if (cleanLogin.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Error("Please enter both username or email and password.")
        }
        val user = dao.getUserByLogin(cleanLogin)
            ?: return@withContext AuthResult.Error("No local profile matches that username or email.")
        val computed = hashPassword(password, user.salt)
        if (!MessageDigest.isEqual(computed.toByteArray(), user.passwordHash.toByteArray())) {
            return@withContext AuthResult.Error("Incorrect password for this local profile.")
        }
        AuthResult.Success(user)
    }

    suspend fun registerLocal(login: String, displayName: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val cleanLogin = login.trim().lowercase()
            if (cleanLogin.length < 3) {
                return@withContext AuthResult.Error("Username or email must be at least 3 characters.")
            }
            if (password.length < 4) {
                return@withContext AuthResult.Error("Password must be at least 4 characters.")
            }
            val existing = dao.getUserByLogin(cleanLogin)
            if (existing != null) {
                return@withContext AuthResult.Error("A local profile with that username or email already exists.")
            }
            val salt = generateSaltHex()
            val hash = hashPassword(password, salt)
            val resolvedName = displayName.trim().ifEmpty {
                cleanLogin.substringBefore('@').replaceFirstChar { it.uppercase() }
            }
            val user = LocalUserEntity(
                id = UUID.randomUUID().toString(),
                usernameOrEmail = cleanLogin,
                displayName = resolvedName,
                passwordHash = hash,
                salt = salt
            )
            dao.insertUser(user)
            AuthResult.Success(user)
        }

    suspend fun getUserById(id: String): LocalUserEntity? = withContext(Dispatchers.IO) {
        dao.getUserById(id)
    }

    suspend fun updateDisplayName(id: String, name: String) = withContext(Dispatchers.IO) {
        if (name.isNotBlank()) dao.updateUserDisplayName(id, name.trim())
    }

    fun observeMoodCheckIns(ownerId: String): Flow<List<MoodCheckInEntity>> =
        dao.observeMoodCheckIns(ownerId)

    suspend fun addMoodCheckIn(ownerId: String, emotion: String, note: String) {
        dao.insertMoodCheckIn(MoodCheckInEntity(ownerUserId = ownerId, emotion = emotion, note = note))
    }

    fun observeChats(ownerId: String, scope: String): Flow<List<ChatMessageEntity>> =
        dao.observeChats(ownerId, scope)

    suspend fun addChatMessage(
        ownerId: String,
        scope: String,
        role: String,
        text: String,
        structuredJson: String? = null,
        sessionId: Long = 0L,
        sourcesJson: String? = null
    ): Long {
        return dao.insertChatMessage(
            ChatMessageEntity(
                ownerUserId = ownerId,
                scope = scope,
                sessionId = sessionId,
                role = role,
                text = text,
                structuredJson = structuredJson,
                sourcesJson = sourcesJson
            )
        )
    }

    suspend fun updateChatMessageContent(
        id: Long,
        text: String,
        structuredJson: String? = null,
        sourcesJson: String? = null
    ) {
        dao.updateChatMessageContent(id, text, structuredJson, sourcesJson)
    }

    suspend fun clearChatScope(ownerId: String, scope: String) = dao.clearChatScope(ownerId, scope)

    fun observeBookmarks(ownerId: String): Flow<List<PlaceBookmarkEntity>> = dao.observeBookmarks(ownerId)

    suspend fun saveBookmark(bookmark: PlaceBookmarkEntity) = dao.insertBookmark(bookmark)

    suspend fun removeBookmark(ownerId: String, osmId: String) = dao.deleteBookmark(ownerId, osmId)

    suspend fun getCachedOverpass(queryKey: String): CachedOverpassEntity? = dao.getCachedOverpass(queryKey)

    suspend fun saveCachedOverpass(queryKey: String, json: String) {
        dao.upsertCachedOverpass(CachedOverpassEntity(queryKey = queryKey, responseJson = json))
    }

    fun observeWorkouts(ownerId: String): Flow<List<WorkoutLogEntity>> = dao.observeWorkouts(ownerId)

    suspend fun logWorkout(log: WorkoutLogEntity) = dao.insertWorkout(log)

    fun observeScans(ownerId: String): Flow<List<ScanHistoryEntity>> = dao.observeScans(ownerId)

    suspend fun addScan(scan: ScanHistoryEntity) = dao.insertScan(scan)

    fun observeStorageCounts(ownerId: String): Flow<StorageCounts> = combine(
        dao.observeChatCount(ownerId),
        dao.observeWorkoutCount(ownerId),
        dao.observeScanCount(ownerId),
        dao.observeBookmarkCount(ownerId)
    ) { chats, workouts, scans, bookmarks ->
        StorageCounts(
            chats = chats,
            workouts = workouts,
            scans = scans,
            bookmarks = bookmarks
        )
    }

    suspend fun clearHistoryForUser(ownerId: String) = withContext(Dispatchers.IO) {
        dao.deleteMoodsForUser(ownerId)
        dao.deleteChatsForUser(ownerId)
        dao.deleteBookmarksForUser(ownerId)
        dao.deleteWorkoutsForUser(ownerId)
        dao.deleteScansForUser(ownerId)
    }

    suspend fun deleteAccountAndData(ownerId: String) = withContext(Dispatchers.IO) {
        clearHistoryForUser(ownerId)
        if (ownerId != GUEST_USER_ID) {
            dao.deleteUserRecord(ownerId)
        }
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val salted = "$saltHex:$password".toByteArray(Charsets.UTF_8)
        return digest.digest(salted).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val GUEST_USER_ID = "guest_local"
    }
}
