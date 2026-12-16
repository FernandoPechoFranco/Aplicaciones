package com.example.ventas.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.ventas.data.local.dao.ProductDao
import com.example.ventas.data.local.dao.SaleDao
import com.example.ventas.data.local.dao.UserDao
import com.example.ventas.data.local.entities.ProductEntity
import com.example.ventas.data.local.entities.SaleDetailEntity
import com.example.ventas.data.local.entities.SaleEntity
import com.example.ventas.data.local.entities.UserEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        SaleEntity::class,
        SaleDetailEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun saleDao(): SaleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ventas_database"
                )
                    .addCallback(DatabaseCallback(context))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val context: Context
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateDatabase(database)
                    }
                }
            }

            suspend fun populateDatabase(db: AppDatabase) {
                val userDao = db.userDao()
                val productDao = db.productDao()

                // Default Users
                userDao.insertUser(
                    UserEntity(
                        name = "Administrador",
                        email = "admin@ventas.com",
                        passwordHash = "admin123",
                        role = "Admin"
                    )
                )
                userDao.insertUser(
                    UserEntity(
                        name = "Vendedor Demo",
                        email = "vendedor@ventas.com",
                        passwordHash = "123456",
                        role = "Vendedor"
                    )
                )

                // Demo Products
                productDao.insertProduct(
                    ProductEntity(
                        name = "Café Molido Gourmet 500g",
                        description = "Café de grano selecto tueste medio",
                        price = 12.50,
                        stock = 45,
                        category = "Alimentos"
                    )
                )
                productDao.insertProduct(
                    ProductEntity(
                        name = "Auriculares Bluetooth Inalámbricos",
                        description = "Cancelación de ruido, batería 24h",
                        price = 35.00,
                        stock = 20,
                        category = "Electrónica"
                    )
                )
                productDao.insertProduct(
                    ProductEntity(
                        name = "Botella Térmica 750ml",
                        description = "Acero inoxidable, mantiene frío 12h",
                        price = 18.00,
                        stock = 30,
                        category = "Hogar"
                    )
                )
                productDao.insertProduct(
                    ProductEntity(
                        name = "Cuaderno A5 Tapa Dura",
                        description = "100 hojas rayadas de papel reciclado",
                        price = 5.50,
                        stock = 50,
                        category = "Papelería"
                    )
                )
                productDao.insertProduct(
                    ProductEntity(
                        name = "Camiseta de Algodón Negra (L)",
                        description = "100% algodón peinado de alta calidad",
                        price = 15.00,
                        stock = 15,
                        category = "Ropa"
                    )
                )
            }
        }
    }
}
