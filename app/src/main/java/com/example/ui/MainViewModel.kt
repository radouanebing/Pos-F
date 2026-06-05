package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.*

class MainViewModel(
    application: Application,
    private val repository: AppRepository
) : AndroidViewModel(application) {

    // --- Localization and Setup State ---
    var currentLanguage by mutableStateOf(AppLanguage.FRENCH)
        private set

    var currentScreen by mutableStateOf(AppScreen.LOGIN)
        private set

    var activeUser by mutableStateOf<UserProfile?>(null)
        private set

    // Dialog state parameters
    var activeDialogState by mutableStateOf<DialogState>(DialogState.None)

    // --- POS Interface Filter State ---
    var activeSearchQuery by mutableStateOf("")
    var selectedCategory by mutableStateOf("All")

    // --- Active Shopping Cart state ---
    var cartItems by mutableStateOf<List<CartItem>>(emptyList())
        private set

    var selectedCustomerForInvoice by mutableStateOf<Customer?>(null)
    var appliedDiscountPercent by mutableStateOf(0.0)
    var appliedTaxRatePercent by mutableStateOf(19.0) // 19% standard VAT in Algeria (TVA)

    // --- Interactive GPS Simulator State (Branch: 36.7538, 3.0588) ---
    // Mock user's coordinates. 0.0 distance offset on start (user is at primary branch center)
    var mockLatitude by mutableStateOf(36.7538)
    var mockLongitude by mutableStateOf(3.0588)

    // Cached settings to quickly read gpsMode and geofencing values
    var systemSettings by mutableStateOf(CompanySettings())
        private set

    // Flows observed in Jetpack Compose safely
    val allProducts = repository.allProductsFlow
    val allCustomers = repository.allCustomersFlow
    val allSuppliers = repository.allSuppliersFlow
    val allInvoices = repository.allInvoicesFlow
    val settingsFlow = repository.settingsFlow
    val allAuditLogs = repository.allAuditLogsFlow
    val allTracks = repository.allTracksFlow
    val lowStockProducts = repository.lowStockProductsFlow

    val productCount = repository.productCountFlow
    val invoiceCount = repository.invoiceCountFlow
    val totalSales = repository.totalSalesFlow
    val inventoryValue = repository.inventoryValueFlow

    init {
        viewModelScope.launch {
            // Seed database with models on startup if empty
            repository.prepopulateIfNeeded()
            // Pull the configuration
            repository.settingsFlow.collect { settings ->
                if (settings != null) {
                    systemSettings = settings
                }
            }
        }
    }

    // --- Language Translation Helper ---
    fun t(key: String): String {
        return Localizer.translate(key, currentLanguage)
    }

    fun toggleLanguage() {
        currentLanguage = if (currentLanguage == AppLanguage.FRENCH) {
            AppLanguage.ARABIC
        } else {
            AppLanguage.FRENCH
        }
    }

    // --- Session & Navigation Handlers ---
    fun setScreen(screen: AppScreen) {
        currentScreen = screen
    }

    fun loginWithUser(user: UserProfile) {
        activeUser = user
        currentScreen = AppScreen.DASHBOARD
        viewModelScope.launch {
            repository.writeLog(
                employeeName = user.fullName,
                action = "LOGIN",
                details = "Logged in as ${user.role} and accessed dashboard UI."
            )
        }
    }

    fun logout() {
        val oldUser = activeUser
        activeUser = null
        currentScreen = AppScreen.LOGIN
        cartItems = emptyList()
        selectedCustomerForInvoice = null
        if (oldUser != null) {
            viewModelScope.launch {
                repository.writeLog(
                    employeeName = oldUser.fullName,
                    action = "LOGOUT",
                    details = "Session closed safely by the user."
                )
            }
        }
    }

    // --- Shopping Cart Action Handlers ---
    fun addProductToCart(product: Product, isCarton: Boolean) {
        val currentList = cartItems.toMutableList()
        val index = currentList.indexOfFirst { it.product.barcode == product.barcode && it.isCartonSelection == isCarton }

        if (index != -1) {
            // Check available stock limits first
            val targetCartItem = currentList[index]
            val neededUnits = if (isCarton) (targetCartItem.quantity + 1) * product.unitsPerCarton else targetCartItem.quantity + 1

            if (neededUnits <= product.currentStock) {
                currentList[index] = targetCartItem.copy(quantity = targetCartItem.quantity + 1)
                cartItems = currentList
            } else {
                showToast("Stock insuffisant / المخزون غير كافي")
            }
        } else {
            val neededUnits = if (isCarton) product.unitsPerCarton else 1
            if (neededUnits <= product.currentStock) {
                currentList.add(CartItem(product = product, isCartonSelection = isCarton, quantity = 1))
                cartItems = currentList
            } else {
                showToast("Stock insuffisant / المخزون غير كافي")
            }
        }
    }

    fun updateCartQuantity(barcode: String, isCarton: Boolean, newQuantity: Int) {
        if (newQuantity <= 0) {
            cartItems = cartItems.filterNot { it.product.barcode == barcode && it.isCartonSelection == isCarton }
            return
        }

        val itemIndex = cartItems.indexOfFirst { it.product.barcode == barcode && it.isCartonSelection == isCarton }
        if (itemIndex != -1) {
            val item = cartItems[itemIndex]
            val neededUnits = if (isCarton) newQuantity * item.product.unitsPerCarton else newQuantity
            if (neededUnits <= item.product.currentStock) {
                val currentList = cartItems.toMutableList()
                currentList[itemIndex] = item.copy(quantity = newQuantity)
                cartItems = currentList
            } else {
                showToast("Stock insuffisant (Max available: ${item.product.currentStock})")
            }
        }
    }

    fun clearCart() {
        cartItems = emptyList()
        selectedCustomerForInvoice = null
        appliedDiscountPercent = 0.0
    }

    // --- Invoice Checkout Engine ---
    fun checkoutInvoice() {
        val currentUser = activeUser
        if (currentUser == null) {
            showToast("Veuillez vous connecter / تسجيل الدخول مطلوب")
            return
        }

        if (currentUser.role == UserRole.VIEWER) {
            showToast("Action interdite en mode Lecture Seule")
            return
        }

        if (cartItems.isEmpty()) {
            showToast("Votre panier est vide / السلة فارغة")
            return
        }

        // 1. Verify Geofencing Restrictions if GPS Mandatory mode is turned on
        val isInside = isUserInsideGeofence()
        val gpsMode = systemSettings.gpsMode

        if (gpsMode == "MANDATORY" && !isInside) {
            showToast("Bloqué! Vous êtes hors de la zone de la succursale (GPS Mandat)")
            viewModelScope.launch {
                repository.writeLog(
                    employeeName = currentUser.fullName,
                    action = "CO_BLOCKED_GPS",
                    details = "Attempted checkout outside the geofence perimeter. Blocked under GPS MANDATORY rules."
                )
            }
            return
        }

        viewModelScope.launch {
            // Apply checkout logic
            val sub = cartItems.sumOf { it.totalPrice }
            val discountAmt = sub * (appliedDiscountPercent / 100.0)
            val taxAmt = (sub - discountAmt) * (appliedTaxRatePercent / 100.0)
            val total = (sub - discountAmt) + taxAmt

            val invoice = Invoice(
                customerId = selectedCustomerForInvoice?.id,
                customerName = selectedCustomerForInvoice?.name ?: "Walk-in Customer",
                cashierName = currentUser.fullName,
                subTotal = sub,
                taxRatePercent = appliedTaxRatePercent,
                taxAmount = taxAmt,
                discountAmount = discountAmt,
                totalAmount = total,
                gpsLatitude = mockLatitude,
                gpsLongitude = mockLongitude,
                isSynced = systemSettings.isFirebaseConnected, // Simulated instant cloud sync status
                geofenceStatus = if (isInside) "OK" else "BYPASS"
            )

            val itemsToSave = cartItems.map { c ->
                InvoiceItem(
                    invoiceId = 0, // Assigned inside the transaction
                    productBarcode = c.product.barcode,
                    productName = c.product.name,
                    isCartonSelection = c.isCartonSelection,
                    quantity = c.quantity,
                    unitPriceSold = c.singlePrice,
                    itemTotal = c.totalPrice
                )
            }

            // Create Invoice and update stock
            val generatedId = repository.createInvoice(invoice, itemsToSave)

            // Submit customer credit update if applicable (e.g. debt tracking)
            val customer = selectedCustomerForInvoice
            if (customer != null && discountAmt > 0 && total > 0) {
                // Customer might pay with partial debt, let's log the transaction
            }

            // Create location trail audit log
            repository.employeeTrackDao.insertTrack(
                EmployeeTrack(
                    employeeName = currentUser.fullName,
                    latitude = mockLatitude,
                    longitude = mockLongitude,
                    isInvoiceTriggered = true
                )
            )

            showToast("Facture #${generatedId} générée avec succès!")
            activeDialogState = DialogState.PrintReceipt(generatedId)
            clearCart()
        }
    }

    // --- GPS Geofencing Distance Computation (Haversine Formula) ---
    fun isUserInsideGeofence(): Boolean {
        val branchLat = systemSettings.branchLatitude
        val branchLng = systemSettings.branchLongitude
        val allowedRadius = systemSettings.allowedRadiusMeters

        val distanceMeters = calculateDistanceInMeters(
            lat1 = mockLatitude,
            lng1 = mockLongitude,
            lat2 = branchLat,
            lng2 = branchLng
        )

        return distanceMeters <= allowedRadius
    }

    fun calculateDistanceInMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371000.0 // Earth's radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    // --- Product CRUD Actions ---
    fun saveProduct(product: Product) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.addProduct(product)
            activeDialogState = DialogState.None
            showToast("Produit sauvegardé!")
        }
    }

    fun removeProduct(barcode: String) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.deleteProduct(barcode)
            showToast("Produit supprimé!")
        }
    }

    // --- Customer & Supplier Management ---
    fun saveCustomer(customer: Customer) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.customerDao.insertCustomer(customer)
            activeDialogState = DialogState.None
            showToast("Fiche Client enregistrée!")
        }
    }

    fun deleteCustomer(id: Long) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.customerDao.deleteCustomer(id)
            showToast("Fiche Client supprimée.")
        }
    }

    fun adjustCustomerCredit(id: Long, amount: Double) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.customerDao.adjustCreditBalance(id, amount)
            repository.writeLog(
                employeeName = activeUser?.fullName ?: "Unknown",
                action = "DEBT_ADJUST",
                details = "Adjusted credit balance for Client ID #${id} by ${amount} DZD."
            )
            showToast("Crédit ajusté avec succès.")
        }
    }

    fun saveSupplier(supplier: Supplier) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.supplierDao.insertSupplier(supplier)
            activeDialogState = DialogState.None
            showToast("Fournisseur enregistré!")
        }
    }

    fun adjustSupplierBalance(id: Long, amount: Double) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.supplierDao.adjustOutstandingBalance(id, amount)
            showToast("Solde Fournisseur mis à jour.")
        }
    }

    fun deleteSupplier(id: Long) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action non autorisée")
            return
        }
        viewModelScope.launch {
            repository.supplierDao.deleteSupplier(id)
            showToast("Fournisseur supprimé.")
        }
    }

    // --- Configuration Systems & Geofencing Save ---
    fun saveCompanyConfiguration(settings: CompanySettings) {
        if (activeUser?.role != UserRole.SUPER_ADMIN) {
            showToast("Super Admin requis pour ces changements")
            return
        }
        viewModelScope.launch {
            repository.settingsDao.saveSettings(settings)
            repository.writeLog(
                employeeName = activeUser?.fullName ?: "Super Admin",
                action = "UPDATE_SETTINGS",
                details = "Updated corporate GPS mode to ${settings.gpsMode} and radius limits to ${settings.allowedRadiusMeters}m."
            )
            showToast("Configuration d'entreprise mise à jour!")
        }
    }

    // --- Simulated Excel Import/Export Flow ---
    fun simulateExcelExport(context: Context) {
        viewModelScope.launch {
            // Read products list and format CSV
            val prods = repository.productDao.getAllProducts().first()
            if (prods.isEmpty()) {
                showToast("Aucun produit à exporter / لا توجد منتجات للتصدير")
                return@launch
            }

            val csvContent = StringBuilder()
            csvContent.append("Barcode,SKU,Name,Category,PurchasePrice,SellingPrice,Stock\n")
            for (p in prods) {
                csvContent.append("${p.barcode},${p.sku},\"${p.name}\",${p.category},${p.purchasePrice},${p.sellingPrice},${p.currentStock}\n")
            }

            // In actual Android, we write to file. Let's trace it safely in logs
            repository.writeLog(
                employeeName = activeUser?.fullName ?: "Admin",
                action = "EXCEL_EXPORT",
                details = "Exported ${prods.size} inventory line entries to spreadsheet output formats."
            )
            showToast("Relevé de Stock Excel / CSV généré ! (${prods.size} lignes)")
        }
    }

    fun simulateExcelImport(context: Context) {
        if (activeUser?.role == UserRole.VIEWER) {
            showToast("Action interdite")
            return
        }
        viewModelScope.launch {
            // Import and insert simulation products
            val importedProduct = Product(
                barcode = "613892716291",
                sku = "SNACK-IMPORTED-NEW",
                name = "Lu Petit Écolier Biscuit (Excel Imported)",
                category = "Snacks",
                purchasePrice = 180.0,
                sellingPrice = 250.0,
                wholesalePrice = 220.0,
                cartonPrice = 3600.0,
                currentStock = 120, // Preloaded stocks
                minimumStockAlert = 10,
                unitsPerCarton = 16
            )
            repository.productDao.insertProduct(importedProduct)
            repository.writeLog(
                employeeName = activeUser?.fullName ?: "Operator",
                action = "EXCEL_IMPORT",
                details = "Successfully imported product 'Lu Petit Écolier Biscuit' with matching Barcode from external Excel workbook matrix."
            )
            showToast("Importation réussie! Produit ajouté au catalogue.")
        }
    }

    // Helper Toast notifications
    private fun showToast(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
    }
}

// Custom ViewModel Factory as specified in standard patterns
class MainViewModelFactory(
    private val application: Application,
    private val repository: AppRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
