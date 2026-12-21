package com.mcndk.mobile

import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import rikka.shizuku.Shizuku
import java.io.File

object StorageBridge {
    val rootDir = File("/storage/emulated/0/MC-NDK")
    val toolchainsDir = File(rootDir, "toolchains")
    val environmentsDir = File(rootDir, "environments")
    val outputDir = File(rootDir, "output")

    fun hasSharedStorageAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            rootDir.exists() || rootDir.mkdirs()
        }
    }

    fun ensureWorkspaceDirs(): Boolean {
        return listOf(rootDir, toolchainsDir, environmentsDir, outputDir)
            .all { it.exists() || it.mkdirs() }
    }

    fun isShizukuReady(): Boolean {
        return try {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
    }

    fun requestShizukuPermission(requestCode: Int = 1001) {
        try {
            if (Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED
            ) {
                Shizuku.requestPermission(requestCode)
            }
        } catch (_: Exception) {
        }
    }
}
