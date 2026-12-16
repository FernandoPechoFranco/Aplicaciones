package com.example.ventas.ui.screens.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ventas.data.local.entities.ProductEntity
import com.example.ventas.data.repository.CartItem
import com.example.ventas.data.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CartUiState(
    val cartItems: List<CartItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,
    val saleCompleted: Boolean = false
)

class CartViewModel(private val salesRepository: SalesRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    fun addToCart(product: ProductEntity) {
        val currentList = _uiState.value.cartItems.toMutableList()
        val existingIndex = currentList.indexOfFirst { it.product.id == product.id }

        if (existingIndex >= 0) {
            val existingItem = currentList[existingIndex]
            if (existingItem.quantity < product.stock) {
                currentList[existingIndex] = existingItem.copy(quantity = existingItem.quantity + 1)
            }
        } else {
            if (product.stock > 0) {
                currentList.add(CartItem(product = product, quantity = 1))
            }
        }

        updateCartState(currentList)
    }

    fun incrementQuantity(cartItem: CartItem) {
        if (cartItem.quantity < cartItem.product.stock) {
            val currentList = _uiState.value.cartItems.toMutableList()
            val index = currentList.indexOfFirst { it.product.id == cartItem.product.id }
            if (index >= 0) {
                currentList[index] = cartItem.copy(quantity = cartItem.quantity + 1)
                updateCartState(currentList)
            }
        }
    }

    fun decrementQuantity(cartItem: CartItem) {
        val currentList = _uiState.value.cartItems.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == cartItem.product.id }
        if (index >= 0) {
            if (cartItem.quantity > 1) {
                currentList[index] = cartItem.copy(quantity = cartItem.quantity - 1)
            } else {
                currentList.removeAt(index)
            }
            updateCartState(currentList)
        }
    }

    fun removeItem(cartItem: CartItem) {
        val currentList = _uiState.value.cartItems.filter { it.product.id != cartItem.product.id }
        updateCartState(currentList)
    }

    fun clearCart() {
        updateCartState(emptyList())
    }

    private fun updateCartState(newList: List<CartItem>) {
        val total = newList.sumOf { it.subtotal }
        _uiState.value = _uiState.value.copy(
            cartItems = newList,
            totalAmount = total,
            errorMessage = null
        )
    }

    fun processCheckout(sellerName: String, paymentMethod: String) {
        val items = _uiState.value.cartItems
        if (items.isEmpty()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)
            val result = salesRepository.processSale(sellerName, items, paymentMethod)
            result.fold(
                onSuccess = {
                    _uiState.value = CartUiState(saleCompleted = true)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = error.message ?: "Error al procesar la venta"
                    )
                }
            )
        }
    }

    fun resetSaleStatus() {
        _uiState.value = _uiState.value.copy(saleCompleted = false, errorMessage = null)
    }
}
