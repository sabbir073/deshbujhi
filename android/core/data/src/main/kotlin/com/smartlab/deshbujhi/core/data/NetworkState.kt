package com.smartlab.deshbujhi.core.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Whether the phone has a network at all. With one the server may still be out of reach. */
internal class NetworkState @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun online(): Boolean {
        val networks = context.getSystemService(ConnectivityManager::class.java) ?: return true
        return networks.getNetworkCapabilities(networks.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
