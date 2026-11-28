package com.onhandrecipes.mobile

import android.content.SharedPreferences
import com.onhandrecipes.mobile.data.repo.ThemeMode
import com.onhandrecipes.mobile.data.repo.ThemeStore
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeStoreTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue

        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            defValues

        override fun getInt(key: String?, defValue: Int): Int =
            (data[key] as? Int) ?: defValue

        override fun getLong(key: String?, defValue: Long): Long =
            (data[key] as? Long) ?: defValue

        override fun getFloat(key: String?, defValue: Float): Float =
            (data[key] as? Float) ?: defValue

        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defValue

        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = this
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = this
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = this
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = this
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = null
            }

            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) data.clear()
                pending.forEach { (k, v) ->
                    if (v == null) data.remove(k) else data[k] = v
                }
            }
        }

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit
    }

    @Test
    fun defaultsToSystemAndPersistsExplicitSelections() {
        val prefs = InMemorySharedPreferences()
        val store = ThemeStore(prefs)
        assertEquals(ThemeMode.SYSTEM, store.mode.value)

        store.setMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, store.mode.value)
        assertEquals(ThemeMode.LIGHT, ThemeStore(prefs).mode.value)

        store.setMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, store.mode.value)
        assertEquals(ThemeMode.DARK, ThemeStore(prefs).mode.value)
    }

    @Test
    fun toggleLightDarkSwitchesBetweenLightAndDark() {
        val prefs = InMemorySharedPreferences()
        val store = ThemeStore(prefs)

        store.toggleLightDark(currentlyDark = true)
        assertEquals(ThemeMode.LIGHT, store.mode.value)

        store.toggleLightDark(currentlyDark = false)
        assertEquals(ThemeMode.DARK, store.mode.value)
    }
}
