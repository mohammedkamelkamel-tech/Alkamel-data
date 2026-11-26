package com.alkamel.networkvault

import android.app.Application
import com.alkamel.networkvault.data.local.AlkamelVaultDatabase
import com.alkamel.networkvault.data.preferences.VaultPreferences
import com.alkamel.networkvault.data.repository.VaultRepository

class AlkamelVaultApp : Application() {

    lateinit var preferences: VaultPreferences
        private set

    lateinit var repository: VaultRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = VaultPreferences(this)
        AlkamelVaultDatabase.getInstance(this)
        repository = VaultRepository(this)
    }
}
