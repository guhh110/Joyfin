package com.guhh.joyfin

import androidx.navigation3.runtime.NavKey
import com.guhh.joyfin.app.navigation.Destination
import com.guhh.joyfin.app.navigation.JoyfinNavigator
import com.guhh.joyfin.data.model.LibraryId
import org.junit.Assert.assertEquals
import org.junit.Test

class JoyfinNavigatorTest {
    @Test
    fun backReturnsToActualSourceAndRootSwitchDoesNotAccumulateHistory() {
        val stack = mutableListOf<NavKey>(Destination.Home)
        val navigator = JoyfinNavigator(stack)
        navigator.selectRoot(Destination.Library(LibraryId.Series))
        navigator.open(Destination.Search)
        navigator.open(Destination.Detail("media"))
        navigator.open(Destination.Detail("media"))
        assertEquals(3, stack.size)
        navigator.back()
        assertEquals(Destination.Search, navigator.current)
        navigator.back()
        assertEquals(Destination.Library(LibraryId.Series), navigator.current)
        navigator.back()
        assertEquals(listOf(Destination.Home), stack)
        navigator.back()
        assertEquals(listOf(Destination.Home), stack)
    }
}
