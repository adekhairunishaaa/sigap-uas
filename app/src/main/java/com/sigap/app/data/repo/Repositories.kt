package com.sigap.app.data.repo

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.sigap.app.data.model.Contact
import com.sigap.app.data.model.Quake
import com.sigap.app.data.model.SupplyItem
import com.sigap.app.data.remote.BmkgApi
import com.sigap.app.data.remote.Network
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Struktur Firestore: users/{uid}/supplies/{id} dan users/{uid}/contacts/{id}. */
object FirestorePaths {
    fun userDoc(uid: String): DocumentReference =
        FirebaseFirestore.getInstance().collection("users").document(uid)
}

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()

    suspend fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun register(name: String, email: String, password: String) {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val req = UserProfileChangeRequest.Builder().setDisplayName(name).build()
        result.user?.updateProfile(req)?.await()
    }

    suspend fun resetPassword(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun logout() = auth.signOut()
}

class SupplyRepository(uid: String) {
    private val col = FirestorePaths.userDoc(uid).collection("supplies")

    /** Stream realtime; tetap berfungsi offline berkat cache Firestore. */
    fun observe(): Flow<List<SupplyItem>> = callbackFlow {
        val reg = col.orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                if (snap != null) {
                    trySend(snap.documents.mapNotNull { d ->
                        d.toObject(SupplyItem::class.java)?.copy(id = d.id)
                    })
                }
            }
        awaitClose { reg.remove() }
    }

    // Tidak di-await: saat offline Task Firestore baru selesai ketika online lagi.
    // Data langsung masuk cache lokal sehingga UI tetap responsif.
    fun save(item: SupplyItem): Task<Void> =
        if (item.id.isEmpty())
            col.document().set(item.copy(createdAt = System.currentTimeMillis()).toMap())
        else
            col.document(item.id).set(item.toMap())

    fun delete(id: String): Task<Void> = col.document(id).delete()
}

class ContactRepository(uid: String) {
    private val col = FirestorePaths.userDoc(uid).collection("contacts")

    fun observe(): Flow<List<Contact>> = callbackFlow {
        val reg = col.orderBy("name").addSnapshotListener { snap, e ->
            if (e != null) { close(e); return@addSnapshotListener }
            if (snap != null) {
                trySend(snap.documents.mapNotNull { d ->
                    d.toObject(Contact::class.java)?.copy(id = d.id)
                })
            }
        }
        awaitClose { reg.remove() }
    }

    fun save(c: Contact): Task<Void> =
        if (c.id.isEmpty()) col.document().set(c.toMap()) else col.document(c.id).set(c.toMap())

    fun delete(id: String): Task<Void> = col.document(id).delete()
}

class QuakeRepository(private val api: BmkgApi = Network.bmkg) {
    suspend fun felt(): List<Quake> = api.felt().info?.gempa.orEmpty()
    suspend fun recent(): List<Quake> = api.recent().info?.gempa.orEmpty()
}
