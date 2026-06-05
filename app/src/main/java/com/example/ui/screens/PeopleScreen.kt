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
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Customer
import com.example.data.Supplier
import com.example.ui.DialogState
import com.example.ui.MainViewModel

@Composable
fun PeopleScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Customers, 1 = Suppliers
    val allCustomersList by viewModel.allCustomers.collectAsState(initial = emptyList())
    val allSuppliersList by viewModel.allSuppliers.collectAsState(initial = emptyList())

    var activeProfileTargetId by remember { mutableStateOf<Long?>(null) }
    var inputDebtAdjustAmount by remember { mutableStateOf("") }
    var showDebtAdjustDialog by remember { mutableStateOf(false) }
    var showStatementViewerDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Sub-TAB selectors for Customers and Suppliers
            TabRow(
                selectedTabIndex = selectedSubTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text(viewModel.t("customers"), fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text(viewModel.t("suppliers"), fontWeight = FontWeight.Bold) }
                )
            }

            if (selectedSubTab == 0) {
                // Customers List view
                if (allCustomersList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Aucun client enregistré.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp)
                    ) {
                        items(allCustomersList, key = { it.id }) { customer ->
                            CustomerProfileCard(
                                customer = customer,
                                viewModel = viewModel,
                                onAdjustDebt = {
                                    activeProfileTargetId = customer.id
                                    inputDebtAdjustAmount = ""
                                    showDebtAdjustDialog = true
                                },
                                onStatement = {
                                    activeProfileTargetId = customer.id
                                    showStatementViewerDialog = true
                                },
                                onDelete = {
                                    viewModel.deleteCustomer(customer.id)
                                }
                            )
                        }
                    }
                }
            } else {
                // Suppliers List view
                if (allSuppliersList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Aucun fournisseur enregistré.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp)
                    ) {
                        items(allSuppliersList, key = { it.id }) { supplier ->
                            SupplierProfileCard(
                                supplier = supplier,
                                viewModel = viewModel,
                                onAdjustBalance = {
                                    activeProfileTargetId = supplier.id
                                    inputDebtAdjustAmount = ""
                                    // re-use debt adjustments dialog framework
                                    showDebtAdjustDialog = true
                                },
                                onDelete = {
                                    viewModel.deleteSupplier(supplier.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Add Floating Action Button trigger
        if (viewModel.activeUser?.role != com.example.data.UserRole.VIEWER) {
            FloatingActionButton(
                onClick = {
                    if (selectedSubTab == 0) {
                        viewModel.activeDialogState = DialogState.AddCustomer(null)
                    } else {
                        viewModel.activeDialogState = DialogState.AddSupplier(null)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .padding(bottom = 68.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Item Profile")
            }
        }
    }

    // --- Add Customer Profile Dialog modal ---
    val isDState = viewModel.activeDialogState
    if (isDState is DialogState.AddCustomer) {
        AddCustomerDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.activeDialogState = DialogState.None }
        )
    }

    // --- Add Supplier Profile Dialog modal ---
    if (isDState is DialogState.AddSupplier) {
        AddSupplierDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.activeDialogState = DialogState.None }
        )
    }

    // --- Direct Debt Tracing adjustment dialog ---
    if (showDebtAdjustDialog) {
        Dialog(onDismissRequest = { showDebtAdjustDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (selectedSubTab == 0) "Ajuster Dette Client" else "Enregistrer Règlement Fournisseur",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Text(
                        text = "Saisissez le montant de la transaction. Utilisez un signe négatif (-) pour marquer un remboursement / paiement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = inputDebtAdjustAmount,
                        onValueChange = { inputDebtAdjustAmount = it },
                        label = { Text("Montant (DZD)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDebtAdjustDialog = false }) {
                            Text(viewModel.t("cancel"))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val amt = inputDebtAdjustAmount.toDoubleOrNull() ?: 0.0
                                val target = activeProfileTargetId
                                if (target != null && amt != 0.0) {
                                    if (selectedSubTab == 0) {
                                        viewModel.adjustCustomerCredit(target, amt)
                                    } else {
                                        viewModel.adjustSupplierBalance(target, amt)
                                    }
                                }
                                showDebtAdjustDialog = false
                            }
                        ) {
                            Text(viewModel.t("save"))
                        }
                    }
                }
            }
        }
    }

    // --- Statement Account details sheet dialog ---
    if (showStatementViewerDialog) {
        val targetId = activeProfileTargetId
        val customerProfile = allCustomersList.firstOrNull { it.id == targetId }

        Dialog(onDismissRequest = { showStatementViewerDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.70f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = viewModel.t("customer_statement"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showStatementViewerDialog = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = null)
                        }
                    }

                    if (customerProfile == null) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text("Profil indisponible.")
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(16.dp)
                        ) {
                            // Header profile
                            Text(text = customerProfile.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(text = "Tél: ${customerProfile.phone}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "Adresse: ${customerProfile.address}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Spacer(modifier = Modifier.height(16.dp))

                            // Stats debt
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (customerProfile.creditBalance > 0.0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                                    else Color(0xFFE8F5E9)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = viewModel.t("debt_balance"), fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${customerProfile.creditBalance} DZD",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (customerProfile.creditBalance > 0) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Kشف و حركة المبيعات الأخيرة / Activité Historique",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Simulated records transactions list
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 8.dp)
                            ) {
                                item {
                                    StatementHistRow(date = "05/06/2026", details = "Facture #1002 - Achat Soummam / Coca-Cola", amount = 1420.0, balance = customerProfile.creditBalance)
                                }
                                item {
                                    StatementHistRow(date = "04/06/2026", details = "Règlement en Espèces - Place Audin", amount = -5000.0, balance = customerProfile.creditBalance + 5000)
                                }
                                item {
                                    StatementHistRow(date = "03/06/2026", details = "Facture #1001 - Solde initial reporté", amount = 18070.0, balance = customerProfile.creditBalance + 5000)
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
fun CustomerProfileCard(
    customer: Customer,
    viewModel: MainViewModel,
    onAdjustDebt: () -> Unit,
    onStatement: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = customer.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = customer.phone, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = customer.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                }

                // Delete profile for admin
                if (viewModel.activeUser?.role != com.example.data.UserRole.VIEWER) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Debt Summary Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFF3E0).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = viewModel.t("debt_balance"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${customer.creditBalance} DZD",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (customer.creditBalance > 0) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                    )
                }

                if (viewModel.activeUser?.role != com.example.data.UserRole.VIEWER) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onAdjustDebt,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Paid, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ajuster", fontSize = 11.sp)
                        }

                        Button(
                            onClick = onStatement,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Relevé", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SupplierProfileCard(
    supplier: Supplier,
    viewModel: MainViewModel,
    onAdjustBalance: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Default.Store, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = supplier.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(text = "Tél: ${supplier.phone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(text = "Dépôt: ${supplier.address}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }

                if (viewModel.activeUser?.role != com.example.data.UserRole.VIEWER) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = viewModel.t("outstanding_balance"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${supplier.outstandingBalance} DZD",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (supplier.outstandingBalance > 0.0) Color(0xFFE65100) else Color(0xFF2E7D32)
                    )
                }

                if (viewModel.activeUser?.role != com.example.data.UserRole.VIEWER) {
                    Button(
                        onClick = onAdjustBalance,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.height(32.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(imageVector = Icons.Default.LocalAtm, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Régler dette", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun StatementHistRow(
    date: String,
    details: String,
    amount: Double,
    balance: Double
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .border(1.dp, Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(text = date, style = MaterialTheme.typography.labelSmall, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${if (amount > 0) "+ " else ""}$amount DZD",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (amount > 0) Color(0xFFC62828) else Color(0xFF2E7D32)
                )
            }
            Text(text = details, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
            Text(text = "Solde progressif: $balance DZD", style = MaterialTheme.typography.labelSmall, color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
fun AddCustomerDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var debt by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Ajouter un Compte Client", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom du Client") }, modifier = Modifier.fillMaxWidth().testTag("cust_dialog_name"), singleLine = true)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Numéro Téléphone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Adresse géographique") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = debt, onValueChange = { debt = it }, label = { Text("Dette initiale (DZD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(viewModel.t("cancel")) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                viewModel.saveCustomer(
                                    Customer(
                                        name = name,
                                        phone = phone,
                                        address = address,
                                        creditBalance = debt.toDoubleOrNull() ?: 0.0
                                    )
                                )
                            }
                        },
                        modifier = Modifier.testTag("cust_dialog_save")
                    ) {
                        Text(viewModel.t("save"))
                    }
                }
            }
        }
    }
}

@Composable
fun AddSupplierDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Créer Fiche Fournisseur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Raison Sociale / Nom") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Adresse / Dépôt") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = balance, onValueChange = { balance = it }, label = { Text("Solde Impayé Initial (DZD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(viewModel.t("cancel")) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                viewModel.saveSupplier(
                                    Supplier(
                                        name = name,
                                        phone = phone,
                                        address = address,
                                        outstandingBalance = balance.toDoubleOrNull() ?: 0.0
                                    )
                                )
                            }
                        }
                    ) {
                        Text(viewModel.t("save"))
                    }
                }
            }
        }
    }
}
