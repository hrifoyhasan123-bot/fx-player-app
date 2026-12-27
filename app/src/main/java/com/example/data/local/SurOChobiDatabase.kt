package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.MediaType

class MediaConverters {
    @TypeConverter
    fun fromMediaType(type: MediaType): String = type.name

    @TypeConverter
    fun toMediaType(value: String): MediaType =
        runCatching { MediaType.valueOf(value) }.getOrDefault(MediaType.AUDIO)
}

@Database(
    entities = [
        MediaItemEntity::class,
        PlaylistEntity::class,
        PlaylistMediaCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(MediaConverters::class)
abstract class SurOChobiDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        fun build(context: Context): SurOChobiDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SurOChobiDatabase::class.java,
                "sur_o_chobi_db"
            ).build()
        }
    }
}
