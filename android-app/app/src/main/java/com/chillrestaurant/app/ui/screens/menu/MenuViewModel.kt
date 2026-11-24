package com.chillrestaurant.app.ui.screens.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chillrestaurant.app.data.api.ChillApiService
import com.chillrestaurant.app.data.model.ActiveCampaignBannerDto
import com.chillrestaurant.app.data.model.CategoryDto
import com.chillrestaurant.app.data.model.FoodItemDto
import com.chillrestaurant.app.data.model.SampleMenuCatalog
import com.chillrestaurant.app.data.model.UpdateAvailabilityRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MenuUiState(
    val isLoading: Boolean = false,
    val isOfflineCatalog: Boolean = false,
    val categories: List<CategoryDto> = SampleMenuCatalog.categories,
    val allItems: List<FoodItemDto> = SampleMenuCatalog.foodItems,
    val filteredItems: List<FoodItemDto> = SampleMenuCatalog.foodItems,
    val featuredItems: List<FoodItemDto> = SampleMenuCatalog.foodItems.filter { it.isFeatured },
    val activeCampaign: ActiveCampaignBannerDto? = SampleMenuCatalog.defaultCampaign,
    val selectedCategorySlug: String = "all",
    val searchQuery: String = "",
    val onlyAvailableFilter: Boolean = false,
    val fastPrepFilter: Boolean = false,
    val selectedFoodItem: FoodItemDto? = null,
    val detailQuantity: Int = 1,
    val detailSpecialInstructions: String = "",
    val statusMessage: String? = null
)

/**
 * ViewModel for Phase 5 Menu:
 * - Loads categories, featured specials, and menu items from the Ktor API (`/api/v1/menu/home`)
 * - Falls back smoothly to `SampleMenuCatalog` when testing offline without PostgreSQL
 * - Filters meals by category, search query, availability, and preparation time
 * - Manages the Food Details screen state and Staff/Admin availability toggle
 */
