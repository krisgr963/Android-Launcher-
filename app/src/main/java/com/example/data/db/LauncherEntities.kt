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

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val style: String = "GRID",
    val tint: String = "DEFAULT",
    val isCoverMode: Boolean = false,
    val isPinnedInSearch: Boolean = false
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

@Entity(tableName = "drawer_tabs")
data class DrawerTabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sortOrder: Int
)

@Entity(
    tableName = "drawer_tab_apps",
    primaryKeys = ["tabId", "componentKey"],
    foreignKeys = [
        ForeignKey(
            entity = DrawerTabEntity::class,
            parentColumns = ["id"],
            childColumns = ["tabId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tabId")]
)
data class DrawerTabAppEntity(
    val tabId: Long,
    val componentKey: String
)

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val componentKey: String,
    val customLabel: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val customIconPackPkg: String? = null,
    val customIconName: String? = null,
    val swipeUpComponentKey: String? = null,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)
