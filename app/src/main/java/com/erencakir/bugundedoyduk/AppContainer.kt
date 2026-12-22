package com.erencakir.bugundedoyduk

import android.content.Context
import com.erencakir.bugundedoyduk.data.auth.AuthRepository
import com.erencakir.bugundedoyduk.data.local.AppDatabase
import com.erencakir.bugundedoyduk.data.local.SavingsScorecardStore
import com.erencakir.bugundedoyduk.data.local.SeedManager
import com.erencakir.bugundedoyduk.data.network.ConnectivityObserver
import com.erencakir.bugundedoyduk.data.price.LocalPriceSource
import com.erencakir.bugundedoyduk.data.price.PriceAlertRepository
import com.erencakir.bugundedoyduk.data.price.PriceSource
import com.erencakir.bugundedoyduk.data.remote.CommunityRecipeDataSource
import com.erencakir.bugundedoyduk.data.remote.DisabledCommunityDataSource
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.erencakir.bugundedoyduk.data.remote.FirestoreCommunityDataSource
import com.erencakir.bugundedoyduk.data.repository.CommentRepository
import com.erencakir.bugundedoyduk.data.repository.ModerationRepository
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.data.repository.ShoppingListRepository
import com.erencakir.bugundedoyduk.data.voice.Ai33VoiceClient
import com.erencakir.bugundedoyduk.data.voice.AmbientMusicEngine
import com.erencakir.bugundedoyduk.data.voice.VoiceGuideManager
import com.erencakir.bugundedoyduk.ui.theme.ThemePreferenceManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val connectivityObserver: ConnectivityObserver by lazy { ConnectivityObserver(appContext) }
    val priceAlertRepository: PriceAlertRepository by lazy { PriceAlertRepository(appContext) }
    val priceSource: PriceSource by lazy {
        LocalPriceSource(
            context = appContext,
            priceDao = database.priceDao(),
            onPricesUpdated = { latest -> priceAlertRepository.evaluateAndNotify(latest) }
        )
    }

    val themePreferenceManager: ThemePreferenceManager by lazy {
        ThemePreferenceManager(appContext)
    }

    val savingsScorecardStore: SavingsScorecardStore by lazy {
        SavingsScorecardStore(appContext)
    }

    val shoppingListRepository: ShoppingListRepository by lazy {
        ShoppingListRepository(
            dao = database.shoppingListDao(),
            priceSource = priceSource
        )
    }

    val moderationRepository: ModerationRepository by lazy {
        ModerationRepository(appContext)
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            context = appContext,
            userAccountDao = database.userAccountDao(),
            moderationRepository = moderationRepository
        )
    }

    val ai33VoiceClient: Ai33VoiceClient by lazy {
        Ai33VoiceClient(appContext)
    }

    val voiceGuideManager: VoiceGuideManager by lazy {
        VoiceGuideManager(
            context = appContext,
            ai33Client = ai33VoiceClient
        )
    }

    val ambientMusicEngine: AmbientMusicEngine by lazy {
        AmbientMusicEngine(appContext)
    }

    private val seedManager: SeedManager by lazy {
        SeedManager(
            context = appContext,
            recipeDao = database.recipeDao(),
            priceDao = database.priceDao()
        )
    }

    private val communityDataSource: CommunityRecipeDataSource by lazy {
        if (FirebaseBootstrap.configureIfAvailable(appContext)) {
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

    val commentRepository: CommentRepository by lazy {
        CommentRepository(
            commentDao = database.commentDao(),
            communityDataSource = communityDataSource
        )
    }
}
