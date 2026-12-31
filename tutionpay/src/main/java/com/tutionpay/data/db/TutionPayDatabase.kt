package com.tutionpay.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tutionpay.domain.CategoryType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        BatchEntity::class,
        ScheduleSlotEntity::class,
        StudentEntity::class,
        FeeObligationEntity::class,
        PaymentTransactionEntity::class,
        PaymentReceiptEntity::class,
        AttendanceEntity::class,
        NotificationLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TutionPayDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun batchDao(): BatchDao
    abstract fun studentDao(): StudentDao
    abstract fun feeObligationDao(): FeeObligationDao
    abstract fun paymentDao(): PaymentDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun notificationLogDao(): NotificationLogDao

    companion object {
        const val DB_NAME = "tution_pay.db"

        @Volatile
        private var INSTANCE: TutionPayDatabase? = null

        fun getInstance(context: Context): TutionPayDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }

        private fun buildDatabase(appContext: Context): TutionPayDatabase {
            lateinit var db: TutionPayDatabase
            db = Room.databaseBuilder(appContext, TutionPayDatabase::class.java, DB_NAME)
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultCategories(db.categoryDao())
                        }
                    }
                })
                .build()
            return db
        }

        /**
         * Seeds ONLY neutral academic category taxonomies (zero fake students or financial records).
         */
        suspend fun seedDefaultCategories(dao: CategoryDao) {
            if (dao.getAll().isNotEmpty()) return
            val defaults = buildList {
                val classes = listOf("Class 6", "Class 7", "Class 8", "Class 9", "Class 10", "SSC", "HSC", "Admission Prep")
                classes.forEachIndexed { idx, name ->
                    add(CategoryEntity(name = name, type = CategoryType.CLASS_LEVEL.key, sortOrder = idx, isDefault = true))
                }
                val groups = listOf("Science", "Commerce", "Arts", "General")
                groups.forEachIndexed { idx, name ->
                    add(CategoryEntity(name = name, type = CategoryType.ACADEMIC_GROUP.key, sortOrder = idx, isDefault = true))
                }
                val subjects = listOf(
                    "Mathematics", "Higher Math", "English", "Bangla",
                    "Physics", "Chemistry", "Biology", "ICT", "Science", "Accounting"
                )
                subjects.forEachIndexed { idx, name ->
                    add(CategoryEntity(name = name, type = CategoryType.SUBJECT.key, sortOrder = idx, isDefault = true))
                }
                val batchTypes = listOf("Home Tuition", "Coaching Batch", "Private 1-on-1", "Academy Group")
                batchTypes.forEachIndexed { idx, name ->
                    add(CategoryEntity(name = name, type = CategoryType.BATCH_TYPE.key, sortOrder = idx, isDefault = true))
                }
            }
            dao.insertAll(defaults)
        }
    }
}
