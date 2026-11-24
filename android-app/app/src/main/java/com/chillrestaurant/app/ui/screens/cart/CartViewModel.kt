package com.chillrestaurant.app.ui.screens.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chillrestaurant.app.data.api.ChillApiService
import com.chillrestaurant.app.data.local.SessionDataStore
import com.chillrestaurant.app.data.model.AddToCartRequest
import com.chillrestaurant.app.data.model.AppliedPromoDto
import com.chillrestaurant.app.data.model.ApplyPromoCodeRequest
import com.chillrestaurant.app.data.model.CartDto
import com.chillrestaurant.app.data.model.CartItemDto
import com.chillrestaurant.app.data.model.DiscountType
import com.chillrestaurant.app.data.model.FoodItemDto
import com.chillrestaurant.app.data.model.UpdateCartItemRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CartUiState(
    val cart: CartDto = CartDto(),
    val promoCodeInput: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
)

/**
 * ViewModel for Phase 6 Shopping Cart:
 * - Calls the Ktor `/api/v1/cart` endpoints when connected with a backend JWT token
 * - Also supports offline/demo cart calculations using the exact same pricing rules
 *   so the learner can add meals, change quantities, remove items, and test promo codes
 *   even before PostgreSQL is running locally.
 */
class CartViewModel(
    private val apiService: ChillApiService,
    private val sessionDataStore: SessionDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    init {
        refreshCart()
    }

    fun onPromoCodeInputChange(code: String) {
        _uiState.update { it.copy(promoCodeInput = code, errorMessage = null, feedbackMessage = null) }
    }

    fun refreshCart() {
        val token = sessionDataStore.currentToken
        if (token.isNullOrBlank() || token.startsWith("demo-jwt-token")) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val remoteCart = apiService.getCart()
                _uiState.update { it.copy(cart = remoteCart, isLoading = false) }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * Adds a food item to the cart (or increments its quantity if already in the cart).
     */
    fun addItemToCart(food: FoodItemDto, quantity: Int = 1, specialInstructions: String = "") {
        if (!food.isAvailable) {
            _uiState.update { it.copy(errorMessage = "${food.name} is currently sold out.") }
            return
        }

        val cleanNotes = specialInstructions.trim().takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            val token = sessionDataStore.currentToken
            if (!token.isNullOrBlank() && !token.startsWith("demo-jwt-token")) {
                try {
                    val updatedCart = apiService.addCartItem(
                        AddToCartRequest(
                            foodItemId = food.id,
                            quantity = quantity,
                            specialInstructions = cleanNotes
                        )
                    )
                    _uiState.update {
                        it.copy(
                            cart = updatedCart,
                            errorMessage = null,
                            feedbackMessage = "Added ${food.name} to cart"
                        )
                    }
                    return@launch
                } catch (_: Exception) {
                    // Fall through to local cart calculation if backend is unreachable
                }
            }

            _uiState.update { current ->
                val currentItems = current.cart.items.toMutableList()
                val existingIndex = currentItems.indexOfFirst { it.foodItemId == food.id }

                if (existingIndex >= 0) {
                    val existing = currentItems[existingIndex]
                    val newQty = (existing.quantity + quantity).coerceAtMost(50)
                    currentItems[existingIndex] = existing.copy(
                        quantity = newQty,
                        lineTotal = existing.unitPrice * newQty,
                        specialInstructions = cleanNotes ?: existing.specialInstructions
                    )
                } else {
                    currentItems.add(
                        CartItemDto(
                            id = (currentItems.maxOfOrNull { it.id } ?: 0L) + 1L,
                            foodItemId = food.id,
                            foodName = food.name,
                            categoryName = food.categoryName,
                            imageUrl = food.imageUrl,
                            unitPrice = food.price,
                            quantity = quantity,
                            lineTotal = food.price * quantity,
                            isAvailable = food.isAvailable,
                            estimatedPrepMinutes = food.estimatedPrepMinutes,
                            specialInstructions = cleanNotes
                        )
                    )
                }

                current.copy(
                    cart = recalculateLocalCart(currentItems, current.cart.appliedPromo),
                    errorMessage = null,
                    feedbackMessage = "Added ${food.name} to cart"
                )
            }
        }
    }

    /**
     * Updates the quantity of an item in the cart. If `newQuantity <= 0`, removes the item.
     */
    fun updateItemQuantity(foodItemId: Long, newQuantity: Int) {
        viewModelScope.launch {
            val token = sessionDataStore.currentToken
            if (!token.isNullOrBlank() && !token.startsWith("demo-jwt-token")) {
                try {
                    val updatedCart = apiService.updateCartItem(
                        foodItemId = foodItemId,
                        request = UpdateCartItemRequest(quantity = newQuantity)
                    )
                    _uiState.update { it.copy(cart = updatedCart, errorMessage = null) }
                    return@launch
                } catch (_: Exception) {
                    // Fall through to local cart update
                }
            }

            _uiState.update { current ->
                val updatedItems = if (newQuantity <= 0) {
                    current.cart.items.filterNot { it.foodItemId == foodItemId }
                } else {
                    current.cart.items.map { item ->
                        if (item.foodItemId == foodItemId) {
                            val clamped = newQuantity.coerceAtMost(50)
                            item.copy(quantity = clamped, lineTotal = item.unitPrice * clamped)
                        } else item
                    }
                }

                current.copy(
                    cart = recalculateLocalCart(updatedItems, current.cart.appliedPromo),
                    errorMessage = null
                )
            }
        }
    }

    /**
     * Removes a single item from the cart.
     */
    fun removeItem(foodItemId: Long) {
        updateItemQuantity(foodItemId = foodItemId, newQuantity = 0)
    }

    /**
     * Clears all items and any applied promo code from the cart.
     */
    fun clearCart() {
        viewModelScope.launch {
            val token = sessionDataStore.currentToken
            if (!token.isNullOrBlank() && !token.startsWith("demo-jwt-token")) {
                runCatching { apiService.clearCart() }
            }
            _uiState.update {
                it.copy(
                    cart = CartDto(),
                    promoCodeInput = "",
                    errorMessage = null,
                    feedbackMessage = "Cart cleared."
                )
            }
        }
    }

    /**
     * Applies a promo code (e.g., `CHILL20` or `WELCOME1000`) via the Ktor API or local mirror rules.
     */
    fun applyPromoCode(overrideCode: String? = null) {
        val codeToApply = (overrideCode ?: _uiState.value.promoCodeInput).trim().uppercase()
        if (codeToApply.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a promo code.") }
            return
        }

        val currentCart = _uiState.value.cart
        if (currentCart.items.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Add meals to your cart before applying a promo code.") }
            return
        }

        viewModelScope.launch {
            val token = sessionDataStore.currentToken
            if (!token.isNullOrBlank() && !token.startsWith("demo-jwt-token")) {
                try {
                    val updatedCart = apiService.applyPromoCode(ApplyPromoCodeRequest(code = codeToApply))
                    _uiState.update {
                        it.copy(
                            cart = updatedCart,
                            promoCodeInput = "",
                            errorMessage = null,
                            feedbackMessage = "Promo code '$codeToApply' applied!"
                        )
                    }
                    return@launch
                } catch (_: Exception) {
                    // Fall through to local promo validation
                }
            }

            // Local mirror validation matching database/seed/seed_sample_data.sql
            val subtotal = currentCart.subtotalAmount
            val matchedPromo = when (codeToApply) {
                "CHILL20" -> {
                    if (subtotal < 5000.0) {
                        _uiState.update {
                            it.copy(
                                errorMessage = "CHILL20 requires a minimum subtotal of ₦5,000 (current: ${currentCart.formattedSubtotal})."
                            )
                        }
                        return@launch
                    }
                    AppliedPromoDto(
                        promoCodeId = 1L,
                        code = "CHILL20",
                        description = "20% OFF orders above ₦5,000 (up to ₦3,500 off)",
                        discountType = DiscountType.PERCENTAGE,
                        discountValue = 20.0,
                        minOrderAmount = 5000.0,
                        maxDiscountAmount = 3500.0,
                        discountAmount = 0.0
                    )
                }
                "WELCOME1000" -> {
                    if (subtotal < 4000.0) {
                        _uiState.update {
                            it.copy(
                                errorMessage = "WELCOME1000 requires a minimum subtotal of ₦4,000."
                            )
                        }
                        return@launch
                    }
                    AppliedPromoDto(
                        promoCodeId = 2L,
                        code = "WELCOME1000",
                        description = "₦1,000 flat discount on orders above ₦4,000",
                        discountType = DiscountType.FIXED_AMOUNT,
                        discountValue = 1000.0,
                        minOrderAmount = 4000.0,
                        maxDiscountAmount = 1000.0,
                        discountAmount = 0.0
                    )
                }
                else -> {
                    _uiState.update {
                        it.copy(errorMessage = "Invalid promo code '$codeToApply'. Try CHILL20 or WELCOME1000.")
                    }
                    return@launch
                }
            }

            _uiState.update { current ->
                current.copy(
                    cart = recalculateLocalCart(current.cart.items, matchedPromo),
                    promoCodeInput = "",
                    errorMessage = null,
                    feedbackMessage = "Promo code '${matchedPromo.code}' applied!"
                )
            }
        }
    }

    /**
     * Removes the active promo code from the cart.
     */
    fun removePromoCode() {
        viewModelScope.launch {
            val token = sessionDataStore.currentToken
            if (!token.isNullOrBlank() && !token.startsWith("demo-jwt-token")) {
                runCatching { apiService.removePromoCode() }
            }
            _uiState.update { current ->
                current.copy(
                    cart = recalculateLocalCart(current.cart.items, appliedPromo = null),
                    errorMessage = null,
                    feedbackMessage = "Promo code removed."
                )
            }
        }
    }

    private fun recalculateLocalCart(
        items: List<CartItemDto>,
        appliedPromo: AppliedPromoDto?
    ): CartDto {
        val totalItemsCount = items.sumOf { it.quantity }
        val subtotal = items.sumOf { it.unitPrice * it.quantity }

        val activePromo = if (appliedPromo != null && subtotal >= appliedPromo.minOrderAmount && subtotal > 0.0) {
            val rawDiscount = when (appliedPromo.discountType) {
                DiscountType.PERCENTAGE -> subtotal * (appliedPromo.discountValue / 100.0)
                DiscountType.FIXED_AMOUNT -> appliedPromo.discountValue
            }
            val capped = if (appliedPromo.maxDiscountAmount != null) {
                rawDiscount.coerceAtMost(appliedPromo.maxDiscountAmount)
            } else rawDiscount
            appliedPromo.copy(discountAmount = capped.coerceIn(0.0, subtotal))
        } else null

        val discountAmount = activePromo?.discountAmount ?: 0.0
        val deliveryFee = if (items.isNotEmpty()) 1200.0 else 0.0
        val totalAmount = (subtotal - discountAmount).coerceAtLeast(0.0) + deliveryFee

        return CartDto(
            cartId = 1L,
            userId = 101L,
            items = items,
            totalItemsCount = totalItemsCount,
            subtotalAmount = subtotal,
            discountAmount = discountAmount,
            estimatedDeliveryFee = deliveryFee,
            totalAmount = totalAmount,
            appliedPromo = activePromo
        )
    }

    companion object {
        fun provideFactory(
            apiService: ChillApiService,
            sessionDataStore: SessionDataStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CartViewModel(apiService, sessionDataStore) as T
            }
        }
    }
}
