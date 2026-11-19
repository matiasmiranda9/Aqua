package cl.duoc.aquacheck.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal fun observarConectividad(context: Context): Flow<Boolean> = callbackFlow {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    fun publicar() {
        val capacidades = manager.getNetworkCapabilities(manager.activeNetwork)
        trySend(capacidades?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true)
    }

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = publicar()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = publicar()
        override fun onLost(network: Network) = publicar()
    }
    manager.registerDefaultNetworkCallback(callback)
    publicar()
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()
