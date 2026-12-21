package ph.camiguin.market.data

import android.content.Context
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun register(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    fun logout() {
        // Remove this phone's push token, so the next user on this phone does not get the old user's messages.
        val uid = auth.currentUser?.uid
        if (uid != null) {
            FirebaseFirestore.getInstance().collection("users").document(uid)
                .update("fcmToken", FieldValue.delete())
        }
        auth.signOut()
    }
}

class UserRepository {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    fun profileFlow(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            trySend(snap?.takeIf { it.exists() }?.toObject(UserProfile::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun getProfile(uid: String): UserProfile? =
        db.collection("users").document(uid).get().await()
            .takeIf { it.exists() }?.toObject(UserProfile::class.java)

    suspend fun saveProfile(uid: String, profile: UserProfile, photoUri: Uri?, context: Context) {
        var url = profile.photoUrl
        if (photoUri != null) {
            val bytes = ImageUtil.compress(context, photoUri)
            val folder = storage.reference.child("users/$uid")
            // A new file name every time, so the phone and Coil do not show the old cached picture.
            val ref = folder.child("profile_${System.currentTimeMillis()}.jpg")
            ref.putBytes(bytes).await()
            url = ref.downloadUrl.await().toString()
            // Delete the old profile picture. Best effort only.
            runCatching {
                folder.listAll().await().items
                    .filter { it.name != ref.name }
                    .forEach { it.delete().await() }
            }
        }
        // Merge, so the push token and other fields on the user document stay as they are.
        val data = mutableMapOf<String, Any>(
            "name" to profile.name,
            "phone" to profile.phone,
            "municipality" to profile.municipality
        )
        if (profile.createdAt > 0L) data["createdAt"] = profile.createdAt
        if (url != null) data["photoUrl"] = url
        db.collection("users").document(uid).set(data, SetOptions.merge()).await()
    }

    /** Save that this user accepted the Terms of Use. */
    suspend fun acceptTerms(uid: String) {
        db.collection("users").document(uid)
            .update("termsAcceptedAt", System.currentTimeMillis()).await()
    }
}

class ListingRepository {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val listings = db.collection("listings")

    suspend fun getListings(): List<Listing> =
        listings.orderBy("createdAt", Query.Direction.DESCENDING).get().await()
            .toObjects(Listing::class.java)

    suspend fun getSellerListings(sellerId: String): List<Listing> =
        listings.whereEqualTo("sellerId", sellerId).get().await()
            .toObjects(Listing::class.java)
            .sortedByDescending { it.createdAt }

    suspend fun getListing(id: String): Listing? =
        listings.document(id).get().await()
            .takeIf { it.exists() }?.toObject(Listing::class.java)

    suspend fun createListing(
        sellerId: String,
        sellerName: String,
        title: String,
        description: String,
        price: Double,
        category: String,
        municipality: String,
        photoUri: Uri?,
        context: Context
    ): String {
        val doc = listings.document()
        var imageUrl: String? = null
        if (photoUri != null) {
            val bytes = ImageUtil.compress(context, photoUri)
            val ref = storage.reference.child("listings/$sellerId/${doc.id}/photo.jpg")
            ref.putBytes(bytes).await()
            imageUrl = ref.downloadUrl.await().toString()
        }
        val listing = Listing(
            id = doc.id,
            sellerId = sellerId,
            sellerName = sellerName,
            title = title.trim(),
            description = description.trim(),
            price = price,
            category = category,
            municipality = municipality,
            imageUrl = imageUrl,
            createdAt = System.currentTimeMillis()
        )
        doc.set(listing).await()
        return doc.id
    }

    /** Change a listing that the seller owns. A new photo replaces the old one. */
    suspend fun updateListing(
        listingId: String,
        sellerId: String,
        title: String,
        description: String,
        price: Double,
        category: String,
        municipality: String,
        photoUri: Uri?,
        context: Context
    ) {
        var imageUrl: String? = null
        if (photoUri != null) {
            val bytes = ImageUtil.compress(context, photoUri)
            val folder = storage.reference.child("listings/$sellerId/$listingId")
            val ref = folder.child("photo_${System.currentTimeMillis()}.jpg")
            ref.putBytes(bytes).await()
            imageUrl = ref.downloadUrl.await().toString()
            // Delete the old photo. Best effort only.
            runCatching {
                folder.listAll().await().items
                    .filter { it.name != ref.name }
                    .forEach { it.delete().await() }
            }
        }
        val updates = mutableMapOf<String, Any>(
            "title" to title.trim(),
            "description" to description.trim(),
            "price" to price,
            "category" to category,
            "municipality" to municipality
        )
        if (imageUrl != null) updates["imageUrl"] = imageUrl
        listings.document(listingId).update(updates).await()
    }

    /** Delete a listing that the seller owns, together with its photo. */
    suspend fun deleteListing(listingId: String, sellerId: String) {
        runCatching {
            storage.reference.child("listings/$sellerId/$listingId").listAll().await().items
                .forEach { it.delete().await() }
        }
        listings.document(listingId).delete().await()
    }
}

class ChatRepository {
    private val db = FirebaseFirestore.getInstance()
    private val chats = db.collection("chats")

    fun chatId(listingId: String, buyerId: String): String = "${listingId}_${buyerId}"

    suspend fun ensureChat(listing: Listing, buyerId: String): String {
        val id = chatId(listing.id, buyerId)
        val ref = chats.document(id)
        if (!ref.get().await().exists()) {
            val chat = Chat(
                id = id,
                buyerId = buyerId,
                sellerId = listing.sellerId,
                listingId = listing.id,
                listingTitle = listing.title,
                lastMessage = "",
                lastMessageAt = System.currentTimeMillis(),
                participants = listOf(buyerId, listing.sellerId)
            )
            ref.set(chat).await()
        }
        return id
    }

    suspend fun getChat(chatId: String): Chat? =
        chats.document(chatId).get().await()
            .takeIf { it.exists() }?.toObject(Chat::class.java)

    fun chatsFlow(uid: String): Flow<List<Chat>> = callbackFlow {
        val reg = chats.whereArrayContains("participants", uid).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.toObjects(Chat::class.java)?.sortedByDescending { it.lastMessageAt } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun messagesFlow(chatId: String): Flow<List<Message>> = callbackFlow {
        val reg = chats.document(chatId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                trySend(snap?.toObjects(Message::class.java) ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendMessage(chatId: String, senderId: String, text: String) {
        val msgRef = chats.document(chatId).collection("messages").document()
        val now = System.currentTimeMillis()
        val message = Message(id = msgRef.id, senderId = senderId, text = text.trim(), createdAt = now)
        msgRef.set(message).await()
        chats.document(chatId).update(
            mapOf("lastMessage" to message.text, "lastMessageAt" to now)
        ).await()
    }
}

class BlockRepository {
    private val db = FirebaseFirestore.getInstance()

    private fun blocksOf(uid: String) = db.collection("users").document(uid).collection("blocks")

    /** IDs of the users that this user blocked. */
    fun blockedIdsFlow(uid: String): Flow<Set<String>> = callbackFlow {
        val reg = blocksOf(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            trySend(snap?.documents?.map { it.id }?.toSet() ?: emptySet())
        }
        awaitClose { reg.remove() }
    }

    suspend fun block(uid: String, targetId: String) {
        blocksOf(uid).document(targetId).set(
            mapOf("blockedId" to targetId, "createdAt" to System.currentTimeMillis())
        ).await()
    }

    suspend fun unblock(uid: String, targetId: String) {
        blocksOf(uid).document(targetId).delete().await()
    }
}

class ReportRepository {
    private val db = FirebaseFirestore.getInstance()

    /** Send a report to the reports collection. Only the Firebase console can read reports. */
    suspend fun send(targetType: String, targetId: String, targetOwnerId: String, reason: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        db.collection("reports").document().set(
            mapOf(
                "reporterId" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "targetOwnerId" to targetOwnerId,
                "reason" to reason,
                "createdAt" to System.currentTimeMillis()
            )
        ).await()
    }
}

class AccountRepository {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val auth = FirebaseAuth.getInstance()

    /**
     * Delete the user's data, then the login account.
     * Order matters: data is deleted first while the user is still signed in.
     * If Firebase asks for a recent login, the login account stays and the user must log in again and retry.
     */
    suspend fun deleteAccount(uid: String) {
        // 1. Listings and their photos.
        val listings = db.collection("listings").whereEqualTo("sellerId", uid).get().await().documents
        for (doc in listings) {
            runCatching {
                storage.reference.child("listings/$uid/${doc.id}").listAll().await().items
                    .forEach { it.delete().await() }
            }
            doc.reference.delete().await()
        }

        // 2. Chats and their messages.
        val chats = db.collection("chats").whereArrayContains("participants", uid).get().await().documents
        for (chat in chats) {
            val messages = chat.reference.collection("messages").get().await().documents
            for (m in messages) m.reference.delete().await()
            chat.reference.delete().await()
        }

        // 3. Profile photo.
        runCatching {
            storage.reference.child("users/$uid").listAll().await().items
                .forEach { it.delete().await() }
        }

        // 3b. Block list of this user (a subcollection is not deleted with the profile document).
        val blocks = db.collection("users").document(uid).collection("blocks").get().await().documents
        for (b in blocks) b.reference.delete().await()

        // 4. Profile document.
        db.collection("users").document(uid).delete().await()

        // 5. Login account.
        auth.currentUser?.delete()?.await()
    }
}

class PushRepository {
    private val db = FirebaseFirestore.getInstance()
    private val messaging = FirebaseMessaging.getInstance()

    /** Save this phone's push token on the user document, so chat notifications reach this phone. */
    fun syncToken() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        runCatching {
            messaging.token.addOnSuccessListener { token -> saveToken(uid, token) }
        }
    }

    fun saveToken(uid: String, token: String) {
        db.collection("users").document(uid)
            .update("fcmToken", token)
            .addOnFailureListener {
                // The profile is not created yet. syncToken() runs again after profile setup.
            }
    }
}

object Repos {
    val auth = AuthRepository()
    val users = UserRepository()
    val listings = ListingRepository()
    val chats = ChatRepository()
    val account = AccountRepository()
    val push = PushRepository()
    val blocks = BlockRepository()
    val reports = ReportRepository()
}
