package ph.camiguin.market.data

val MUNICIPALITIES = listOf("Mambajao", "Catarman", "Sagay", "Guinsiliban", "Mahinog")

val CATEGORIES = listOf("Isda", "Pagkaon", "Prutas", "Gulay", "Handicraft", "Souvenirs", "Ubang Pa")

// Reasons shown in the report dialog (listings and users).
val REPORT_REASONS = listOf("Spam", "Panglimbong", "Pinagbawal nga produkto", "Wala sa lugar", "Ubang rason")

data class UserProfile(
    val name: String = "",
    val phone: String = "",
    val municipality: String = "",
    val photoUrl: String? = null,
    val createdAt: Long = 0L,
    // Time the user accepted the Terms of Use. 0 means not accepted yet.
    val termsAcceptedAt: Long = 0L
)

data class Listing(
    val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val title: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val municipality: String = "",
    val imageUrl: String? = null,
    val createdAt: Long = 0L
)

data class Chat(
    val id: String = "",
    val buyerId: String = "",
    val sellerId: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val lastMessage: String = "",
    val lastMessageAt: Long = 0L,
    val participants: List<String> = emptyList()
)

data class Message(
    val id: String = "",
    val senderId: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)

fun formatPeso(price: Double): String =
    if (price % 1.0 == 0.0) "₱${price.toLong()}" else "₱%.2f".format(price)
