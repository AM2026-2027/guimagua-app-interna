package pt.guimagua.interna.data.firestore

import com.google.firebase.Timestamp
import java.time.Instant

// Conversão manual (sem Timestamp.toInstant()) para funcionar no minSdk 24 com desugaring.
internal fun Timestamp.toInstantCompat(): Instant = Instant.ofEpochSecond(seconds, nanoseconds.toLong())

internal fun Instant.toTimestamp(): Timestamp = Timestamp(epochSecond, nano)
