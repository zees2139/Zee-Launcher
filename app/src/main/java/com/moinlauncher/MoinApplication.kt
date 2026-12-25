package com.moinlauncher

import android.app.Application
import com.moinlauncher.data.auth.OfflineAccountRepository
import com.moinlauncher.data.controls.ControlLayoutRepository
import com.moinlauncher.data.instances.InstanceRepository

class MoinApplication : Application() {
    lateinit var accountRepository: OfflineAccountRepository
        private set
    lateinit var controlLayoutRepository: ControlLayoutRepository
        private set
    lateinit var instanceRepository: InstanceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        accountRepository = OfflineAccountRepository(this)
        controlLayoutRepository = ControlLayoutRepository(this)
        instanceRepository = InstanceRepository(this)
    }
}
