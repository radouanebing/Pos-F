package com.example.ui

import com.example.data.Product

// Supported Languages
enum class AppLanguage {
    FRENCH, // LTR
    ARABIC  // RTL
}

// Current App Route Screens
enum class AppScreen {
    LOGIN,
    DASHBOARD,
    POS_SALES,
    INVENTORY,
    PEOPLE, // Customers & Suppliers
    SETTINGS // GPS & Security
}

// Cart Item state
data class CartItem(
    val product: Product,
    val isCartonSelection: Boolean, // True for Carton, False for single Unit
    val quantity: Int
) {
    val singlePrice: Double
        get() = if (isCartonSelection) product.cartonPrice else product.sellingPrice

    val totalPrice: Double
        get() = singlePrice * quantity
}

// Dialog States
sealed interface DialogState {
    object None : DialogState
    data class AddProduct(val product: Product? = null) : DialogState
    data class AddCustomer(val customerId: Long? = null) : DialogState
    data class AddSupplier(val supplierId: Long? = null) : DialogState
    data class InvoiceDetail(val invoiceId: Long) : DialogState
    data class PrintReceipt(val invoiceId: Long) : DialogState
}

// Localization Dictionary
object Localizer {
    private val fr = mapOf(
        "app_title" to "Enterprise POS & Stocks",
        "search_hint" to "Rechercher un produit, code-barres, SKU...",
        "dashboard" to "Tableau de Bord",
        "pos" to "Caisse POS",
        "inventory" to "Stocks",
        "people" to "Tiers",
        "settings" to "Paramètres",
        "customers" to "Clients",
        "suppliers" to "Fournisseurs",
        "daily_sales" to "Ventes du Jour",
        "monthly_sales" to "Ventes duMois",
        "profits" to "Bénéfices",
        "invoice_count" to "Factures",
        "product_count" to "Produits",
        "low_stock" to "En rupture/Alerte",
        "inventory_value" to "Valeur du Stock",
        "customer_count" to "Clients Actifs",
        "add_product" to "Ajouter Produit",
        "edit_product" to "Modifier Produit",
        "delete_product" to "Supprimer",
        "barcode" to "Code-barres",
        "sku" to "SKU",
        "name" to "Nom",
        "category" to "Catégorie",
        "purchase_price" to "Prix d'Achat",
        "selling_price" to "Prix de Vente (Unitaire)",
        "wholesale_price" to "Prix de Gros",
        "carton_price" to "Prix Carton",
        "stock" to "Stock",
        "min_stock_alert" to "Alerte Stock Min",
        "units_per_carton" to "Unités/Carton",
        "unit" to "Unité",
        "carton" to "Carton",
        "stock_available" to "Stock dispo: ",
        "add_to_cart" to "Ajouter au Panier",
        "cart_total" to "Total Panier",
        "tax" to "TVA",
        "discount" to "Remise",
        "net_total" to "Total Net",
        "create_invoice" to "Générer la Facture",
        "gps_tracking" to "Paramètres GPS & Tracker",
        "gps_mode" to "Mode GPS obligatoire",
        "gps_mandatory" to "Mandatoire (Vente bloquée hors zone)",
        "gps_optional" to "Optionnel (Sans restriction)",
        "employee_tracking" to "Suivi des employés en temps réel",
        "geofence_setup" to "Paramétrage Barrière Géographique",
        "branch_coords" to "Coordonnées de la Succursale",
        "radius_limit" to "Rayon autorisé (mètres)",
        "current_coords" to "Votre Position Simulée",
        "mock_gps_slider" to "Simulateur de Position (Reviewer Debug)",
        "is_inside_geofence" to "Dans la zone autorisée :",
        "yes" to "SÉCURISÉ (OUI)",
        "no" to "EXCLU (NON)",
        "role" to "Rôle",
        "user_profile" to "Profil Utilisateur",
        "logout" to "Se déconnecter",
        "language" to "Langue (Language)",
        "save" to "Enregistrer",
        "cancel" to "Annuler",
        "walk_in_customer" to "Client de passage",
        "debt_balance" to "Solde Dîme (Dette)",
        "outstanding_balance" to "Dette Fournisseur",
        "statements" to "Relevé de Compte",
        "print_bill" to "Imprimer Ticket Thermique",
        "share_whatsapp" to "Partager sur WhatsApp",
        "excel_export" to "Exporter Excel",
        "excel_import" to "Importer Excel",
        "all" to "Tous",
        "drinks" to "Boissons",
        "food" to "Alimentation",
        "dairy" to "Produits Laitiers",
        "cleaning" to "Entretien",
        "snacks" to "Snacks",
        "custom" to "Personnalisé",
        "role_super_admin" to "Super Administrateur",
        "role_branch_manager" to "Directeur de Succursale",
        "role_cashier" to "Caissier Principal",
        "role_viewer" to "Auditeur (Lecture seule)",
        "no_invoices" to "Aucune facture enregistrée.",
        "invoice_details" to "Détail de la Facture",
        "cashier" to "Caissier",
        "date" to "Date",
        "status" to "Statut",
        "synchronized" to "Synchronisé en temps réel (Cloud Firestore)",
        "network_status" to "Statut Réseau : Mode hors-ligne pris en charge",
        "mock_gps_tutorial" to "Glissez pour tester la barrière géofencing et voir les blocages de facturation.",
        "debt_tracking" to "Suivi de Dette",
        "customer_statement" to "Historique et relevés de compte",
        "audit_logs" to "Journaux d'Audit Sécurisés"
    )

