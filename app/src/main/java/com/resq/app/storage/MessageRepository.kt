package com.resq.app.storage

import android.content.Context
import android.database.DatabaseUtils
import java.io.Closeable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MessageRepository internal constructor(
    context: Context,
    name: String = DatabaseContract.NAME,
) : Closeable {
    private val helper = ResqDatabaseHelper(context, name)

    /** False for malformed input or an existing identity. I/O errors propagate to the caller. */
    suspend fun insert(frame: ByteArray, receivedAtMs: Long): Boolean = withContext(Dispatchers.IO) {
        val row = StoredMessage.decode(frame, receivedAtMs) ?: return@withContext false
        helper.writableDatabase.compileStatement(DatabaseContract.INSERT).use { statement ->
            statement.bindLong(1, row.messageId.toLong())
            statement.bindLong(2, row.messageType.toLong())
            statement.bindLong(3, row.hopCount.toLong())
            statement.bindLong(4, row.receivedAtMs)
            statement.bindLong(5, if (row.isResolution) 1L else 0L)
            statement.executeInsert() != -1L
        }
    }

    suspend fun count(): Long = withContext(Dispatchers.IO) {
        DatabaseUtils.queryNumEntries(helper.readableDatabase, "messages")
    }

    suspend fun byId(id: Int): List<StoredMessage> =
        query(" WHERE message_id = ?", arrayOf(id.toString()))

    suspend fun history(): List<StoredMessage> = query("", emptyArray())

    private suspend fun query(filter: String, args: Array<String>) = withContext(Dispatchers.IO) {
        val sql = DatabaseContract.SELECT + filter + DatabaseContract.ORDER
        helper.readableDatabase.rawQuery(sql, args).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(StoredMessage(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2), cursor.getLong(3)))
                }
            }
        }
    }

    /** Close only after outstanding operations have finished. */
    override fun close() = helper.close()
}
