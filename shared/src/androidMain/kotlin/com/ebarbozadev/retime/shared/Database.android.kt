package com.ebarbozadev.retime.shared

import android.content.Context
import androidx.room.Room

object AndroidDatabase {
    @Volatile private var instance: ReTimeDatabase? = null
    fun dao(context: Context): ReTimeDao = (instance ?: synchronized(this) {
        instance ?: buildLocalDatabase(Room.databaseBuilder<ReTimeDatabase>(
            context.applicationContext, context.applicationContext.getDatabasePath("retime.db").absolutePath
        )).also { instance = it }
    }).dao()
}
