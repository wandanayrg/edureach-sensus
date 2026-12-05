package lk.kdu.ac.mc.edureachcensus.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import lk.kdu.ac.mc.edureachcensus.models.SurveyModel

@Database(entities = [SurveyModel::class], version = 3, exportSchema = false)
abstract class EduReachDatabase : RoomDatabase() {
    abstract fun surveyDao(): SurveyDao

    companion object {
        @Volatile
        private var INSTANCE: EduReachDatabase? = null

        fun getDatabase(context: Context): EduReachDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EduReachDatabase::class.java,
                    "edureach_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
