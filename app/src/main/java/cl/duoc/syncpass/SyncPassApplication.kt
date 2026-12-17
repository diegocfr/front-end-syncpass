package cl.duoc.syncpass

import android.app.Application
import android.content.Context
import cl.duoc.syncpass.data.SessionManager
import cl.duoc.syncpass.data.SyncPassRepository
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.location.LocationProvider
import cl.duoc.syncpass.sync.ConnectivityObserver
import cl.duoc.syncpass.sync.SyncScheduler

class SyncPassApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        if (container.sesion.sesion.value != null) SyncScheduler.programarPeriodica(this)
    }
}

class AppContainer(contexto: Context) {
    val sesion = SessionManager(contexto)
    val baseDatos = SyncPassDatabase.crear(contexto)
    val ubicacion = LocationProvider(contexto)
    val conectividad = ConnectivityObserver(contexto)
    val repositorio = SyncPassRepository(baseDatos, sesion) {
        SyncScheduler.sincronizarPronto(contexto.applicationContext)
    }
}
