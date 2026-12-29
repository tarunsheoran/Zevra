package com.zevra.planner.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** Keeps the last loaded data on the phone, so plans can still be read without signal. */
class LocalCache(context: Context, private val json: Json) {
    private val root = File(context.filesDir, "cache_v1")

    suspend fun <T> read(user: String, key: String, serializer: KSerializer<T>): T? = withContext(Dispatchers.IO) {
        runCatching { json.decodeFromString(serializer, file(user, key).readText()) }.getOrNull()
    }

    suspend fun <T> write(user: String, key: String, serializer: KSerializer<T>, value: T) {
        withContext(Dispatchers.IO) {
            runCatching {
                val target = file(user, key)
                target.parentFile?.mkdirs()
                // Write then rename, so a crash never leaves half a file.
                val temp = File.createTempFile(key, null, target.parentFile)
                temp.writeText(json.encodeToString(serializer, value))
                if (!temp.renameTo(target)) temp.delete()
            }
        }
    }

    suspend fun remove(user: String, key: String) {
        withContext(Dispatchers.IO) { file(user, key).delete() }
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) { root.deleteRecursively() }
    }

    private fun file(user: String, key: String) = File(File(root, user), "$key.json")
}
