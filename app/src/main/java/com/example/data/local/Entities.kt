package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calc_history")
data class CalcHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_folders")
data class VaultFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int = 0,
    val iconIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

enum class VaultMediaType {
    PHOTO,
    VIDEO,
    DOCUMENT,
    AUDIO
}

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val type: String, // VaultMediaType.name
    val displayName: String,
    val encryptedFileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "private_notes")
data class PrivateNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val encryptedTitle: String,
    val encryptedContent: String,
    val colorTag: Int = 0,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "private_apps")
data class PrivateAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val packageName: String,
    val displayName: String,
    val isWebApp: Boolean = false,
    val webUrl: String = "",
    val shouldHideInSystem: Boolean = true,
    val lastVerifiedStatus: String = "AGREGADA",
    val lastVerifiedAt: Long = 0L,
    val customIconKey: String = "",
    val isPasswordLocked: Boolean = false,
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
