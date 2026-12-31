package com.armishinwn.obsimonet

import android.app.Application
import androidx.room.Room
import com.armishinwn.obsimonet.data.local.ObsiMonetDatabase
import com.armishinwn.obsimonet.data.local.PaletteRepository
import com.armishinwn.obsimonet.data.prefs.ObsiMonetPreferences
import com.armishinwn.obsimonet.engine.ImageColorExtractor
import com.armishinwn.obsimonet.vault.VaultManager

class AppContainer(application: Application) {
    private val database: ObsiMonetDatabase = Room.databaseBuilder(
        application,
        ObsiMonetDatabase::class.java,
        "obsimonet_database",
    ).build()

    val paletteRepository: PaletteRepository = PaletteRepository(database.paletteDao())
    val preferences: ObsiMonetPreferences = ObsiMonetPreferences(application)
    val vaultManager: VaultManager = VaultManager(application)
    val imageColorExtractor: ImageColorExtractor = ImageColorExtractor(application)
}

class ObsiMonetApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
