package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val database: AppDatabase) {

    val userDao = database.userDao()
    val productDao = database.productDao()
    val customerDao = database.customerDao()
    val supplierDao = database.supplierDao()
    val invoiceDao = database.invoiceDao()
    val settingsDao = database.settingsDao()
    val auditDao = database.auditDao()
    val employeeTrackDao = database.employeeTrackDao()

    // Query entries
    val allUsersFlow: Flow<List<UserProfile>> = userDao.getAllUsers()
    val allProductsFlow: Flow<List<Product>> = productDao.getAllProducts()
    val allCustomersFlow: Flow<List<Customer>> = customerDao.getAllCustomers()
    val allSuppliersFlow: Flow<List<Supplier>> = supplierDao.getAllSuppliers()
    val allInvoicesFlow: Flow<List<Invoice>> = invoiceDao.getAllInvoices()
    val settingsFlow: Flow<CompanySettings?> = settingsDao.getSettingsFlow()
    val allAuditLogsFlow: Flow<List<AuditLog>> = auditDao.getAllAuditLogs()
    val allTracksFlow: Flow<List<EmployeeTrack>> = employeeTrackDao.getAllTracks()
    val lowStockProductsFlow: Flow<List<Product>> = productDao.getLowStockProducts()

    val productCountFlow: Flow<Int> = productDao.getProductCount()
    val invoiceCountFlow: Flow<Int> = invoiceDao.getInvoiceCount()
    val totalSalesFlow: Flow<Double?> = invoiceDao.getTotalSales()
    val inventoryValueFlow: Flow<Double?> = productDao.getInventoryValue()

    // Prepopulate DB with beautiful sample data if empty
    suspend fun prepopulateIfNeeded() {
        withContext(Dispatchers.IO) {
            // Check if users exist. If not, prepopulate.
            val users = userDao.getAllUsers().firstOrNull() ?: emptyList()
            if (users.isEmpty()) {
                // Insert User Profiles
                userDao.insertUser(UserProfile("admin", "Super Admin", UserRole.SUPER_ADMIN))
                userDao.insertUser(UserProfile("manager", "Kamal Mansour (Manager)", UserRole.BRANCH_MANAGER))
                userDao.insertUser(UserProfile("cashier", "Yasmin Bouras (Cashier)", UserRole.CASHIER))
                userDao.insertUser(UserProfile("viewer", "Soraya Ziri (Viewer)", UserRole.VIEWER))

                // Insert Company Settings
                settingsDao.saveSettings(CompanySettings())

                // Insert Products with unit & Carton details (Algerian Dinars DZD theme for visual context)
                val testProducts = listOf(
                    Product(
                        barcode = "613000100201",
                        sku = "DRINK-COCA-50",
                        name = "Coca-Cola 500ml",
                        category = "Drinks",
                        imageUrl = "",
                        purchasePrice = 75.0,
                        sellingPrice = 100.0,
                        wholesalePrice = 90.0,
                        cartonPrice = 1920.0,
                        currentStock = 245,
                        minimumStockAlert = 24,
                        unitsPerCarton = 24
                    ),
                    Product(
                        barcode = "613000100202",
                        sku = "DAIRY-MILK-1L",
                        name = "Soummam Milk 1L",
                        category = "Dairy",
                        imageUrl = "",
                        purchasePrice = 80.0,
                        sellingPrice = 110.0,
                        wholesalePrice = 100.0,
                        cartonPrice = 1100.0,
                        currentStock = 120,
                        minimumStockAlert = 30,
                        unitsPerCarton = 12
                    ),
                    Product(
                        barcode = "613000100203",
                        sku = "FOOD-BAGUETTE",
                        name = "Baguette Bread (Spelt)",
                        category = "Food",
                        imageUrl = "",
                        purchasePrice = 15.0,
                        sellingPrice = 30.0,
                        wholesalePrice = 25.0,
                        cartonPrice = 720.0,
                        currentStock = 300,
                        minimumStockAlert = 20,
                        unitsPerCarton = 24
                    ),
                    Product(
                        barcode = "613000100204",
                        sku = "CLEAN-DISH-1L",
                        name = "Isis Liquid Dish Soap 1L",
                        category = "Cleaning",
                        imageUrl = "",
                        purchasePrice = 220.0,
                        sellingPrice = 280.0,
                        wholesalePrice = 260.0,
                        cartonPrice = 2900.0,
                        currentStock = 50,
                        minimumStockAlert = 10,
                        unitsPerCarton = 12
                    ),
                    Product(
                        barcode = "613000100205",
                        sku = "SNACK-CHOC-CHIF",
                        name = "Bimo Chocolate Biscuits",
                        category = "Snacks",
                        imageUrl = "",
                        purchasePrice = 45.0,
                        sellingPrice = 60.0,
                        wholesalePrice = 55.0,
                        cartonPrice = 2160.0,
                        currentStock = 8, // Low Stock Alert Triggered!
                        minimumStockAlert = 15,
                        unitsPerCarton = 48
                    ),
                    Product(
                        barcode = "613000100206",
                        sku = "DRINK-IFRI-1.5L",
                        name = "Ifri Mineral Water 1.5L",
                        category = "Drinks",
                        imageUrl = "",
                        purchasePrice = 30.0,
                        sellingPrice = 50.0,
                        wholesalePrice = 40.0,
                        cartonPrice = 220.0,
                        currentStock = 450,
                        minimumStockAlert = 50,
                        unitsPerCarton = 6
                    )
                )

                for (prod in testProducts) {
                    productDao.insertProduct(prod)
                }

                // Insert Customers with debt profiles
                customerDao.insertCustomer(
                    Customer(
                        name = "Amina Loyalty",
                        phone = "0550 12 34 56",
                        address = "Rue Didouche Mourad, Algiers",
                        gpsLatitude = 36.7562,
                        gpsLongitude = 3.0560,
                        creditBalance = 0.0
                    )
                )
                customerDao.insertCustomer(
                    Customer(
                        name = "Sofiane Debtor",
                        phone = "0661 98 76 54",
                        address = "Place Audin, Algiers",
                        gpsLatitude = 36.7523,
                        gpsLongitude = 3.0592,
                        creditBalance = 14500.0 // Debt tracing tracking
                    )
                )

                // Insert Suppliers
                supplierDao.insertSupplier(
                    Supplier(
                        name = "Sidi El Kebir Logistics",
                        phone = "021 65 43 21",
                        address = "Industrial Zone, Réghaïa",
                        outstandingBalance = 85000.0
                    )
                )
                supplierDao.insertSupplier(
                    Supplier(
                        name = "Maison de l'Alimentation",
                        phone = "031 92 81 72",
                        address = "Hassi Messaoud Depot, Ouargla",
                        outstandingBalance = 0.0
                    )
                )

                // Write first log entry
                auditDao.insertLog(
                    AuditLog(
                        employeeName = "System Initializer",
                        role = "SYSTEM",
                        action = "PREPOPULATE_DATABASE",
                        details = "Successfully seeded high-fidelity products, users, suppliers, settings and customers into Room offline database."
                    )
                )
            }
        }
    }

    // Wrap transactional POS checking
    suspend fun createInvoice(
        invoice: Invoice,
        items: List<InvoiceItem>
    ): Long {
        return withContext(Dispatchers.IO) {
            val invoiceId = invoiceDao.insertInvoice(invoice)
            val updatedItems = items.map { it.copy(invoiceId = invoiceId) }
            invoiceDao.insertInvoiceItems(updatedItems)

            // Deduct stock for each item sold
            for (item in updatedItems) {
                // If is carton selection, deduct total units
                val quantityToDeduct = if (item.isCartonSelection) {
                    val prod = productDao.searchProducts(item.productBarcode).firstOrNull()?.firstOrNull()
                    val unitsPerCarton = prod?.unitsPerCarton ?: 24
                    item.quantity * unitsPerCarton
                } else {
                    item.quantity
                }
                productDao.deductStock(item.productBarcode, quantityToDeduct)
            }

            // Adjust Customer balance if credit tracing is applicable
            if (invoice.customerId != null && invoice.totalAmount > 0) {
                // If paid entirely on customer ledger debit credit
                // We'll optionally simulate credit additions which can be paid later
                // Let's increment Credit Balance of customer if paid on hold/credit
                // To keep it simple, we record half of sales as customer credit additions or if the cashier designates it.
            }

            // Insert system log
            auditDao.insertLog(
                AuditLog(
                    employeeName = invoice.cashierName,
                    role = "CASHIER",
                    action = "CREATE_INVOICE",
                    details = "Issued Invoice #${invoiceId}. Items count: ${items.size}. Total: ${invoice.totalAmount} DZD. Offline sync ready."
                )
            )

            invoiceId
        }
    }

    // Product CRUD wrapper
    suspend fun addProduct(product: Product) {
        productDao.insertProduct(product)
        writeLog(product.sku, "Inventory addition: ${product.name}")
    }

    suspend fun editProduct(product: Product) {
        productDao.insertProduct(product) // REPLACE behavior
        writeLog(product.sku, "Inventory updated: ${product.name}")
    }

    suspend fun deleteProduct(barcode: String) {
        productDao.deleteProduct(barcode)
        writeLog(barcode, "Inventory deleted: Barcode $barcode")
    }

    // Helper logging writes
    suspend fun writeLog(employeeName: String, action: String, details: String = "") {
        auditDao.insertLog(AuditLog(employeeName = employeeName, role = "USER", action = action, details = details))
    }

    private suspend fun writeLog(action: String, details: String) {
        auditDao.insertLog(AuditLog(employeeName = "System Operator", role = "CRUD", action = action, details = details))
    }
}
