package com.northfield.slabyard.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PourProjectEntity::class,
        PourElementEntity::class,
        SupplierPresetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SlabYardDatabase : RoomDatabase() {
    abstract fun pourProjectDao(): PourProjectDao
    abstract fun pourElementDao(): PourElementDao
    abstract fun supplierPresetDao(): SupplierPresetDao

    companion object {
        @Volatile
        private var instance: SlabYardDatabase? = null

        fun getInstance(context: Context): SlabYardDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SlabYardDatabase::class.java,
                    "slab_yard.db",
                ).build().also { instance = it }
            }
    }
}
