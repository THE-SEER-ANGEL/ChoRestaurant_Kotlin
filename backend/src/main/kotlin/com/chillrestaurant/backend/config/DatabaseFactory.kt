package com.chillrestaurant.backend.config

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.slf4j.LoggerFactory
import java.io.File

/**
 * Manages the PostgreSQL connection pool (HikariCP), runs versioned SQL migrations (Flyway),
 * and provides a coroutine-safe transaction helper (`dbQuery`).
 */
object DatabaseFactory {
    private val logger = LoggerFactory.getLogger(DatabaseFactory::class.java)
    private var dataSource: HikariDataSource? = null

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

        try {
            val hikariConfig = HikariConfig().apply {
                driverClassName = "org.postgresql.Driver"
                jdbcUrl = config.dbUrl
                username = config.dbUser
                password = config.dbPassword
                maximumPoolSize = config.dbMaxPoolSize
                isAutoCommit = false
                transactionIsolation = "TRANSACTION_REPEATABLE_READ"
                validate()
            }

            val ds = HikariDataSource(hikariConfig)
            dataSource = ds
            Database.connect(ds)

            runMigrations(ds)

            isConnected = true
            statusMessage = "Connected to PostgreSQL"
            logger.info("Successfully connected to PostgreSQL at ${config.dbUrl}")
        } catch (ex: Exception) {
            isConnected = false
            statusMessage = "Unavailable: ${ex.message}"
            logger.warn(
                "Could not connect to PostgreSQL at ${config.dbUrl}. " +
                    "The server will start so /api/health works, but database endpoints require PostgreSQL. " +
                    "Reason: ${ex.message}"
            )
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
     * Runs a database block inside an Exposed SQL transaction on the IO dispatcher.
     */
    suspend fun <T> dbQuery(block: suspend () -> T): T =
        newSuspendedTransaction(Dispatchers.IO) { block() }
}
