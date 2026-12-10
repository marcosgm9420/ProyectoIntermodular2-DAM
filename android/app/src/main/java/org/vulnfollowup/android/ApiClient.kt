package org.vulnfollowup.android

import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Llamadas a la API REST de VulnFollowUp.
 * Se usa HttpsURLConnection (incluida en Android) para no anadir librerias.
 * Estas funciones hacen red, asi que NUNCA se llaman desde el hilo principal.
 */
object ApiClient {

    // 10.0.2.2 es la IP con la que el emulador ve al PC donde corre el backend
    const val BASE_URL = "https://10.0.2.2:8443"

    /** Resultado del login: el token si fue bien, o el codigo HTTP si no. */
    sealed class LoginResult {
        data class Ok(val token: String) : LoginResult()
        data class Error(val httpCode: Int) : LoginResult()
    }

    /** POST /api/auth/login con {"username", "password"}; la API devuelve {"token": "..."}. */
    fun login(username: String, password: String): LoginResult {
        val connection = URL("$BASE_URL/api/auth/login").openConnection() as HttpsURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")

            val body = JSONObject()
                .put("username", username)
                .put("password", password)
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            val code = connection.responseCode
            if (code != 200) {
                return LoginResult.Error(code)
            }
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            return LoginResult.Ok(JSONObject(response).getString("token"))
        } finally {
            connection.disconnect()
        }
    }
}
