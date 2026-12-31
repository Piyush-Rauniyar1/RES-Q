# RESQ message database, version 1

The app owns `resq.db`. Store only metadata from valid local deliveries.
The physical test currently admits compact SOS only. The repository also
understands the codec's location and resolution frames for future transports.

| Column | SQLite type | Required constraint and meaning |
| --- | --- | --- |
| message_id | INTEGER | Signed 32-bit PacketCodec Int, including zero |
| message_type | INTEGER | SOS 1, SOS_LOC 2 or RESOLVED 3 |
| hop_count | INTEGER | Incoming unsigned byte, 0–255, before relay increment |
| received_at_ms | INTEGER | Non-negative Unix epoch milliseconds at reception |
| is_resolution | INTEGER | 1 for RESOLVED and 0 for both SOS variants |

All columns are NOT NULL. The composite primary key (message_id, is_resolution)
also indexes ID lookups. First successful insert wins, even if a later copy
has a different hop or type. Resolution can arrive first, so no foreign key
requires a prior alert. The history index orders by received_at_ms descending,
then message_id and is_resolution ascending to stabilise ties.

```plantuml
@startuml
entity messages {
  * message_id : INTEGER <<PK>>
  * is_resolution : INTEGER <<PK>>
  --
  * message_type : INTEGER
  * hop_count : INTEGER
  * received_at_ms : INTEGER
}
@enduml
```

Keep the monotonic seen cache separate from wall-clock storage. A restart
can permit another local notification, but the database still prevents a
second row. An ID collision can hide a distinct alert. No automatic expiry
is applied yet. Wall-clock changes can affect history order.

Future versions can add paginated history, a child relay_events table keyed
to both primary key columns and a retention job respecting RelayConfig's
resolution lifetime. Add explicit incremental migrations with data-preservation
tests before raising the version. Never drop existing history on upgrade.
