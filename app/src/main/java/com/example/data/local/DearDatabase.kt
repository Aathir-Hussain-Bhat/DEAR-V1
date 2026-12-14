package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        PresenceEntity::class,
        ContactEntity::class,
        ContactRequestEntity::class,
        GroupEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        StatusEntity::class,
        DraftEntity::class,
        OutboxEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DearDatabase : RoomDatabase() {
    abstract fun dearDao(): DearDao

    companion object {
        @Volatile
        private var INSTANCE: DearDatabase? = null

        fun getInstance(context: Context): DearDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DearDatabase::class.java,
                    "dear_private_messaging.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
