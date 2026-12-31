package com.resq.app.storage

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.resq.engine.*
import java.util.UUID
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MessageRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "resq-test-${UUID.randomUUID()}.db"
    private var store = MessageRepository(context, name)
    private val codec = PacketCodec()
    private val sos = Packet(PacketCodec.VERSION, PacketType.SOS, 7, 2, SosCategory.OTHER, 1, 0)
    private val bytes = codec.encode(sos)

    @After fun cleanUp() {
        store.close()
        check(name.startsWith("resq-test-") && name != DatabaseContract.NAME)
        context.deleteDatabase(name)
    }

    @Test fun createsDatabase() = runBlocking {
        assertEquals(0L, store.count())
        assertTrue(context.getDatabasePath(name).isFile)
    }

    @Test fun insertsValidSos() = runBlocking {
        assertTrue(store.insert(bytes, 100))
        assertEquals(1L, store.count())
    }

    @Test fun retrievesById() = runBlocking {
        store.insert(bytes, 100)
        assertEquals(StoredMessage(7, PacketType.SOS, 2, 100), store.byId(7).single())
        assertTrue(store.byId(8).isEmpty())
    }

    @Test fun preventsDuplicate() = runBlocking {
        assertTrue(store.insert(bytes, 100))
        assertFalse(store.insert(bytes, 200))
        assertEquals(1L, store.count())
    }

    @Test fun historyOrdersUniqueMessages() = runBlocking {
        for (id in listOf(2, 1, 3)) {
            store.insert(codec.encode(sos.copy(messageId = id)), if (id == 3) 200 else 100)
        }
        assertEquals(listOf(3, 1, 2), store.history().map { it.messageId })
    }

    @Test fun reopensWithoutLosingIdentity() = runBlocking {
        store.insert(bytes, 100)
        store.close()
        store = MessageRepository(context, name)
        assertEquals(100L, store.byId(7).single().receivedAtMs)
        assertFalse(store.insert(bytes, 200))
    }

    @Test fun resolutionSharesId() = runBlocking {
        val resolved = sos.copy(type = PacketType.RESOLVED, categoryOrReason = ResolveReason.FOUND, people = 0)
        assertTrue(store.insert(bytes, 100))
        assertTrue(store.insert(codec.encode(resolved), 200))
        assertFalse(store.insert(codec.encode(resolved), 300))
        assertEquals(listOf(true, false), store.byId(7).map { it.isResolution })
    }

    @Test fun locationSharesAlertIdentity() = runBlocking {
        val located = sos.copy(type = PacketType.SOS_LOC, latE5 = 1, lonE5 = 2)
        assertTrue(store.insert(codec.encode(located), 100))
        assertFalse(store.insert(bytes, 200))
        assertEquals(PacketType.SOS_LOC, store.byId(7).single().messageType)
    }

    @Test fun supportsSignedExtremes() = runBlocking {
        for (id in listOf(Int.MIN_VALUE, 0, Int.MAX_VALUE)) {
            assertTrue(store.insert(codec.encode(sos.copy(messageId = id)), 100))
            assertEquals(id, store.byId(id).single().messageId)
        }
    }

    @Test fun concurrentWritersInsertOnce() = runBlocking {
        MessageRepository(context, name).use { other ->
            store.count()
            other.count()
            val start = CompletableDeferred<Unit>()
            val attempts = List(16) { index ->
                async(Dispatchers.IO) {
                    start.await()
                    val writer = if (index % 2 == 0) store else other
                    writer.insert(bytes, index.toLong())
                }
            }
            start.complete(Unit)
            assertEquals(1, attempts.awaitAll().count { it })
            assertEquals(1L, store.count())
        }
    }

    @Test fun preservesFirstReception() = runBlocking {
        store.insert(bytes, 500)
        store.insert(codec.encode(sos.copy(hopCount = 1)), 100)
        assertEquals(StoredMessage(7, PacketType.SOS, 2, 500), store.history().single())
    }

    @Test fun rejectsInvalidInput() = runBlocking {
        assertFalse(store.insert(byteArrayOf(), 100))
        assertFalse(store.insert(bytes, -1))
        assertFalse(store.insert(codec.encode(sos.copy(people = 0)), 100))
        assertFalse(store.insert(bytes.clone().apply { this[0] = 0 }, 100))
        assertEquals(0L, store.count())
    }
}
