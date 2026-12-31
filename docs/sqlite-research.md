# SQLite for RESQ

SQLite is an embedded relational database. It runs on the phone and stores
structured records in a local file. A receiver can save evidence of an alert
without a server, mobile data or continued contact with the sender. A committed
row survives process termination and a normal restart. Clearing app data or
uninstalling can remove it. Local persistence gives no delivery guarantee.

## Lifecycle and integrity

Android's [SQLiteOpenHelper](https://developer.android.com/reference/android/database/sqlite/SQLiteOpenHelper)
opens the file lazily. The first writable open creates the schema with
`onCreate`. Later opens compare versions and call `onUpgrade` when needed.
Use application context, perform I/O on a worker thread and close cursors and
statements promptly. Close the helper when its owner finishes using it.

A primary key identifies a row. Unique constraints reject repeated combinations
of values. RESQ combines the signed message ID with a resolution flag because
closing an alert must remain possible after the original SOS arrives. Two
simultaneous writers cannot both create that same identity. Ignoring a duplicate
preserves the original timestamp. Replacing the row would lose that evidence.

A transaction commits related changes together or rolls them back together.
A single insert is atomic. Future multi-table writes should use a transaction
and mark it successful only after all writes succeed. Bind input values to
parameters rather than interpolating received data into SQL. See the
[database API](https://developer.android.com/reference/android/database/sqlite/SQLiteDatabase).

## SQLite and Room

Android's [SQLite guide](https://developer.android.com/training/data-storage/sqlite)
recommends [Room](https://developer.android.com/training/data-storage/room)
for its compile-time SQL checks and reduced mapping boilerplate. Room also
uses SQLite. RESQ uses the native helper for this small schema to keep the
SQL explicit and avoid adding dependencies. The cost is manual cursor mapping,
schema upgrades and testing of constraints on Android.
