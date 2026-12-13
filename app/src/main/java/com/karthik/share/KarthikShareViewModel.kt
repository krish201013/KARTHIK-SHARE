package com.karthik.share

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class KarthikShareViewModel(app: Application) : AndroidViewModel(app) {

    val identity = KarthikIdentity(app)
    private val dao = KarthikShareDatabase.obtain(app).contactDao()

    var myName by mutableStateOf(identity.myName)
        private set
    var sharing by mutableStateOf(identity.sharingOn)
        private set

    private val _contacts = MutableStateFlow<List<KarthikContact>>(emptyList())
    val contacts: StateFlow<List<KarthikContact>> = _contacts.asStateFlow()

    var trackedCode by mutableStateOf<String?>(null)
        private set
    var trackedName by mutableStateOf<String>("")
        private set
    private val _trackedLive = MutableStateFlow<KarthikLiveLocation?>(null)
    val trackedLive: StateFlow<KarthikLiveLocation?> = _trackedLive.asStateFlow()
    private var trackJob: Job? = null

    init {
        reloadContacts()
    }

    fun reloadContacts() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { dao.all() }
            _contacts.value = list
        }
    }

    fun setName(name: String) {
        myName = name
        identity.myName = name
    }

    /** Called only from a real user tap on the toggle; never from anywhere else in the app. */
    fun setSharing(on: Boolean) {
        sharing = on
        identity.sharingOn = on
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, KarthikShareLocationService::class.java)
        if (on) {
            ContextCompat.startForegroundService(ctx, intent)
        } else {
            ctx.stopService(intent)
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    KarthikShareRepo.markStopped(identity.myCode)
                } catch (e: Exception) {
                    // offline; fine, the service's own onDestroy already tried
                }
            }
        }
    }

    fun startTracking(rawCode: String, knownName: String = "") {
        val code = KarthikCode.normalize(rawCode)
        if (!KarthikCode.isValidShape(code)) return
        trackJob?.cancel()
        trackedCode = code
        trackedName = knownName
        _trackedLive.value = null
        trackJob = viewModelScope.launch {
            KarthikShareRepo.observe(code).collect { live ->
                _trackedLive.value = live
                if (live != null && live.isFresh) {
                    withContext(Dispatchers.IO) {
                        dao.updateLast(code, live.lat, live.lng, live.updatedAt)
                    }
                }
            }
        }
    }

    fun stopTracking() {
        trackJob?.cancel()
        trackJob = null
        trackedCode = null
        _trackedLive.value = null
    }

    fun saveContact(code: String, name: String) {
        val norm = KarthikCode.normalize(code)
        if (!KarthikCode.isValidShape(norm) || name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsert(
                KarthikContact(
                    code = norm,
                    name = name.trim(),
                    addedAt = System.currentTimeMillis(),
                    colorIndex = (norm.hashCode() and 0x7fffffff) % KarthikPalette.size
                )
            )
            withContext(Dispatchers.Main) { reloadContacts() }
        }
    }

    fun deleteContact(code: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(code)
            withContext(Dispatchers.Main) { reloadContacts() }
        }
    }
}
