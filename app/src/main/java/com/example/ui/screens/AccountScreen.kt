package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AccessCodeType
import com.example.data.OrderItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatEur
import com.example.data.safeOrderStatus
import com.example.data.safePaymentMethod
import com.example.ui.components.BroxeBrandBar
import com.example.ui.theme.BroxeEmerald
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion

@Composable
fun AccountScreen(
    userEmail: String?,
    displayName: String?,
    userProfile: UserProfile?,
    isOwnerCreator: Boolean,
    canManageCatalog: Boolean,
    canAccessCourierSpace: Boolean,
    ordersState: UiState<List<OrderItem>>,
    isSubmitting: Boolean,
    onSaveProfile: (fullName: String, phone: String) -> Unit,
    onOpenCreatorStudio: () -> Unit,
    onOpenCourierSpace: () -> Unit,
    onRedeemAccessCode: (AccessCodeType, String) -> Unit,
    onOpenOrderDelivery: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedName = userProfile?.fullName?.takeIf { it.isNotBlank() } ?: displayName ?: "Client BROXE"
    var nameDraft by remember(resolvedName) { mutableStateOf(resolvedName) }
    var phoneDraft by remember(userProfile?.phone) { mutableStateOf(userProfile?.phone ?: "") }

    var selectedCodeRole by remember(canManageCatalog, canAccessCourierSpace) {
        mutableStateOf(
            when {
                !canAccessCourierSpace -> AccessCodeType.COURIER
                else -> AccessCodeType.EDITOR
            }
        )
    }
    var secretCodeDraft by remember { mutableStateOf("") }
    var revealCode by remember { mutableStateOf(false) }
    var codeError by remember { mutableStateOf<String?>(null) }

    val hasElevatedRole = isOwnerCreator || canManageCatalog || canAccessCourierSpace
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()

    val roleSubtitle = when {
        isOwnerCreator -> "Créateur principal · Contrôle total & codes secrets"
        canManageCatalog && canAccessCourierSpace -> "Éditeur catalogue & Livreur autorisé"
        canManageCatalog -> "Éditeur autorisé · Publication & stocks activés"
        canAccessCourierSpace -> "Livreur autorisé · Espace courses activé"
        else -> "Client BROXE · Prix fixe & livraison suivie"
    }
    val topBarSubtitle = when {
        isOwnerCreator -> "COMPTE CRÉATEUR"
        canManageCatalog -> "COMPTE ÉDITEUR"
        canAccessCourierSpace -> "COMPTE LIVREUR"
        else -> "ESPACE CLIENT"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BroxeBrandBar(subtitle = topBarSubtitle)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Account header card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (hasElevatedRole) BroxeObsidian else MaterialTheme.colorScheme.surface,
                    border = if (hasElevatedRole) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(if (hasElevatedRole) BroxeVermilion else MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profil",
                                tint = if (hasElevatedRole) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (hasElevatedRole) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (hasElevatedRole) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Accès vérifié",
                                        tint = BroxeVermilion,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = userEmail ?: "Compte Google connecté",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasElevatedRole) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = roleSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasElevatedRole) BroxeVermilion else BroxeEmerald
                            )
                        }
                    }
                }
            }

            // Creator / Editor Studio Card
            if (canManageCatalog) {
                item {
                    Surface(
                        onClick = onOpenCreatorStudio,
                        shape = RoundedCornerShape(18.dp),
                        color = BroxeVermilion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_creator_studio_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Ouvrir le Studio Créateur",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (isOwnerCreator) {
                                            "Catalogue, stocks, drops & gestion des codes secrets"
                                        } else {
                                            "Publier des vêtements, modifier le stock et les drops"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.90f)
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
            }

            // Dedicated Courier Space Card
            if (canAccessCourierSpace) {
                item {
                    Surface(
                        onClick = onOpenCourierSpace,
                        shape = RoundedCornerShape(18.dp),
                        color = BroxeObsidian,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_courier_space_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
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
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Ouvrir l'Espace Livreur",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Localisations clients, itinéraires, appels & chat livreur",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f)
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
            }

            // Secret access code redemption card (for clients or single-role collaborators)
            if (!isOwnerCreator && !(canManageCatalog && canAccessCourierSpace)) {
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
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = BroxeVermilion,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Activer un accès par code secret",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "Vous avez reçu un code secret du créateur ? Saisissez-le ici pour débloquer l'espace Éditeur ou Livreur.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!canManageCatalog) {
                                    FilterChip(
                                        selected = selectedCodeRole == AccessCodeType.EDITOR,
                                        onClick = { selectedCodeRole = AccessCodeType.EDITOR; codeError = null },
                                        label = { Text("Éditeur") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BroxeVermilion,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("account_code_role_editor")
                                    )
                                }
                                if (!canAccessCourierSpace) {
                                    FilterChip(
                                        selected = selectedCodeRole == AccessCodeType.COURIER,
                                        onClick = { selectedCodeRole = AccessCodeType.COURIER; codeError = null },
                                        label = { Text("Livreur") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BroxeObsidian,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("account_code_role_courier")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = secretCodeDraft,
                                onValueChange = { secretCodeDraft = it; codeError = null },
                                label = {
                                    Text(
                                        if (selectedCodeRole == AccessCodeType.COURIER) "Code secret Livreur"
                                        else "Code secret Créateur / Éditeur"
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (revealCode) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { revealCode = !revealCode }) {
                                        Icon(
                                            imageVector = if (revealCode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Afficher ou masquer le code"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_secret_code_input")
                            )
                            if (codeError != null) {
                                Text(
                                    text = codeError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Button(
                                onClick = {
                                    val cleaned = secretCodeDraft.trim()
                                    if (cleaned.length < 4) {
                                        codeError = "Saisissez au moins 4 caractères."
                                    } else {
                                        onRedeemAccessCode(selectedCodeRole, cleaned)
                                        secretCodeDraft = ""
                                    }
                                },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BroxeObsidian,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("account_redeem_code_button")
                            ) {
                                Text("Valider le code", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Editable contact details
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
                            text = "Coordonnées de livraison",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            label = { Text("Nom complet") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneDraft,
                            onValueChange = { phoneDraft = it },
                            label = { Text("Téléphone") },
                            placeholder = { Text("06 12 34 56 78") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSaveProfile(nameDraft, phoneDraft) },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_profile_button")
                        ) {
                            Text("Enregistrer", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Order history
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (canAccessCourierSpace) "Courses & commandes (${orders.size})" else "Mes commandes (${orders.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (orders.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Aucune commande enregistrée pour le moment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    Surface(
                        onClick = { onOpenOrderDelivery(order.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${order.orderCode} · ${formatEur(order.totalEur)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${safePaymentMethod(order.paymentMethod).labelFr} · ${safeOrderStatus(order.status).labelFr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = order.deliveryAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Ouvrir le suivi",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Sign-out button
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Se déconnecter",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
