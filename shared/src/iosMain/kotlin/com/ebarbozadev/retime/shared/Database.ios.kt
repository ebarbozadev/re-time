package com.ebarbozadev.retime.shared

import androidx.room.Room
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSUserDomainMask

/** Configuration database only. Screen Time report data stays in the native report extension. */
@OptIn(ExperimentalForeignApi::class)
fun createIosConfigurationDatabase(): ReTimeDatabase {
    val directory = requireNotNull(NSFileManager.defaultManager.URLForDirectory(
        directory=NSApplicationSupportDirectory,inDomain=NSUserDomainMask,
        appropriateForURL=null,create=true,error=null
    )?.path)
    return buildLocalDatabase(Room.databaseBuilder<ReTimeDatabase>(name=directory + "/retime-config.db"))
}
