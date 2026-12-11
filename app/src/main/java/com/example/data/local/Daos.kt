package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CalcHistoryDao {
    @Query("SELECT * FROM calc_history ORDER BY timestamp DESC LIMIT 200")
    fun observeHistory(): Flow<List<CalcHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CalcHistoryEntity)

    @Query("DELETE FROM calc_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calc_history")
    suspend fun clearAll()
}

@Dao
interface VaultFolderDao {
    @Query("SELECT * FROM vault_folders ORDER BY name ASC")
    fun observeFolders(): Flow<List<VaultFolderEntity>>

    @Query("SELECT * FROM vault_folders ORDER BY name ASC")
    suspend fun getAllFoldersOnce(): List<VaultFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: VaultFolderEntity): Long

    @Update
    suspend fun update(folder: VaultFolderEntity)

    @Query("DELETE FROM vault_folders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VaultItemDao {
    @Query("SELECT * FROM vault_items ORDER BY createdAt DESC")
    fun observeAllItems(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items ORDER BY createdAt DESC")
    suspend fun getAllItemsOnce(): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE type IN (:types) ORDER BY createdAt DESC")
    fun observeItemsByTypes(types: List<String>): Flow<List<VaultItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VaultItemEntity): Long

    @Query("UPDATE vault_items SET folderId = :folderId WHERE id = :itemId")
    suspend fun moveToFolder(itemId: Long, folderId: Long?)

    @Query("UPDATE vault_items SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderReference(folderId: Long)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PrivateNoteDao {
    @Query("SELECT * FROM private_notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<PrivateNoteEntity>>

    @Query("SELECT * FROM private_notes ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllNotesOnce(): List<PrivateNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: PrivateNoteEntity): Long

    @Update
    suspend fun update(note: PrivateNoteEntity)

    @Query("UPDATE private_notes SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderReference(folderId: Long)

    @Query("DELETE FROM private_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PrivateAppDao {
    @Query("SELECT * FROM private_apps ORDER BY displayName ASC")
    fun observePrivateApps(): Flow<List<PrivateAppEntity>>

    @Query("SELECT * FROM private_apps ORDER BY displayName ASC")
    suspend fun getAllPrivateAppsOnce(): List<PrivateAppEntity>

    @Query("SELECT * FROM private_apps WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PrivateAppEntity?

    @Query("SELECT * FROM private_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackageName(packageName: String): PrivateAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(app: PrivateAppEntity): Long

    @Query("UPDATE private_apps SET shouldHideInSystem = :shouldHide WHERE id = :id")
    suspend fun updateHiddenFlag(id: Long, shouldHide: Boolean)

    @Query("UPDATE private_apps SET lastVerifiedStatus = :status, lastVerifiedAt = :checkedAt WHERE id = :id")
    suspend fun updateVerificationStatus(id: Long, status: String, checkedAt: Long)

    @Query("UPDATE private_apps SET shouldHideInSystem = :shouldHide, lastVerifiedStatus = :status, lastVerifiedAt = :checkedAt WHERE id = :id")
    suspend fun updateHideIntentAndStatus(id: Long, shouldHide: Boolean, status: String, checkedAt: Long)

    @Query(
        """
        UPDATE private_apps
        SET displayName = :displayName,
            customIconKey = :customIconKey,
            isPasswordLocked = :isPasswordLocked,
            passwordSalt = :passwordSalt,
            passwordHash = :passwordHash
        WHERE id = :id
        """
    )
    suspend fun updateCustomization(
        id: Long,
        displayName: String,
        customIconKey: String,
        isPasswordLocked: Boolean,
        passwordSalt: String,
        passwordHash: String
    )

    @Query("UPDATE private_apps SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderReference(folderId: Long)

    @Query("DELETE FROM private_apps WHERE id = :id")
    suspend fun deleteById(id: Long)
}
