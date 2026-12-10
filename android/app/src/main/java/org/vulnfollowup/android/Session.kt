package org.vulnfollowup.android

import android.content.Context

/**
 * Guarda el token y el usuario en SharedPreferences (privadas de la app),
 * para no tener que iniciar sesion cada vez que se abre.
 */
class Session(context: Context) {

    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString("token", null)
        set(value) = prefs.edit().putString("token", value).apply()

    var username: String?
        get() = prefs.getString("username", null)
        set(value) = prefs.edit().putString("username", value).apply()

    fun isLoggedIn() = token != null

    fun clear() = prefs.edit().clear().apply()
}
