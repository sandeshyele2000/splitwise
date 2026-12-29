package com.sandesh.spliteasy.feature.ledger

import com.sandesh.spliteasy.data.remote.dto.BalanceDTO
import com.sandesh.spliteasy.data.remote.dto.BalancesDTO
import com.sandesh.spliteasy.data.remote.dto.PaymentDTO
import com.sandesh.spliteasy.data.remote.dto.SettlementDTO
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupSettlementIllustrationTest {
    private val settled =
        GroupLedgerState(
            balances = BalancesDTO(listOf(BalanceDTO(1, 0), BalanceDTO(2, 0)), emptyList()),
            settlements = listOf(SettlementDTO(1, 1, 2, 100, 1)),
        )

    @Test
    fun celebratesOnlyConfirmedZeroBalancesWithHistory() {
        assertTrue(settled.showSettledIllustration)
        assertFalse(settled.copy(busy = true).showSettledIllustration)
        assertFalse(settled.copy(failed = true).showSettledIllustration)
        assertFalse(settled.copy(settlements = emptyList()).showSettledIllustration)
        assertFalse(settled.copy(balances = null).showSettledIllustration)
        assertFalse(
            settled.copy(balances = BalancesDTO(emptyList(), emptyList())).showSettledIllustration
        )
    }

    @Test
    fun outstandingBalancesNeverCelebrateEvenWithoutSuggestions() {
        val outstanding = listOf(BalanceDTO(1, -100), BalanceDTO(2, 100))
        assertFalse(
            settled.copy(balances = BalancesDTO(outstanding, emptyList())).showSettledIllustration
        )
        assertFalse(
            settled
                .copy(
                    balances =
                        settled.balances!!.copy(suggestedPayments = listOf(PaymentDTO(1, 2, 100)))
                )
                .showSettledIllustration
        )
    }
}
