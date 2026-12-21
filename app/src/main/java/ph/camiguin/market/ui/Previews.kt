package ph.camiguin.market.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ph.camiguin.market.data.Chat
import ph.camiguin.market.data.Listing
import ph.camiguin.market.ui.chat.ChatListContent
import ph.camiguin.market.ui.components.DropdownField
import ph.camiguin.market.ui.components.EmptyBox
import ph.camiguin.market.ui.components.ListingCard
import ph.camiguin.market.ui.components.LoadingBox
import ph.camiguin.market.ui.components.LoadingButton
import ph.camiguin.market.ui.home.HomeContent
import ph.camiguin.market.ui.home.ListingForm
import ph.camiguin.market.ui.theme.CamiguinMarketTheme

// Every preview below has three device versions:
// small phone 360x640, large phone 412x915, and tablet 800x1280.

private val sampleListings = listOf(
    Listing(
        id = "1",
        sellerId = "s1",
        sellerName = "Nena",
        title = "Lanzones — bag-o nga gikan sa tanom",
        description = "Tam-is ug dagko nga lanzones.",
        price = 120.0,
        category = "Prutas",
        municipality = "Mambajao",
        createdAt = 1L
    ),
    Listing(
        id = "2",
        sellerId = "s2",
        sellerName = "Toto",
        title = "Bag-ong dakop nga isda",
        description = "Gikan sa buntag nga dakop.",
        price = 250.0,
        category = "Isda",
        municipality = "Catarman",
        createdAt = 2L
    ),
    Listing(
        id = "3",
        sellerId = "s3",
        sellerName = "Lita",
        title = "Pastel sa Camiguin (6 ka piraso)",
        description = "Init pa ug lami.",
        price = 90.0,
        category = "Pagkaon",
        municipality = "Sagay",
        createdAt = 3L
    )
)

private val sampleChats = listOf(
    Chat(
        id = "1_b",
        buyerId = "b",
        sellerId = "s1",
        listingId = "1",
        listingTitle = "Lanzones — bag-o nga gikan sa tanom",
        lastMessage = "Naa pa'y stock?",
        lastMessageAt = 2L,
        participants = listOf("b", "s1")
    ),
    Chat(
        id = "2_b",
        buyerId = "b",
        sellerId = "s2",
        listingId = "2",
        listingTitle = "Bag-ong dakop nga isda",
        lastMessage = "Naa pa.",
        lastMessageAt = 1L,
        participants = listOf("b", "s2")
    )
)

private val sampleOtherNames = mapOf("s1" to "Nena", "s2" to "Toto")

// ---------- Listings sample ----------

@Composable
private fun ListingsPreviewContent() {
    CamiguinMarketTheme {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sampleListings.forEach { listing ->
                    ListingCard(listing = listing) { }
                }
                DropdownField(
                    label = "Lungsod",
                    options = listOf("Mambajao", "Catarman", "Sagay"),
                    selected = "Mambajao",
                    onSelect = { }
                )
            }
        }
    }
}

@Preview(name = "Listings - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Listings - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Listings - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun ListingsPreview() {
    ListingsPreviewContent()
}

// ---------- Loading states ----------

@Composable
private fun LoadingMessagePreviewContent(message: String) {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            LoadingBox(message)
        }
    }
}

@Preview(name = "Loading listings - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Loading listings - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Loading listings - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun LoadingPreview() {
    LoadingMessagePreviewContent("Nag-load ang mga baligya...")
}

@Preview(name = "Loading listing detail - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Loading listing detail - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Loading listing detail - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun LoadingDetailPreview() {
    LoadingMessagePreviewContent("Nag-load ang baligya...")
}

@Preview(name = "Loading profile - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Loading profile - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Loading profile - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun LoadingProfilePreview() {
    LoadingMessagePreviewContent("Nag-load ang profile...")
}

@Preview(name = "Loading chat room - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Loading chat room - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Loading chat room - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun LoadingChatRoomPreview() {
    LoadingMessagePreviewContent("Nag-load ang mensahe...")
}

@Composable
private fun ChatListLoadingPreviewContent() {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            ChatListContent(
                chats = sampleChats,
                otherNames = sampleOtherNames,
                loading = true,
                error = null,
                uid = "b",
                onChatClick = {},
                onRetry = {}
            )
        }
    }
}

