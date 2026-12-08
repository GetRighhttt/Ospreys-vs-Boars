package com.stefan.floridaclassic

import java.util.prefs.AbstractPreferences
import java.util.prefs.PreferencesFactory

/** Keeps rendering tests that finish a drive isolated from the desktop game's records. */
class InMemoryPreferencesFactory : PreferencesFactory {
    private val user = Node(null, "")
    private val system = Node(null, "")

    override fun userRoot() = user
    override fun systemRoot() = system

    class Node(parent: AbstractPreferences?, name: String) : AbstractPreferences(parent, name) {
        private val values = mutableMapOf<String, String>()

        override fun getSpi(key: String) = values[key]
        override fun putSpi(key: String, value: String) { values[key] = value }
        override fun removeSpi(key: String) { values.remove(key) }
        override fun keysSpi() = values.keys.toTypedArray()
        override fun childrenNamesSpi() = emptyArray<String>()
        override fun childSpi(name: String) = Node(this, name)
        override fun removeNodeSpi() = values.clear()
        override fun syncSpi() = Unit
        override fun flushSpi() = Unit
    }
}
