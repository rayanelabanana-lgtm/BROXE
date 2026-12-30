package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AccessCodeType
import com.example.data.BroxeRepository
import com.example.data.OrderStatus
import com.example.data.ProductItem
import com.example.data.UiState
import com.example.data.safeOrderStatus
import com.example.ui.BroxeViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutGoogle
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.CourierSpaceScreen
import com.example.ui.screens.CreatorStudioScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailSheet
import com.example.ui.theme.BroxeTheme
import com.example.ui.theme.BroxeVermilion
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class BroxeTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Accueil", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    CART("Panier", Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
    DELIVERY("Livraison", Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
    ACCOUNT("Compte", Icons.Rounded.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BroxeTheme {
                BroxeAppRoot()
            }
        }
    }
}

@Composable
private fun BroxeAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingAccessType by remember { mutableStateOf(AccessCodeType.CLIENT) }
    var pendingAccessCode by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { roleType, code ->
                pendingAccessType = roleType
                pendingAccessCode = code
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            BroxeAuthenticatedShell(
                user = user,
                pendingAccessType = pendingAccessType,
                pendingAccessCode = pendingAccessCode,
                onPendingAccessConsumed = {
                    pendingAccessType = AccessCodeType.CLIENT
                    pendingAccessCode = ""
                }
            )
        }
    }
}

