package com.erencakir.bugundedoyduk

import android.content.Context
import com.erencakir.bugundedoyduk.data.local.AppDatabase
import com.erencakir.bugundedoyduk.data.local.SeedManager
import com.erencakir.bugundedoyduk.data.network.ConnectivityObserver
import com.erencakir.bugundedoyduk.data.price.LocalPriceSource
import com.erencakir.bugundedoyduk.data.price.PriceSource
import com.erencakir.bugundedoyduk.data.remote.CommunityRecipeDataSource
import com.erencakir.bugundedoyduk.data.remote.DisabledCommunityDataSource
import com.erencakir.bugundedoyduk.data.remote.FirestoreCommunityDataSource
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.google.firebase.FirebaseApp

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val connectivityObserver: ConnectivityObserver by lazy { ConnectivityObserver(appContext) }
    val priceSource: PriceSource by lazy { LocalPriceSource(database.priceDao()) }

    private val seedManager: SeedManager by lazy {
        SeedManager(
            context = appContext,
            recipeDao = database.recipeDao(),
            priceDao = database.priceDao()
        )
    }

    private val communityDataSource: CommunityRecipeDataSource by lazy {
        val firebaseInitialized = runCatching {
            FirebaseApp.getApps(appContext).isNotEmpty()
        }.getOrDefault(false)

        if (firebaseInitialized) {
            FirestoreCommunityDataSource()
        } else {
            DisabledCommunityDataSource()
        }
    }

    val recipeRepository: RecipeRepository by lazy {
        RecipeRepository(
            recipeDao = database.recipeDao(),
            favoriteDao = database.favoriteDao(),
            priceSource = priceSource,
            seedManager = seedManager,
            communityDataSource = communityDataSource
        )
    }
}
