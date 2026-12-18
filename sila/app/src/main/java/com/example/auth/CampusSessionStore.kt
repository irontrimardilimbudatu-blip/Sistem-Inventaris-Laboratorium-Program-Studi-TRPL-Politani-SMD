package com.example.auth

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

object CampusSessionStore {
    private const val PREF_NAME = "labtrpl_campus_session"
    private const val KEY_ACTIVE_UID = "active_campus_uid"
    const val POLITANI_CAMPUS = "Politeknik Pertanian Negeri Samarinda"
    const val DEFAULT_CAMPUS = POLITANI_CAMPUS

    private val _activeCampusUid = MutableStateFlow<String?>(null)
    val activeCampusUid: StateFlow<String?> = _activeCampusUid.asStateFlow()

    private var initialized = false

    fun init(context: Context) {
        if (!initialized) {
            val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            _activeCampusUid.value = prefs.getString(KEY_ACTIVE_UID, null)
            initialized = true
        }
    }

    fun setActiveCampusSession(context: Context, uid: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ACTIVE_UID, uid)
            .apply()
        initialized = true
        _activeCampusUid.value = uid
    }

    fun clearSession(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_ACTIVE_UID).apply()
        initialized = true
        _activeCampusUid.value = null
    }

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
