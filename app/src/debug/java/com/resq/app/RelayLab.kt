package com.resq.app

import com.resq.engine.*

enum class Scenario(val title: String, val edges: String, val expected: String) {
    LINE("Linear delivery", "AB BC", "B1F C1F"),
    RETURN("Duplicate return", "AB BC CB", "B1F C1F B1X"),
    CIRCLE("Origin loop", "AB BC CA", "B1F C1F A1X"),
    LIMIT("Hop limit", "AB BC CD", "B1F C1F D1L"),
    TWO("Two messages", "AB BC", "B1F B2F C1F C2F"),
    PATHS("Two paths", "AB AC BD CD", "B1F C1F D1F D1X");

    val links = edges.split(" ")
    val nodes = edges.filter(Char::isLetter).toSortedSet()
}

class VirtualPhone(config: RelayConfig) {
    val clock = ManualClock()
    val engine = RelayEngine(clock, config)
    var deliveries = 0
    var duplicates = 0
    var forwards = 0
    var label = "Waiting"
}

data class Movement(val link: String, val id: Int, val hop: Int, val outcome: String) {
    val code get() = "${link.last()}$id${outcome.first()}"
}

class RelayLab(val scenario: Scenario, val limit: Int = if (scenario == Scenario.LIMIT) 2 else RelayConfig().hopLimit) {
    private data class Event(val link: String, val bytes: ByteArray)
    private val queue = ArrayDeque<Event>()
    private val codec = PacketCodec()
    private val config = RelayConfig(hopLimit = limit)
    val phones = scenario.nodes.associateWith { VirtualPhone(config) }
    private val history = mutableListOf<Movement>()
    val actual get() = history.joinToString(" ") { it.code }
    val expected = when (limit) {
        0 -> when (scenario) {
            Scenario.TWO -> "B1L B2L"
            Scenario.PATHS -> "B1L C1L"
            else -> "B1L"
        }
        1 -> when (scenario) {
            Scenario.TWO -> "B1F B2F C1L C2L"
            Scenario.PATHS -> "B1F C1F D1L D1X"
            else -> "B1F C1L"
        }
        else -> if (scenario == Scenario.LIMIT && limit > 2) "B1F C1F D1F" else scenario.expected
    }
    val count get() = history.size
    val done get() = count > 0 && (queue.isEmpty() || count >= 100)
    val result get() = when {
        !done -> "Pending"
        queue.isNotEmpty() -> "FAIL • event limit exceeded"
        actual != expected -> "FAIL • unexpected trace"
        else -> "PASS"
    }

    private fun broadcast(sender: Char, bytes: ByteArray): Boolean {
        val links = scenario.links.filter { it.first() == sender }
        links.forEach { queue.addLast(Event(it, bytes.copyOf())) }
        return links.isNotEmpty()
    }

    private fun seed() {
        val origin = phones.getValue('A')
        origin.label = "Origin"
        for (id in 1..(if (scenario == Scenario.TWO) 2 else 1)) {
            val bytes = SosFrame.create(id)
            check(origin.engine.registerOrigin(bytes))
            broadcast('A', bytes)
        }
    }

    fun step(): Movement? {
        if (done) return null
        if (count == 0) seed()
        val (link, bytes) = queue.removeFirst()
        val phone = phones.getValue(link.last())
        phone.clock.advance(1)
        val incoming = (codec.decode(bytes) as? DecodeResult.Ok)?.packet
        val decision = phone.engine.receive(bytes)
        if (decision.local != null) phone.deliveries++
        phone.label = when (decision) {
            is RelayDecision.Forward -> {
                if (broadcast(link.last(), decision.bytes)) {
                    phone.forwards++
                    "Forwarded"
                } else "Forward eligible • endpoint"
            }
            is RelayDecision.HopLimitReached -> "Limit reached"
            RelayDecision.Duplicate -> {
                phone.duplicates++
                "X • duplicate"
            }
            is RelayDecision.Invalid -> "Invalid"
        }
        return Movement(link, incoming?.messageId ?: -1, incoming?.hopCount ?: -1, phone.label)
            .also { history.add(it) }
    }
}
