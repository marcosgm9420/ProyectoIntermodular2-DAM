package org.vulnfollowup.android

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Pantalla tras el login (esqueleto). En la fase final mostrara el listado de
 * vulnerabilidades llamando a GET /api/vulnerabilities con el token guardado.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val session = Session(this)

        findViewById<TextView>(R.id.textWelcome).text = getString(R.string.welcome, session.username)

        findViewById<Button>(R.id.buttonLogout).setOnClickListener {
            session.clear()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
