package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DeliveryMessage
import com.example.data.OrderItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.formatEur
import com.example.data.safeOrderStatus
import com.example.data.safePaymentMethod
import com.example.ui.components.DeliveryMapCanvas
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.BroxeEmerald
import com.example.ui.theme.BroxeEmeraldSoft
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion

@Composable
fun CourierSpaceScreen(
    ordersState: UiState<List<OrderItem>>,
    activeOrder: OrderItem?,
    messages: List<DeliveryMessage>,
    onBack: () -> Unit,
    onSelectOrder: (String) -> Unit,
    onClaimOrder: (OrderItem) -> Unit,
    onUpdateOrderStatus: (OrderItem, OrderStatus) -> Unit,
    onUpdateCourierProgress: (OrderItem, Double) -> Unit,
    onShareCourierGps: (OrderItem, Double, Double) -> Unit,
    onSendCourierMessage: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDetail by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }

    BackHandler {
        if (showDetail) showDetail = false else onBack()
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val order = activeOrder
        if (ok && order != null) {
            val coords = readCourierLastLocation(context)
            if (coords != null) onShareCourierGps(order, coords.first, coords.second)
            else onNotify("Signal GPS indisponible pour le moment.")
        } else if (!ok) {
            onNotify("Autorisation de localisation refusée.")
        }
    }

    val triggerCourierGps: (OrderItem) -> Unit = { order ->
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            val coords = readCourierLastLocation(context)
            if (coords != null) onShareCourierGps(order, coords.first, coords.second)
            else onNotify("Signal GPS indisponible pour le moment.")
        } else {
            gpsLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val quickChips = remember {
        listOf("J'arrive dans 5 min", "Je suis garé en face", "Pouvez-vous ouvrir ?", "Colis déposé / remis !")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Dedicated dark courier header
            Surface(color = BroxeObsidian, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (showDetail) showDetail = false else onBack() },
                        modifier = Modifier.testTag("courier_space_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFEFEFE),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_broxe_emblem),
                            contentDescription = "Logo BROXE",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ESPACE LIVREUR",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = if (showDetail && activeOrder != null) {
                                "Course ${activeOrder.orderCode} · ${activeOrder.clientName}"
                            } else {
                                "Positions clients, itinéraires & chat de livraison"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    Surface(color = BroxeVermilion, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "PRO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }

            when (ordersState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }

                is UiState.Error -> EmptyStatePanel(
                    icon = Icons.Rounded.LocalShipping,
                    title = "Accès indisponible",
                    message = ordersState.message,
                    modifier = Modifier.weight(1f)
                )

                is UiState.Success -> {
                    val orders = ordersState.data
                    if (orders.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.LocalShipping,
                            title = "Aucune course en attente",
                            message = "Dès qu'un client valide une commande BROXE, son adresse, ses repères et le chat apparaîtront ici.",
                            modifier = Modifier.weight(1f)
                        )
                    } else if (!showDetail || activeOrder == null) {
                        // List of ALL deliveries with addresses, cash amount, and status
                        val activeCount = orders.count { safeOrderStatus(it.status) != OrderStatus.DELIVERED }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CourierStatBox("À livrer", "$activeCount", BroxeVermilion, Modifier.weight(1f))
                                    CourierStatBox("Total courses", "${orders.size}", BroxeObsidian, Modifier.weight(1f))
                                }
                            }

                            items(orders, key = { it.id }) { order ->
                                val st = safeOrderStatus(order.status)
                                val pay = safePaymentMethod(order.paymentMethod)
                                Surface(
                                    onClick = {
                                        onSelectOrder(order.id)
                                        showDetail = true
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("courier_order_card_${order.orderCode}")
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
                                                text = "${order.orderCode} · ${order.clientName}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Surface(
                                                color = if (st == OrderStatus.DELIVERED) BroxeEmeraldSoft else MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = st.labelFr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (st == OrderStatus.DELIVERED) BroxeEmerald else BroxeVermilion,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BroxeVermilion, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(order.deliveryAddress, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text(
                                            text = "Repères : ${order.landmarkNotes}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (order.clientLat != null && order.clientLng != null) {
                                            Text(
                                                text = "GPS client : ${"%.5f".format(order.clientLat)}, ${"%.5f".format(order.clientLng)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BroxeEmerald
                                            )
                                        }

                                        Surface(
                                            color = if (pay == PaymentMethod.CASH) BroxeEmeraldSoft else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (pay == PaymentMethod.CASH) Icons.Rounded.Payments else Icons.Rounded.CreditCard,
                                                    contentDescription = null,
                                                    tint = if (pay == PaymentMethod.CASH) BroxeEmerald else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (pay == PaymentMethod.CASH) {
                                                        "À encaisser : ${formatEur(order.totalEur)}" +
                                                            if (order.cashChangeNote.isNotBlank()) " · ${order.cashChangeNote}" else ""
                                                    } else {
                                                        "Carte enregistrée · ${formatEur(order.totalEur)}"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (pay == PaymentMethod.CASH) BroxeEmerald else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                onSelectOrder(order.id)
                                                showDetail = true
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = BroxeObsidian),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            Text("Voir la localisation & chatter avec le client", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Detail view: Location map + GPS + Claim/Status + Call + Chat with client
                        val order = activeOrder
                        val status = safeOrderStatus(order.status)

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                DeliveryMapCanvas(
                                    order = order,
                                    onShareGpsClick = { triggerCourierGps(order) }
                                )
                            }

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
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = order.clientName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = order.deliveryAddress,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "Repères : ${order.landmarkNotes}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val dialIntent = Intent(
                                                        Intent.ACTION_DIAL,
                                                        Uri.parse("tel:${order.clientPhone}")
                                                    )
                                                    context.startActivity(dialIntent)
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = "Appeler", modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Appeler")
                                            }
                                        }

                                        if (status == OrderStatus.CONFIRMED || status == OrderStatus.PREPARING) {
                                            Button(
                                                onClick = { onClaimOrder(order) },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = BroxeVermilion),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("claim_delivery_button")
                                            ) {
                                                Text("Prendre en charge cette livraison", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }

                                        Text(
                                            text = "Avancement sur l'itinéraire (${(order.courierProgress * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Slider(
                                            value = order.courierProgress.toFloat().coerceIn(0.05f, 1f),
                                            onValueChange = { onUpdateCourierProgress(order, it.toDouble()) },
                                            valueRange = 0.05f..1f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = BroxeVermilion,
                                                activeTrackColor = BroxeVermilion
                                            )
                                        )

                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(OrderStatus.entries) { st ->
                                                Button(
                                                    onClick = { onUpdateOrderStatus(order, st) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (st == status) BroxeVermilion else MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = if (st == status) Color.White else MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Text(st.labelFr, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Discussion avec ${order.clientName}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            items(messages, key = { it.id }) { msg ->
                                val isCourierMsg = msg.senderRole == UserRole.COURIER.name
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isCourierMsg) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        color = if (isCourierMsg) BroxeObsidian else MaterialTheme.colorScheme.surface,
                                        border = if (isCourierMsg) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth(0.82f)
                                    ) {
                                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            Text(
                                                text = msg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCourierMsg) BroxeVermilion else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isCourierMsg) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Courier chat composer
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(quickChips) { chip ->
                                        AssistChip(
                                            onClick = { onSendCourierMessage(chip) },
                                            label = { Text(chip, style = MaterialTheme.typography.labelMedium) },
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
                                        placeholder = { Text("Écrire au client…") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("courier_chat_input")
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            if (chatDraft.isNotBlank()) {
                                                onSendCourierMessage(chatDraft)
                                                chatDraft = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(BroxeVermilion)
                                            .testTag("courier_send_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Envoyer",
                                            tint = Color.White,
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
    }
}

@Composable
private fun CourierStatBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@SuppressLint("MissingPermission")
private fun readCourierLastLocation(context: Context): Pair<Double, Double>? {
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
