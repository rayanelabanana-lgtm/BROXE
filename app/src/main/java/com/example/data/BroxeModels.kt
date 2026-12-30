package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

const val CREATOR_RESERVED_EMAIL = "rayanelabanana@gmail.com"
const val DELIVERY_FEE_EUR = 4.90

enum class UserRole(val labelFr: String) {
    CLIENT("Client"),
    COURIER("Livreur"),
    CREATOR("Créateur")
}

enum class PaymentMethod(val labelFr: String, val subtitleFr: String) {
    CARD("Carte bancaire", "Paiement par carte enregistré (aucun débit réel en aperçu)"),
    CASH("Liquide à la livraison", "Payez directement le livreur à la remise du colis")
}

enum class OrderStatus(
    val stepIndex: Int,
    val labelFr: String,
    val descriptionFr: String,
    val routeProgress: Float
) {
    CONFIRMED(0, "Confirmée", "Votre commande a bien été enregistrée à prix fixe.", 0.08f),
    PREPARING(1, "En préparation", "Le créateur prépare et contrôle vos pièces.", 0.25f),
    PICKED_UP(2, "Prise en charge", "Le livreur a récupéré votre colis à l'atelier BROXE.", 0.48f),
    ON_THE_WAY(3, "En route", "Le livreur se dirige vers votre adresse.", 0.78f),
    DELIVERED(4, "Livré", "Colis remis en main propre. Merci pour votre commande !", 1.0f)
}

enum class ProductCategory(val labelFr: String) {
    ALL("Tout"),
    NEW("Nouveautés"),
    HOODIES("Sweats"),
    JACKETS("Vestes"),
    PANTS("Pantalons"),
    TSHIRTS("T-Shirts"),
    ACCESSORIES("Accessoires")
}

enum class AccessCodeType(val labelFr: String, val roleKey: String) {
    CLIENT("Client", "CLIENT"),
    EDITOR("Éditeur / Créateur", "EDITOR"),
    COURIER("Livreur", "COURIER")
}

@Keep
@IgnoreExtraProperties
data class AccessCodes(
    @DocumentId val id: String = "",
    val creatorCode: String = "",
    val courierCode: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoleGrant(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val role: String = "",
    val codeUsed: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val title: String = "",
    val category: String = ProductCategory.HOODIES.name,
    val priceEur: Double = 0.0,
    val stock: Long = 0L,
    val newDrop: Boolean = false,
    val description: String = "",
    val details: String = "",
    val sizesCsv: String = "S,M,L,XL",
    val sizeStockCsv: String = "",
    val quality: String = "",
    val fitGuide: String = "",
    val colorName: String = "",
    val imageRef: String = "preset:hoodie",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun sizesList(): List<String> =
        sizesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("M") }

    /** Maps each size to its available quantity. Falls back to global [stock] for legacy products. */
    fun sizeStockMap(): Map<String, Long> {
        val parsed = sizeStockCsv.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size != 2) return@mapNotNull null
                val key = parts[0].trim()
                val qty = parts[1].trim().toLongOrNull()
                if (key.isEmpty() || qty == null) null else key to qty.coerceAtLeast(0L)
            }
            .toMap()
        if (parsed.isNotEmpty()) return parsed
        return sizesList().associateWith { stock.coerceAtLeast(0L) }
    }

    fun stockForSize(size: String): Long = sizeStockMap()[size] ?: stock.coerceAtLeast(0L)

    fun hasPerSizeStock(): Boolean = sizeStockCsv.isNotBlank() && sizeStockCsv.contains(":")
}

fun serializeSizeStock(map: Map<String, Long>): String =
    map.entries.joinToString(",") { (k, v) -> "${k.trim()}:${v.coerceIn(0L, 10000L)}" }

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val size: String = "M",
    val color: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    @DocumentId val id: String = "",
    val orderCode: String = "",
    val clientUid: String = "",
    val courierUid: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val deliveryAddress: String = "",
    val landmarkNotes: String = "",
    val itemsSummary: String = "",
    val subtotalEur: Double = 0.0,
    val deliveryFeeEur: Double = DELIVERY_FEE_EUR,
    val totalEur: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val cashChangeNote: String = "",
    val status: String = OrderStatus.CONFIRMED.name,
    val courierName: String = "Yassine · Livreur BROXE",
    val courierProgress: Double = 0.08,
    val etaMinutes: Long = 28L,
    val clientLat: Double? = null,
    val clientLng: Double? = null,
    val courierLat: Double? = null,
    val courierLng: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryMessage(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val clientUid: String = "",
    val courierUid: String = "",
    val senderUid: String = "",
    val senderRole: String = UserRole.CLIENT.name,
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CartItemWithProduct(
    val cartItem: CartItem,
    val product: ProductItem
)

object ProductImageResolver {
    val presetChoices = listOf(
        "preset:hoodie" to "Hoodie Noir",
        "preset:jacket" to "Bomber Kaki",
        "preset:cargo" to "Cargo Sable",
        "preset:hero" to "Campagne Atelier"
    )

    fun resolveModel(imageRef: String): Any = when (imageRef) {
        "preset:hoodie" -> R.drawable.img_prod_hoodie
        "preset:jacket" -> R.drawable.img_prod_jacket
        "preset:cargo" -> R.drawable.img_prod_cargo
        "preset:hero" -> R.drawable.img_hero_drop
        else -> imageRef
    }

    fun previewDrawableRes(imageRef: String): Int? = when (imageRef) {
        "preset:hoodie" -> R.drawable.img_prod_hoodie
        "preset:jacket" -> R.drawable.img_prod_jacket
        "preset:cargo" -> R.drawable.img_prod_cargo
        "preset:hero" -> R.drawable.img_hero_drop
        else -> null
    }
}

fun formatEur(amount: Double): String {
    val fmt = NumberFormat.getCurrencyInstance(Locale.FRANCE)
    return fmt.format(amount)
}

fun safeOrderStatus(raw: String): OrderStatus =
    OrderStatus.entries.firstOrNull { it.name == raw } ?: OrderStatus.CONFIRMED

fun safePaymentMethod(raw: String): PaymentMethod =
    PaymentMethod.entries.firstOrNull { it.name == raw } ?: PaymentMethod.CASH

fun safeCategory(raw: String): ProductCategory =
    ProductCategory.entries.firstOrNull { it.name == raw } ?: ProductCategory.HOODIES

fun isCreatorEmail(email: String?, isVerified: Boolean): Boolean =
    !email.isNullOrBlank() && isVerified && email.equals(CREATOR_RESERVED_EMAIL, ignoreCase = true)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
