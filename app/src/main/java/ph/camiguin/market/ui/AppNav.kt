package ph.camiguin.market.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import ph.camiguin.market.data.NotificationSettings
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.chat.ChatListScreen
import ph.camiguin.market.ui.chat.ChatRoomScreen
import ph.camiguin.market.ui.home.CreateListingScreen
import ph.camiguin.market.ui.home.EditListingScreen
import ph.camiguin.market.ui.home.HomeScreen
import ph.camiguin.market.ui.home.ListingDetailScreen
import ph.camiguin.market.ui.profile.ProfileEditScreen
import ph.camiguin.market.ui.profile.SellerProfileScreen
import ph.camiguin.market.ui.search.SearchScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Mga Baligya", Icons.Default.Home),
    Tab("search", "Pangitaa", Icons.Default.Search),
    Tab("chat", "Mensahe", Icons.Default.Email),
    Tab("profile", "Ako", Icons.Default.Person)
)

@Composable
fun MainApp() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val myUid = Repos.auth.currentUser?.uid ?: ""
    val showBottomBar = tabs.any { it.route == route }

    // Save this phone's push token and ask for notification permission on Android 13+.
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (NotificationSettings.isEnabled(context)) {
            Repos.push.syncToken()
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") {
                HomeScreen(
                    onListingClick = { nav.navigate("product/$it") },
                    onCreate = { nav.navigate("create") }
                )
            }
            composable("search") {
                SearchScreen(onListingClick = { nav.navigate("product/$it") })
            }
            composable("chat") {
                ChatListScreen(onChatClick = { nav.navigate("chatroom/$it") })
            }
            composable("profile") {
                SellerProfileScreen(
                    sellerId = myUid,
                    onListingClick = { nav.navigate("product/$it") },
                    onEditProfile = { nav.navigate("profile-edit") }
                )
            }
            composable("create") {
                CreateListingScreen(
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() }
                )
            }
            composable(
                route = "edit/{listingId}",
                arguments = listOf(navArgument("listingId") { type = NavType.StringType })
            ) { back ->
                val id = back.arguments?.getString("listingId").orEmpty()
                EditListingScreen(
                    listingId = id,
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() }
                )
            }
            composable("profile-edit") {
                ProfileEditScreen(onBack = { nav.popBackStack() })
            }
            composable(
                route = "product/{listingId}",
                arguments = listOf(navArgument("listingId") { type = NavType.StringType }),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "camiguinmarket://product/{listingId}" }
                )
            ) { back ->
                val id = back.arguments?.getString("listingId").orEmpty()
                ListingDetailScreen(
                    listingId = id,
                    onBack = { nav.popBackStack() },
                    onSellerClick = { nav.navigate("seller/$it") },
                    onChatOpened = { nav.navigate("chatroom/$it") },
                    onEdit = { nav.navigate("edit/$it") }
                )
            }
            composable(
                route = "seller/{sellerId}",
                arguments = listOf(navArgument("sellerId") { type = NavType.StringType })
            ) { back ->
                val id = back.arguments?.getString("sellerId").orEmpty()
                SellerProfileScreen(
                    sellerId = id,
                    onListingClick = { nav.navigate("product/$it") },
                    onEditProfile = { nav.navigate("profile-edit") },
                    onBack = { nav.popBackStack() }
                )
            }
            composable(
                route = "chatroom/{chatId}",
                arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "camiguinmarket://chat/{chatId}" }
                )
            ) { back ->
                val id = back.arguments?.getString("chatId").orEmpty()
                ChatRoomScreen(
                    chatId = id,
                    onBack = { nav.popBackStack() }
                )
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
