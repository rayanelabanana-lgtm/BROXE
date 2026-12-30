package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccessCodes
import com.example.data.OrderItem
import com.example.data.OrderStatus
import com.example.data.ProductCategory
import com.example.data.ProductImageResolver
import com.example.data.ProductItem
import com.example.data.RoleGrant
import com.example.data.UiState
import com.example.data.formatEur
import com.example.data.safeCategory
import com.example.data.safeOrderStatus
import com.example.data.serializeSizeStock
import com.example.ui.components.BroxeProductImage
import com.example.ui.components.NewDropBadge
import com.example.ui.components.StockPill
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion

@Composable
fun CreatorStudioScreen(
    productsState: UiState<List<ProductItem>>,
    ordersState: UiState<List<OrderItem>>,
    isOwnerCreator: Boolean,
    accessCodes: AccessCodes?,
    authorizedEditors: List<RoleGrant>,
    authorizedCouriers: List<RoleGrant>,
    isSubmitting: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSaveProduct: (ProductItem, onDone: () -> Unit) -> Unit,
    onAdjustStock: (ProductItem, Long) -> Unit,
    onToggleNewDrop: (ProductItem) -> Unit,
    onDeleteProduct: (ProductItem) -> Unit,
    onSaveAccessCodes: (String, String) -> Unit,
    onRevokeEditor: (String) -> Unit,
    onRevokeCourier: (String) -> Unit,
    onOpenCourierSpace: (() -> Unit)?,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Catalogue, 1 = Codes & Équipe
    var editorProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ProductItem?>(null) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val totalStock = products.sumOf { it.stock }
    val revenue = orders.sumOf { it.totalEur }
    val activeOrders = orders.count { safeOrderStatus(it.status) != OrderStatus.DELIVERED }
    val showingTeamTab = isOwnerCreator && selectedTab == 1

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!showingTeamTab) {
                FloatingActionButton(
                    onClick = {
                        editorProduct = ProductItem()
                        showEditor = true
                    },
                    containerColor = BroxeVermilion,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_publish_product")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Publier un vêtement")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("creator_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFEFEFE),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(38.dp)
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
                        text = "STUDIO CRÉATEUR",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isOwnerCreator) {
                            "Catalogue, stocks, drops & codes secrets d'équipe"
                        } else {
                            "Accès Éditeur · Publication & gestion du stock"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Owner-only 2-tab switcher
            if (isOwnerCreator) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Catalogue") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BroxeObsidian,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_tab_catalog")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Codes & Équipe") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BroxeVermilion,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_tab_team_codes")
                    )
                }
            }

            if (showingTeamTab) {
                CreatorTeamCodesTab(
                    accessCodes = accessCodes,
                    authorizedEditors = authorizedEditors,
                    authorizedCouriers = authorizedCouriers,
                    isSubmitting = isSubmitting,
                    onSaveAccessCodes = onSaveAccessCodes,
                    onRevokeEditor = onRevokeEditor,
                    onRevokeCourier = onRevokeCourier,
                    onOpenCourierSpace = onOpenCourierSpace,
                    onNotify = onNotify
                )
            } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // KPI Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile("Articles", "${products.size}", Modifier.weight(1f))
                        KpiTile("Stock total", "$totalStock", Modifier.weight(1f))
                        KpiTile("En cours", "$activeOrders", Modifier.weight(1f))
                        KpiTile("Ventes", "${revenue.toInt()} €", Modifier.weight(1f))
                    }
                }

                // Publish CTA banner
                item {
                    Button(
                        onClick = {
                            editorProduct = ProductItem()
                            showEditor = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BroxeObsidian,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("creator_publish_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Publier un nouveau vêtement", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Catalog management list
                item {
                    Text(
                        text = "Catalogue publié (${products.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                items(products, key = { it.id }) { product ->
                    CreatorProductRow(
                        product = product,
                        onAdjustStock = { delta -> onAdjustStock(product, delta) },
                        onToggleNew = { onToggleNewDrop(product) },
                        onEdit = {
                            editorProduct = product
                            showEditor = true
                        },
                        onDelete = { deleteCandidate = product }
                    )
                }
            }
            }
        }
    }

    if (showEditor && editorProduct != null) {
        ProductEditorSheet(
            initial = editorProduct!!,
            isSubmitting = isSubmitting,
            onDismiss = { showEditor = false; editorProduct = null },
            onSave = { updated ->
                onSaveProduct(updated) {
                    showEditor = false
                    editorProduct = null
                }
            }
        )
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Supprimer cet article ?") },
            text = { Text("« ${candidate.title} » sera retiré immédiatement de la boutique BROXE.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(candidate)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun KpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CreatorProductRow(
    product: ProductItem,
    onAdjustStock: (Long) -> Unit,
    onToggleNew: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BroxeProductImage(
                    imageRef = product.imageRef,
                    contentDescription = product.title,
                    modifier = Modifier
                        .size(width = 68.dp, height = 84.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = safeCategory(product.category).labelFr.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (product.newDrop) NewDropBadge()
                    }
                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${formatEur(product.priceEur)} · ${product.colorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (product.quality.isNotBlank()) {
                        Text(
                            text = product.quality,
                            style = MaterialTheme.typography.labelSmall,
                            color = BroxeVermilion
                        )
                    }
                    if (product.hasPerSizeStock()) {
                        val sizeSummary = product.sizeStockMap().entries
                            .joinToString(" · ") { "${it.key}:${it.value}" }
                        Text(
                            text = sizeSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StockPill(product.stock)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quick stock stepper
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onAdjustStock(-1L) }, enabled = product.stock > 0L) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Retirer 1 du stock", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "${product.stock}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(onClick = { onAdjustStock(1L) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Ajouter 1 au stock", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleNew) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Basculer Nouveauté",
                            tint = if (product.newDrop) BroxeVermilion else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Modifier l'article")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Supprimer l'article",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    initial: ProductItem,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProductItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editableCategories = remember {
        listOf(
            ProductCategory.HOODIES,
            ProductCategory.JACKETS,
            ProductCategory.PANTS,
            ProductCategory.TSHIRTS,
            ProductCategory.ACCESSORIES
        )
    }
    val allSizes = remember { listOf("XS", "S", "M", "L", "XL") }
    val qualityPresets = remember {
        listOf(
            "Coton bio 480g/m² · Premium",
            "Sergé épais 320g/m²",
            "Nylon technique déperlant",
            "Laine mélangée premium",
            "Série limitée numérotée"
        )
    }
    val fitPresets = remember {
        listOf(
            "Oversize — épaules tombantes",
            "Regular — prenez votre taille",
            "Relaxed — coupe ample",
            "Large droite — taille haute",
            "Ajustée"
        )
    }

    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(safeCategory(initial.category).takeIf { it in editableCategories } ?: ProductCategory.HOODIES) }
    var priceText by remember { mutableStateOf(if (initial.priceEur > 0) initial.priceEur.toString() else "") }
    var colorName by remember { mutableStateOf(initial.colorName.ifEmpty { "Noir" }) }
    var quality by remember { mutableStateOf(initial.quality.ifEmpty { "Coton bio 480g/m² · Premium" }) }
    var fitGuide by remember { mutableStateOf(initial.fitGuide.ifEmpty { "Oversize — épaules tombantes" }) }
    var description by remember { mutableStateOf(initial.description) }
    var details by remember { mutableStateOf(initial.details) }
    var isNewDrop by remember { mutableStateOf(initial.newDrop || initial.id.isBlank()) }
    var imageRef by remember { mutableStateOf(initial.imageRef.ifEmpty { "preset:hoodie" }) }
    var sizeQuantities by remember {
        mutableStateOf(
            if (initial.id.isNotBlank() && initial.hasPerSizeStock()) {
                initial.sizeStockMap()
            } else if (initial.id.isNotBlank()) {
                val active = initial.sizesList()
                val each = (initial.stock / active.size.coerceAtLeast(1)).coerceAtLeast(1L)
                active.associateWith { each }
            } else {
                mapOf("S" to 3L, "M" to 4L, "L" to 3L, "XL" to 2L)
            }
        )
    }
    val computedTotalStock = sizeQuantities.values.sum()
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageRef = uri.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial.id.isBlank()) "Publier un vêtement" else "Modifier l'article",
                style = MaterialTheme.typography.headlineSmall
            )

            // Image preview + Photo Picker
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BroxeProductImage(
                    imageRef = imageRef,
                    contentDescription = "Aperçu produit",
                    modifier = Modifier
                        .size(width = 78.dp, height = 98.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choisir une photo", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = "Ou sélectionnez un visuel studio :",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductImageResolver.presetChoices) { (key, label) ->
                    FilterChip(
                        selected = imageRef == key,
                        onClick = { imageRef = key },
                        label = { Text(label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; formError = null },
                label = { Text("Nom du vêtement *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(editableCategories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelFr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.replace(',', '.'); formError = null },
                    label = { Text("Prix fixe (€) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("editor_price_input")
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "STOCK TOTAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$computedTotalStock pièces",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            OutlinedTextField(
                value = colorName,
                onValueChange = { colorName = it },
                label = { Text("Couleur") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Quality / Fabric section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = quality,
                    onValueChange = { quality = it },
                    label = { Text("Qualité & matière (ex. Coton bio 480g/m²)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_quality_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(qualityPresets) { preset ->
                        FilterChip(
                            selected = quality == preset,
                            onClick = { quality = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // Fit / Sizing guide section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = fitGuide,
                    onValueChange = { fitGuide = it },
                    label = { Text("Coupe & guide des tailles") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_fit_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(fitPresets) { preset ->
                        FilterChip(
                            selected = fitGuide == preset,
                            onClick = { fitGuide = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // Sizes & Per-Size Quantity Matrix
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TAILLES & QUANTITÉS PAR TAILLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    allSizes.forEach { sz ->
                        val active = sz in sizeQuantities
                        FilterChip(
                            selected = active,
                            onClick = {
                                sizeQuantities = if (active && sizeQuantities.size > 1) {
                                    sizeQuantities - sz
                                } else if (!active) {
                                    sizeQuantities + (sz to 3L)
                                } else {
                                    sizeQuantities
                                }
                            },
                            label = { Text(sz) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BroxeObsidian,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                allSizes.filter { it in sizeQuantities }.forEach { sz ->
                    val qty = sizeQuantities[sz] ?: 0L
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Taille $sz",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        sizeQuantities = sizeQuantities + (sz to (qty - 1L).coerceAtLeast(0L))
                                    },
                                    enabled = qty > 0L
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Retirer 1 en taille $sz")
                                }
                                Text(
                                    text = "$qty",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                )
                                IconButton(
                                    onClick = {
                                        sizeQuantities = sizeQuantities + (sz to (qty + 1L).coerceAtMost(999L))
                                    }
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Ajouter 1 en taille $sz")
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text("Entretien & finitions") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Marquer comme Nouveauté (Drop)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Met l'article en avant dans la vitrine Nouveautés", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = isNewDrop, onCheckedChange = { isNewDrop = it })
            }

            if (formError != null) {
                Text(
                    text = formError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    val orderedMap = allSizes.filter { it in sizeQuantities }
                        .associateWith { (sizeQuantities[it] ?: 0L).coerceIn(0L, 10000L) }
                    val totalStock = orderedMap.values.sum()
                    when {
                        title.trim().length < 2 -> formError = "Indiquez un titre (min. 2 caractères)."
                        price == null || price <= 0.0 -> formError = "Indiquez un prix valide en euros."
                        else -> {
                            onSave(
                                initial.copy(
                                    title = title.trim(),
                                    category = category.name,
                                    priceEur = price,
                                    stock = totalStock,
                                    newDrop = isNewDrop,
                                    description = description.trim(),
                                    details = details.trim(),
                                    sizesCsv = orderedMap.keys.joinToString(","),
                                    sizeStockCsv = serializeSizeStock(orderedMap),
                                    quality = quality.trim(),
                                    fitGuide = fitGuide.trim(),
                                    colorName = colorName.trim().ifEmpty { "Noir" },
                                    imageRef = imageRef
                                )
                            )
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BroxeObsidian,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_product_button")
            ) {
                Text(
                    text = if (initial.id.isBlank()) "Publier dans BROXE" else "Enregistrer les modifications",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
