package com.mcndk.mobile

import java.io.File

object ToolchainVerifier {
    private val supportedVersions = setOf("8", "11", "17", "21", "25")

    fun isSupportedVersion(version: String): Boolean = version.trim() in supportedVersions

    fun verifyMatchingPair(version: String, jreSource: String, jdkSource: String): Boolean {
        val v = version.trim()
        return isSupportedVersion(v) && jreSource.contains(v) && jdkSource.contains(v)
    }

    fun findJavaHome(extractedDir: File, binaryName: String): File? {
        if (!extractedDir.exists() || !extractedDir.isDirectory) return null
        val hit = extractedDir.walkTopDown()
            .firstOrNull { it.isFile && it.name == binaryName && it.parentFile?.name == "bin" }
        return hit?.parentFile?.parentFile
    }

    fun findJreHome(extractedDir: File): File? = findJavaHome(extractedDir, "java")

    fun findJdkHome(extractedDir: File): File? = findJavaHome(extractedDir, "javac")
}
