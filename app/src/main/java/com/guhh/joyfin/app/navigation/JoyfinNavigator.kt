package com.guhh.joyfin.app.navigation

import androidx.navigation3.runtime.NavKey

/** UI-owned navigation policy; no ViewModel or data source owns the back stack. */
class JoyfinNavigator(
    private val backStack: MutableList<NavKey>,
    private val switchRoot: ((Destination) -> Unit)? = null,
) {
    val current: Destination
        get() = backStack.last() as Destination

    fun open(destination: Destination) {
        if (current != destination) backStack.add(destination)
    }

    fun selectRoot(destination: Destination) {
        require(destination == Destination.Home || destination is Destination.Library)
        if (switchRoot != null) {
            switchRoot.invoke(destination)
            return
        }
        if (backStack.size == 1 && current == destination) return
        backStack.clear()
        backStack.add(destination)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        else if (current != Destination.Home) selectRoot(Destination.Home)
    }
}
