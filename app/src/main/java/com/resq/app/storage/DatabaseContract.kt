package com.resq.app.storage

import com.resq.engine.PacketType

internal object DatabaseContract {
    const val NAME = "resq.db"
    const val VERSION = 1
    const val CREATE_MESSAGES = """
        CREATE TABLE messages (
            message_id INTEGER NOT NULL CHECK (message_id BETWEEN -2147483648 AND 2147483647),
            message_type INTEGER NOT NULL CHECK (message_type IN (
                ${PacketType.SOS}, ${PacketType.SOS_LOC}, ${PacketType.RESOLVED}
            )),
            hop_count INTEGER NOT NULL CHECK (hop_count BETWEEN 0 AND 255),
            received_at_ms INTEGER NOT NULL CHECK (received_at_ms >= 0),
            is_resolution INTEGER NOT NULL CHECK (is_resolution = (message_type = ${PacketType.RESOLVED})),
            PRIMARY KEY (message_id, is_resolution)
        )
    """
    const val CREATE_HISTORY_INDEX = """
        CREATE INDEX messages_history ON messages (received_at_ms DESC, message_id, is_resolution)
    """
    const val INSERT = """
        INSERT OR IGNORE INTO messages
        (message_id, message_type, hop_count, received_at_ms, is_resolution)
        VALUES (?, ?, ?, ?, ?)
    """
    const val SELECT = "SELECT message_id, message_type, hop_count, received_at_ms FROM messages"
    const val ORDER = " ORDER BY received_at_ms DESC, message_id, is_resolution"
}
