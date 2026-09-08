package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.SavedItemEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.repository.HalalRepository
import com.example.model.ProductAnalysisResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class HistoryViewModel(
    private val repository: HalalRepository
) : ViewModel() {

    val scanHistory: StateFlow<List<ProductAnalysisResult>> = repository.getScanHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val savedItems: StateFlow<List<SavedItemEntity>> = repository.getSavedItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val shoppingItems: StateFlow<List<ShoppingItemEntity>> = repository.getAllShoppingItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearScanHistory()
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteScanHistory(id)
        }
    }

    // Shopping List Operations
    fun addCustomShoppingItem(
        name: String,
        brand: String? = null,
        category: String = "Pantry",
        status: String = "HALAL",
        notes: String? = null
    ) {
        viewModelScope.launch {
            val item = ShoppingItemEntity(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                brand = brand?.trim()?.ifBlank { null },
                category = category,
                status = status,
                isChecked = false,
                notes = notes?.trim()?.ifBlank { null }
            )
            repository.addShoppingItem(item)
        }
    }

    fun toggleShoppingItemChecked(id: String, isChecked: Boolean) {
        viewModelScope.launch {
            repository.updateShoppingItemChecked(id, isChecked)
        }
    }

    fun deleteShoppingItem(id: String) {
        viewModelScope.launch {
            repository.deleteShoppingItem(id)
        }
    }

    fun clearCompletedShoppingItems() {
        viewModelScope.launch {
            repository.clearCompletedShoppingItems()
        }
    }

    fun clearAllShoppingItems() {
        viewModelScope.launch {
            repository.clearAllShoppingItems()
        }
    }

    class Factory(private val repository: HalalRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository) as T
        }
    }
}
