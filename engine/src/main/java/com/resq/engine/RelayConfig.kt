package com.resq.engine

/**
 * Relay settings. All values are initial values to be tuned by experiment
 * (TRD section 22.2). They are not claims about what works.
 */
data class RelayConfig(
    val hopLimit: Int = 5,
    val relayWindowMs: Long = 5_000,        // one advertising slice per message per rotation
    val refreshPeriodMs: Long = 120_000,    // intended time between two slices of one message
    val repeatIntervalMs: Long = 5_000,     // maximum gap between own-SOS slices
    val maxActiveAgeMinutes: Int = 360,     // 6 h
    val activeSetCap: Int = 20,
    val seenCacheSize: Int = 500,
    val seenCacheTtlMs: Long = 600_000,     // 10 min
    val resolvedAdvertRetentionMinutes: Int = 60,
    val resolvedRecordRetentionMinutes: Int = 720, // 12 h, at least the maximum active age
    val rawBucketCapacity: Int = 50,
    val rawRefillPerSecond: Int = 20,
    val newIdBucketCapacity: Int = 20,
    val newIdRefillPerSecond: Int = 2,
) {
    /** How many live messages one rotation can serve within the refresh period (TRD 13.3). */
    fun maxLiveForRefresh(): Int = (refreshPeriodMs / relayWindowMs).toInt()
}
