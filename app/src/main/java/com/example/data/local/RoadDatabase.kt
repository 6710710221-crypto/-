package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CaseUpdateEntity
import com.example.data.model.RoadReportEntity

@Database(
    entities = [RoadReportEntity::class, CaseUpdateEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RoadDatabase : RoomDatabase() {
    abstract fun roadDao(): RoadDao

    companion object {
        @Volatile
        private var INSTANCE: RoadDatabase? = null

        fun getInstance(context: Context): RoadDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoadDatabase::class.java,
                    "road_inspect.db"
                ).build().also { INSTANCE = it }
            }
    }
}
