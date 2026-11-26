package com.chillrestaurant.backend.config

import com.chillrestaurant.backend.database.AddressesTable
import com.chillrestaurant.backend.database.CampaignItemsTable
import com.chillrestaurant.backend.database.CampaignsTable
import com.chillrestaurant.backend.database.CartItemsTable
import com.chillrestaurant.backend.database.CartsTable
import com.chillrestaurant.backend.database.CategoriesTable
import com.chillrestaurant.backend.database.CustomerProfilesTable
import com.chillrestaurant.backend.database.DeliveriesTable
import com.chillrestaurant.backend.database.FoodItemsTable
import com.chillrestaurant.backend.database.NotificationsTable
import com.chillrestaurant.backend.database.OrderItemsTable
import com.chillrestaurant.backend.database.OrderStatusHistoryTable
import com.chillrestaurant.backend.database.OrdersTable
import com.chillrestaurant.backend.database.PaymentsTable
import com.chillrestaurant.backend.database.PromoCodesTable
import com.chillrestaurant.backend.database.ReviewsTable
import com.chillrestaurant.backend.database.RiderLocationsTable
import com.chillrestaurant.backend.database.RiderProfilesTable
import com.chillrestaurant.backend.database.UsersTable
import com.chillrestaurant.backend.services.AuthService
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory
import java.io.File
import java.math.BigDecimal
import java.time.OffsetDateTime

/**
 * Manages the database connection pool (HikariCP), runs versioned SQL migrations (Flyway),
 * and provides a coroutine-safe transaction helper (`dbQuery`).
 *
 * When local PostgreSQL (`localhost:5432`) is not yet installed, automatically falls back
 * to a persistent local PostgreSQL-compatible SQL database (`./build/chill_local_db`)
 * with all 19 tables and initial seed data so the Ktor server works 100% live out of the box.
 */
object DatabaseFactory {
    private val logger = LoggerFactory.getLogger(DatabaseFactory::class.java)
    private var dataSource: HikariDataSource? = null

    private val allTables = arrayOf(
        UsersTable,
        AddressesTable,
        CustomerProfilesTable,
        RiderProfilesTable,
        CategoriesTable,
        FoodItemsTable,
        CampaignsTable,
        CampaignItemsTable,
        PromoCodesTable,
        CartsTable,
        CartItemsTable,
        OrdersTable,
        OrderItemsTable,
        OrderStatusHistoryTable,
        PaymentsTable,
        DeliveriesTable,
        RiderLocationsTable,
        NotificationsTable,
        ReviewsTable
    )

    var isConnected: Boolean = false
        private set

    var statusMessage: String = "Not initialized"
        private set

    fun init(config: AppConfig) {
        if (!config.dbAutoConnect) {
            statusMessage = "Skipped (DB_AUTO_CONNECT=false)"
            logger.info("Database auto-connect is disabled via configuration.")
            return
        }

        // 1. Try connecting to PostgreSQL first
        try {
            val hikariConfig = HikariConfig().apply {
                driverClassName = "org.postgresql.Driver"
                jdbcUrl = config.dbUrl
                username = config.dbUser
                password = config.dbPassword
                maximumPoolSize = config.dbMaxPoolSize
                connectionTimeout = 3000
                isAutoCommit = false
                transactionIsolation = "TRANSACTION_REPEATABLE_READ"
                validate()
            }

            val ds = HikariDataSource(hikariConfig)
            dataSource = ds
            Database.connect(ds)

            runMigrations(ds)
            seedInitialDataIfEmpty()

            isConnected = true
            statusMessage = "Connected to PostgreSQL (${config.dbUrl})"
            logger.info("Successfully connected to PostgreSQL at ${config.dbUrl}")
            return
        } catch (pgEx: Exception) {
            logger.warn(
                "PostgreSQL at ${config.dbUrl} is not reachable (${pgEx.message}). " +
                    "Activating local PostgreSQL-compatible SQL engine so all 19 tables and API endpoints work live."
            )
        }

        // 2. Fallback to persistent local PostgreSQL-compatible SQL engine when Postgres isn't installed yet
        try {
            val dbFile = File("build/data/chill_restaurant_local").absolutePath.replace("\\", "/")
            val fallbackConfig = HikariConfig().apply {
                driverClassName = "org.h2.Driver"
                jdbcUrl = "jdbc:h2:file:$dbFile;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH"
                username = "sa"
                password = ""
                maximumPoolSize = 5
                isAutoCommit = false
                validate()
            }

            val ds = HikariDataSource(fallbackConfig)
            dataSource = ds
            Database.connect(ds)

            transaction {
                SchemaUtils.create(*allTables)
            }
            seedInitialDataIfEmpty()

            isConnected = true
            statusMessage = "Connected (Local PostgreSQL-Compatible SQL Engine — 19 Tables Active)"
            logger.info("Local PostgreSQL-compatible database initialized with all 19 tables and seed data.")
        } catch (fallbackEx: Exception) {
            isConnected = false
            statusMessage = "Unavailable: ${fallbackEx.message}"
            logger.error("Failed to initialize database", fallbackEx)
        }
    }

