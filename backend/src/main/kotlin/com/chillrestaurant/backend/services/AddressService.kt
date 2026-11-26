package com.chillrestaurant.backend.services

import com.chillrestaurant.backend.config.DatabaseFactory
import com.chillrestaurant.backend.config.DatabaseFactory.dbQuery
import com.chillrestaurant.backend.database.AddressesTable
import com.chillrestaurant.backend.database.CustomerProfilesTable
import com.chillrestaurant.backend.models.AddressDto
import com.chillrestaurant.backend.models.SaveAddressRequest
import com.chillrestaurant.backend.plugins.NotFoundException
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.math.BigDecimal
import java.time.OffsetDateTime

/**
 * Manages customer delivery addresses and calculates zone-based delivery fees.
 */
class AddressService {

    /**
     * Lists all active (non-archived) delivery addresses for the authenticated user.
     */
    suspend fun listAddresses(userId: Long): List<AddressDto> {
        ensureDatabaseConnected()

        return dbQuery {
            AddressesTable
                .selectAll()
                .where { (AddressesTable.userId eq userId) and (AddressesTable.isArchived eq false) }
                .orderBy(AddressesTable.isDefault to SortOrder.DESC, AddressesTable.createdAt to SortOrder.DESC)
                .map { mapToAddressDto(it) }
        }
    }

    /**
     * Creates a new delivery address for the customer.
     * Automatically sets it as default if it is the customer's first address or `request.isDefault == true`.
     */
    suspend fun createAddress(userId: Long, request: SaveAddressRequest): AddressDto {
        validateAddressInput(request)
        ensureDatabaseConnected()

        return dbQuery {
            val existingAddresses = AddressesTable
                .selectAll()
                .where { (AddressesTable.userId eq userId) and (AddressesTable.isArchived eq false) }
                .toList()

            val shouldBeDefault = request.isDefault || existingAddresses.isEmpty()
            val now = OffsetDateTime.now()

            if (shouldBeDefault && existingAddresses.isNotEmpty()) {
                AddressesTable.update({ AddressesTable.userId eq userId }) { row ->
                    row[isDefault] = false
                    row[updatedAt] = now
                }
            }

            val inserted = AddressesTable.insert { row ->
                row[AddressesTable.userId] = userId
                row[label] = request.label.trim()
                row[recipientName] = request.recipientName.trim()
                row[recipientPhone] = request.recipientPhone.trim()
                row[streetAddress] = request.streetAddress.trim()
                row[city] = request.city.trim()
                row[state] = request.state?.trim()?.takeIf { it.isNotEmpty() }
                row[postalCode] = request.postalCode?.trim()?.takeIf { it.isNotEmpty() }
                row[landmark] = request.landmark?.trim()?.takeIf { it.isNotEmpty() }
                row[deliveryInstructions] = request.deliveryInstructions?.trim()?.takeIf { it.isNotEmpty() }
                row[latitude] = request.latitude?.let { BigDecimal.valueOf(it) }
                row[longitude] = request.longitude?.let { BigDecimal.valueOf(it) }
                row[isDefault] = shouldBeDefault
                row[isArchived] = false
            }

            val newAddressId = inserted[AddressesTable.id]

            if (shouldBeDefault) {
                CustomerProfilesTable.update({ CustomerProfilesTable.userId eq userId }) { row ->
                    row[defaultAddressId] = newAddressId
                    row[updatedAt] = now
                }
            }

            val createdRow = AddressesTable
                .selectAll()
                .where { AddressesTable.id eq newAddressId }
                .first()

            mapToAddressDto(createdRow)
        }
    }

    /**
     * Updates an existing delivery address owned by `userId`.
     */
    suspend fun updateAddress(userId: Long, addressId: Long, request: SaveAddressRequest): AddressDto {
        validateAddressInput(request)
        ensureDatabaseConnected()

        return dbQuery {
            val existingRow = AddressesTable
                .selectAll()
                .where {
                    (AddressesTable.id eq addressId) and
                        (AddressesTable.userId eq userId) and
                        (AddressesTable.isArchived eq false)
                }
                .firstOrNull()
                ?: throw NotFoundException("Delivery address not found.")

            val now = OffsetDateTime.now()
            if (request.isDefault && !existingRow[AddressesTable.isDefault]) {
                AddressesTable.update({ AddressesTable.userId eq userId }) { row ->
                    row[isDefault] = false
                    row[updatedAt] = now
                }
                CustomerProfilesTable.update({ CustomerProfilesTable.userId eq userId }) { row ->
                    row[defaultAddressId] = addressId
                    row[updatedAt] = now
                }
            }

            AddressesTable.update({ (AddressesTable.id eq addressId) and (AddressesTable.userId eq userId) }) { row ->
                row[label] = request.label.trim()
                row[recipientName] = request.recipientName.trim()
                row[recipientPhone] = request.recipientPhone.trim()
                row[streetAddress] = request.streetAddress.trim()
                row[city] = request.city.trim()
                row[state] = request.state?.trim()?.takeIf { it.isNotEmpty() }
                row[postalCode] = request.postalCode?.trim()?.takeIf { it.isNotEmpty() }
                row[landmark] = request.landmark?.trim()?.takeIf { it.isNotEmpty() }
                row[deliveryInstructions] = request.deliveryInstructions?.trim()?.takeIf { it.isNotEmpty() }
                row[latitude] = request.latitude?.let { BigDecimal.valueOf(it) }
                row[longitude] = request.longitude?.let { BigDecimal.valueOf(it) }
                row[isDefault] = request.isDefault || existingRow[AddressesTable.isDefault]
                row[updatedAt] = now
            }

            val updatedRow = AddressesTable
                .selectAll()
                .where { AddressesTable.id eq addressId }
                .first()

            mapToAddressDto(updatedRow)
        }
    }

