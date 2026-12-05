package com.erencakir.bugundedoyduk

import android.content.Context
import com.erencakir.bugundedoyduk.data.local.AppDatabase
import com.erencakir.bugundedoyduk.data.local.SeedManager
import com.erencakir.bugundedoyduk.data.price.LocalPriceSource
import com.erencakir.bugundedoyduk.data.price.PriceSource
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val priceSource: PriceSource by lazy { LocalPriceSource(database.priceDao()) }
    private val seedManager: SeedManager by lazy {
        SeedManager(
            context = appContext,
            recipeDao = database.recipeDao(),
            priceDao = database.priceDao()
        )
    }
    val recipeRepository: RecipeRepository by lazy {
        RecipeRepository(
            recipeDao = database.recipeDao(),
            favoriteDao = database.favoriteDao(),
            priceSource = priceSource,
            seedManager = seedManager
        )
    }
}