    private val ar = mapOf(
        "app_title" to "نظام البيع وإدارة المخزون",
        "search_hint" to "البحث عن منتج، رمز شريطي، SKU...",
        "dashboard" to "لوحة التحكم",
        "pos" to "نقطة البيع POS",
        "inventory" to "المخزون والسلع",
        "people" to "العملاء والموردون",
        "settings" to "الإعدادات",
        "customers" to "الزبائن",
        "suppliers" to "الموردون",
        "daily_sales" to "مبيعات اليوم",
        "monthly_sales" to "مبيعات الشهر",
        "profits" to "الأرباح الصافية",
        "invoice_count" to "الفواتير الصادرة",
        "product_count" to "إجمالي المنتجات",
        "low_stock" to "تنبيهات انخفاض المخزون",
        "inventory_value" to "قيمة رأس المال",
        "customer_count" to "الزبائن النشطين",
        "add_product" to "إضافة منتج جديد",
        "edit_product" to "تعديل المنتج",
        "delete_product" to "حذف",
        "barcode" to "الرمز الشريطي",
        "sku" to "رمز SKU",
        "name" to "الاسم",
        "category" to "الفئة",
        "purchase_price" to "سعر الشراء",
        "selling_price" to "سعر البيع (مفرد)",
        "wholesale_price" to "سعر الجملة",
        "carton_price" to "سعر العلبة (الكرتون)",
        "stock" to "الكمية المتاحة",
        "min_stock_alert" to "حد تنبيه المخزون",
        "units_per_carton" to "عدد الوحدات في العلبة",
        "unit" to "وحدة فردية",
        "carton" to "علبة كاملة (كرتون)",
        "stock_available" to "المخزون المتاح: ",
        "add_to_cart" to "إضافة إلى السلة",
        "cart_total" to "مجموع السلة",
        "tax" to "الضريبة المضافة",
        "discount" to "الخصم المباشر",
        "net_total" to "المجموع الصافي",
        "create_invoice" to "تأكيد وإصدار الفاتورة",
        "gps_tracking" to "تتبع نظام GPS والموقع الميداني",
        "gps_mode" to "حالة إلزام الموقع",
        "gps_mandatory" to "إلزامي (منع البيع خارج النطاق)",
        "gps_optional" to "اختياري (البيع في أي مكان)",
        "employee_tracking" to "تتبع تحركات المندوبين والموظفين",
        "geofence_setup" to "المطابقة الجغرافية للفرع",
        "branch_coords" to "إحداثيات الفرع الرئيسي",
        "radius_limit" to "النطاق الجغرافي المسموح (بالمتر)",
        "current_coords" to "موقعك الافتراضي الحالي",
        "mock_gps_slider" to "محاكي الموقع الافتراضي للمراجعة",
        "is_inside_geofence" to "ضمن النطاق المسموح للفرع :",
        "yes" to "آمن ومطابق (نعم)",
        "no" to "خارج نطاق الحدود (لا)",
        "role" to "الصلاحية",
        "user_profile" to "ملف الموظف",
        "logout" to "تسجيل الخروج",
        "language" to "تغيير اللغة",
        "save" to "حفظ البيانات",
        "cancel" to "إلغاء",
        "walk_in_customer" to "زبون عابر",
        "debt_balance" to "ديون مستحقة للزبون",
        "outstanding_balance" to "مستحقات الموردين",
        "statements" to "كشف الحساب والديون",
        "print_bill" to "طباعة إيصال حراري بلوتوث",
        "share_whatsapp" to "مشاركة الفاتورة عبر واتساب",
        "excel_export" to "تصدير إلى Excel",
        "excel_import" to "استيراد من Excel",
        "all" to "الكل",
        "drinks" to "مشروبات",
        "food" to "مواد غذائية",
        "dairy" to "ألبان وأجبان",
        "cleaning" to "مواد تنظيف",
        "snacks" to "حلويات ومقرمشات",
        "custom" to "قسم مخصص",
        "role_super_admin" to "مدير عام كامل الصلاحية",
        "role_branch_manager" to "مدير الفرع الميداني",
        "role_cashier" to "صراف نقطة البيع الرئيسي",
        "role_viewer" to "مراقب مالي (عرض فقط)",
        "no_invoices" to "لا توجد فواتير مسجلة بعد.",
        "invoice_details" to "تفاصيل الفاتورة الصادرة",
        "cashier" to "الصراف المالي",
        "date" to "التاريخ",
        "status" to "الحالة",
        "synchronized" to "مزامنة لحظية سحابية (Cloud)",
        "network_status" to "شبكة الاتصال: يدعم الوضع دون اتصال",
        "mock_gps_tutorial" to "اسحب لمطابقة شروط النطاق الجغرافي أو اختبار القيود فوريا.",
        "debt_tracking" to "سجل الديون",
        "customer_statement" to "تاريخ الكشوفات والذمم المالية",
        "audit_logs" to "سجل الحماية والرقابة والتدقيق"
    )

    fun translate(key: String, language: AppLanguage): String {
        return if (language == AppLanguage.ARABIC) {
            ar[key] ?: fr[key] ?: key
        } else {
            fr[key] ?: key
        }
    }
}
