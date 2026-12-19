# RESQ offline lab

Academic experiment only. Use synthetic data. No emergency service is contacted.
The debug manifest selects LabActivity with Discovery, SOS Test and Simulation.
Release keeps MainActivity and discovery. Navigation stops discovery and SOS
operations. Treat activity recreation as a fresh lab session.

## Radio path

SosTestScreen requests permissions and refreshes capabilities while resumed.
SosRadio owns the Android callbacks. SosTransport owns the session token,
last frame, counters and RelayEngine with an elapsed-realtime clock.
Only one scan or transmit operation can run in the SOS tab at a time.
A stop invalidates the token before cleanup. A late callback cannot restart it.

| Legacy advertising field | Bytes |
|---|---:|
| AD length (30), AD type (0x21) | 2 |
| RESQ service UUID 4fafc201-1fb5-459e-8fcc-c5c9c331914b | 16 |
| Version, type, signed Int ID, hop, category, people, age, CRC | 1+1+4+1+1+1+2+2 = 13 |
| Flags for this non-connectable setup, name, power, UUID list, manufacturer data | 0 |
| Total | 31 |

[Android advertising](https://developer.android.com/reference/android/bluetooth/le/BluetoothLeAdvertiser)
allows 31 legacy bytes. [Android source](https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/framework/java/android/bluetooth/le/BluetoothLeAdvertiser.java)
counts the flags for connectable discoverable advertisements. Adding flags
would take 34 bytes. No scan response is needed. SOS_LOC would require 39.
A rejected frame is reported. There is no truncation or extended fallback.
Extended mode would require checking both phones, supported PHYs, maximum
data length and non-legacy scanning before use.

1. Send Test SOS chooses a random 32-bit ID, encodes a hop-zero synthetic
   SOS through PacketCodec and registers its origin. Retransmit reuses bytes.
   Originated counts creations even when the radio rejects a request.
2. Advertising starts only on Android success. A configurable 15-second
   timeout and manual stop bound the session. There is no acknowledgement.
3. [ScanFilter](https://developer.android.com/reference/android/bluetooth/le/ScanFilter.Builder)
   matches the service data UUID with an empty prefix. Discovery instead
   uses a UUID list. Read only matching ScanRecord service data.
4. Check 13 bytes, production codec validation including CRC-16/CCITT-FALSE
   over the first 11 bytes, then SOS type. RelayEngine decodes again before
   recording the ID. Invalid frames never enter the cache.
5. Display one local delivery and count observed duplicate callbacks.
   SeenCache holds 500 keys for up to ten minutes. A Forward result exposes
   eligibility only. No receiver code advertises it. Repeats may be filtered
   by Android. Cache expiry, eviction or recreation permits later delivery.

Advertisements are public and spoofable. CRC detects corruption only.
The test UUID and packet carry no authenticated test marker. Keep tests
isolated from any deployed network. RSSI is uncalibrated.

## Android compatibility

Minimum API 26, compile and target 37. On API 26–30 enable Location services
and allow fine location for scanning. Legacy Bluetooth permissions are in
the manifest. On 31+ allow Nearby devices for scan, advertise and connect.
[Android permission guidance](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions)
warns that neverForLocation can filter some beacons. Do not use this lab to
derive physical location. Recover permanent denial through app settings.
Check the advertiser and scanner separately. Keep screens awake in foreground.
Stop and wait before restarting a scan to avoid platform throttling.

## Interactive simulation

RelayLab owns a FIFO queue. Each VirtualPhone owns a ManualClock, RelayEngine,
private cache and counters. Each step advances the recipient by one millisecond.
The first step also seeds the origin. SimulationScreen animates the consumed
edge. Run, Pause, Resume and Next Step use the same queue. Reset or scenario
change replaces the lab. Speed changes playback delay only. No Bluetooth calls.

Each trace token gives recipient, ID and outcome. F means eligible, L local at
limit, X duplicate. Only a broadcast to an outgoing neighbour counts as a
forward. PASS requires exact outcome trace equality and an empty queue.
A nonempty queue at 100 events fails. Default geometry and measured traces follow.

### Linear delivery • B1F C1F
```mermaid
graph LR
A --> B --> C
```

### Duplicate return • B1F C1F B1X
```mermaid
graph LR
A --> B --> C --> B
```

### Origin loop • B1F C1F A1X
```mermaid
graph LR
A --> B --> C --> A
```

### Hop limit two • B1F C1F D1L
```mermaid
graph LR
A -->|0| B -->|1| C -->|2| D
```

### Two messages • B1F B2F C1F C2F
```mermaid
graph LR
A -->|IDs 1 and 2| B -->|IDs 1 and 2| C
```

### Converging paths • B1F C1F D1F D1X
```mermaid
graph LR
A --> B --> D
A --> C --> D
```

## Verification

Baseline 75d1d82 had 39 passing engine tests. Final XML showed 39 engine
and 14 app passes (5 transport, 8 simulation, 1 existing example), zero
skipped, failed or errored. All six topologies passed at limits 0 through 5.
Debug and unsigned release assembled. Debug lint reported 0 errors and 21
warnings about version updates, unused resources and a redundant label.

```sh
./gradlew :engine:clean :engine:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:lintDebug
./gradlew :engine:test --rerun-tasks
```

JVM tests exercise session transitions and virtual networks. They cannot
verify platform filtering, actual callback timing, UI rendering or RF delivery.
ADB listed no devices. No APK was installed.

## Two-phone procedure

From the repository root identify the two authorised serials and substitute
them below. Stop on a signing conflict to preserve installed data.

```sh
adb="$HOME/Library/Android/sdk/platform-tools/adb"
"$adb" devices -l
"$adb" -s SERIAL_A install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" -s SERIAL_B install -r app/build/outputs/apk/debug/app-debug.apk
```

Open RESQ on both devices. In Android Studio filter Logcat with
`package:com.resq.app tag:RESQ_TX | tag:RESQ_RX | tag:RESQ_BLE | tag:RESQ_SIMULATION`.
Keep both phones foregrounded and record timestamps and IDs.

1. P1 Discovery on both. A starts advertising and B scans. Check the peer
   and RSSI, then stop both operations.
2. P2 SOS Test on both. B starts receiving first. A sends a new test SOS.
   Compare A's callback and ID with B's TEST SOS RECEIVED, CRC, hop and ID.
3. P3 Stop both, reverse roles and send a fresh ID.
4. P4 Return to A sending and B listening. Send a fresh frame then stop
   transmission and retransmit the same frame within TTL. Keep B listening.
   Require observed repeat callbacks to demonstrate suppression. If none
   arrive record inconclusive evidence and retry.
5. P5 Stop sending, choose Send Test SOS and verify a new delivery.
6. P6 Turn Bluetooth off during operation. Confirm cleanup, restore it and
   explicitly restart. P7 deny permission when practical without erasing data.
7. P8 Disable Wi-Fi and mobile data, keep Bluetooth enabled and repeat P2.
   Restore the user's settings after testing.

| ID | A model | B model | Android A/B | Sender ID | Receiver ID | CRC | RSSI dBm | Expected | Actual | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| P1 | — | — | — | — | — | — | — | Discovery peer | — | Not Tested |
| P2 | — | — | — | — | — | — | — | A to B ID match | — | Not Tested |
| P3 | — | — | — | — | — | — | — | B to A ID match | — | Not Tested |
| P4 | — | — | — | — | — | — | — | Duplicate suppressed | — | Not Tested |
| P5 | — | — | — | — | — | — | — | New ID delivered | — | Not Tested |
| P6 | — | — | — | — | — | — | — | Inactive with feedback | — | Not Tested |
| P7 | — | — | — | — | — | — | — | Denied safely | — | Not Tested |
| P8 | — | — | — | — | — | — | — | Offline ID match | — | Not Tested |

Next collect two-phone evidence across vendors, then design bounded
three-phone relay scheduling and test it separately. Virtual delivery
does not establish RF range, loss, power use or physical multi-hop behaviour.
