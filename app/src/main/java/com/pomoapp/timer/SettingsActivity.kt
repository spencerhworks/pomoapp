package com.pomoapp.timer

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(R.id.settings_container, SettingsFragment())
                .commit()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    class SettingsFragment : PreferenceFragmentCompat() {
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.preferences, rootKey)

            // Validate input for work duration
            findPreference<EditTextPreference>("work_duration")?.setOnPreferenceChangeListener { _, newValue ->
                val minutes = (newValue as? String)?.toIntOrNull()
                when {
                    minutes == null -> false
                    minutes < 1 || minutes > 120 -> {
                        // Show error
                        false
                    }
                    else -> true
                }
            }

            // Validate input for break duration
            findPreference<EditTextPreference>("break_duration")?.setOnPreferenceChangeListener { _, newValue ->
                val minutes = (newValue as? String)?.toIntOrNull()
                when {
                    minutes == null -> false
                    minutes < 1 || minutes > 60 -> {
                        // Show error
                        false
                    }
                    else -> true
                }
            }
        }
    }
}
