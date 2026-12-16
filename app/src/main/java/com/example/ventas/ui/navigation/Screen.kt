package com.example.ventas.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String = "", val icon: ImageVector? = null) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Products : Screen("products", "Catálogo", Icons.Default.Inventory)
    object Cart : Screen("cart", "Carrito", Icons.Default.ShoppingCart)
    object History : Screen("history", "Historial", Icons.Default.History)
}