@Composable
private fun BroxeAuthenticatedShell(
    user: FirebaseUser,
    pendingAccessType: AccessCodeType,
    pendingAccessCode: String,
    onPendingAccessConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BroxeViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BroxeViewModel(
                    repository = BroxeRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email,
                    userDisplayName = user.displayName,
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val canManageCatalog by viewModel.canManageCatalog.collectAsStateWithLifecycle()
    val canAccessCourierSpace by viewModel.canAccessCourierSpace.collectAsStateWithLifecycle()
    val accessCodes by viewModel.accessCodes.collectAsStateWithLifecycle()
    val authorizedEditors by viewModel.authorizedEditors.collectAsStateWithLifecycle()
    val authorizedCouriers by viewModel.authorizedCouriers.collectAsStateWithLifecycle()

    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val cartWithProducts by viewModel.cartWithProducts.collectAsStateWithLifecycle()
    val cartBadgeCount by viewModel.cartBadgeCount.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val activeOrder by viewModel.activeOrder.collectAsStateWithLifecycle()
    val messages by viewModel.messagesState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val activeDeliveriesCount = remember(ordersState) {
        val list = (ordersState as? UiState.Success)?.data ?: emptyList()
        list.count { safeOrderStatus(it.status) != OrderStatus.DELIVERED }
    }

    var currentTab by remember { mutableStateOf(BroxeTab.HOME) }
    var showCreatorStudio by remember { mutableStateOf(false) }
    var showCourierSpace by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<ProductItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Auto-redeem secret access code entered during Login
    LaunchedEffect(user.uid, pendingAccessType, pendingAccessCode) {
        if (pendingAccessType != AccessCodeType.CLIENT && pendingAccessCode.isNotBlank()) {
            val typeToRedeem = pendingAccessType
            val codeToRedeem = pendingAccessCode
            onPendingAccessConsumed()
            viewModel.redeemAccessCode(typeToRedeem, codeToRedeem) {
                when (typeToRedeem) {
                    AccessCodeType.COURIER -> {
                        showCreatorStudio = false
                        showCourierSpace = true
                    }
                    AccessCodeType.EDITOR -> {
                        showCourierSpace = false
                        showCreatorStudio = true
                    }
                    AccessCodeType.CLIENT -> Unit
                }
            }
        }
    }

    if (showCourierSpace && canAccessCourierSpace) {
        Box(modifier = Modifier.fillMaxSize()) {
            CourierSpaceScreen(
                ordersState = ordersState,
                activeOrder = activeOrder,
                messages = messages,
                onBack = { showCourierSpace = false },
                onSelectOrder = viewModel::selectOrder,
                onClaimOrder = viewModel::claimOrder,
                onUpdateOrderStatus = viewModel::updateOrderStatus,
                onUpdateCourierProgress = viewModel::updateCourierProgress,
                onShareCourierGps = viewModel::shareCourierGps,
                onSendCourierMessage = { text -> viewModel.sendMessage(text, asCourier = true) },
                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 12.dp)
            )
        }
        return
    }

    if (showCreatorStudio && canManageCatalog) {
        CreatorStudioScreen(
            productsState = productsState,
            ordersState = ordersState,
            isOwnerCreator = viewModel.isOwnerCreator,
            accessCodes = accessCodes,
            authorizedEditors = authorizedEditors,
            authorizedCouriers = authorizedCouriers,
            isSubmitting = isSubmitting,
            snackbarHostState = snackbarHostState,
            onBack = { showCreatorStudio = false },
            onSaveProduct = { product, onDone -> viewModel.saveProduct(product, onDone) },
            onAdjustStock = { product, delta -> viewModel.adjustStock(product, delta) },
            onToggleNewDrop = { product -> viewModel.toggleNewDrop(product) },
            onDeleteProduct = { product -> viewModel.deleteProduct(product) },
            onSaveAccessCodes = viewModel::saveAccessCodes,
            onRevokeEditor = viewModel::revokeEditor,
            onRevokeCourier = viewModel::revokeCourier,
            onOpenCourierSpace = if (canAccessCourierSpace) {
                {
                    showCreatorStudio = false
                    showCourierSpace = true
                }
            } else null,
            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        BroxeTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = when (tab) {
                                BroxeTab.CART -> cartBadgeCount
                                BroxeTab.DELIVERY -> activeDeliveriesCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(containerColor = BroxeVermilion, contentColor = Color.White) {
                                                    Text("$badgeCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        BroxeTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = when (tab) {
                                BroxeTab.CART -> cartBadgeCount
                                BroxeTab.DELIVERY -> activeDeliveriesCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(containerColor = BroxeVermilion, contentColor = Color.White) {
                                                    Text("$badgeCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                when (currentTab) {
                    BroxeTab.HOME -> HomeScreen(
                        productsState = productsState,
                        filteredProducts = filteredProducts,
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        cartCount = cartBadgeCount,
                        isCreator = canManageCatalog,
                        onCategorySelected = viewModel::selectCategory,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onProductClick = { selectedProduct = it },
                        onCartClick = { currentTab = BroxeTab.CART },
                        onOpenCreatorStudio = { if (canManageCatalog) showCreatorStudio = true },
                        modifier = Modifier.weight(1f)
                    )

                    BroxeTab.CART -> CartCheckoutScreen(
                        cartItems = cartWithProducts,
                        defaultPhone = userProfile?.phone ?: "",
                        isSubmitting = isSubmitting,
                        onUpdateQty = viewModel::updateCartQty,
                        onRemoveItem = viewModel::removeCartItem,
                        onConfirmOrder = { addr, land, phone, method, cashNote ->
                            viewModel.placeOrder(
                                deliveryAddress = addr,
                                landmarkNotes = land,
                                phone = phone,
                                paymentMethod = method,
                                cashChangeNote = cashNote,
                                onOrderCreated = { currentTab = BroxeTab.DELIVERY }
                            )
                        },
                        onExploreCatalog = { currentTab = BroxeTab.HOME },
                        modifier = Modifier.weight(1f)
                    )

                    BroxeTab.DELIVERY -> DeliveryScreen(
                        ordersState = ordersState,
                        activeOrder = activeOrder,
                        messages = messages,
                        canAccessCourierSpace = canAccessCourierSpace,
                        onSelectOrder = viewModel::selectOrder,
                        onSendMessage = { text -> viewModel.sendMessage(text, asCourier = false) },
                        onShareClientGps = viewModel::shareClientGps,
                        onUpdateLandmarkNotes = viewModel::updateLandmarkNotes,
                        onOpenCourierSpace = { if (canAccessCourierSpace) showCourierSpace = true },
                        onGoToShop = { currentTab = BroxeTab.HOME },
                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        modifier = Modifier.weight(1f)
                    )

                    BroxeTab.ACCOUNT -> AccountScreen(
                        userEmail = user.email,
                        displayName = user.displayName,
                        userProfile = userProfile,
                        isOwnerCreator = viewModel.isOwnerCreator,
                        canManageCatalog = canManageCatalog,
                        canAccessCourierSpace = canAccessCourierSpace,
                        ordersState = ordersState,
                        isSubmitting = isSubmitting,
                        onSaveProfile = viewModel::updateProfile,
                        onOpenCreatorStudio = { if (canManageCatalog) showCreatorStudio = true },
                        onOpenCourierSpace = { if (canAccessCourierSpace) showCourierSpace = true },
                        onRedeemAccessCode = { roleType, code ->
                            viewModel.redeemAccessCode(roleType, code) {
                                when (roleType) {
                                    AccessCodeType.COURIER -> showCourierSpace = true
                                    AccessCodeType.EDITOR -> showCreatorStudio = true
                                    AccessCodeType.CLIENT -> Unit
                                }
                            }
                        },
                        onOpenOrderDelivery = { orderId ->
                            viewModel.selectOrder(orderId)
                            currentTab = BroxeTab.DELIVERY
                        },
                        onSignOut = {
                            signOutGoogle(credentialManager, scope)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    selectedProduct?.let { product ->
        ProductDetailSheet(
            product = product,
            onDismiss = { selectedProduct = null },
            onAddToCart = { size, color, qty ->
                viewModel.addToCart(product, size, color, qty) {
                    selectedProduct = null
                }
            },
            onBuyNow = { size, color, qty ->
                viewModel.addToCart(product, size, color, qty) {
                    selectedProduct = null
                    currentTab = BroxeTab.CART
                }
            }
        )
    }
}
