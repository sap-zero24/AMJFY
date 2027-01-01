package com.amj.music

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amj.music.core.model.AppLanguage
import com.amj.music.core.model.AppPreferences
import com.amj.music.domain.usecase.ObserveAppPreferencesUseCase
import com.amj.music.navigation.AmjNavHost
import com.amj.music.ui.theme.AmjBackground
import com.amj.music.ui.theme.AmjTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var observeAppPreferences: ObserveAppPreferencesUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val crashPrefs = getSharedPreferences(AmjApplication.CRASH_PREFS, MODE_PRIVATE)
        val previousCrash = crashPrefs.getString(AmjApplication.KEY_LAST_CRASH, null)

        setContent {
            if (!previousCrash.isNullOrBlank()) {
                MaterialTheme {
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text("AMJ diagnostic report") },
                        text = {
                            Text(
                                text = previousCrash,
                                modifier = Modifier.verticalScroll(rememberScrollState()).padding(4.dp),
                                fontFamily = FontFamily.Monospace
                            )
                        },
                        confirmButton = {
                            androidx.compose.foundation.layout.Column {
                                Button(onClick = {
                                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText("AMJ crash report", previousCrash)
                                    )
                                }) {
                                    Text("Copy full error")
                                }
                                TextButton(onClick = {
                                    crashPrefs.edit().remove(AmjApplication.KEY_LAST_CRASH).commit()
                                    recreate()
                                }) { Text("Clear report and retry") }
                            }
                        }
                    )
                }
            } else {
                val preferences by observeAppPreferences()
                    .collectAsStateWithLifecycle(initialValue = AppPreferences())

                val localizedContext = remember(preferences.language, this) {
                    createLocalizedContext(this, preferences.language)
                }

                if (!preferences.isLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AmjBackground)
                    )
                } else {
                    CompositionLocalProvider(LocalContext provides localizedContext) {
                        AmjTheme(
                            themeMode = preferences.themeMode,
                            language = preferences.language,
                            reduceMotion = preferences.reduceMotion
                        ) {
                            AmjNavHost(preferences = preferences)
                        }
                    }
                }
            }
        }
    }

    private fun createLocalizedContext(base: Context, language: AppLanguage): Context {
        val locale = Locale(language.code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return ContextThemeWrapper(base, 0).apply {
            applyOverrideConfiguration(config)
        }
    }
}
