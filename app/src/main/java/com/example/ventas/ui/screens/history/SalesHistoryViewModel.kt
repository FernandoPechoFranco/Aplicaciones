package com.example.ventas.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ventas.data.local.entities.SaleDetailEntity
import com.example.ventas.data.local.entities.SaleEntity
import com.example.ventas.data.repository.SalesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SalesHistoryViewModel(private val salesRepository: SalesRepository) : ViewModel() {
    val salesHistory: StateFlow<List<SaleEntity>> = salesRepository.allSales
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun getSaleDetails(saleId: Int): Flow<List<SaleDetailEntity>> {
        return salesRepository.getSaleDetails(saleId)
    }
}