@Preview(name = "Chat list loading - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Chat list loading - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Chat list loading - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun ChatListLoadingPreview() {
    ChatListLoadingPreviewContent()
}

@Composable
private fun ChatListPreviewContent() {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            ChatListContent(
                chats = sampleChats,
                otherNames = sampleOtherNames,
                loading = false,
                error = null,
                uid = "b",
                onChatClick = {},
                onRetry = {}
            )
        }
    }
}

@Preview(name = "Chat list - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Chat list - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Chat list - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun ChatListPreview() {
    ChatListPreviewContent()
}

// ---------- Empty states ----------

@Composable
private fun EmptyPreviewContent() {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            EmptyBox(
                title = "Wala pa'y baligya karon.",
                hint = "Mag-post ka og una nga baligya.",
                icon = Icons.Default.ShoppingCart,
                actionLabel = "Mag-post",
                onAction = {}
            )
        }
    }
}

@Preview(name = "Empty - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Empty - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Empty - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun EmptyPreview() {
    EmptyPreviewContent()
}

@Composable
private fun EmptyChatPreviewContent() {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            EmptyBox(
                title = "Wala pa'y mensahe.",
                hint = "Sugdi ang istorya gikan sa usa ka baligya.",
                icon = Icons.Default.Email
            )
        }
    }
}

@Preview(name = "Empty chat - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Empty chat - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Empty chat - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun EmptyChatPreview() {
    EmptyChatPreviewContent()
}

// ---------- Loading buttons ----------

@Composable
private fun LoadingButtonsPreviewContent() {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LoadingButton(
                    text = "I-post ang Baligya",
                    loadingText = "Nag-upload...",
                    loading = true,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
                LoadingButton(
                    text = "I-save",
                    loading = true,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
                LoadingButton(
                    text = "Sulod",
                    loading = true,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview(name = "Loading buttons - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Loading buttons - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Loading buttons - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun LoadingButtonsPreview() {
    LoadingButtonsPreviewContent()
}

// ---------- Real Home screen states ----------

@Composable
private fun HomePreviewContent(listings: List<Listing>, loading: Boolean, error: String?) {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            HomeContent(
                listings = listings,
                loading = loading,
                error = error,
                onRefresh = {},
                onListingClick = {},
                onCreate = {}
            )
        }
    }
}

@Preview(name = "Home loading - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Home loading - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Home loading - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun HomeLoadingPreview() {
    HomePreviewContent(listings = emptyList(), loading = true, error = null)
}

@Preview(name = "Home empty - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Home empty - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Home empty - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    HomePreviewContent(listings = emptyList(), loading = false, error = null)
}

@Preview(name = "Home listings - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Home listings - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Home listings - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun HomeListingsPreview() {
    HomePreviewContent(listings = sampleListings, loading = false, error = null)
}

@Preview(name = "Home error - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Home error - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Home error - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun HomeErrorPreview() {
    HomePreviewContent(
        listings = emptyList(),
        loading = false,
        error = "Wala ma-load ang mga baligya. Susiha ang internet."
    )
}

// ---------- Real listing form (saving state) ----------

@Composable
private fun ListingFormSavingPreviewContent() {
    CamiguinMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(16.dp)) {
                ListingForm(
                    title = "Lanzones — bag-o nga gikan sa tanom",
                    onTitleChange = {},
                    description = "Tam-is ug dagko nga lanzones.",
                    onDescriptionChange = {},
                    price = "120",
                    onPriceChange = {},
                    category = "Prutas",
                    onCategoryChange = {},
                    municipality = "Mambajao",
                    onMunicipalityChange = {},
                    photoModel = null,
                    onPhotoPicked = {},
                    saving = true,
                    error = null,
                    submitLabel = "I-post ang Baligya",
                    savingLabel = "Nag-upload...",
                    onSubmit = {}
                )
            }
        }
    }
}

@Preview(name = "Listing form saving - Phone small 360x640", device = "spec:width=360dp,height=640dp", showBackground = true)
@Preview(name = "Listing form saving - Phone large 412x915", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Listing form saving - Tablet 800x1280", device = "spec:width=800dp,height=1280dp", showBackground = true)
@Composable
private fun ListingFormSavingPreview() {
    ListingFormSavingPreviewContent()
}
