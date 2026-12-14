package com.example.carvo

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.carvo.ui.navigation.CarvoNavGraph
import com.example.carvo.ui.theme.CarvoBackground
import com.example.carvo.ui.theme.CarvoTheme
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: CarvoViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val trLocale = Locale.forLanguageTag("tr-TR")
        Locale.setDefault(trLocale)
        val config = Configuration(newBase.resources.configuration).apply {
            setLocale(trLocale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val trLocale = Locale.forLanguageTag("tr-TR")
        Locale.setDefault(trLocale)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CarvoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = CarvoBackground
                ) {
                    val navController = rememberNavController()
                    CarvoNavGraph(
                        navController = navController,
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    /**
     * Fiziksel Türkçe klavye ve Android Emülatör (Windows) üzerinden gelen
     * `ç, ğ, ı, İ, ö, ş, ü` gibi Unicode karakterleri (ACTION_MULTIPLE / KEYCODE_UNKNOWN)
     * Jetpack Compose'un yutmaması için doğrudan aktif InputConnection'a iletir.
     */
    @Suppress("DEPRECATION")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val unicodeText: String? = when {
            event.action == KeyEvent.ACTION_MULTIPLE &&
                event.keyCode == KeyEvent.KEYCODE_UNKNOWN &&
                !event.characters.isNullOrEmpty() -> event.characters

            event.action == KeyEvent.ACTION_DOWN &&
                event.keyCode == KeyEvent.KEYCODE_UNKNOWN &&
                event.unicodeChar > 0 -> String(Character.toChars(event.unicodeChar))

            else -> null
        }

        if (!unicodeText.isNullOrEmpty()) {
            val focusedView = currentFocus
            if (focusedView != null) {
                val ic = focusedView.onCreateInputConnection(EditorInfo())
                if (ic != null) {
                    ic.commitText(unicodeText, 1)
                    runCatching { ic.closeConnection() }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
