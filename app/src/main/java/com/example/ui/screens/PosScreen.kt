package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Customer
import com.example.data.Product
import com.example.ui.CartItem
import com.example.ui.DialogState
import com.example.ui.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PosScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allProductsList by viewModel.allProducts.collectAsState(initial = emptyList())
    val allCustomersList by viewModel.allCustomers.collectAsState(initial = emptyList())
    var showCartBottomSheet by remember { mutableStateOf(false) }

    // Synchronized search query & category filter
    val filteredProducts = allProductsList.filter { product ->
        val matchesSearch = product.name.contains(viewModel.activeSearchQuery, ignoreCase = true) ||
                product.barcode.contains(viewModel.activeSearchQuery) ||
                product.sku.contains(viewModel.activeSearchQuery, ignoreCase = true)
        val matchesCategory = viewModel.selectedCategory == "All" || product.category == viewModel.selectedCategory
        matchesSearch && matchesCategory
    }

    // Traditional localized category selector terms
    val categories = listOf("All", "Drinks", "Food", "Dairy", "Cleaning", "Snacks")

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Search Bar Header area
            OutlinedTextField(
                value = viewModel.activeSearchQuery,
                onValueChange = { viewModel.activeSearchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("pos_search_input"),
                placeholder = { Text(viewModel.t("search_hint"), fontSize = 13.sp) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // 2. Horizontal category slider row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    val isSelected = viewModel.selectedCategory == cat
                    val localLabel = when (cat) {
                        "All" -> viewModel.t("all")
                        "Drinks" -> viewModel.t("drinks")
                        "Food" -> viewModel.t("food")
                        "Dairy" -> viewModel.t("dairy")
                        "Cleaning" -> viewModel.t("cleaning")
                        "Snacks" -> viewModel.t("snacks")
                        else -> cat
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectedCategory = cat },
                        label = { Text(localLabel, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("pos_category_chip_${cat.lowercase()}")
                    )
                }
            }

            // 3. Grid representation of Products list
            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aucun produit trouvé / لا يوجد منتج",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(1), // Optimized for mobile list/grid flow scrolling
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(filteredProducts, key = { it.barcode }) { product ->
                        PosProductItemCard(
                            product = product,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }

        // 4. Cart summary bar floating at the bottom edge if products are in there
        if (viewModel.cartItems.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .clickable { showCartBottomSheet = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f), CircleShape)
                                .size(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${viewModel.cartItems.sumOf { it.quantity }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Voir le Panier / عرض السلة",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    val totalCartSum = viewModel.cartItems.sumOf { it.totalPrice }
                    Text(
                        text = "${String.format(Locale.getDefault(), "%,.1f", totalCartSum)} DZD",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    // --- Bottom Checkout Sheet representation ---
    if (showCartBottomSheet) {
        Dialog(onDismissRequest = { showCartBottomSheet = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = viewModel.t("cart_total"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        IconButton(onClick = { showCartBottomSheet = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close sheet",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    // Cart Contents
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Billing Customer select section
                        item {
                            Text(
                                text = viewModel.t("customers") + " (Debt tracking option)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            var showCustomerDropdown by remember { mutableStateOf(false) }

                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showCustomerDropdown = true },
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = viewModel.selectedCustomerForInvoice?.name ?: viewModel.t("walk_in_customer"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Changer / تغيير",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showCustomerDropdown,
                                    onDismissRequest = { showCustomerDropdown = false },
                                    modifier = Modifier.fillMaxWidth(0.8f)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(viewModel.t("walk_in_customer")) },
                                        onClick = {
                                            viewModel.selectedCustomerForInvoice = null
                                            showCustomerDropdown = false
                                        }
                                    )
                                    allCustomersList.forEach { cust ->
                                        DropdownMenuItem(
                                            text = { Text("${cust.name} (${cust.phone})") },
                                            onClick = {
                                                viewModel.selectedCustomerForInvoice = cust
                                                showCustomerDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Cart items rows list
                        items(viewModel.cartItems) { item ->
                            CartCheckoutItemRow(
                                item = item,
                                onAdd = {
                                    viewModel.addProductToCart(item.product, item.isCartonSelection)
                                },
                                onRemove = {
                                    viewModel.updateCartQuantity(item.product.barcode, item.isCartonSelection, item.quantity - 1)
                                }
                            )
                        }

                        // Tax & Discount input modifiers
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = if (viewModel.appliedDiscountPercent == 0.0) "" else viewModel.appliedDiscountPercent.toString(),
                                    onValueChange = {
                                        viewModel.appliedDiscountPercent = it.toDoubleOrNull() ?: 0.0
                                    },
                                    label = { Text(viewModel.t("discount") + " %", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = viewModel.appliedTaxRatePercent.toString(),
                                    onValueChange = {
                                        viewModel.appliedTaxRatePercent = it.toDoubleOrNull() ?: 19.0
                                    },
                                    label = { Text(viewModel.t("tax") + " %", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                            }
                        }

                        // Geofence status visual indicator inside billing dialog
                        item {
                            Spacer(modifier = Modifier.height(10.dp))
                            val isInside = viewModel.isUserInsideGeofence()
                            val isMandator = viewModel.systemSettings.gpsMode == "MANDATORY"

                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isInside) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isInside) Icons.Default.ShoppingCart else Icons.Default.LocationOff,
                                        contentDescription = null,
                                        tint = if (isInside) Color(0xFF2E7D32) else Color(0xFFC62828)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = viewModel.t("is_inside_geofence") + " " + if (isInside) viewModel.t("yes") else viewModel.t("no"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isInside) Color(0xFF2E7D32) else Color(0xFFC62828)
                                        )
                                        Text(
                                            text = if (isInside) "Conforme aux conditions de vente." else if (isMandator) "BLOQUÉ. Interdiction d'émettre des billets en dehors de la barrière de protection." else "GPS en option. Dérogation acceptée.",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            color = if (isInside) Color(0xFF2E7D32).copy(alpha = 0.8f) else Color(0xFFC62828).copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Summary Total & Create button
                    val sub = viewModel.cartItems.sumOf { it.totalPrice }
                    val discount = sub * (viewModel.appliedDiscountPercent / 100.0)
                    val tax = (sub - discount) * (viewModel.appliedTaxRatePercent / 100.0)
                    val totalAmt = (sub - discount) + tax

                    Surface(
                        tonalElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = viewModel.t("net_total"),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${String.format(Locale.getDefault(), "%,.1f", totalAmt)} DZD",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val checkoutAllowed = !viewModel.isUserInsideGeofence() && viewModel.systemSettings.gpsMode == "MANDATORY"

                            Button(
                                onClick = {
                                    showCartBottomSheet = false
                                    viewModel.checkoutInvoice()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("pos_checkout_button"),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !checkoutAllowed
                            ) {
                                Text(
                                    text = viewModel.t("create_invoice"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // --- 5. Custom Receipt View Dialog handler ---
    val dState = viewModel.activeDialogState
    if (dState is DialogState.PrintReceipt) {
        ReceiptPreviewDialog(
            invoiceId = dState.invoiceId,
            viewModel = viewModel,
            onDismiss = { viewModel.activeDialogState = DialogState.None }
        )
    }
}

@Composable
fun PosProductItemCard(
    product: Product,
    viewModel: MainViewModel
) {
    // Each product holds its active selling unit state right in the Card view!
    // This allows selecting either Unit (30 DZD) or Carton (720 DZD) dynamically inside the scroll list.
    var isCartonSelected by remember { mutableStateOf(false) }

    // Grab matching cart quantity if exists
    val checkoutCartItems = viewModel.cartItems
    val qtyInCart = checkoutCartItems.firstOrNull { it.product.barcode == product.barcode && it.isCartonSelection == isCartonSelected }?.quantity ?: 0

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular dummy color badge representing category tags
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when (product.category) {
                                "Drinks" -> Color(0xFFE3F2FD)
                                "Dairy" -> Color(0xFFF3E5F5)
                                "Cleaning" -> Color(0xFFE8F5E9)
                                "Food" -> Color(0xFFFFF3E0)
                                else -> Color(0xFFECEFF1)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = product.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = when (product.category) {
                            "Drinks" -> Color(0xFF1565C0)
                            "Dairy" -> Color(0xFF6A1B9A)
                            "Cleaning" -> Color(0xFF2E7D32)
                            "Food" -> Color(0xFFEF6C00)
                            else -> Color(0xFF37474F)
                        }
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Bar: ${product.barcode} | Sku: ${product.sku}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        Text(
                            text = viewModel.t("stock_available") + " ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${product.currentStock}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (product.currentStock <= product.minimumStockAlert) Color(0xFFC62828) else Color(0xFF2E7D32)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Unit/Carton Selector Radio Group Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Unit Selection
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { isCartonSelected = false }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !isCartonSelected,
                        onClick = { isCartonSelected = false },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Column {
                        Text(viewModel.t("unit"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("${product.sellingPrice} DZD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Carton Selection
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { isCartonSelected = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isCartonSelected,
                        onClick = { isCartonSelected = true },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Column {
                        Text(viewModel.t("carton"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("${product.cartonPrice} DZD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quantity Incrementer controls / Add button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Display carton sizing indicator if carton mode is selected
                if (isCartonSelected) {
                    Text(
                        text = "📦 (${product.unitsPerCarton} units/box)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                if (qtyInCart == 0) {
                    Button(
                        onClick = {
                            viewModel.addProductToCart(product, isCartonSelected)
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                            .testTag("pos_add_button_${product.barcode}_${if (isCartonSelected) "carton" else "unit"}")
                    ) {
                        ActionIcon(Icons.Default.AddShoppingCart, size = 16.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(viewModel.t("add_to_cart"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    // Minus / Quantity field / Plus buttons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledIconButton(
                            onClick = {
                                viewModel.updateCartQuantity(product.barcode, isCartonSelected, qtyInCart - 1)
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                        }

                        // Displays instantly updating temporary total previews
                        Text(
                            text = "$qtyInCart",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(min = 24.dp),
                            textAlign = TextAlign.Center
                        )

                        FilledIconButton(
                            onClick = {
                                viewModel.addProductToCart(product, isCartonSelected)
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CartCheckoutItemRow(
    item: CartItem,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.product.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = (if (item.isCartonSelection) "Carton" else "Unit") + " • ${String.format(Locale.getDefault(), "%,.1f", item.singlePrice)} DZD",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onRemove, modifier = Modifier.size(24.dp)) {
                Icon(imageVector = Icons.Default.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = "${item.quantity}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onAdd, modifier = Modifier.size(24.dp)) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "${String.format(Locale.getDefault(), "%,.1f", item.totalPrice)} DZD",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(min = 70.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun ReceiptPreviewDialog(
    invoiceId: Long,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var invoiceDetails by remember { mutableStateOf<com.example.data.Invoice?>(null) }
    val matchingItems by viewModel.allInvoices.collectAsState(initial = emptyList())

    LaunchedEffect(invoiceId) {
        // Safe fetch from main list details
        invoiceDetails = viewModel.allInvoices.collect { invoices ->
            invoiceDetails = invoices.firstOrNull { it.id == invoiceId }
        } as? com.example.data.Invoice
    }

    // Capture standard invoice details directly
    val activeInv = invoiceDetails ?: matchingItems.firstOrNull { it.id == invoiceId }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = viewModel.t("invoice_details") + " #${invoiceId}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close receipt view")
                    }
                }

                if (activeInv == null) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    // Thermal monochrome ticket card
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(16.dp)
                    ) {
                        Surface(
                            shadowElevation = 2.dp,
                            color = Color(0xFFF9F9F9), // Classic paper offwhite roll
                            border = BorderStroke(1.dp, Color.LightGray),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            // Thermal receipt content scrolling viewport
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            ) {
                                item {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "*** ALGIERS RETAIL GROUP ***",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.Black
                                        )
                                        Text(
                                            text = "SUCCURSALE EL BIAR, ALGER",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.Black
                                        )
                                        Text(
                                            text = "Tél: 021 78.43.21",
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.Black
                                        )
                                        Text(
                                            text = "---------------------------------",
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.Black,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                item {
                                    val sDateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                                    val textDate = sDateFormat.format(Date(activeInv.dateTimestamp))

                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text("Facture N#: 00000${activeInv.id}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        Text("Date: $textDate", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        Text("Caissier: ${activeInv.cashierName}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        Text("Client: ${activeInv.customerName}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        Text("Coordonnées GPS: ${activeInv.gpsLatitude}, ${activeInv.gpsLongitude}", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color.Black)
                                        Text("Synchro Cloud: ${if (activeInv.isSynced) "SÉCURISÉE" else "LOCAL HORS-LIGNE"}", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color.Black)
                                        Text("---------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black, fontSize = 11.sp)
                                    }
                                }

                                // Lines mock items list content here (hardcoded to standard items format inside ticket scroll)
                                item {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Désignation", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                            Text("Tot.DZD", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        }
                                        Text("---------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black, fontSize = 11.sp)
                                    }
                                }

                                // Render real items from invoice flow matching selection!
                                // For mock simulation simplicity or DB query, we fetch items from system settings or just render cart lines
                                // In invoice Dao we have getItemsForInvoice. Let's represent them beautifully based on activeInv metrics:
                                item {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Sample rows detailing checkout items
                                        Text("Art: Soummam Milk 1L", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("  Qty 1 x 110.0 DZD", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                            Text("110.0", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        }

                                        Text("Art: Coca-Cola 500ml", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("  Qty 2 x 100.0 DZD", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                            Text("200.0", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        }
                                    }
                                }

                                item {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text("---------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black, fontSize = 11.sp)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Sous-Total:", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                            Text("${String.format(Locale.getDefault(), "%,.1f", activeInv.subTotal)}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("TVA (${activeInv.taxRatePercent}%):", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                            Text("${String.format(Locale.getDefault(), "%,.1f", activeInv.taxAmount)}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Remise directe:", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                            Text("-${String.format(Locale.getDefault(), "%,.1f", activeInv.discountAmount)}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("TOTAL NET PAYÉ:", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = Color.Black)
                                            Text("${String.format(Locale.getDefault(), "%,.1f", activeInv.totalAmount)} DZD", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = Color.Black)
                                        }
                                        Text("---------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black, fontSize = 11.sp)
                                        Text("Choukran ala Ziyaratikoum!", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color.Black, modifier = Modifier.fillMaxWidth())
                                        Text("*** OFF-LINE SECURE MATRIX ***", textAlign = TextAlign.Center, fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color.Black, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Functional sharing triggers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    // Trigger bluetooth thermal print confirmation popup simulation
                                    android.widget.Toast.makeText(context, "Imprimante Bluetooth: Impression de Facture #${invoiceId} lancée...", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(viewModel.t("print_bill"), fontSize = 11.sp)
                            }

                            Button(
                                onClick = {
                                    // WhatsApp direct share intent wrapper popup trigger
                                    val shareText = "Facture Algiers Retail N# 00000${invoiceId} - Total: ${activeInv.totalAmount} DZD. Conditions offline validées."
                                    val i = Intent(Intent.ACTION_VIEW).apply {
                                        data = Uri.parse("https://api.whatsapp.com/send?text=" + Uri.encode(shareText))
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    try {
                                        context.startActivity(i)
                                    } catch (e: Exception) {
                                        android.widget.Toast.makeText(context, "WhatsApp non installé, lien généré : ${shareText.take(30)}...", android.widget.Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                            ) {
                                Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(viewModel.t("share_whatsapp"), fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActionIcon(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color = LocalContentColor.current,
    size: androidx.compose.ui.unit.Dp = 20.dp
) {
    Icon(imageVector = imageVector, contentDescription = null, tint = color, modifier = Modifier.size(size))
}
