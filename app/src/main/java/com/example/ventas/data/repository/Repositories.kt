package com.example.ventas.data.repository

import com.example.ventas.data.local.dao.ProductDao
import com.example.ventas.data.local.dao.SaleDao
import com.example.ventas.data.local.dao.UserDao
import com.example.ventas.data.local.entities.ProductEntity
import com.example.ventas.data.local.entities.SaleDetailEntity
import com.example.ventas.data.local.entities.SaleEntity
import com.example.ventas.data.local.entities.UserEntity
import kotlinx.coroutines.flow.Flow

class UserRepository(private val userDao: UserDao) {
    suspend fun registerUser(user: UserEntity): Result<Long> {
        return try {
            val existing = userDao.getUserByEmail(user.email)
            if (existing != null) {
                Result.failure(Exception("El correo ya está registrado"))
            } else {
                val id = userDao.insertUser(user)
                Result.success(id)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginUser(email: String, passwordHash: String): Result<UserEntity> {
        return try {
            val user = userDao.getUserByEmailAndPassword(email, passwordHash)
            if (user != null) {
                Result.success(user)
            } else {
                Result.failure(Exception("Correo o contraseña incorrectos"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getAllUsers(): Flow<List<UserEntity>> = userDao.getAllUsers()
}

class ProductRepository(private val productDao: ProductDao) {
    val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()

    suspend fun addProduct(product: ProductEntity): Long {
        return productDao.insertProduct(product)
    }

    suspend fun updateProduct(product: ProductEntity) {
        productDao.updateProduct(product)
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.deleteProduct(product)
    }

    suspend fun updateStock(productId: Int, newStock: Int) {
        productDao.updateStock(productId, newStock)
    }
}

data class CartItem(
    val product: ProductEntity,
    var quantity: Int
) {
    val subtotal: Double get() = product.price * quantity
}

class SalesRepository(
    private val saleDao: SaleDao,
    private val productDao: ProductDao
) {
    val allSales: Flow<List<SaleEntity>> = saleDao.getAllSales()

    fun getSaleDetails(saleId: Int): Flow<List<SaleDetailEntity>> {
        return saleDao.getSaleDetailsForSale(saleId)
    }

    suspend fun processSale(
        sellerName: String,
        cartItems: List<CartItem>,
        paymentMethod: String = "Efectivo"
    ): Result<Long> {
        if (cartItems.isEmpty()) {
            return Result.failure(Exception("El carrito está vacío"))
        }

        return try {
            for (item in cartItems) {
                val currentProduct = productDao.getProductById(item.product.id)
                if (currentProduct == null || currentProduct.stock < item.quantity) {
                    return Result.failure(
                        Exception("Stock insuficiente para: ${item.product.name}")
                    )
                }
            }

            val totalAmount = cartItems.sumOf { it.subtotal }
            val sale = SaleEntity(
                totalAmount = totalAmount,
                sellerName = sellerName,
                paymentMethod = paymentMethod
            )

            val saleId = saleDao.insertSale(sale).toInt()

            val details = cartItems.map { item ->
                val newStock = item.product.stock - item.quantity
                productDao.updateStock(item.product.id, newStock)

                SaleDetailEntity(
                    saleId = saleId,
                    productId = item.product.id,
                    productName = item.product.name,
                    quantity = item.quantity,
                    unitPrice = item.product.price,
                    subtotal = item.subtotal
                )
            }

            saleDao.insertSaleDetails(details)
            Result.success(saleId.toLong())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
