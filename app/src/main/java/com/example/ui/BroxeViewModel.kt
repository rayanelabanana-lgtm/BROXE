package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessCodeType
import com.example.data.AccessCodes
import com.example.data.BroxeRepository
import com.example.data.CartItem
import com.example.data.CartItemWithProduct
import com.example.data.DeliveryMessage
import com.example.data.OrderItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductCategory
import com.example.data.ProductItem
import com.example.data.RoleGrant
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.isCreatorEmail
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BroxeViewModel(
    private val repository: BroxeRepository,
    val currentUserId: String,
    val userEmail: String?,
    val userDisplayName: String?,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isOwnerCreator: Boolean = isCreatorEmail(userEmail, isEmailVerified)

    val isAuthorizedEditor: StateFlow<Boolean> = repository.observeEditorGrant(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val isAuthorizedCourier: StateFlow<Boolean> = repository.observeCourierGrant(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val canManageCatalog: StateFlow<Boolean> = isAuthorizedEditor
        .map { isOwnerCreator || it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), isOwnerCreator)

    val canAccessCourierSpace: StateFlow<Boolean> = isAuthorizedCourier
        .map { isOwnerCreator || it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), isOwnerCreator)

    // Owner-only access codes & team grants
    val accessCodes: StateFlow<AccessCodes?> = repository.observeAccessCodes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val authorizedEditors: StateFlow<List<RoleGrant>> = repository.observeAuthorizedEditors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val authorizedCouriers: StateFlow<List<RoleGrant>> = repository.observeAuthorizedCouriers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _selectedCategory = MutableStateFlow(ProductCategory.ALL)
    val selectedCategory: StateFlow<ProductCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedOrderId = MutableStateFlow<String?>(null)
    val selectedOrderId: StateFlow<String?> = _selectedOrderId.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val productsState: StateFlow<UiState<List<ProductItem>>> = repository.observeProducts()
        .map<List<ProductItem>, UiState<List<ProductItem>>> { UiState.Success(it) }
        .catch { error ->
            emit(unwrapFirestoreUiError(error, "Impossible de charger le catalogue BROXE."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val filteredProducts: StateFlow<List<ProductItem>> = combine(
        productsState,
        _selectedCategory,
        _searchQuery
    ) { state, category, query ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        val q = query.trim().lowercase()
        items.filter { p ->
            val catOk = when (category) {
                ProductCategory.ALL -> true
                ProductCategory.NEW -> p.newDrop
                else -> p.category == category.name
            }
            val queryOk = q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.colorName.lowercase().contains(q)
            catOk && queryOk
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val fsErr = findFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Profile observe error", fsErr ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val cartItemsRaw: StateFlow<List<CartItem>> = repository.observeCart(currentUserId)
        .catch { error ->
            val fsErr = findFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Cart observe error", fsErr ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val cartWithProducts: StateFlow<List<CartItemWithProduct>> = combine(
        cartItemsRaw,
        productsState
    ) { cart, prodState ->
        val byId = ((prodState as? UiState.Success)?.data ?: emptyList()).associateBy { it.id }
        cart.mapNotNull { item -> byId[item.productId]?.let { CartItemWithProduct(item, it) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val cartBadgeCount: StateFlow<Int> = cartItemsRaw
        .map { list -> list.sumOf { it.quantity.toInt() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    val ordersState: StateFlow<UiState<List<OrderItem>>> = canAccessCourierSpace
        .flatMapLatest { hasCourier ->
            repository.observeOrders(currentUserId, hasCourier)
                .map<List<OrderItem>, UiState<List<OrderItem>>> { UiState.Success(it) }
                .catch { error ->
                    emit(unwrapFirestoreUiError(error, "Impossible de charger vos commandes."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activeOrder: StateFlow<OrderItem?> = combine(
        ordersState,
        _selectedOrderId
    ) { state, selectedId ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        if (selectedId != null) list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
        else list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val messagesState: StateFlow<List<DeliveryMessage>> = combine(
        activeOrder,
        canAccessCourierSpace
    ) { order, hasCourier -> order to hasCourier }
        .flatMapLatest { (order, hasCourier) ->
            if (order == null) flowOf(emptyList())
            else repository.observeMessages(order.id, currentUserId, hasCourier)
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Messages observe error", fsErr ?: error)
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        if (isOwnerCreator) {
            viewModelScope.launch {
                repository.seedStarterCatalogIfEmpty()
            }
        }
    }

    fun selectCategory(category: ProductCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectOrder(orderId: String) {
        _selectedOrderId.value = orderId
    }

    fun resolvedDisplayName(): String =
        userProfile.value?.fullName?.takeIf { it.isNotBlank() }
            ?: userDisplayName?.takeIf { it.isNotBlank() }
            ?: if (isOwnerCreator) "Créateur BROXE" else "Membre BROXE"

    // --- Access Codes & Role Redemption ---

    fun saveAccessCodes(creatorCode: String, courierCode: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.saveAccessCodes(creatorCode, courierCode)
                .onSuccess { _toastMessage.tryEmit("Codes secrets enregistrés et actifs.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Impossible d'enregistrer les codes.") }
            _isSubmitting.value = false
        }
    }

    fun redeemAccessCode(codeType: AccessCodeType, secretCode: String, onSuccess: (() -> Unit)? = null) {
        if (codeType == AccessCodeType.CLIENT || secretCode.isBlank()) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.redeemAccessCode(codeType, secretCode, resolvedDisplayName())
                .onSuccess {
                    val label = if (codeType == AccessCodeType.COURIER) {
                        "Accès Espace Livreur activé !"
                    } else {
                        "Accès Studio Créateur activé !"
                    }
                    _toastMessage.tryEmit(label)
                    onSuccess?.invoke()
                }
                .onFailure {
                    _toastMessage.tryEmit(it.message ?: "Code secret incorrect.")
                }
            _isSubmitting.value = false
        }
    }

    fun revokeEditor(uid: String) {
        viewModelScope.launch {
            repository.revokeRoleGrant("authorized_editors", uid)
                .onSuccess { _toastMessage.tryEmit("Accès éditeur révoqué.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur lors de la révocation.") }
        }
    }

    fun revokeCourier(uid: String) {
        viewModelScope.launch {
            repository.revokeRoleGrant("authorized_couriers", uid)
                .onSuccess { _toastMessage.tryEmit("Accès livreur révoqué.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur lors de la révocation.") }
        }
    }

    // --- Profile, Cart, Checkout ---

    fun updateProfile(fullName: String, phone: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.ensureUserProfile(fullName, phone)
                .onSuccess { _toastMessage.tryEmit("Profil mis à jour.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur lors de la mise à jour.") }
            _isSubmitting.value = false
        }
    }

    fun addToCart(
        product: ProductItem,
        size: String,
        color: String,
        quantity: Long,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.addToCart(product, size, color, quantity)
                .onSuccess {
                    _toastMessage.tryEmit("${product.title} ($size) ajouté au panier.")
                    onSuccess?.invoke()
                }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Impossible d'ajouter au panier.") }
        }
    }

    fun updateCartQty(item: CartItem, product: ProductItem, newQty: Long) {
        viewModelScope.launch {
            repository.updateCartQuantity(item, product, newQty)
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur de mise à jour du panier.") }
        }
    }

    fun removeCartItem(item: CartItem) {
        viewModelScope.launch {
            repository.removeCartItem(item)
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur lors de la suppression.") }
        }
    }

    fun placeOrder(
        deliveryAddress: String,
        landmarkNotes: String,
        phone: String,
        paymentMethod: PaymentMethod,
        cashChangeNote: String,
        onOrderCreated: () -> Unit
    ) {
        val currentCart = cartWithProducts.value
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.placeOrder(
                clientName = resolvedDisplayName(),
                cartItems = currentCart,
                deliveryAddress = deliveryAddress,
                landmarkNotes = landmarkNotes,
                phone = phone,
                paymentMethod = paymentMethod,
                cashChangeNote = cashChangeNote
            )
                .onSuccess { orderId ->
                    _selectedOrderId.value = orderId
                    _toastMessage.tryEmit("Commande confirmée ! Discutez avec votre livreur.")
                    onOrderCreated()
                }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Impossible de valider la commande.") }
            _isSubmitting.value = false
        }
    }

    // --- Delivery & Courier Actions ---

    fun sendMessage(text: String, asCourier: Boolean = false) {
        val order = activeOrder.value ?: return
        val allowedCourier = asCourier && canAccessCourierSpace.value
        viewModelScope.launch {
            repository.sendDeliveryMessage(
                order = order,
                senderName = if (allowedCourier) "${resolvedDisplayName()} · Livreur" else resolvedDisplayName(),
                asCourier = allowedCourier,
                text = text
            ).onFailure { _toastMessage.tryEmit(it.message ?: "Message non envoyé.") }
        }
    }

    fun claimOrder(order: OrderItem) {
        viewModelScope.launch {
            repository.claimAndStartOrder(order, resolvedDisplayName())
                .onSuccess { _toastMessage.tryEmit("Course ${order.orderCode} prise en charge !") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Impossible de prendre la course.") }
        }
    }

    fun updateOrderStatus(order: OrderItem, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(order, status, resolvedDisplayName())
                .onSuccess { _toastMessage.tryEmit("Statut : ${status.labelFr}") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Impossible de mettre à jour le statut.") }
        }
    }

    fun updateCourierProgress(order: OrderItem, progress: Double) {
        viewModelScope.launch {
            repository.updateCourierProgressAndGps(order, progress = progress)
                .onFailure { _toastMessage.tryEmit(it.message ?: "Position livreur non mise à jour.") }
        }
    }

    fun shareCourierGps(order: OrderItem, lat: Double, lng: Double) {
        viewModelScope.launch {
            repository.updateCourierProgressAndGps(order, lat = lat, lng = lng)
                .onSuccess { _toastMessage.tryEmit("Position GPS livreur envoyée.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur GPS livreur.") }
        }
    }

    fun shareClientGps(lat: Double, lng: Double) {
        val order = activeOrder.value ?: return
        viewModelScope.launch {
            repository.updateClientLandmarkAndGps(order, lat = lat, lng = lng)
                .onSuccess { _toastMessage.tryEmit("Position GPS partagée avec le livreur.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Impossible de partager votre GPS.") }
        }
    }

    fun updateLandmarkNotes(notes: String) {
        val order = activeOrder.value ?: return
        viewModelScope.launch {
            repository.updateClientLandmarkAndGps(order, landmarkNotes = notes)
                .onSuccess { _toastMessage.tryEmit("Repères enregistrés pour le livreur.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur lors de l'enregistrement.") }
        }
    }

    // --- Catalog Management (Owner Creator or Authorized Editor) ---

    fun saveProduct(product: ProductItem, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.saveProduct(product)
                .onSuccess {
                    _toastMessage.tryEmit(
                        if (product.id.isBlank()) "Vêtement publié dans BROXE !" else "Article mis à jour."
                    )
                    onDone()
                }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur lors de l'enregistrement.") }
            _isSubmitting.value = false
        }
    }

    fun adjustStock(product: ProductItem, delta: Long) {
        viewModelScope.launch {
            repository.adjustProductStock(product, delta)
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur de stock.") }
        }
    }

    fun toggleNewDrop(product: ProductItem) {
        viewModelScope.launch {
            repository.toggleProductNewDrop(product)
                .onSuccess {
                    _toastMessage.tryEmit(
                        if (!product.newDrop) "Marqué comme Nouveauté !" else "Retiré des Nouveautés."
                    )
                }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Erreur.") }
        }
    }

    fun deleteProduct(product: ProductItem) {
        viewModelScope.launch {
            repository.deleteProduct(product)
                .onSuccess { _toastMessage.tryEmit("Article supprimé.") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Suppression impossible.") }
        }
    }

    private fun findFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun unwrapFirestoreUiError(error: Throwable, fallback: String): UiState.Error {
        val fsErr = findFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        Log.w(TAG, fallback, root)
        return UiState.Error(root.message ?: fallback)
    }

    private companion object {
        const val TAG = "BroxeVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
