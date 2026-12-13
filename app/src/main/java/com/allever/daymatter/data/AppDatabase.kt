package com.allever.daymatter.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(entities = [Matter::class, Sort::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun matterDao(): MatterDao
    abstract fun sortDao(): SortDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** v1 → v2：为 matters 表增加提醒配置列。 */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE matters ADD COLUMN remindEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE matters ADD COLUMN remindDaysBefore INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE matters ADD COLUMN remindHour INTEGER NOT NULL DEFAULT 9")
                db.execSQL("ALTER TABLE matters ADD COLUMN remindMinute INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v2 → v3：增加振动开关与自定义铃声 URI。 */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE matters ADD COLUMN remindVibrate INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE matters ADD COLUMN remindRingtoneUri TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "daysmatter.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // 预置默认分类
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            get(context).sortDao().insertAll(
                                listOf(
                                    Sort(name = "生活", isDefault = true, orderIndex = 0),
                                    Sort(name = "工作", isDefault = true, orderIndex = 1),
                                    Sort(name = "纪念日", isDefault = true, orderIndex = 2)
                                )
                            )
                        }
                    }
                }).build().also { INSTANCE = it }
            }
        }
    }
}
