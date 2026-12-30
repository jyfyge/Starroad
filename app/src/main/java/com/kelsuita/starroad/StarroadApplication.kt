package com.kelsuita.starroad

import android.app.Application
import androidx.room.InvalidationTracker
import com.kelsuita.starroad.data.Languages
import com.kelsuita.starroad.data.PreferencesStore
import com.kelsuita.starroad.data.db.DatabaseSeeder
import com.kelsuita.starroad.data.db.StarroadDatabase
import com.kelsuita.starroad.data.repo.BudgetRepository
import com.kelsuita.starroad.data.repo.CycleRepository
import com.kelsuita.starroad.data.repo.DetailRepository
import com.kelsuita.starroad.data.repo.MasterDataRepository
import com.kelsuita.starroad.data.repo.TemplateRepository
import com.kelsuita.starroad.sync.lch.LchImportRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

class StarroadApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var database: StarroadDatabase
        private set
    lateinit var preferences: PreferencesStore
        private set
    lateinit var importRepository: LchImportRepository
        private set
    lateinit var detailRepository: DetailRepository
        private set
    lateinit var cycleRepository: CycleRepository
        private set
    lateinit var budgetRepository: BudgetRepository
        private set
    lateinit var templateRepository: TemplateRepository
        private set
    lateinit var masterDataRepository: MasterDataRepository
        private set
    lateinit var seedDeferred: Deferred<Unit>
        private set

    private var localChangeObserver: InvalidationTracker.Observer? = null

    override fun onCreate() {
        super.onCreate()
        Languages.attach(this)
        preferences = PreferencesStore(this)
        Languages.set(preferences.language())
        PredictiveBack.apply(applicationInfo, preferences.appearance().predictiveBackEnabled)
        database = StarroadDatabase.getInstance(this)
        importRepository = LchImportRepository(database, preferences, applicationContext)
        detailRepository = DetailRepository(database)
        cycleRepository = CycleRepository(database)
        budgetRepository = BudgetRepository(database)
        templateRepository = TemplateRepository(database)
        masterDataRepository = MasterDataRepository(database)
        seedDeferred = appScope.async {
            PreferencesStore.withLocalChangeTrackingSuppressed {
                DatabaseSeeder.seedIfNeeded(database)
                database.invalidationTracker.refreshVersionsSync()
            }
            registerLocalChangeObserver()
        }
    }

    private fun registerLocalChangeObserver() {
        if (localChangeObserver != null) return
        val observer = object : InvalidationTracker.Observer(SYNCED_TABLES) {
            override fun onInvalidated(tables: Set<String>) {
                if (!PreferencesStore.isLocalChangeTrackingSuppressed()) {
                    preferences.touchLocalDataChange()
                }
            }
        }
        localChangeObserver = observer
        database.invalidationTracker.addObserver(observer)
    }

    companion object {
        private val SYNCED_TABLES = arrayOf(
            "app_config",
            "book",
            "currency",
            "account_group",
            "account",
            "category_big",
            "category_small",
            "tag_group",
            "tag",
            "shop_group",
            "shop",
            "member",
            "detail_link",
            "location",
            "detail",
            "budget_group",
            "budget_item",
            "budget_item_filter",
            "cycle_plan",
            "template",
        )
    }
}
