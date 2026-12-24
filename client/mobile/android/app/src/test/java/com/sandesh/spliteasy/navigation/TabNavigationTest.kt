package com.sandesh.spliteasy.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabNavigationTest {
    @Test
    fun repeatedSwitchingKeepsOneEntryPerTabAndGroupsAtRoot() {
        val stack = mutableListOf<NavKey>(Groups)
        repeat(5) {
            selectTab(stack, History)
            selectTab(stack, Account)
            selectTab(stack, Account)
            selectTab(stack, History)
            assertEquals(History, stack.last())
            assertEquals(stack.distinct(), stack)
            assertTrue(stack.size <= 3)
            assertEquals(Groups, stack.first())
        }
        selectTab(stack, Groups)
        assertEquals(listOf(Groups), stack)
    }
}
