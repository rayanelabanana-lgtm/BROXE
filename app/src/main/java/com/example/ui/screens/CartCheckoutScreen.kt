package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.CartItemWithProduct
import com.example.data.DELIVERY_FEE_EUR
import com.example.data.PaymentMethod
import com.example.data.ProductItem
import com.example.data.formatEur
import com.example.ui.components.BroxeBrandBar
import com.example.ui.components.BroxeProductImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FixedPriceBadge
import com.example.ui.theme.BroxeEmerald
import com.example.ui.theme.BroxeVermilion

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItemWithProduct>,
    defaultPhone: String,
    isSubmitting: Boolean,
    onUpdateQty: (CartItem, ProductItem, Long) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onConfirmOrder: (
        address: String,
        landmarks: String,
        phone: String,
        method: PaymentMethod,
        cashChangeNote: String
    ) -> Unit,
    onExploreCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var address by remember { mutableStateOf("") }
    var landmarks by remember { mutableStateOf("") }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CARD) }
    var cashChangeNote by remember { mutableStateOf("") }
    var cardHolder by remember { mutableStateOf("") }
    var cardLastDigits by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val subtotal = remember(cartItems) {
        cartItems.sumOf { it.product.priceEur * it.cartItem.quantity }
    }
    val total = subtotal + if (cartItems.isNotEmpty()) DELIVERY_FEE_EUR else 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BroxeBrandBar(
            subtitle = "PANIER & PAIEMENT",
            trailing = { FixedPriceBadge() }
        )

        if (cartItems.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.ShoppingBag,
                title = "Votre panier est vide",
                message = "Parcourez les vêtements BROXE pour ajouter vos pièces et choisir le paiement par carte ou en liquide.",
                actionLabel = "Voir la boutique",
                onAction = onExploreCatalog,
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(cartItems, key = { it.cartItem.id }) { entry ->
                CartLineCard(
                    entry = entry,
                    onUpdateQty = { newQty -> onUpdateQty(entry.cartItem, entry.product, newQty) },
                    onRemove = { onRemoveItem(entry.cartItem) }
                )
            }

            // Delivery address & landmarks (so the courier recognizes the location)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = BroxeVermilion,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Adresse & repères pour le livreur",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it; localError = null },
                            label = { Text("Adresse complète *") },
                            placeholder = { Text("Ex. 14 Rue de Rivoli, 75004 Paris") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input")
                        )
                        OutlinedTextField(
                            value = landmarks,
                            onValueChange = { landmarks = it },
                            label = { Text("Repères visuels / digicode") },
                            placeholder = { Text("Ex. Portail noir, Bât B, interphone 12") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_landmark_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; localError = null },
                            label = { Text("Téléphone joignable *") },
                            placeholder = { Text("06 12 34 56 78") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input")
                        )
                    }
                }
            }

            // Payment Method Selection: Carte OR Liquide
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Mode de paiement (prix fixe)",
                            style = MaterialTheme.typography.titleMedium
                        )

                        PaymentOptionCard(
                            method = PaymentMethod.CARD,
                            selected = paymentMethod == PaymentMethod.CARD,
                            icon = Icons.Rounded.CreditCard,
                            onClick = { paymentMethod = PaymentMethod.CARD; localError = null }
                        )

                        AnimatedVisibility(visible = paymentMethod == PaymentMethod.CARD) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                OutlinedTextField(
                                    value = cardHolder,
                                    onValueChange = { cardHolder = it },
                                    label = { Text("Titulaire de la carte") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = cardLastDigits,
                                        onValueChange = { v ->
                                            cardLastDigits = v.filter { it.isDigit() }.take(4)
                                        },
                                        label = { Text("4 derniers chiffres") },
                                        placeholder = { Text("4242") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    OutlinedTextField(
                                        value = cardExpiry,
                                        onValueChange = { cardExpiry = it.take(5) },
                                        label = { Text("Exp. (MM/AA)") },
                                        placeholder = { Text("08/28") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = "Mode démo sécurisé : ne saisissez pas votre numéro complet. Aucun débit bancaire réel n'est effectué.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        PaymentOptionCard(
                            method = PaymentMethod.CASH,
                            selected = paymentMethod == PaymentMethod.CASH,
                            icon = Icons.Rounded.Payments,
                            onClick = { paymentMethod = PaymentMethod.CASH; localError = null }
                        )

                        AnimatedVisibility(visible = paymentMethod == PaymentMethod.CASH) {
                            OutlinedTextField(
                                value = cashChangeNote,
                                onValueChange = { cashChangeNote = it },
                                label = { Text("Monnaie à prévoir (optionnel)") },
                                placeholder = { Text("Ex. Je paie avec un billet de 100 €") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .testTag("checkout_cash_note_input")
                            )
                        }
                    }
                }
            }

            // Summary & Confirm button
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryRow("Sous-total", formatEur(subtotal))
                        SummaryRow("Livraison directe", formatEur(DELIVERY_FEE_EUR))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total fixe",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = formatEur(total),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (localError != null) {
                            Text(
                                text = localError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = {
                                when {
                                    address.trim().length < 5 ->
                                        localError = "Veuillez entrer une adresse de livraison complète."
                                    phone.trim().length < 6 ->
                                        localError = "Veuillez entrer un numéro de téléphone joignable."
                                    else -> {
                                        localError = null
                                        onConfirmOrder(
                                            address.trim(),
                                            landmarks.trim(),
                                            phone.trim(),
                                            paymentMethod,
                                            cashChangeNote.trim()
                                        )
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("confirm_order_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                val ctaText = if (paymentMethod == PaymentMethod.CARD) {
                                    "Payer par carte · ${formatEur(total)}"
                                } else {
                                    "Commander (liquide) · ${formatEur(total)}"
                                }
                                Text(ctaText, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Text(
                            text = "Après validation, vous serez dirigé vers le suivi et le chat direct avec votre livreur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun CartLineCard(
    entry: CartItemWithProduct,
    onUpdateQty: (Long) -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BroxeProductImage(
                imageRef = entry.product.imageRef,
                contentDescription = entry.product.title,
                modifier = Modifier
                    .size(width = 76.dp, height = 96.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.product.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Taille ${entry.cartItem.size} · ${entry.cartItem.color}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatEur(entry.product.priceEur * entry.cartItem.quantity),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateQty(entry.cartItem.quantity - 1L) }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Moins", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${entry.cartItem.quantity}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = { onUpdateQty(entry.cartItem.quantity + 1L) },
                                enabled = entry.cartItem.quantity < entry.product.stock
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Plus", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Retirer du panier",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentOptionCard(
    method: PaymentMethod,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_option_${method.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
            )
            Icon(
                imageVector = icon,
                contentDescription = method.labelFr,
                tint = if (method == PaymentMethod.CASH) BroxeEmerald else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = method.labelFr,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = method.subtitleFr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
