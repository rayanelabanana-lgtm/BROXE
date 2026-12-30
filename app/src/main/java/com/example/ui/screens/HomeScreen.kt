package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProductCategory
import com.example.data.ProductItem
import com.example.data.UiState
import com.example.data.formatEur
import com.example.data.safeCategory
import com.example.ui.components.BroxeBrandBar
import com.example.ui.components.BroxeProductImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FixedPriceBadge
import com.example.ui.components.NewDropBadge
import com.example.ui.components.StockPill
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion

@Composable
fun HomeScreen(
    productsState: UiState<List<ProductItem>>,
    filteredProducts: List<ProductItem>,
    selectedCategory: ProductCategory,
    searchQuery: String,
    cartCount: Int,
    isCreator: Boolean,
    onCategorySelected: (ProductCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onProductClick: (ProductItem) -> Unit,
    onCartClick: () -> Unit,
    onOpenCreatorStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BroxeBrandBar(
            subtitle = if (isCreator) "STUDIO CRÉATEUR ACTIF" else "BOUTIQUE OFFICIELLE",
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) onSearchQueryChange("")
                        },
                        modifier = Modifier.testTag("toggle_search_button")
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Rechercher un vêtement",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onCartClick,
                        modifier = Modifier.testTag("header_cart_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge(containerColor = BroxeVermilion, contentColor = Color.White) {
                                        Text("$cartCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = "Ouvrir le panier",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        )

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Rechercher un hoodie, veste, cargo…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Effacer la recherche")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("search_input")
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 28.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Editorial hero drop banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                HeroDropBanner(
                    newCount = (productsState as? UiState.Success)?.data?.count { it.newDrop } ?: 0,
                    onDiscoverClick = { onCategorySelected(ProductCategory.NEW) }
                )
            }

            // Creator exclusive quick banner
            if (isCreator) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        onClick = onOpenCreatorStudio,
                        shape = RoundedCornerShape(16.dp),
                        color = BroxeObsidian,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_creator_shortcut")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = BroxeVermilion,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Publier",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Espace Créateur",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Publier un vêtement, gérer le stock & les drops",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }
                            }
                            Text(
                                text = "GÉRER",
                                style = MaterialTheme.typography.labelMedium,
                                color = BroxeVermilion
                            )
                        }
                    }
                }
            }

            // Prominent Nouveautés horizontal showcase carousel
            val newDrops = (productsState as? UiState.Success)?.data?.filter { it.newDrop } ?: emptyList()
            if (newDrops.isNotEmpty() && searchQuery.isBlank() && selectedCategory == ProductCategory.ALL) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = BroxeVermilion,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Nouveautés · Drop",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Text(
                                text = "Voir tout",
                                style = MaterialTheme.typography.labelMedium,
                                color = BroxeVermilion,
                                modifier = Modifier
                                    .clickable { onCategorySelected(ProductCategory.NEW) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(newDrops, key = { "drop_${it.id}" }) { drop ->
                                NewDropShowcaseCard(
                                    product = drop,
                                    onClick = { onProductClick(drop) }
                                )
                            }
                        }
                    }
                }
            }

            // Fixed-price assurance strip
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Collection",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FixedPriceBadge()
                }
            }

            // Horizontal category filter chips
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ProductCategory.entries) { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { onCategorySelected(cat) },
                            label = {
                                Text(
                                    text = cat.labelFr,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)
                                )
                            },
                            leadingIcon = if (cat == ProductCategory.NEW) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = BroxeVermilion
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // Content states
            when (productsState) {
                is UiState.Loading -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                is UiState.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Checkroom,
                            title = "Chargement impossible",
                            message = productsState.message
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredProducts.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Checkroom,
                                title = if (productsState.data.isEmpty()) "Nouveau drop en préparation" else "Aucun vêtement trouvé",
                                message = if (productsState.data.isEmpty()) {
                                    if (isCreator) "Ouvrez le Studio Créateur pour publier votre premier vêtement."
                                    else "Le créateur BROXE n'a pas encore publié d'article dans ce drop. Revenez très vite !"
                                } else {
                                    "Essayez une autre catégorie ou effacez la recherche."
                                },
                                actionLabel = if (productsState.data.isEmpty() && isCreator) "Publier un vêtement" else null,
                                onAction = if (productsState.data.isEmpty() && isCreator) onOpenCreatorStudio else null
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                onClick = { onProductClick(product) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroDropBanner(
    newCount: Int,
    onDiscoverClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clickable(onClick = onDiscoverClick)
            .testTag("hero_drop_banner"),
        shape = RoundedCornerShape(22.dp),
        color = BroxeObsidian
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BroxeProductImage(
                imageRef = "preset:hero",
                contentDescription = "Nouveau Drop BROXE",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color(0xE60B0B0E),
                            0.62f to Color(0x990B0B0E),
                            1f to Color.Transparent
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = BroxeVermilion,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (newCount > 0) "NOUVEAUTÉS · $newCount PIÈCES" else "DROP EXCLUSIF",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "NOUVELLE\nCOLLECTION",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        letterSpacing = 1.sp,
                        lineHeight = 25.sp
                    ),
                    color = Color(0xFFF7F5F2)
                )
                Text(
                    text = "Pièces pensées par le créateur · Livraison suivie",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: ProductItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                BroxeProductImage(
                    imageRef = product.imageRef,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize()
                )
                if (product.newDrop) {
                    NewDropBadge(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                }
                if (product.stock <= 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "ÉPUISÉ",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = safeCategory(product.category).labelFr.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatEur(product.priceEur),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = product.colorName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (product.quality.isNotBlank()) {
                    Text(
                        text = product.quality,
                        style = MaterialTheme.typography.labelSmall,
                        color = BroxeVermilion,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val sizesLabel = product.sizesList().joinToString(" · ")
                Text(
                    text = "Tailles : $sizesLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                StockPill(stock = product.stock)
            }
        }
    }
}

@Composable
private fun NewDropShowcaseCard(
    product: ProductItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = BroxeObsidian,
        modifier = Modifier
            .width(236.dp)
            .testTag("showcase_drop_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 98.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                BroxeProductImage(
                    imageRef = product.imageRef,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NewDropBadge()
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.quality.isNotBlank()) {
                    Text(
                        text = product.quality,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = product.sizesList().joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = BroxeVermilion,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatEur(product.priceEur)} · ${product.stock} en stock",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF7F5F2),
                    maxLines = 1
                )
            }
        }
    }
}
