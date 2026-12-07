package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Base de datos local Room para funcionamiento 100% Offline-First en Cuba.
 */
@Database(
    entities = [TransactionEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val DEFAULT_INCOME_CATEGORIES = listOf("Salario", "Negocios", "Regalías", "Otros")
        val DEFAULT_EXPENSE_CATEGORIES = listOf("Alimentos", "Transporte", "Acero", "Necesidades", "Otros")

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "laplata_database"
                )
                    .addCallback(SeedDatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class SeedDatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedCategories(database.categoryDao())
                    }
                }
            }
        }

        suspend fun seedCategories(categoryDao: CategoryDao) {
            if (categoryDao.getCategoryCount() == 0) {
                val defaults = buildList {
                    DEFAULT_INCOME_CATEGORIES.forEach { name ->
                        add(CategoryEntity(name = name, type = "INCOME", isDefault = true))
                    }
                    DEFAULT_EXPENSE_CATEGORIES.forEach { name ->
                        add(CategoryEntity(name = name, type = "EXPENSE", isDefault = true))
                    }
                }
                categoryDao.insertAll(defaults)
            }
        }
    }
}