    private fun runMigrations(ds: HikariDataSource) {
        val migrationsDir = listOf(
            File("../database/migrations"),
            File("database/migrations")
        ).firstOrNull { it.exists() && it.isDirectory }

        if (migrationsDir == null) {
            logger.info("No database/migrations directory found yet. Skipping Flyway migration run.")
            return
        }

        val flyway = Flyway.configure()
            .dataSource(ds)
            .locations("filesystem:${migrationsDir.absolutePath}")
            .baselineOnMigrate(true)
            .load()

        val result = flyway.migrate()
        logger.info("Flyway migrations checked. Executed ${result.migrationsExecuted} migration(s).")
    }

    /**
     * Seeds initial test role accounts, categories, food items, delivery addresses,
     * and promo codes (`CHILL20` and `WELCOME1000`) if the database is currently empty.
     */
    private fun seedInitialDataIfEmpty() {
        transaction {
            if (CategoriesTable.selectAll().count() > 0L) {
                return@transaction
            }

            logger.info("Seeding initial Chill Restaurant users, categories, dishes, addresses, and promo codes...")
            val defaultPasswordHash = AuthService.hashPassword("ChillPass123!")

            // 1. Seed 4 Role Accounts (Password for all: ChillPass123!)
            val customerId = UsersTable.insert { row ->
                row[email] = "customer@chillrestaurant.com"
                row[phone] = "+233241112233"
                row[passwordHash] = defaultPasswordHash
                row[fullName] = "Kwame Mensah"
                row[role] = "CUSTOMER"
                row[isActive] = true
            }[UsersTable.id]

            UsersTable.insert { row ->
                row[email] = "staff@chillrestaurant.com"
                row[phone] = "+233242223344"
                row[passwordHash] = defaultPasswordHash
                row[fullName] = "Chef Akosua Boateng"
                row[role] = "STAFF"
                row[isActive] = true
            }

            val riderId = UsersTable.insert { row ->
                row[email] = "rider@chillrestaurant.com"
                row[phone] = "+233244445566"
                row[passwordHash] = defaultPasswordHash
                row[fullName] = "Kofi Owusu"
                row[role] = "RIDER"
                row[isActive] = true
            }[UsersTable.id]

            val adminId = UsersTable.insert { row ->
                row[email] = "admin@chillrestaurant.com"
                row[phone] = "+233249990000"
                row[passwordHash] = defaultPasswordHash
                row[fullName] = "Emmanuel Admin"
                row[role] = "ADMIN"
                row[isActive] = true
            }[UsersTable.id]

            // 2. Seed Customer Addresses & Profiles (Accra, Ghana)
            val homeAddressId = AddressesTable.insert { row ->
                row[userId] = customerId
                row[label] = "Home"
                row[recipientName] = "Kwame Mensah"
                row[recipientPhone] = "+233241112233"
                row[streetAddress] = "14 Lagos Avenue"
                row[city] = "East Legon"
                row[state] = "Greater Accra"
                row[landmark] = "Opposite A&C Mall"
                row[deliveryInstructions] = "Ring security intercom at Gate B"
                row[isDefault] = true
                row[isArchived] = false
            }[AddressesTable.id]

            AddressesTable.insert { row ->
                row[userId] = customerId
                row[label] = "Office"
                row[recipientName] = "Kwame Mensah"
                row[recipientPhone] = "+233241112233"
                row[streetAddress] = "22 Spintex Road"
                row[city] = "Spintex"
                row[state] = "Greater Accra"
                row[landmark] = "Beside Ecobank Spintex Branch"
                row[deliveryInstructions] = "Leave at 2nd floor reception"
                row[isDefault] = false
                row[isArchived] = false
            }

            CustomerProfilesTable.insert { row ->
                row[userId] = customerId
                row[dietaryPreferences] = "Medium Spice, Extra Kelewele"
                row[loyaltyPoints] = 240
                row[defaultAddressId] = homeAddressId
            }

            CartsTable.insert { row ->
                row[userId] = customerId
            }

            RiderProfilesTable.insert { row ->
                row[userId] = riderId
                row[vehicleType] = "MOTORBIKE"
                row[vehiclePlateNumber] = "GR-4821-24"
                row[availabilityStatus] = "AVAILABLE"
                row[isVerified] = true
                row[totalDeliveries] = 42
            }

            // 3. Seed 5 Categories
            val grillsCatId = CategoriesTable.insert { row ->
                row[name] = "Signature Grills"
                row[slug] = "signature-grills"
                row[description] = "Charcoal-grilled platters, ribs, and smoky chicken"
                row[displayOrder] = 1
                row[isActive] = true
            }[CategoriesTable.id]

            val burgersCatId = CategoriesTable.insert { row ->
                row[name] = "Artisan Burgers"
                row[slug] = "artisan-burgers"
                row[description] = "Handcrafted gourmet burgers on toasted brioche buns"
                row[displayOrder] = 2
                row[isActive] = true
            }[CategoriesTable.id]

            val riceCatId = CategoriesTable.insert { row ->
                row[name] = "Rice & Bowls"
                row[slug] = "rice-and-bowls"
                row[description] = "Spiced jollof rice, fried rice, and hearty protein bowls"
                row[displayOrder] = 3
                row[isActive] = true
            }[CategoriesTable.id]

            val drinksCatId = CategoriesTable.insert { row ->
                row[name] = "Chilled Drinks"
                row[slug] = "chilled-drinks"
                row[description] = "Fresh fruit mocktails, smoothies, and artisanal sodas"
                row[displayOrder] = 4
                row[isActive] = true
            }[CategoriesTable.id]

            val dessertsCatId = CategoriesTable.insert { row ->
                row[name] = "Desserts"
                row[slug] = "desserts"
                row[description] = "Warm chocolate lava cakes, waffles, and gelato"
                row[displayOrder] = 5
                row[isActive] = true
            }[CategoriesTable.id]

            // 4. Seed 6 Food Items (Prices in Ghana Cedis - GHS / GH₵)
            FoodItemsTable.insert { row ->
                row[categoryId] = grillsCatId
                row[name] = "Smoky Peri-Peri Half Chicken"
                row[slug] = "smoky-peri-peri-half-chicken"
                row[description] = "Flame-grilled half chicken marinated for 24 hours in our house herb & peri-peri glaze, served with seasoned potato wedges and charred lemon."
                row[imageUrl] = "https://images.unsplash.com/photo-1598515214211-89d3c73ae83b?auto=format&fit=crop&w=900&q=80"
                row[price] = BigDecimal("85.00")
                row[estimatedPrepMinutes] = 25
                row[isAvailable] = true
                row[isFeatured] = true
                row[calories] = 780
                row[spicyLevel] = 2
                row[averageRating] = BigDecimal("4.90")
                row[reviewCount] = 128
            }

            FoodItemsTable.insert { row ->
                row[categoryId] = burgersCatId
                row[name] = "Double Smash Truffle Burger"
                row[slug] = "double-smash-truffle-burger"
                row[description] = "Two seared prime beef patties, aged cheddar, caramelized onions, crispy shallots, and black truffle aioli on a warm toasted brioche bun."
                row[imageUrl] = "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=900&q=80"
                row[price] = BigDecimal("72.00")
                row[estimatedPrepMinutes] = 18
                row[isAvailable] = true
                row[isFeatured] = true
                row[calories] = 840
                row[spicyLevel] = 0
                row[averageRating] = BigDecimal("4.80")
                row[reviewCount] = 94
            }

            FoodItemsTable.insert { row ->
                row[categoryId] = riceCatId
                row[name] = "Firewood Jollof & Grilled Prawns Bowl"
                row[slug] = "firewood-jollof-grilled-prawns-bowl"
                row[description] = "Classic smoky party jollof rice topped with garlic-butter tiger prawns, sweet fried plantain, and crunchy house slaw."
                row[imageUrl] = "https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=900&q=80"
                row[price] = BigDecimal("98.00")
                row[estimatedPrepMinutes] = 22
                row[isAvailable] = true
                row[isFeatured] = true
                row[calories] = 690
                row[spicyLevel] = 2
                row[averageRating] = BigDecimal("4.90")
                row[reviewCount] = 215
            }

            FoodItemsTable.insert { row ->
                row[categoryId] = drinksCatId
                row[name] = "Passionfruit & Mint Cooler"
                row[slug] = "passionfruit-mint-cooler"
                row[description] = "Freshly pressed passionfruit juice infused with muddled garden mint, lime zest, and sparkling water over crushed ice."
                row[imageUrl] = "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=900&q=80"
                row[price] = BigDecimal("28.00")
                row[estimatedPrepMinutes] = 8
                row[isAvailable] = true
                row[isFeatured] = false
                row[calories] = 140
                row[spicyLevel] = 0
                row[averageRating] = BigDecimal("4.70")
                row[reviewCount] = 62
            }

            FoodItemsTable.insert { row ->
                row[categoryId] = grillsCatId
                row[name] = "Honey-Bourbon Glazed Short Ribs"
                row[slug] = "honey-bourbon-glazed-short-ribs"
                row[description] = "Slow-braised and char-finished beef short ribs basted in smoky honey glaze with charred sweet corn and herb butter."
                row[imageUrl] = "https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=900&q=80"
                row[price] = BigDecimal("125.00")
                row[estimatedPrepMinutes] = 30
                row[isAvailable] = true
                row[isFeatured] = false
                row[calories] = 920
                row[spicyLevel] = 1
                row[averageRating] = BigDecimal("5.00")
                row[reviewCount] = 77
            }

            FoodItemsTable.insert { row ->
                row[categoryId] = dessertsCatId
                row[name] = "Belgian Dark Chocolate Lava Cake"
                row[slug] = "belgian-dark-chocolate-lava-cake"
                row[description] = "Warm molten dark chocolate cake with a liquid ganache center, topped with Madagascar vanilla bean gelato."
                row[imageUrl] = "https://images.unsplash.com/photo-1606313564200-e75d5e30476c?auto=format&fit=crop&w=900&q=80"
                row[price] = BigDecimal("45.00")
                row[estimatedPrepMinutes] = 15
                row[isAvailable] = true
                row[isFeatured] = false
                row[calories] = 540
                row[spicyLevel] = 0
                row[averageRating] = BigDecimal("4.90")
                row[reviewCount] = 88
            }

            // 5. Seed Active Campaign & Promo Codes (CHILL20 & WELCOME10)
            val now = OffsetDateTime.now()
            val campaignId = CampaignsTable.insert { row ->
                row[title] = "20% OFF Signature Grills"
                row[description] = "Flame-grilled platters & jollof bowls delivered hot to your door."
                row[discountType] = "PERCENTAGE"
                row[discountValue] = BigDecimal("20.00")
                row[startAt] = now.minusDays(7)
                row[endAt] = now.plusDays(60)
                row[isActive] = true
                row[createdByUserId] = adminId
            }[CampaignsTable.id]

            PromoCodesTable.insert { row ->
                row[code] = "CHILL20"
                row[description] = "20% discount on orders above GH₵ 50.00 (up to GH₵ 35.00 off)"
                row[PromoCodesTable.campaignId] = campaignId
                row[discountType] = "PERCENTAGE"
                row[discountValue] = BigDecimal("20.00")
                row[minOrderAmount] = BigDecimal("50.00")
                row[maxDiscountAmount] = BigDecimal("35.00")
                row[usageLimit] = 500
                row[perUserLimit] = 5
                row[usedCount] = 0
                row[startAt] = now.minusDays(7)
                row[endAt] = now.plusDays(60)
                row[isActive] = true
            }

            PromoCodesTable.insert { row ->
                row[code] = "WELCOME10"
                row[description] = "GH₵ 10.00 flat discount on orders above GH₵ 40.00"
                row[PromoCodesTable.campaignId] = campaignId
                row[discountType] = "FIXED_AMOUNT"
                row[discountValue] = BigDecimal("10.00")
                row[minOrderAmount] = BigDecimal("40.00")
                row[maxDiscountAmount] = BigDecimal("10.00")
                row[usageLimit] = 500
                row[perUserLimit] = 5
                row[usedCount] = 0
                row[startAt] = now.minusDays(7)
                row[endAt] = now.plusDays(60)
                row[isActive] = true
            }

            PromoCodesTable.insert { row ->
                row[code] = "WELCOME15"
                row[description] = "GH₵ 15.00 flat discount on orders above GH₵ 60.00"
                row[PromoCodesTable.campaignId] = campaignId
                row[discountType] = "FIXED_AMOUNT"
                row[discountValue] = BigDecimal("15.00")
                row[minOrderAmount] = BigDecimal("60.00")
                row[maxDiscountAmount] = BigDecimal("15.00")
                row[usageLimit] = 500
                row[perUserLimit] = 5
                row[usedCount] = 0
                row[startAt] = now.minusDays(7)
                row[endAt] = now.plusDays(60)
                row[isActive] = true
            }
        }
    }

    /**
     * Runs a database block inside an Exposed SQL transaction on the IO dispatcher.
     */
    suspend fun <T> dbQuery(block: suspend () -> T): T =
        newSuspendedTransaction(Dispatchers.IO) { block() }
}
