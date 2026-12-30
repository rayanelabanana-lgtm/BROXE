package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AccessCodes
import com.example.data.RoleGrant
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion
import kotlin.random.Random

@Composable
internal fun CreatorTeamCodesTab(
    accessCodes: AccessCodes?,
    authorizedEditors: List<RoleGrant>,
    authorizedCouriers: List<RoleGrant>,
    isSubmitting: Boolean,
    onSaveAccessCodes: (creatorCode: String, courierCode: String) -> Unit,
    onRevokeEditor: (String) -> Unit,
    onRevokeCourier: (String) -> Unit,
    onOpenCourierSpace: (() -> Unit)?,
    onNotify: (String) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var creatorCodeDraft by remember(accessCodes?.creatorCode) {
        mutableStateOf(accessCodes?.creatorCode ?: "")
    }
    var courierCodeDraft by remember(accessCodes?.courierCode) {
        mutableStateOf(accessCodes?.courierCode ?: "")
    }
    var revealCreator by remember { mutableStateOf(false) }
    var revealCourier by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick shortcut to Courier Space
        if (onOpenCourierSpace != null) {
            item {
                Surface(
                    onClick = onOpenCourierSpace,
                    shape = RoundedCornerShape(16.dp),
                    color = BroxeObsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_open_courier_space_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = BroxeVermilion,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Ouvrir l'Espace Livreur",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = "Voir les positions clients & chatter en tant que livreur",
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
        }

        // Secret Codes configuration card (owner only)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = BroxeVermilion,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Codes secrets d'accès",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Visibles uniquement par vous. Deux codes distincts obligatoires.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SecretCodeEditorField(
                        label = "Code Créateur / Éditeur",
                        helper = "Permet à une personne de confiance de publier les vêtements, stocks & drops.",
                        value = creatorCodeDraft,
                        revealed = revealCreator,
                        onValueChange = { creatorCodeDraft = it; validationError = null },
                        onToggleReveal = { revealCreator = !revealCreator },
                        onGenerate = {
                            creatorCodeDraft = generateSecretCode("BRX-C")
                            revealCreator = true
                            validationError = null
                        },
                        onCopy = {
                            if (creatorCodeDraft.isNotBlank()) {
                                clipboard.setText(AnnotatedString(creatorCodeDraft))
                                onNotify("Code Éditeur copié.")
                            }
                        },
                        testTag = "owner_creator_code_input"
                    )

                    SecretCodeEditorField(
                        label = "Code Livreur",
                        helper = "Débloque l'Espace Livreur (adresses, GPS clients & chat de livraison).",
                        value = courierCodeDraft,
                        revealed = revealCourier,
                        onValueChange = { courierCodeDraft = it; validationError = null },
                        onToggleReveal = { revealCourier = !revealCourier },
                        onGenerate = {
                            courierCodeDraft = generateSecretCode("BRX-L")
                            revealCourier = true
                            validationError = null
                        },
                        onCopy = {
                            if (courierCodeDraft.isNotBlank()) {
                                clipboard.setText(AnnotatedString(courierCodeDraft))
                                onNotify("Code Livreur copié.")
                            }
                        },
                        testTag = "owner_courier_code_input"
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            val cCode = creatorCodeDraft.trim()
                            val lCode = courierCodeDraft.trim()
                            when {
                                cCode.length !in 4..32 ->
                                    validationError = "Le code Éditeur doit contenir entre 4 et 32 caractères."
                                lCode.length !in 4..32 ->
                                    validationError = "Le code Livreur doit contenir entre 4 et 32 caractères."
                                cCode == lCode ->
                                    validationError = "Les deux codes secrets doivent être différents."
                                else -> onSaveAccessCodes(cCode, lCode)
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BroxeVermilion,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_access_codes_button")
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Enregistrer les codes secrets", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Authorized Editors list
        item {
            SectionHeader(
                icon = Icons.Rounded.AutoAwesome,
                title = "Éditeurs autorisés (${authorizedEditors.size})"
            )
        }
        if (authorizedEditors.isEmpty()) {
            item {
                EmptyTeamNotice("Aucun éditeur externe actif. Partagez le code Éditeur pour donner accès au catalogue.")
            }
        } else {
            items(authorizedEditors, key = { "ed_${it.id}" }) { grant ->
                RoleGrantRow(
                    grant = grant,
                    badgeLabel = "Éditeur",
                    onRevoke = { onRevokeEditor(grant.id) }
                )
            }
        }

        // Authorized Couriers list
        item {
            SectionHeader(
                icon = Icons.Rounded.LocalShipping,
                title = "Livreurs autorisés (${authorizedCouriers.size})"
            )
        }
        if (authorizedCouriers.isEmpty()) {
            item {
                EmptyTeamNotice("Aucun livreur actif. Partagez le code Livreur pour débloquer l'Espace Livreur.")
            }
        } else {
            items(authorizedCouriers, key = { "co_${it.id}" }) { grant ->
                RoleGrantRow(
                    grant = grant,
                    badgeLabel = "Livreur",
                    onRevoke = { onRevokeCourier(grant.id) }
                )
            }
        }
    }
}

@Composable
private fun SecretCodeEditorField(
    label: String,
    helper: String,
    value: String,
    revealed: Boolean,
    onValueChange: (String) -> Unit,
    onToggleReveal: () -> Unit,
    onGenerate: () -> Unit,
    onCopy: () -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            visualTransformation = if (revealed) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleReveal) {
                        Icon(
                            imageVector = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Afficher ou masquer"
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copier le code"
                        )
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onGenerate,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .padding(start = 8.dp)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Générer", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = BroxeVermilion, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun EmptyTeamNotice(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun RoleGrantRow(
    grant: RoleGrant,
    badgeLabel: String,
    onRevoke: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = grant.displayName.ifBlank { "Membre équipe" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "$badgeLabel · ID ${grant.id.take(8)}…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onRevoke,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonRemove,
                    contentDescription = "Révoquer l'accès",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Révoquer",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun generateSecretCode(prefix: String): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val suffix = buildString {
        repeat(6) { append(chars[Random.nextInt(chars.length)]) }
    }
    return "$prefix-$suffix"
}
