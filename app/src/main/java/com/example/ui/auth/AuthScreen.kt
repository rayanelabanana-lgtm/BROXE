package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccessCodeType
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion

@Composable
fun AuthScreen(
    onAuthSuccess: (AccessCodeType, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showCodePanel by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(AccessCodeType.CLIENT) }
    var secretCode by remember { mutableStateOf("") }
    var revealCode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { onAuthSuccess(AccessCodeType.CLIENT, "") },
            onUnauthenticated = {}
        )
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_drop)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BroxeObsidian)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_drop,
            contentDescription = "Campagne BROXE",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.28f),
                        0.40f to Color.Black.copy(alpha = 0.58f),
                        1f to Color(0xFF0A0A0D).copy(alpha = 0.97f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "DROP 01 · PARIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(BroxeVermilion)
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFFEFEFE),
                        shadowElevation = 10.dp,
                        modifier = Modifier.size(width = 118.dp, height = 140.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_broxe_logo_full),
                            contentDescription = "Logo officiel BROXE",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(4.dp)
                            .background(BroxeVermilion)
                    )
                    Text(
                        text = "Boutique exclusive à prix fixe. Paiement carte ou liquide, suivi GPS et chat direct avec le livreur.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                // Expandable secret access code selector (Éditeur / Livreur)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = BroxeVermilion,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Accès équipe par code secret",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                            TextButton(
                                onClick = {
                                    showCodePanel = !showCodePanel
                                    if (showCodePanel) {
                                        if (selectedRole == AccessCodeType.CLIENT) {
                                            selectedRole = AccessCodeType.EDITOR
                                        }
                                    } else {
                                        selectedRole = AccessCodeType.CLIENT
                                        secretCode = ""
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("toggle_access_code_button")
                            ) {
                                Text(
                                    text = if (showCodePanel) "Masquer" else "Entrer un code",
                                    color = BroxeVermilion,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        AnimatedVisibility(visible = showCodePanel) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RoleCodeTab(
                                        label = "Éditeur",
                                        icon = Icons.Rounded.Verified,
                                        selected = selectedRole == AccessCodeType.EDITOR,
                                        onClick = { selectedRole = AccessCodeType.EDITOR },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("login_role_editor")
                                    )
                                    RoleCodeTab(
                                        label = "Livreur",
                                        icon = Icons.Rounded.LocalShipping,
                                        selected = selectedRole == AccessCodeType.COURIER,
                                        onClick = { selectedRole = AccessCodeType.COURIER },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("login_role_courier")
                                    )
                                }

                                OutlinedTextField(
                                    value = secretCode,
                                    onValueChange = { secretCode = it; errorMessage = null },
                                    label = {
                                        Text(
                                            if (selectedRole == AccessCodeType.COURIER) "Code secret Livreur"
                                            else "Code secret Créateur / Éditeur"
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = if (revealCode) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { revealCode = !revealCode }) {
                                            Icon(
                                                imageVector = if (revealCode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Afficher ou masquer le code",
                                                tint = Color.White.copy(alpha = 0.8f)
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = BroxeVermilion,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                        focusedLabelColor = Color.White,
                                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
                                        cursorColor = BroxeVermilion
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_secret_code_input")
                                )
                                Text(
                                    text = if (selectedRole == AccessCodeType.COURIER) {
                                        "Débloque l'Espace Livreur (positions clients & chat de livraison)."
                                    } else {
                                        "Partagé par le créateur pour publier des vêtements, modifier les stocks et les drops."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.70f)
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = BroxeVermilion.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFCFC4),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (showCodePanel && selectedRole != AccessCodeType.CLIENT && secretCode.trim().length < 4) {
                            errorMessage = "Saisissez le code secret fourni par le créateur (min. 4 caractères)."
                            return@Button
                        }
                        errorMessage = null
                        isLoading = true
                        val pendingRole = if (showCodePanel) selectedRole else AccessCodeType.CLIENT
                        val pendingCode = if (showCodePanel) secretCode.trim() else ""
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess(pendingRole, pendingCode)
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                isLoading = false
                                errorMessage = "Connexion annulée. Sélectionnez un compte Google pour entrer."
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF7F5F2),
                        contentColor = BroxeObsidian
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = BroxeObsidian,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Google",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when {
                                showCodePanel && selectedRole == AccessCodeType.COURIER -> "Entrer en Livreur (Google)"
                                showCodePanel && selectedRole == AccessCodeType.EDITOR -> "Entrer en Éditeur (Google)"
                                else -> "Continuer avec Google"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Text(
                    text = "Client : entrez sans code • Créateur principal : reconnu automatiquement",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.58f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun RoleCodeTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BroxeVermilion else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, if (selected) BroxeVermilion else Color.White.copy(alpha = 0.22f)),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = Color.White
            )
        }
    }
}
