package org.vulnfollowup.android

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Pantalla de login: llama a POST /api/auth/login y guarda el token. */
class LoginActivity : AppCompatActivity() {

    private lateinit var session: Session

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = Session(this)

        // Si ya hay sesion guardada, se entra directamente
        if (session.isLoggedIn()) {
            openMain()
            return
        }

        setContentView(R.layout.activity_login)

        // Permiso de red local (Android 17+): sin el, la app no puede hablar con el backend del PC.
        // Es un permiso "peligroso", asi que se pide al usuario la primera vez.
        if (checkSelfPermission(LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(LOCAL_NETWORK), 1)
        }

        val editUsername = findViewById<EditText>(R.id.editUsername)
        val editPassword = findViewById<EditText>(R.id.editPassword)
        val buttonLogin = findViewById<Button>(R.id.buttonLogin)
        val progress = findViewById<ProgressBar>(R.id.progress)
        val textError = findViewById<TextView>(R.id.textError)

        buttonLogin.setOnClickListener {
            val username = editUsername.text.toString().trim()
            val password = editPassword.text.toString()
            if (username.isEmpty() || password.isEmpty()) {
                textError.setText(R.string.empty_fields)
                return@setOnClickListener
            }

            textError.text = ""
            buttonLogin.isEnabled = false
            progress.visibility = View.VISIBLE

            // La red no se puede usar en el hilo principal: se hace en otro hilo
            // y el resultado se pinta de vuelta en el hilo principal con runOnUiThread
            Thread {
                var connectionError: String? = null
                val result = try {
                    ApiClient.login(username, password)
                } catch (e: Exception) {
                    connectionError = e.message
                    null
                }

                runOnUiThread {
                    buttonLogin.isEnabled = true
                    progress.visibility = View.GONE
                    when (result) {
                        is ApiClient.LoginResult.Ok -> {
                            session.token = result.token
                            session.username = username
                            openMain()
                        }
                        is ApiClient.LoginResult.Error -> textError.setText(R.string.bad_credentials)
                        null -> textError.text = getString(R.string.connection_error, connectionError)
                    }
                }
            }.start()
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
