package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BroxeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Veuillez vous connecter avec Google pour continuer.")

    private fun currentIsOwnerCreator(): Boolean {
        val u = auth.currentUser ?: return false
        return isCreatorEmail(u.email, u.isEmailVerified)
    }

    // --- Access Codes & Role Grants ---

    fun observeEditorGrant(uid: String): Flow<Boolean> = flow {
        val path = "authorized_editors/$uid"
        emitAll(
            db.collection("authorized_editors").document(uid)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    fun observeCourierGrant(uid: String): Flow<Boolean> = flow {
        val path = "authorized_couriers/$uid"
        emitAll(
            db.collection("authorized_couriers").document(uid)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    fun observeAccessCodes(): Flow<AccessCodes?> = flow {
        if (!currentIsOwnerCreator()) {
            emit(null)
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("app_config").document("access_codes")
                .snapshots()
                .map { snap -> snap.toObject(AccessCodes::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, "app_config/access_codes")
                    }
                    emit(null)
                }
        )
    }

    fun observeAuthorizedEditors(): Flow<List<RoleGrant>> = flow {
        if (!currentIsOwnerCreator()) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("authorized_editors")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoleGrant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "authorized_editors")
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAuthorizedCouriers(): Flow<List<RoleGrant>> = flow {
        if (!currentIsOwnerCreator()) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("authorized_couriers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoleGrant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "authorized_couriers")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun saveAccessCodes(creatorCode: String, courierCode: String): Result<Unit> {
        if (!currentIsOwnerCreator()) {
            return Result.failure(SecurityException("Seul le créateur principal peut modifier les codes secrets."))
        }
        val c1 = creatorCode.trim()
        val c2 = courierCode.trim()
        if (c1.length < 4 || c1.length > 32 || c2.length < 4 || c2.length > 32) {
            return Result.failure(IllegalArgumentException("Chaque code doit contenir entre 4 et 32 caractères."))
        }
        if (c1 == c2) {
            return Result.failure(IllegalArgumentException("Les deux codes secrets doivent être différents."))
        }
        return try {
            db.collection("app_config").document("access_codes")
                .set(
                    mapOf(
                        "creatorCode" to c1,
                        "courierCode" to c2,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/access_codes")
            Result.failure(e)
        }
    }

    suspend fun redeemAccessCode(
        codeType: AccessCodeType,
        secretCode: String,
        displayName: String
    ): Result<Unit> {
        val clean = secretCode.trim()
        if (clean.length < 4 || clean.length > 32) {
            return Result.failure(IllegalArgumentException("Code invalide (4 à 32 caractères)."))
        }
        val collectionName = when (codeType) {
            AccessCodeType.EDITOR -> "authorized_editors"
            AccessCodeType.COURIER -> "authorized_couriers"
            AccessCodeType.CLIENT -> return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            db.collection(collectionName).document(uid)
                .set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to displayName.trim().ifEmpty { "Membre BROXE" }.take(80),
                        "role" to codeType.roleKey,
                        "codeUsed" to clean,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$collectionName/${auth.currentUser?.uid}")
            Result.failure(
                IllegalArgumentException("Code secret incorrect ou non configuré par le créateur.")
            )
        }
    }

    suspend fun revokeRoleGrant(collectionName: String, targetUid: String): Result<Unit> {
        if (!currentIsOwnerCreator()) {
            return Result.failure(SecurityException("Seul le créateur principal peut révoquer un accès."))
        }
        return try {
            db.collection(collectionName).document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$collectionName/$targetUid")
            Result.failure(e)
        }
    }

    // --- Products (catalog published by owner creator or authorized editors) ---

    fun observeProducts(): Flow<List<ProductItem>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .whereGreaterThan("priceEur", 0.0)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ProductItem> { it.newDrop }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedStarterCatalogIfEmpty(): Result<Unit> {
        if (!currentIsOwnerCreator()) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            val existing = db.collection("products")
                .whereGreaterThan("priceEur", 0.0)
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(Unit)

            val starters = listOf(
                mapOf(
                    "creatorUid" to uid,
                    "title" to "Hoodie Heavyweight Noir",
                    "category" to ProductCategory.HOODIES.name,
                    "priceEur" to 89.0,
                    "stock" to 14L,
                    "newDrop" to true,
                    "description" to "Sweat à capuche oversize en molleton épais délavé. Coupe architecturale épaules tombantes et finitions bord-côtes renforcées.",
                    "details" to "100% coton biologique 480g/m² • Coupe oversize • Lavage 30°C",
                    "sizesCsv" to "XS,S,M,L,XL",
                    "sizeStockCsv" to "XS:2,S:3,M:4,L:3,XL:2",
                    "quality" to "Coton bio 480g/m² · Premium",
                    "fitGuide" to "Oversize — épaules tombantes",
                    "colorName" to "Noir délavé",
                    "imageRef" to "preset:hoodie"
                ),
                mapOf(
                    "creatorUid" to uid,
                    "title" to "Bomber Utility Kaki",
                    "category" to ProductCategory.JACKETS.name,
                    "priceEur" to 145.0,
                    "stock" to 7L,
                    "newDrop" to true,
                    "description" to "Veste bomber technique structurée avec zip dissimulé et poche utilitaire sur la manche.",
                    "details" to "Nylon mat déperlant • Doublure satinée • Finitions noires mates",
                    "sizesCsv" to "S,M,L,XL",
                    "sizeStockCsv" to "S:1,M:3,L:2,XL:1",
                    "quality" to "Nylon technique déperlant",
                    "fitGuide" to "Regular structurée",
                    "colorName" to "Olive kaki",
                    "imageRef" to "preset:jacket"
                ),
                mapOf(
                    "creatorUid" to uid,
                    "title" to "Cargo Tailored Sable",
                    "category" to ProductCategory.PANTS.name,
                    "priceEur" to 110.0,
                    "stock" to 11L,
                    "newDrop" to true,
                    "description" to "Pantalon cargo ample à pinces épurées en sergé de coton sable. Poches soufflet plates.",
                    "details" to "100% sergé de coton 320g/m² • Coupe large droite • Taille haute",
                    "sizesCsv" to "XS,S,M,L,XL",
                    "sizeStockCsv" to "XS:1,S:2,M:4,L:3,XL:1",
                    "quality" to "Sergé de coton 320g/m²",
                    "fitGuide" to "Large droite — taille haute",
                    "colorName" to "Beige sable",
                    "imageRef" to "preset:cargo"
                ),
                mapOf(
                    "creatorUid" to uid,
                    "title" to "Hoodie Édition Atelier",
                    "category" to ProductCategory.HOODIES.name,
                    "priceEur" to 95.0,
                    "stock" to 4L,
                    "newDrop" to false,
                    "description" to "Pièce numérotée du premier drop BROXE. Capuche doublée sans cordon.",
                    "details" to "Coton peigné 500g/m² • Teinture pièce • Série limitée",
                    "sizesCsv" to "S,M,L",
                    "sizeStockCsv" to "S:1,M:2,L:1",
                    "quality" to "Coton peigné 500g/m² · Série limitée",
                    "fitGuide" to "Relaxed — prenez votre taille",
                    "colorName" to "Anthracite",
                    "imageRef" to "preset:hero"
                )
            )
            val batch = db.batch()
            starters.forEach { data ->
                val ref = db.collection("products").document()
                batch.set(
                    ref,
                    data + mapOf(
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: ProductItem): Result<Unit> {
        val cleanTitle = product.title.trim()
        if (cleanTitle.length < 2 || cleanTitle.length > 80) {
            return Result.failure(IllegalArgumentException("Le titre doit contenir entre 2 et 80 caractères."))
        }
        if (product.priceEur <= 0.0 || product.priceEur > 10000.0) {
            return Result.failure(IllegalArgumentException("Prix invalide (entre 0,01 € et 10 000 €)."))
        }
        if (product.stock < 0L || product.stock > 10000L) {
            return Result.failure(IllegalArgumentException("Stock invalide."))
        }
        return try {
            val uid = requireUserId()
            val normalizedCat = safeCategory(product.category).let {
                if (it == ProductCategory.ALL || it == ProductCategory.NEW) ProductCategory.HOODIES.name else it.name
            }
            if (product.id.isBlank()) {
                val ref = db.collection("products").document()
                ref.set(
                    mapOf(
                        "creatorUid" to uid,
                        "title" to cleanTitle,
                        "category" to normalizedCat,
                        "priceEur" to product.priceEur,
                        "stock" to product.stock,
                        "newDrop" to product.newDrop,
                        "description" to product.description.trim().take(1000),
                        "details" to product.details.trim().take(500),
                        "sizesCsv" to product.sizesCsv.trim().ifEmpty { "M" }.take(40),
                        "sizeStockCsv" to product.sizeStockCsv.trim().take(200),
                        "quality" to product.quality.trim().take(120),
                        "fitGuide" to product.fitGuide.trim().take(120),
                        "colorName" to product.colorName.trim().ifEmpty { "Noir" }.take(60),
                        "imageRef" to product.imageRef.trim().ifEmpty { "preset:hoodie" }.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("products").document(product.id).update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to normalizedCat,
                        "priceEur" to product.priceEur,
                        "stock" to product.stock,
                        "newDrop" to product.newDrop,
                        "description" to product.description.trim().take(1000),
                        "details" to product.details.trim().take(500),
                        "sizesCsv" to product.sizesCsv.trim().ifEmpty { "M" }.take(40),
                        "sizeStockCsv" to product.sizeStockCsv.trim().take(200),
                        "quality" to product.quality.trim().take(120),
                        "fitGuide" to product.fitGuide.trim().take(120),
                        "colorName" to product.colorName.trim().ifEmpty { "Noir" }.take(60),
                        "imageRef" to product.imageRef.trim().ifEmpty { "preset:hoodie" }.take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products/${product.id}")
            Result.failure(e)
        }
    }

    suspend fun adjustProductStock(product: ProductItem, delta: Long): Result<Unit> {
        val next = (product.stock + delta).coerceIn(0L, 10000L)
        val updates = mutableMapOf<String, Any>(
            "stock" to next,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (product.hasPerSizeStock()) {
            val map = product.sizeStockMap().toMutableMap()
            val targetKey = if (delta < 0L) {
                map.entries.firstOrNull { it.value > 0L }?.key
            } else {
                map.keys.firstOrNull()
            }
            if (targetKey != null) {
                map[targetKey] = ((map[targetKey] ?: 0L) + delta).coerceIn(0L, 10000L)
                updates["sizeStockCsv"] = serializeSizeStock(map).take(200)
                updates["stock"] = map.values.sum().coerceIn(0L, 10000L)
            }
        }
        return try {
            db.collection("products").document(product.id)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "products/${product.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleProductNewDrop(product: ProductItem): Result<Unit> {
        return try {
            db.collection("products").document(product.id)
                .update(mapOf("newDrop" to !product.newDrop, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "products/${product.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(product: ProductItem): Result<Unit> {
        return try {
            db.collection("products").document(product.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "products/${product.id}")
            Result.failure(e)
        }
    }

    // --- User Profile (owner-only PII) ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(fullName: String, phone: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            val safeName = fullName.trim().ifEmpty { "Client BROXE" }.take(80)
            val safePhone = phone.trim().take(30)
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to safeName,
                        "phone" to safePhone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "fullName" to safeName,
                        "phone" to safePhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    // --- Cart (owner-only subcollection /users/{uid}/cart) ---

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addToCart(product: ProductItem, size: String, color: String, quantity: Long): Result<Unit> {
        val maxForSize = product.stockForSize(size)
        if (maxForSize <= 0L) {
            return Result.failure(IllegalStateException("La taille $size est actuellement épuisée."))
        }
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("cart")
            val existing = col
                .whereEqualTo("productId", product.id)
                .whereEqualTo("size", size)
                .whereEqualTo("color", color)
                .get()
                .await()
                .documents
                .firstOrNull()

            if (existing != null) {
                val curQty = existing.getLong("quantity") ?: 1L
                val nextQty = (curQty + quantity).coerceAtMost(maxForSize).coerceAtMost(50L)
                if (curQty >= maxForSize) {
                    return Result.failure(IllegalStateException("Stock maximum atteint pour la taille $size ($maxForSize)."))
                }
                existing.reference.update(
                    mapOf("quantity" to nextQty, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                col.document().set(
                    mapOf(
                        "userId" to uid,
                        "productId" to product.id,
                        "size" to size.take(10),
                        "color" to color.ifEmpty { "Standard" }.take(40),
                        "quantity" to quantity.coerceIn(1L, maxForSize.coerceAtMost(50L)),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/cart")
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(item: CartItem, product: ProductItem, newQty: Long): Result<Unit> {
        val maxForSize = product.stockForSize(item.size)
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("cart").document(item.id)
            if (newQty <= 0L) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "quantity" to newQty.coerceAtMost(maxForSize).coerceAtMost(50L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/cart/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun removeCartItem(item: CartItem): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("cart").document(item.id)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/cart/${item.id}")
            Result.failure(e)
        }
    }

    // --- Orders (courier/owner see all deliveries; clients see strictly their own) ---

    fun observeOrders(userId: String, hasCourierAccess: Boolean): Flow<List<OrderItem>> = flow {
        val query: Query = if (hasCourierAccess) {
            db.collection("orders")
        } else {
            db.collection("orders").whereEqualTo("clientUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        clientName: String,
        cartItems: List<CartItemWithProduct>,
        deliveryAddress: String,
        landmarkNotes: String,
        phone: String,
        paymentMethod: PaymentMethod,
        cashChangeNote: String
    ): Result<String> {
        if (cartItems.isEmpty()) {
            return Result.failure(IllegalStateException("Votre panier est vide."))
        }
        val cleanAddress = deliveryAddress.trim()
        val cleanPhone = phone.trim()
        if (cleanAddress.length < 5) {
            return Result.failure(IllegalArgumentException("Veuillez indiquer votre adresse de livraison."))
        }
        if (cleanPhone.length < 6) {
            return Result.failure(IllegalArgumentException("Veuillez indiquer un numéro joignable."))
        }
        return try {
            val uid = requireUserId()
            val subtotal = cartItems.sumOf { it.product.priceEur * it.cartItem.quantity }
            val total = subtotal + DELIVERY_FEE_EUR
            val summary = cartItems.joinToString("\n") {
                "${it.cartItem.quantity}× ${it.product.title} (${it.cartItem.size} · ${it.cartItem.color}) — ${formatEur(it.product.priceEur * it.cartItem.quantity)}"
            }.take(2000)
            val orderCode = "BRX-${(1000..9999).random()}"
            val orderRef = db.collection("orders").document()

            orderRef.set(
                mapOf(
                    "orderCode" to orderCode,
                    "clientUid" to uid,
                    "courierUid" to "",
                    "clientName" to clientName.trim().ifEmpty { "Client BROXE" }.take(80),
                    "clientPhone" to cleanPhone.take(30),
                    "deliveryAddress" to cleanAddress.take(250),
                    "landmarkNotes" to landmarkNotes.trim().ifEmpty { "Aucun repère précisé" }.take(400),
                    "itemsSummary" to summary,
                    "subtotalEur" to subtotal,
                    "deliveryFeeEur" to DELIVERY_FEE_EUR,
                    "totalEur" to total,
                    "paymentMethod" to paymentMethod.name,
                    "cashChangeNote" to if (paymentMethod == PaymentMethod.CASH) cashChangeNote.trim().take(120) else "",
                    "status" to OrderStatus.CONFIRMED.name,
                    "courierName" to "Livreur BROXE",
                    "courierProgress" to OrderStatus.CONFIRMED.routeProgress.toDouble(),
                    "etaMinutes" to 28L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val payText = if (paymentMethod == PaymentMethod.CARD) {
                "Paiement par carte enregistré (${formatEur(total)})."
            } else {
                val change = if (cashChangeNote.isNotBlank()) " (${cashChangeNote.trim()})" else ""
                "Paiement en liquide à la livraison : ${formatEur(total)}$change."
            }
            orderRef.collection("messages").document().set(
                mapOf(
                    "orderId" to orderRef.id,
                    "clientUid" to uid,
                    "courierUid" to "",
                    "senderUid" to uid,
                    "senderRole" to UserRole.CLIENT.name,
                    "senderName" to clientName.trim().ifEmpty { "Client BROXE" }.take(80),
                    "text" to "Commande $orderCode confirmée. $payText Repères : ${landmarkNotes.trim().ifEmpty { cleanAddress }}".take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val cartDocs = db.collection("users").document(uid).collection("cart").get().await()
            val batch = db.batch()
            cartDocs.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()

            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders")
            Result.failure(e)
        }
    }

    suspend fun claimAndStartOrder(order: OrderItem, courierDisplayName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanName = courierDisplayName.trim().ifEmpty { "Livreur BROXE" }.take(80)
            val ref = db.collection("orders").document(order.id)
            ref.update(
                mapOf(
                    "courierUid" to uid,
                    "courierName" to cleanName,
                    "status" to OrderStatus.PICKED_UP.name,
                    "courierProgress" to OrderStatus.PICKED_UP.routeProgress.toDouble(),
                    "etaMinutes" to 15L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ref.collection("messages").document().set(
                mapOf(
                    "orderId" to order.id,
                    "clientUid" to order.clientUid,
                    "courierUid" to uid,
                    "senderUid" to uid,
                    "senderRole" to UserRole.COURIER.name,
                    "senderName" to cleanName,
                    "text" to "Bonjour ! Je suis $cleanName, j'ai pris en charge votre colis BROXE et j'arrive vers votre adresse.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(order: OrderItem, nextStatus: OrderStatus, courierDisplayName: String): Result<Unit> {
        val eta = when (nextStatus) {
            OrderStatus.CONFIRMED -> 28L
            OrderStatus.PREPARING -> 22L
            OrderStatus.PICKED_UP -> 15L
            OrderStatus.ON_THE_WAY -> 6L
            OrderStatus.DELIVERED -> 0L
        }
        return try {
            val uid = requireUserId()
            val label = courierDisplayName.trim().ifEmpty { order.courierName }.take(80)
            val ref = db.collection("orders").document(order.id)
            ref.update(
                mapOf(
                    "courierUid" to uid,
                    "courierName" to label,
                    "status" to nextStatus.name,
                    "courierProgress" to nextStatus.routeProgress.toDouble(),
                    "etaMinutes" to eta,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val statusText = when (nextStatus) {
                OrderStatus.CONFIRMED -> "Commande confirmée à prix fixe."
                OrderStatus.PREPARING -> "Votre colis est en cours de préparation à l'atelier BROXE."
                OrderStatus.PICKED_UP -> "Colis pris en charge par $label à l'atelier !"
                OrderStatus.ON_THE_WAY -> "Je suis en route vers « ${order.deliveryAddress} » (ETA ~$eta min)."
                OrderStatus.DELIVERED -> "Colis livré en main propre. Merci d'avoir choisi BROXE !"
            }.take(500)
            ref.collection("messages").document().set(
                mapOf(
                    "orderId" to order.id,
                    "clientUid" to order.clientUid,
                    "courierUid" to uid,
                    "senderUid" to uid,
                    "senderRole" to UserRole.COURIER.name,
                    "senderName" to label,
                    "text" to statusText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
            Result.failure(e)
        }
    }

    suspend fun updateCourierProgressAndGps(
        order: OrderItem,
        progress: Double? = null,
        lat: Double? = null,
        lng: Double? = null
    ): Result<Unit> {
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (progress != null) {
            val clamped = progress.coerceIn(0.05, 1.0)
            val eta = ((1.0 - clamped) * 28.0).toLong().coerceAtLeast(if (clamped >= 0.99) 0L else 1L)
            val nextStatus = when {
                clamped >= 0.98 -> OrderStatus.DELIVERED
                clamped >= 0.60 -> OrderStatus.ON_THE_WAY
                clamped >= 0.35 -> OrderStatus.PICKED_UP
                else -> safeOrderStatus(order.status)
            }
            updates["status"] = nextStatus.name
            updates["courierProgress"] = clamped
            updates["etaMinutes"] = eta
        }
        if (lat != null && lng != null) {
            updates["courierLat"] = lat
            updates["courierLng"] = lng
        }
        return try {
            db.collection("orders").document(order.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
            Result.failure(e)
        }
    }

    suspend fun updateClientLandmarkAndGps(
        order: OrderItem,
        landmarkNotes: String? = null,
        lat: Double? = null,
        lng: Double? = null
    ): Result<Unit> {
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (landmarkNotes != null) updates["landmarkNotes"] = landmarkNotes.trim().take(400)
        if (lat != null && lng != null) {
            updates["clientLat"] = lat
            updates["clientLng"] = lng
        }
        return try {
            val uid = requireUserId()
            val ref = db.collection("orders").document(order.id)
            ref.update(updates).await()
            if (lat != null && lng != null) {
                ref.collection("messages").document().set(
                    mapOf(
                        "orderId" to order.id,
                        "clientUid" to order.clientUid,
                        "courierUid" to order.courierUid,
                        "senderUid" to uid,
                        "senderRole" to UserRole.CLIENT.name,
                        "senderName" to order.clientName,
                        "text" to "Position GPS client partagée : ${"%.5f".format(lat)}, ${"%.5f".format(lng)}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
            Result.failure(e)
        }
    }

    // --- Delivery Chat (/orders/{orderId}/messages) ---

    fun observeMessages(orderId: String, userId: String, hasCourierAccess: Boolean): Flow<List<DeliveryMessage>> = flow {
        val col = db.collection("orders").document(orderId).collection("messages")
        val query = if (hasCourierAccess) col else col.whereEqualTo("clientUid", userId)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DeliveryMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val fsErr = findFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders/$orderId/messages")
                    }
                    throw error
                }
        )
    }

    suspend fun sendDeliveryMessage(
        order: OrderItem,
        senderName: String,
        asCourier: Boolean,
        text: String
    ): Result<Unit> {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 500) {
            return Result.failure(IllegalArgumentException("Message invalide (1 à 500 caractères)."))
        }
        return try {
            val uid = requireUserId()
            val role = if (asCourier) UserRole.COURIER else UserRole.CLIENT
            val label = senderName.trim().ifEmpty {
                if (asCourier) "Livreur BROXE" else "Client BROXE"
            }.take(80)
            db.collection("orders").document(order.id).collection("messages").document()
                .set(
                    mapOf(
                        "orderId" to order.id,
                        "clientUid" to order.clientUid,
                        "courierUid" to if (asCourier) uid else order.courierUid,
                        "senderUid" to uid,
                        "senderRole" to role.name,
                        "senderName" to label,
                        "text" to clean,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders/${order.id}/messages")
            Result.failure(e)
        }
    }

    private fun findFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
