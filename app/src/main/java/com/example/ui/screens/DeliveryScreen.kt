package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DeliveryMessage
import com.example.data.OrderItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.formatEur
import com.example.data.safeOrderStatus
import com.example.data.safePaymentMethod
import com.example.ui.components.BroxeBrandBar
import com.example.ui.components.DeliveryMapCanvas
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.BroxeEmerald
import com.example.ui.theme.BroxeEmeraldSoft
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion

@Composable
fun DeliveryScreen(
    ordersState: UiState<List<OrderItem>>,
    activeOrder: OrderItem?,
    messages: List<DeliveryMessage>,
    canAccessCourierSpace: Boolean,
    onSelectOrder: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onShareClientGps: (Double, Double) -> Unit,
    onUpdateLandmarkNotes: (String) -> Unit,
    onOpenCourierSpace: () -> Unit,
    onGoToShop: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var chatDraft by remember { mutableStateOf("") }
    var editingLandmark by remember { mutableStateOf(false) }
    var landmarkDraft by remember(activeOrder?.id, activeOrder?.landmarkNotes) {
        mutableStateOf(activeOrder?.landmarkNotes ?: "")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val coords = readLastKnownLocation(context)
            if (coords != null) {
                onShareClientGps(coords.first, coords.second)
            } else {
                onNotify("Signal GPS indisponible pour le moment. Précisez vos repères dans le chat.")
            }
        } else {
            onNotify("Autorisation de localisation refusée. Indiquez votre adresse dans le chat.")
        }
    }

    val triggerShareGps = {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            val coords = readLastKnownLocation(context)
            if (coords != null) {
                onShareClientGps(coords.first, coords.second)
            } else {
                onNotify("Signal GPS indisponible pour le moment. Précisez vos repères dans le chat.")
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val quickClientChips = remember {
        listOf(
            "Je suis devant la porte",
            "Sonnez à l'interphone",
            "Portail noir à gauche",
            "Je descends dans 2 min",
            "Pouvez-vous m'appeler ?"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BroxeBrandBar(subtitle = "LOCALISATION & CHAT LIVREUR")

        if (canAccessCourierSpace) {
            Surface(
                onClick = onOpenCourierSpace,
                shape = RoundedCornerShape(14.dp),
                color = BroxeObsidian,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("delivery_open_courier_space_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = BroxeVermilion,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Ouvrir l'Espace Livreur",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Gérer les courses, localisations GPS et répondre en livreur",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                return@Column
            }

            is UiState.Error -> {
                EmptyStatePanel(
                    icon = Icons.Rounded.LocalShipping,
                    title = "Suivi indisponible",
                    message = ordersState.message,
                    modifier = Modifier.weight(1f)
                )
                return@Column
            }

            is UiState.Success -> {
                val orders = ordersState.data
                val order = activeOrder
                if (orders.isEmpty() || order == null) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.LocalShipping,
                        title = "Aucune livraison active",
                        message = "Passez une commande dans la boutique pour suivre la position du livreur et discuter directement avec lui pour le guider.",
                        actionLabel = "Explorer les vêtements",
                        onAction = onGoToShop,
                        modifier = Modifier.weight(1f)
                    )
                    return@Column
                }

                val status = safeOrderStatus(order.status)
                val payMethod = safePaymentMethod(order.paymentMethod)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Order switcher when multiple orders exist
                    if (orders.size > 1) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(orders, key = { it.id }) { o ->
                                    val selected = o.id == order.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectOrder(o.id) },
                                        label = { Text("${o.orderCode} · ${safeOrderStatus(o.status).labelFr}") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Live courier location map
                    item {
                        DeliveryMapCanvas(
                            order = order,
                            onShareGpsClick = triggerShareGps
                        )
                    }

                    // Step-by-step delivery status timeline
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Commande ${order.orderCode}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Surface(
                                        color = if (status == OrderStatus.DELIVERED) BroxeEmeraldSoft else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = status.labelFr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (status == OrderStatus.DELIVERED) BroxeEmerald else BroxeVermilion,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OrderStatus.entries.forEach { step ->
                                        val reached = step.stepIndex <= status.stepIndex
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (reached) BroxeVermilion else MaterialTheme.colorScheme.surfaceVariant
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (reached) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = step.labelFr,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = step.labelFr.split(" ").first(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = status.descriptionFr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Landmark & Payment Reminder Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Repères de livraison",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    if (status != OrderStatus.DELIVERED) {
                                        TextButton(
                                            onClick = { editingLandmark = !editingLandmark },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EditLocationAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (editingLandmark) "Annuler" else "Modifier")
                                        }
                                    }
                                }

                                Text(
                                    text = order.deliveryAddress,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (editingLandmark) {
                                    OutlinedTextField(
                                        value = landmarkDraft,
                                        onValueChange = { landmarkDraft = it },
                                        label = { Text("Précisez un repère pour le livreur") },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            onUpdateLandmarkNotes(landmarkDraft)
                                            editingLandmark = false
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Enregistrer les repères")
                                    }
                                } else {
                                    Text(
                                        text = order.landmarkNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    color = if (payMethod == PaymentMethod.CASH) BroxeEmeraldSoft else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (payMethod == PaymentMethod.CASH) Icons.Rounded.Payments else Icons.Rounded.CreditCard,
                                            contentDescription = payMethod.labelFr,
                                            tint = if (payMethod == PaymentMethod.CASH) BroxeEmerald else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        val paySummary = if (payMethod == PaymentMethod.CASH) {
                                            "À payer en liquide : ${formatEur(order.totalEur)}" +
                                                if (order.cashChangeNote.isNotBlank()) " · ${order.cashChangeNote}" else ""
                                        } else {
                                            "Carte bancaire enregistrée : ${formatEur(order.totalEur)}"
                                        }
                                        Text(
                                            text = paySummary,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (payMethod == PaymentMethod.CASH) BroxeEmerald else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Chat header
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Chat direct avec le livreur",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Espace dédié à l'orientation et à la remise du colis (sans négociation).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Messages
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(message = msg)
                    }

                    item { Spacer(Modifier.height(6.dp)) }
                }

                // Bottom Chat Quick Chips + Input Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickClientChips) { label ->
                                AssistChip(
                                    onClick = { onSendMessage(label) },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = chatDraft,
                                onValueChange = { chatDraft = it },
                                placeholder = {
                                    Text("Guider le livreur (code, rue, repère)…")
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("delivery_chat_input")
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (chatDraft.isNotBlank()) {
                                        onSendMessage(chatDraft)
                                        chatDraft = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .testTag("send_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Envoyer le message",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: DeliveryMessage) {
    val isCourier = message.senderRole == UserRole.COURIER.name
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isCourier) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            color = if (isCourier) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isCourier) 4.dp else 16.dp,
                bottomEnd = if (isCourier) 16.dp else 4.dp
            ),
            border = if (isCourier) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier.fillMaxWidth(0.82f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCourier) BroxeVermilion else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                )
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCourier) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
    return try {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val gps = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        val net = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        val best = gps ?: net ?: return null
        best.latitude to best.longitude
    } catch (_: Exception) {
        null
    }
}
