package com.clipone.app

import android.app.Application
import com.clipone.app.data.db.AppDatabase
import com.clipone.app.data.keys.KeyVault
import com.clipone.app.data.templates.TemplateRepository
import com.clipone.app.data.api.ApiClient

class ClipOneApp : Application() {
    lateinit var db: AppDatabase
        private set
    lateinit var keyVault: KeyVault
        private set
    lateinit var templates: TemplateRepository
        private set
    lateinit var api: ApiClient
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        db = AppDatabase.build(this)
        keyVault = KeyVault(this)
        templates = TemplateRepository(this)
        api = ApiClient()
    }

    companion object { lateinit var instance: ClipOneApp; private set }
}
