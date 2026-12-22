package com.voiceos.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CommandHistoryEntity::class,
        NoteEntity::class,
        RoutineEntity::class,
        ShortcutEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VoiceOSDatabase : RoomDatabase() {

    abstract fun commandHistoryDao(): CommandHistoryDao
    abstract fun noteDao(): NoteDao
    abstract fun routineDao(): RoutineDao
    abstract fun shortcutDao(): ShortcutDao

    companion object {
        @Volatile
        private var instance: VoiceOSDatabase? = null

        fun getInstance(context: Context): VoiceOSDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoiceOSDatabase::class.java,
                    "voiceos.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
