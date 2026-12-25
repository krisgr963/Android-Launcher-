package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "launcher_pages")
data class LauncherPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val position: Int
)

@Entity(
    tableName = "folders"
)
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String
)

@Entity(
    tableName = "folder_items",
    primaryKeys = ["folderId", "componentKey"],
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("folderId")]
)
data class FolderItemEntity(
    val folderId: Long,
    val componentKey: String,
    val sortOrder: Int
)

@Entity(
    tableName = "home_items",
    indices = [
        Index(value = ["pageId"]),
        Index(value = ["folderId"]),
        Index(value = ["isDock", "pageId", "cellIndex"])
    ]
)
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val isDock: Boolean,
    val pageId: Long?,
    val cellIndex: Int,
    val itemType: String, // "APP", "FOLDER", or "WIDGET"
    val componentKey: String? = null,
    val folderId: Long? = null,
    val appWidgetId: Int? = null,
    val spanX: Int = 1,
    val spanY: Int = 1
) {
    companion object {
        const val TYPE_APP = "APP"
        const val TYPE_FOLDER = "FOLDER"
        const val TYPE_WIDGET = "WIDGET"
    }
}