    /**
     * Soft-archives a delivery address so historical orders referencing it remain intact.
     */
    suspend fun deleteAddress(userId: Long, addressId: Long) {
        ensureDatabaseConnected()

        dbQuery {
            val updated = AddressesTable.update({
                (AddressesTable.id eq addressId) and (AddressesTable.userId eq userId)
            }) { row ->
                row[isArchived] = true
                row[isDefault] = false
                row[updatedAt] = OffsetDateTime.now()
            }
            if (updated == 0) {
                throw NotFoundException("Delivery address not found.")
            }
        }
    }

    private fun validateAddressInput(request: SaveAddressRequest) {
        require(request.label.trim().isNotEmpty()) { "Address label (e.g., Home, Office) is required." }
        require(request.recipientName.trim().length >= 2) { "Recipient name must be at least 2 characters." }
        require(request.recipientPhone.trim().length >= 7) { "Please provide a valid recipient phone number." }
        require(request.streetAddress.trim().length >= 5) { "Street address must be at least 5 characters." }
        require(request.city.trim().length >= 2) { "City / Area is required." }
    }

    private fun mapToAddressDto(row: ResultRow): AddressDto {
        val city = row[AddressesTable.city]
        val street = row[AddressesTable.streetAddress]
        return AddressDto(
            id = row[AddressesTable.id],
            userId = row[AddressesTable.userId],
            label = row[AddressesTable.label],
            recipientName = row[AddressesTable.recipientName],
            recipientPhone = row[AddressesTable.recipientPhone],
            streetAddress = street,
            city = city,
            state = row[AddressesTable.state],
            postalCode = row[AddressesTable.postalCode],
            landmark = row[AddressesTable.landmark],
            deliveryInstructions = row[AddressesTable.deliveryInstructions],
            latitude = row[AddressesTable.latitude]?.toDouble(),
            longitude = row[AddressesTable.longitude]?.toDouble(),
            isDefault = row[AddressesTable.isDefault],
            estimatedDeliveryFee = calculateDeliveryFeeForLocation(city, street)
        )
    }

    private fun ensureDatabaseConnected() {
        check(DatabaseFactory.isConnected) {
            "PostgreSQL database is not connected (${DatabaseFactory.statusMessage}). " +
                "Please start PostgreSQL or review docs/setup.md."
        }
    }

    companion object {
        /**
         * Pure function calculating the delivery fee in Ghana Cedis (GH₵) by area/city zone.
         * - Zone 1 (East Legon, Osu, Cantonments, Airport Residential, Labone): GH₵ 15.00
         * - Zone 2 (Spintex, Madina, Adenta, Achimota, Dansoman, Dzorwulu): GH₵ 20.00
         * - Zone 3 (Tema, Kasoa, Outskirts / Other areas): GH₵ 25.00
         */
        fun calculateDeliveryFeeForLocation(city: String, streetAddress: String = ""): Double {
            val combined = "$city $streetAddress".lowercase()
            return when {
                listOf("east legon", "osu", "cantonments", "airport", "labone", "ridge").any { combined.contains(it) } -> 15.0
                listOf("spintex", "madina", "adenta", "achimota", "dansoman", "dzorwulu", "tesano").any { combined.contains(it) } -> 20.0
                else -> 25.0
            }
        }

        /**
         * Formats an address row into an immutable multi-part text snapshot for `orders.delivery_address_snapshot`.
         */
        fun formatAddressSnapshot(
            label: String,
            streetAddress: String,
            city: String,
            state: String?,
            landmark: String?,
            deliveryInstructions: String?
        ): String {
            return buildList {
                add("[$label] $streetAddress, $city")
                if (!state.isNullOrBlank()) add(state)
                if (!landmark.isNullOrBlank()) add("Landmark: $landmark")
                if (!deliveryInstructions.isNullOrBlank()) add("Note: $deliveryInstructions")
            }.joinToString(" • ")
        }
    }
}
