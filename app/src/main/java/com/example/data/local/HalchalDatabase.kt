package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [MenuItemEntity::class, CartItemEntity::class, OrderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HalchalDatabase : RoomDatabase() {
    abstract fun menuDao(): MenuDao
    abstract fun cartDao(): CartDao
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile
        private var INSTANCE: HalchalDatabase? = null

        fun getInstance(context: Context): HalchalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HalchalDatabase::class.java,
                    "halchal_street_food.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.menuDao()?.let { dao ->
                                    if (dao.getCount() == 0) {
                                        dao.insertAll(SeedCatalog.initialMenuItems())
                                    }
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object SeedCatalog {
    fun initialMenuItems(): List<MenuItemEntity> = listOf(
        // PATTIES
        MenuItemEntity(
            name = "Veg Patties",
            description = "Flaky golden puff pastry stuffed with spiced aloo masala & green chutney.",
            category = "PATTIES",
            price = 25,
            imageKey = "PATTIES",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Paneer Patties",
            description = "Crispy tandoori-spiced puff filled with soft masala paneer cubes & onions.",
            category = "PATTIES",
            price = 35,
            imageKey = "PATTIES",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Cheese Patties",
            description = "Hot baked patties loaded with melted mozzarella, sweet corn & street masala.",
            category = "PATTIES",
            price = 40,
            imageKey = "PATTIES",
            isEggItem = false
        ),

        // CHOWMEIN
        MenuItemEntity(
            name = "Veg Chowmein Half",
            description = "High-flame wok-tossed desi noodles with crunchy cabbage, carrot & capsicum.",
            category = "CHOWMEIN",
            price = 40,
            imageKey = "CHOWMEIN",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Veg Chowmein Full",
            description = "Full platter of smoky street-style veg chowmein tossed with soy & chili sauces.",
            category = "CHOWMEIN",
            price = 70,
            imageKey = "CHOWMEIN",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Paneer Chowmein Half",
            description = "Sizzling noodles tossed with golden seared paneer cubes & crisp veggies.",
            category = "CHOWMEIN",
            price = 50,
            imageKey = "CHOWMEIN",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Paneer Chowmein Full",
            description = "Generous full plate of Halchal paneer chowmein with spicy garlic tadka.",
            category = "CHOWMEIN",
            price = 90,
            imageKey = "CHOWMEIN",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Egg Chowmein Half",
            description = "Street-style noodles wok-tossed with scrambled masala egg & spring onions.",
            category = "CHOWMEIN",
            price = 55,
            imageKey = "CHOWMEIN",
            isEggItem = true
        ),
        MenuItemEntity(
            name = "Egg Chowmein Full",
            description = "Full portion loaded with double scrambled egg, chili-garlic sauce & herbs.",
            category = "CHOWMEIN",
            price = 90,
            imageKey = "CHOWMEIN",
            isEggItem = true
        ),
        MenuItemEntity(
            name = "Special Chowmein",
            description = "Halchal signature loaded chowmein with paneer, sweet corn & secret Schezwan spice.",
            category = "CHOWMEIN",
            price = 100,
            imageKey = "CHOWMEIN",
            isEggItem = false
        ),

        // EGG ITEMS
        MenuItemEntity(
            name = "Boiled Egg",
            description = "2 fresh farm boiled eggs served hot with black salt & Halchal chaat masala.",
            category = "EGG",
            price = 15,
            imageKey = "EGG",
            isEggItem = true
        ),
        MenuItemEntity(
            name = "Half Fry Egg",
            description = "Butter-tawa sunny-side up egg topped with crushed pepper, onion & green chili.",
            category = "EGG",
            price = 25,
            imageKey = "EGG",
            isEggItem = true
        ),
        MenuItemEntity(
            name = "Double Egg Omelette",
            description = "Fluffy two-egg desi masala omelette with chopped onions, coriander & buttered toast.",
            category = "EGG",
            price = 40,
            imageKey = "EGG",
            isEggItem = true
        ),
        MenuItemEntity(
            name = "Egg Roll",
            description = "Crispy lachha paratha layered with double egg, crunchy onions & mint-chili chutney.",
            category = "EGG",
            price = 50,
            imageKey = "EGG",
            isEggItem = true
        ),
        MenuItemEntity(
            name = "Egg Chowmein",
            description = "₹55 onwards (Half ₹55 • Full ₹90) — Classic wok-fried egg noodles with desi sauces.",
            category = "EGG",
            price = 55,
            imageKey = "CHOWMEIN",
            isEggItem = true
        ),

        // MOMOS
        MenuItemEntity(
            name = "Veg Steamed Momos",
            description = "8 soft steamed dumplings filled with spiced veggies, served with fiery red chutney.",
            category = "MOMOS",
            price = 50,
            imageKey = "MOMOS",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Veg Fried Momos",
            description = "8 crispy golden-fried momos tossed in chaat masala with garlic chili dip.",
            category = "MOMOS",
            price = 60,
            imageKey = "MOMOS",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Paneer Momos",
            description = "8 juicy momos stuffed with grated paneer, ginger & herbs with creamy mayo & chutney.",
            category = "MOMOS",
            price = 70,
            imageKey = "MOMOS",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Special Fried Momos",
            description = "Extra-crunchy kurkure-style paneer & veg fried momos glazed in Schezwan sauce.",
            category = "MOMOS",
            price = 80,
            imageKey = "MOMOS",
            isEggItem = false
        ),

        // FINGER CHIPS
        MenuItemEntity(
            name = "Finger Chips Half",
            description = "Crispy golden potato fries dusted with tangy salt & served with tomato ketchup.",
            category = "FINGER_CHIPS",
            price = 40,
            imageKey = "FINGER_CHIPS",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Finger Chips Full",
            description = "Large sharing cone of crunchy hot potato finger chips with mint dip.",
            category = "FINGER_CHIPS",
            price = 70,
            imageKey = "FINGER_CHIPS",
            isEggItem = false
        ),
        MenuItemEntity(
            name = "Peri Peri Finger Chips",
            description = "Extra-crisp fries tossed generously in smoky spicy peri-peri masala & mayo dip.",
            category = "FINGER_CHIPS",
            price = 80,
            imageKey = "FINGER_CHIPS",
            isEggItem = false
        )
    )
}
