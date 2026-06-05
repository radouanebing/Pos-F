package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// User Profile Roles
enum class UserRole {
    SUPER_ADMIN,
    BRANCH_MANAGER,
    CASHIER,
    VIEWER
}

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val username: String,
    val fullName: String,
    val role: UserRole,
    val branchId: String = "Main Branch",
    val isActive: Boolean = true
)

// Product Entity
@Entity(tableName = "products")
data class Product(
    @PrimaryKey val barcode: String, // Unique barcode
    val sku: String,
    val name: String,
    val category: String, // Drinks, Food, Dairy, Cleaning, Snacks, etc.
    val imageUrl: String = "",
    val purchasePrice: Double,
    val sellingPrice: Double,
    val wholesalePrice: Double,
    val cartonPrice: Double,
    val currentStock: Int,
    val minimumStockAlert: Int,
    val unitsPerCarton: Int = 24
)

// Customer Entity
@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val address: String,
    val gpsLatitude: Double = 0.0,
    val gpsLongitude: Double = 0.0,
    val creditBalance: Double = 0.0 // Debt tracking
)

// Supplier Entity
@Entity(tableName = "suppliers")
data class Supplier(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val address: String,
    val outstandingBalance: Double = 0.0
)

// Invoice (Sales Receipt)
@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateTimestamp: Long = System.currentTimeMillis(),
    val customerId: Long? = null,
    val customerName: String = "Walk-in Customer",
    val cashierName: String,
    val subTotal: Double,
    val taxRatePercent: Double,
    val taxAmount: Double,
    val discountAmount: Double,
    val totalAmount: Double,
    val gpsLatitude: Double = 0.0,
    val gpsLongitude: Double = 0.0,
    val isSynced: Boolean = false,
    val geofenceStatus: String = "OK" // OK, Bypass, Outside (Geofenced Status Log)
)

// Invoice Item details
@Entity(tableName = "invoice_items")
data class InvoiceItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val productBarcode: String,
    val productName: String,
    val isCartonSelection: Boolean, // True if Carton was sold, false if single Unit was sold
    val quantity: Int,
    val unitPriceSold: Double,
    val itemTotal: Double
)

// GPS Logs / Employee Route History
@Entity(tableName = "employee_tracks")
data class EmployeeTrack(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeName: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val isInvoiceTriggered: Boolean = false
)

// System & Branch Settings
@Entity(tableName = "company_settings")
data class CompanySettings(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "Algiers Retail Group",
    val gpsMode: String = "OPTIONAL", // MANDATORY, OPTIONAL, EMPLOYEE_TRACKING
    val branchLatitude: Double = 36.7538, // Coordinates for Algiers Grand post
    val branchLongitude: Double = 3.0588,
    val allowedRadiusMeters: Double = 1000.0, // Restricted Radius Zone
    val autoSyncEnabled: Boolean = true,
    val isFirebaseConnected: Boolean = false
)

// Audit Logs
@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val employeeName: String,
    val role: String,
    val action: String,
    val details: String
)
