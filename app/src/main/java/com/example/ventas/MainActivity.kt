package com.example.ventas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ventas.data.local.AppDatabase
import com.example.ventas.data.repository.ProductRepository
import com.example.ventas.data.repository.SalesRepository
import com.example.ventas.data.repository.UserRepository
import com.example.ventas.ui.navigation.Screen
import com.example.ventas.ui.screens.auth.AuthViewModel
import com.example.ventas.ui.screens.auth.LoginScreen
import com.example.ventas.ui.screens.auth.RegisterScreen
import com.example.ventas.ui.screens.cart.CartScreen
import com.example.ventas.ui.screens.cart.CartViewModel
import com.example.ventas.ui.screens.history.SalesHistoryScreen
import com.example.ventas.ui.screens.history.SalesHistoryViewModel
import com.example.ventas.ui.screens.products.ProductListScreen
import com.example.ventas.ui.screens.products.ProductViewModel
import com.example.ventas.ui.theme.VentasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val userRepository = UserRepository(database.userDao())
        val productRepository = ProductRepository(database.productDao())
        val salesRepository = SalesRepository(database.saleDao(), database.productDao())

        val authViewModel = AuthViewModel(userRepository)
        val productViewModel = ProductViewModel(productRepository)
        val cartViewModel = CartViewModel(salesRepository)
        val historyViewModel = SalesHistoryViewModel(salesRepository)

        setContent {
            VentasTheme {
                MainApp(
                    authViewModel = authViewModel,
                    productViewModel = productViewModel,
                    cartViewModel = cartViewModel,
                    historyViewModel = historyViewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    authViewModel: AuthViewModel,
    productViewModel: ProductViewModel,
    cartViewModel: CartViewModel,
    historyViewModel: SalesHistoryViewModel
) {
    val authUiState by authViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()
    val navController = rememberNavController()

    val currentUser = authUiState.currentUser

    if (currentUser == null) {
        NavHost(
            navController = navController,
            startDestination = Screen.Login.route
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    authViewModel = authViewModel,
                    onLoginSuccess = {
                        // Logged in
                    },
                    onNavigateToRegister = {
                        navController.navigate(Screen.Register.route)
                    }
                )
            }
            composable(Screen.Register.route) {
                RegisterScreen(
                    authViewModel = authViewModel,
                    onRegisterSuccess = {
                        // Logged in
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    } else {
        val bottomNavItems = listOf(
            Screen.Products,
            Screen.Cart,
            Screen.History
        )

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("VentasApp", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Hola, ${currentUser.name} (${currentUser.role})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { authViewModel.logout() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Cerrar Sesión"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            },
            bottomBar = {
                NavigationBar {
                    bottomNavItems.forEach { screen ->
                        val selected = currentRoute == screen.route
                        NavigationBarItem(
                            icon = {
                                if (screen is Screen.Cart && cartUiState.cartItems.isNotEmpty()) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text("${cartUiState.cartItems.sumOf { it.quantity }}")
                                            }
                                        }
                                    ) {
                                        Icon(
                                            screen.icon!!,
                                            contentDescription = screen.title
                                        )
                                    }
                                } else {
                                    Icon(screen.icon!!, contentDescription = screen.title)
                                }
                            },
                            label = { Text(screen.title) },
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Products.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Products.route) {
                    ProductListScreen(
                        productViewModel = productViewModel,
                        onAddToCart = { product ->
                            cartViewModel.addToCart(product)
                        }
                    )
                }
                composable(Screen.Cart.route) {
                    CartScreen(
                        cartViewModel = cartViewModel,
                        currentUserName = currentUser.name,
                        onSaleSuccess = {
                            cartViewModel.resetSaleStatus()
                            navController.navigate(Screen.History.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(Screen.History.route) {
                    SalesHistoryScreen(historyViewModel = historyViewModel)
                }
            }
        }
    }
}
