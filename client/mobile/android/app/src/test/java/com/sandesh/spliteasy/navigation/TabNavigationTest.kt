package com.sandesh.spliteasy.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabNavigationTest {
    @Test
    fun repeatedSwitchingKeepsOneEntryPerTabAndHomeAtRoot() {
        val stack = mutableListOf<NavKey>(Home)
        repeat(5) {
            selectTab(stack, Groups)
            selectTab(stack, History)
            selectTab(stack, Account)
            selectTab(stack, Account)
            selectTab(stack, History)
            assertEquals(History, stack.last())
            assertEquals(stack.distinct(), stack)
            assertTrue(stack.size <= 4)
            assertEquals(Home, stack.first())
        }
        selectTab(stack, Home)
        assertEquals(listOf(Home), stack)
    }
}