class MenuViewModel(
    private val apiService: ChillApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(MenuUiState())
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    init {
        refreshMenu()
    }

    fun refreshMenu() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            try {
                val homeFeed = apiService.getMenuHomeFeed()
                _uiState.update { current ->
                    val newItems = homeFeed.popularItems
                    current.copy(
                        isLoading = false,
                        isOfflineCatalog = false,
                        categories = homeFeed.categories,
                        allItems = newItems,
                        featuredItems = homeFeed.featuredItems,
                        activeCampaign = homeFeed.activeCampaign ?: SampleMenuCatalog.defaultCampaign,
                        filteredItems = applyFilters(
                            items = newItems,
                            categorySlug = current.selectedCategorySlug,
                            searchQuery = current.searchQuery,
                            onlyAvailable = current.onlyAvailableFilter,
                            fastPrep = current.fastPrepFilter
                        )
                    )
                }
            } catch (_: Exception) {
                // Offline fallback so the learner can test every Menu feature before Postgres is running
                _uiState.update { current ->
                    val fallbackItems = current.allItems.ifEmpty { SampleMenuCatalog.foodItems }
                    current.copy(
                        isLoading = false,
                        isOfflineCatalog = true,
                        categories = SampleMenuCatalog.categories,
                        allItems = fallbackItems,
                        featuredItems = fallbackItems.filter { it.isFeatured && it.isAvailable },
                        filteredItems = applyFilters(
                            items = fallbackItems,
                            categorySlug = current.selectedCategorySlug,
                            searchQuery = current.searchQuery,
                            onlyAvailable = current.onlyAvailableFilter,
                            fastPrep = current.fastPrepFilter
                        )
                    )
                }
            }
        }
    }

    fun selectCategory(categorySlug: String) {
        _uiState.update { current ->
            current.copy(
                selectedCategorySlug = categorySlug,
                filteredItems = applyFilters(
                    items = current.allItems,
                    categorySlug = categorySlug,
                    searchQuery = current.searchQuery,
                    onlyAvailable = current.onlyAvailableFilter,
                    fastPrep = current.fastPrepFilter
                )
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredItems = applyFilters(
                    items = current.allItems,
                    categorySlug = current.selectedCategorySlug,
                    searchQuery = query,
                    onlyAvailable = current.onlyAvailableFilter,
                    fastPrep = current.fastPrepFilter
                )
            )
        }
    }

    fun toggleOnlyAvailableFilter() {
        _uiState.update { current ->
            val next = !current.onlyAvailableFilter
            current.copy(
                onlyAvailableFilter = next,
                filteredItems = applyFilters(
                    items = current.allItems,
                    categorySlug = current.selectedCategorySlug,
                    searchQuery = current.searchQuery,
                    onlyAvailable = next,
                    fastPrep = current.fastPrepFilter
                )
            )
        }
    }

    fun toggleFastPrepFilter() {
        _uiState.update { current ->
            val next = !current.fastPrepFilter
            current.copy(
                fastPrepFilter = next,
                filteredItems = applyFilters(
                    items = current.allItems,
                    categorySlug = current.selectedCategorySlug,
                    searchQuery = current.searchQuery,
                    onlyAvailable = current.onlyAvailableFilter,
                    fastPrep = next
                )
            )
        }
    }

    fun resetFilters() {
        _uiState.update { current ->
            current.copy(
                selectedCategorySlug = "all",
                searchQuery = "",
                onlyAvailableFilter = false,
                fastPrepFilter = false,
                filteredItems = current.allItems
            )
        }
    }

    fun openFoodDetails(foodItemId: Long) {
        val item = _uiState.value.allItems.firstOrNull { it.id == foodItemId } ?: return
        _uiState.update {
            it.copy(
                selectedFoodItem = item,
                detailQuantity = 1,
                detailSpecialInstructions = "",
                statusMessage = null
            )
        }
    }

    fun closeFoodDetails() {
        _uiState.update { it.copy(selectedFoodItem = null, statusMessage = null) }
    }

    fun updateDetailQuantity(delta: Int) {
        _uiState.update {
            it.copy(detailQuantity = (it.detailQuantity + delta).coerceIn(1, 20))
        }
    }

    fun onSpecialInstructionsChange(notes: String) {
        _uiState.update { it.copy(detailSpecialInstructions = notes) }
    }

    /**
     * Staff & Admin action: Toggles whether a food item is available or sold out.
     * Calls `PATCH /api/v1/menu/items/{id}/availability` on Ktor and updates local state.
     */
    fun toggleFoodItemAvailability(foodItemId: Long) {
        val currentItem = _uiState.value.allItems.firstOrNull { it.id == foodItemId } ?: return
        val newAvailability = !currentItem.isAvailable

        viewModelScope.launch {
            val updatedItem = try {
                apiService.updateFoodAvailability(
                    id = foodItemId,
                    request = UpdateAvailabilityRequest(isAvailable = newAvailability)
                )
            } catch (_: Exception) {
                currentItem.copy(isAvailable = newAvailability)
            }

            _uiState.update { current ->
                val updatedList = current.allItems.map {
                    if (it.id == foodItemId) updatedItem else it
                }
                current.copy(
                    allItems = updatedList,
                    featuredItems = updatedList.filter { it.isFeatured && it.isAvailable },
                    filteredItems = applyFilters(
                        items = updatedList,
                        categorySlug = current.selectedCategorySlug,
                        searchQuery = current.searchQuery,
                        onlyAvailable = current.onlyAvailableFilter,
                        fastPrep = current.fastPrepFilter
                    ),
                    selectedFoodItem = if (current.selectedFoodItem?.id == foodItemId) {
                        updatedItem
                    } else {
                        current.selectedFoodItem
                    },
                    statusMessage = if (newAvailability) {
                        "${updatedItem.name} marked as Available."
                    } else {
                        "${updatedItem.name} marked as Sold Out."
                    }
                )
            }
        }
    }

    private fun applyFilters(
        items: List<FoodItemDto>,
        categorySlug: String,
        searchQuery: String,
        onlyAvailable: Boolean,
        fastPrep: Boolean
    ): List<FoodItemDto> {
        val query = searchQuery.trim()
        return items.filter { item ->
            val matchesCategory = categorySlug.equals("all", ignoreCase = true) ||
                item.categorySlug.equals(categorySlug, ignoreCase = true)
            val matchesSearch = query.isEmpty() ||
                item.name.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true) ||
                item.categoryName.contains(query, ignoreCase = true)
            val matchesAvailable = !onlyAvailable || item.isAvailable
            val matchesFastPrep = !fastPrep || item.estimatedPrepMinutes <= 20
            matchesCategory && matchesSearch && matchesAvailable && matchesFastPrep
        }
    }

    companion object {
        fun provideFactory(apiService: ChillApiService): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MenuViewModel(apiService) as T
                }
            }
    }
}
