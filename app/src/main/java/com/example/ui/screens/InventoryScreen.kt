package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Product
import com.example.ui.DialogState
import com.example.ui.MainViewModel

@Composable
fun InventoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allProductsList by viewModel.allProducts.collectAsState(initial = emptyList())
    val lowStockList by viewModel.lowStockProducts.collectAsState(initial = emptyList())

    var inventorySearchQuery by remember { mutableStateOf("") }

    val filteredProducts = allProductsList.filter { product ->
        product.name.contains(inventorySearchQuery, ignoreCase = true) ||
                product.barcode.contains(inventorySearchQuery) ||
                product.sku.contains(inventorySearchQuery, ignoreCase = true) ||
                product.category.contains(inventorySearchQuery, ignoreCase = true)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Excel Quick Action Bar
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { viewModel.simulateExcelExport(context) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(viewModel.t("excel_export"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { viewModel.simulateExcelImport(context) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        enabled = viewModel.activeUser?.role != com.example.data.UserRole.VIEWER
                    ) {
                        Icon(imageVector = Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(viewModel.t("excel_import"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Search Bar Input
            OutlinedTextField(
                value = inventorySearchQuery,
                onValueChange = { inventorySearchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Filtrer le stock...", fontSize = 13.sp) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("Aucun élément de stock trouvé.", color = MaterialTheme.colorScheme.outline)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
                ) {
                    items(filteredProducts, key = { it.barcode }) { product ->
                        val isLowStock = product.currentStock <= product.minimumStockAlert
                        InventoryItemCard(
                            product = product,
                            isLowStock = isLowStock,
                            viewModel = viewModel,
                            onEdit = {
                                viewModel.activeDialogState = DialogState.AddProduct(product)
                            },
                            onDelete = {
                                viewModel.removeProduct(product.barcode)
                            }
                        )
                    }
                }
            }
        }

        // Floating Action Add Stock Button
        if (viewModel.activeUser?.role != com.example.data.UserRole.VIEWER) {
            FloatingActionButton(
                onClick = { viewModel.activeDialogState = DialogState.AddProduct(null) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .padding(bottom = 68.dp) // Offset navigation safety bars
                    .testTag("inventory_add_fab"),
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Product Icon")
            }
        }
    }

    // --- Product CRUD Add/Edit Dialog View ---
    val isDialogState = viewModel.activeDialogState
    if (isDialogState is DialogState.AddProduct) {
        ProductAddEditDialog(
            productToEdit = isDialogState.product,
            viewModel = viewModel,
            onDismiss = { viewModel.activeDialogState = DialogState.None }
        )
    }
}

@Composable
fun InventoryItemCard(
    product: Product,
    isLowStock: Boolean,
    viewModel: MainViewModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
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
                // Category circular indicator tag
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLowStock) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLowStock) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    } else {
                        Text(product.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Bar: ${product.barcode} | Sku: ${product.sku}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Cat: ${product.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Edit buttons
                if (viewModel.activeUser?.role != com.example.data.UserRole.VIEWER) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit selection", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete selection", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            // Pricing details breakdown grid row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "P.Achat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                    Text(text = "${product.purchasePrice} DZD", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                Column {
                    Text(text = "P.Vente (Unit)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                    Text(text = "${product.sellingPrice} DZD", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Column {
                    Text(text = "P.Gros", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                    Text(text = "${product.wholesalePrice} DZD", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFFF57C00))
                }
                Column {
                    Text(text = "P.Carton", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                    Text(text = "${product.cartonPrice} DZD", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF7B1FA2))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stock progress bars block
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isLowStock) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.08f)
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.08f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Stock : ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${product.currentStock} ${viewModel.t("unit")}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLowStock) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                    )
                }

                Text(
                    text = "Alerte de rupture : ${product.minimumStockAlert}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductAddEditDialog(
    productToEdit: Product?,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    var barcode by remember { mutableStateOf(productToEdit?.barcode ?: "") }
    var sku by remember { mutableStateOf(productToEdit?.sku ?: "") }
    var name by remember { mutableStateOf(productToEdit?.name ?: "") }
    var category by remember { mutableStateOf(productToEdit?.category ?: "Drinks") }
    var purchasePrice by remember { mutableStateOf(productToEdit?.purchasePrice?.toString() ?: "") }
    var sellingPrice by remember { mutableStateOf(productToEdit?.sellingPrice?.toString() ?: "") }
    var wholesalePrice by remember { mutableStateOf(productToEdit?.wholesalePrice?.toString() ?: "") }
    var cartonPrice by remember { mutableStateOf(productToEdit?.cartonPrice?.toString() ?: "") }
    var currentStock by remember { mutableStateOf(productToEdit?.currentStock?.toString() ?: "") }
    var minimumStockAlert by remember { mutableStateOf(productToEdit?.minimumStockAlert?.toString() ?: "") }
    var unitsPerCarton by remember { mutableStateOf(productToEdit?.unitsPerCarton?.toString() ?: "24") }

    val categories = listOf("Drinks", "Food", "Dairy", "Cleaning", "Snacks")
    var catExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Topic bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (productToEdit == null) viewModel.t("add_product") else viewModel.t("edit_product"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close edit pane", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }

                // Main editing scroll lists fields
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = { Text(viewModel.t("barcode")) },
                            modifier = Modifier.fillMaxWidth().testTag("product_dialog_barcode"),
                            singleLine = true,
                            enabled = productToEdit == null // Primary Key locked on edit
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = sku,
                            onValueChange = { sku = it },
                            label = { Text(viewModel.t("sku")) },
                            modifier = Modifier.fillMaxWidth().testTag("product_dialog_sku"),
                            singleLine = true
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(viewModel.t("name")) },
                            modifier = Modifier.fillMaxWidth().testTag("product_dialog_name"),
                            singleLine = true
                        )
                    }

                    item {
                        // Category Selection triggers dropdown details
                        ExposedDropdownMenuBox(
                            expanded = catExpanded,
                            onExpandedChange = { catExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(viewModel.t("category")) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = catExpanded,
                                onDismissRequest = { catExpanded = false }
                            ) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            category = cat
                                            catExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = purchasePrice,
                                onValueChange = { purchasePrice = it },
                                label = { Text(viewModel.t("purchase_price"), fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).testTag("product_dialog_purchase_price"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = sellingPrice,
                                onValueChange = { sellingPrice = it },
                                label = { Text(viewModel.t("selling_price"), fontSize = 10.sp) },
                                modifier = Modifier.weight(1f).testTag("product_dialog_selling_price"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = wholesalePrice,
                                onValueChange = { wholesalePrice = it },
                                label = { Text(viewModel.t("wholesale_price"), fontSize = 11.sp) },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = cartonPrice,
                                onValueChange = { cartonPrice = it },
                                label = { Text(viewModel.t("carton_price"), fontSize = 11.sp) },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = currentStock,
                                onValueChange = { currentStock = it },
                                label = { Text(viewModel.t("stock"), fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).testTag("product_dialog_stock"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = minimumStockAlert,
                                onValueChange = { minimumStockAlert = it },
                                label = { Text(viewModel.t("min_stock_alert"), fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).testTag("product_dialog_min_alert"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = unitsPerCarton,
                            onValueChange = { unitsPerCarton = it },
                            label = { Text(viewModel.t("units_per_carton")) },
                            modifier = Modifier.fillMaxWidth().testTag("product_dialog_units_carton"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                }

                // Action buttons footer area
                Surface(
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(viewModel.t("cancel"))
                        }

                        Button(
                            onClick = {
                                if (barcode.isNotBlank() && name.isNotBlank() && sku.isNotBlank()) {
                                    viewModel.saveProduct(
                                        Product(
                                            barcode = barcode,
                                            sku = sku,
                                            name = name,
                                            category = category,
                                            purchasePrice = purchasePrice.toDoubleOrNull() ?: 0.0,
                                            sellingPrice = sellingPrice.toDoubleOrNull() ?: 0.0,
                                            wholesalePrice = wholesalePrice.toDoubleOrNull() ?: 0.0,
                                            cartonPrice = cartonPrice.toDoubleOrNull() ?: 0.0,
                                            currentStock = currentStock.toIntOrNull() ?: 0,
                                            minimumStockAlert = minimumStockAlert.toIntOrNull() ?: 5,
                                            unitsPerCarton = unitsPerCarton.toIntOrNull() ?: 24
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                                .testTag("product_dialog_save_button")
                        ) {
                            Text(viewModel.t("save"))
                        }
                    }
                }
            }
        }
    }
}
