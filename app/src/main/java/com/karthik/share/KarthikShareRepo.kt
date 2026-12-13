package com.karthik.share

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class KarthikLiveLocation(
    val lat: Double,
    val lng: Double,
    val accuracyM: Float,
    val updatedAt: Long,
    val name: String,
    val sharing: Boolean
) {
    val isFresh: Boolean
        get() = sharing && (System.currentTimeMillis() - updatedAt) < KarthikShareConstants.STALE_AFTER_MS
}

/**
 * The only piece this app needs that isn't "just the two phones": a place for one phone's
 * current location to sit so the other phone can read it by code. Firestore (Firebase's free
 * tier) plays that role; nothing else about the app is server-side. One document per code,
 * at shares/{code}, holding only that code holder's own latest point and name.
 */
object KarthikShareRepo {
    private val db get() = FirebaseFirestore.getInstance()

    suspend fun publish(code: String, name: String, lat: Double, lng: Double, accuracy: Float, sharing: Boolean) {
        val data = mapOf(
            "lat" to lat,
            "lng" to lng,
            "accuracy" to accuracy,
            "updatedAt" to System.currentTimeMillis(),
            "name" to name,
            "sharing" to sharing
        )
        db.collection("shares").document(code).set(data, SetOptions.merge()).await()
    }

    /** Marks this code as no longer sharing, immediately, rather than waiting for staleness. */
    suspend fun markStopped(code: String) {
        db.collection("shares").document(code)
            .set(mapOf("sharing" to false), SetOptions.merge()).await()
    }

    fun observe(code: String): Flow<KarthikLiveLocation?> = callbackFlow {
        val reg: ListenerRegistration = db.collection("shares").document(code)
            .addSnapshotListener { snap, _ -> trySend(parse(snap)) }
        awaitClose { reg.remove() }
    }

    private fun parse(snap: DocumentSnapshot?): KarthikLiveLocation? {
        if (snap == null || !snap.exists()) return null
        val lat = snap.getDouble("lat") ?: return null
        val lng = snap.getDouble("lng") ?: return null
        val acc = (snap.getDouble("accuracy") ?: 0.0).toFloat()
        val at = snap.getLong("updatedAt") ?: 0L
        val name = snap.getString("name") ?: ""
        val sharing = snap.getBoolean("sharing") ?: false
        return KarthikLiveLocation(lat, lng, acc, at, name, sharing)
    }
}
