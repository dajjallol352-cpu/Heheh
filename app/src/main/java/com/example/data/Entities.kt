package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_contacts")
data class SavedContact(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "phone_number") val phoneNumber: String,
    @ColumnInfo(name = "contact_name") val contactName: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long
)

@Entity(tableName = "quick_replies")
data class QuickReply(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "content") val content: String,
    @ColumnInfo(name = "category") val category: String
)

@Dao
interface SavedContactDao {
    @Query("SELECT * FROM saved_contacts ORDER BY timestamp DESC")
    fun getAllContacts(): Flow<List<SavedContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: SavedContact)

    @Delete
    suspend fun deleteContact(contact: SavedContact)
}

@Dao
interface QuickReplyDao {
    @Query("SELECT * FROM quick_replies")
    fun getAllReplies(): Flow<List<QuickReply>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReply(reply: QuickReply)

    @Delete
    suspend fun deleteReply(reply: QuickReply)
}

@Database(entities = [SavedContact::class, QuickReply::class], version = 1, exportSchema = false)
abstract class WhatsDualDatabase : RoomDatabase() {
    abstract fun savedContactDao(): SavedContactDao
    abstract fun quickReplyDao(): QuickReplyDao

    companion object {
        @Volatile
        private var INSTANCE: WhatsDualDatabase? = null

        fun getDatabase(context: android.content.Context): WhatsDualDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WhatsDualDatabase::class.java,
                    "whats_dual_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
