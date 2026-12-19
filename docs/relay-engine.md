# Controlled SOS relaying

Each phone owns one Kotlin/JVM RelayEngine. Think of a phone receiving
an alert as making two decisions. Should the user see it? Should another
phone hear it? At the last hop the answers are yes and no.

## Data flow

```mermaid
flowchart TD
    A[Received bytes] --> B{PacketCodec accepts?}
    B -->|No| C[Invalid with reason]
    B -->|Yes| D{SeenCache records new key?}
    D -->|No| E[Duplicate]
    D -->|Yes| F[Deliver incoming packet locally]
    F --> G{Hop below limit?}
    G -->|No| H[HopLimitReached]
    G -->|Yes| I[Copy with hop plus one]
    I --> J[Encode with fresh CRC and return Forward]
```

RelayDecision.kt exposes the original packet as local only for Forward
and HopLimitReached. Only Forward carries outgoing bytes. RelayEngine.kt
uses PacketCodec.kt for length, version, type, field, age and CRC checks.
It preserves all Packet.kt fields except the outgoing hop. Crc16.kt
detects accidental corruption. A valid checksum does not prove identity.

```mermaid
flowchart LR
    A[Encode local alert at hop zero] --> B{registerOrigin succeeds?}
    B -->|Yes| C[Initial broadcast]
    B -->|No| D[Skip send]
    C --> E[Returning copy]
    E --> F[Duplicate while cached]
```

The initial send consumes no relay increment. With RelayConfig.hopLimit
set to two, B receives zero, C receives one and D receives two. D can
display the alert. Even above the limit a fresh valid frame stays local.
Zero disables relaying. The unsigned wire byte bounds the limit at 255.

## Memory and tradeoffs

SeenCache.kt synchronizes expiry, lookup and insertion using Clock.kt
with monotonic milliseconds. RelayConfig.kt defaults to 500 keys and
ten minutes. At exactly the TTL the entry expires. Duplicates never
refresh it. At capacity the first insertion leaves first, even on ties.
SOS and SOS_LOC share an ID key, so a later location update can be
suppressed. RESOLVED uses a separate key for that ID to let closure
propagate. This policy assumes the first arrival wins even if a shorter
route appears later.

Expected amortized work per reception is O(1) for fixed 13 or 21 byte
frames. One cleanup can remove O(C) entries for capacity C. Each entry
leaves once. Memory is O(C) per device. Expiry, eviction or restart can
permit repeat delivery. The hop bound still limits each forwarded chain.
ID collisions can hide distinct alerts. There is no durable resolution
history, authentication, elapsed age update or radio scheduling here.

## Reproduction and results

Run `./gradlew :engine:clean :engine:test` and inspect
`engine/build/test-results/test/`. JUnit XML recorded 39 passes,
zero skipped, errors or failures. Existing CRC, codec and config tests
account for 3, 18 and 3. SeenCacheTest.kt contributes 4 timing and
capacity tests. RelayEngineTest.kt contributes 5 decision and integrity
tests. RelaySimulationTest.kt contributes 6 passing scenarios.

Each simulated device owns a ManualClock and engine with private cache.
A FIFO queue carries copied encoded frames. Each reception advances
that receiver by one millisecond. All queues emptied within 100 events.

| Directed paths | Events | Observed result |
|---|---:|---|
| A → B → C | 2 | C received hop one |
| A → B → C → B | 3 | B suppressed the return |
| A → B → C → A | 3 | Origin suppressed the return |
| A → B → C → D → E | 3 | D delivered at limit two, E received nothing |
| Two IDs on A → B → C | 4 | Both reached C |
| A through B and C to D, then E | 5 | D forwarded once, E received once |

## BLE integration

Use a monotonic Android clock adapter outside the engine. Feed
Transport.kt listener bytes to receive, pass local to the application,
and queue Forward bytes for bounded advertising windows. Register new
local frames before advertising. Test this adapter with a fake transport
before hardware trials. These simulations assume reliable directed
links and do not measure radio loss, range or battery use.
