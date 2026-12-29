package com.sandesh.spliteasy.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionDTOTest {
    @Test
    fun decodesServerContractWithOptionalTypeSpecificFields() {
        val page =
            Json.decodeFromString<TransactionPageDTO>(
                """
                {"userId":7,"items":[
                    {"id":1,"type":"expense","groupId":2,"groupName":"Trip","currency":"USD",
                     "amount":12345,"yourShare":6172,"description":"Lunch",
                     "payer":{"id":7,"name":"Viewer"},"createdAt":"2026-12-23T10:00:00Z"},
                    {"id":1,"type":"settlement","groupId":2,"groupName":"Trip","currency":"JPY",
                     "amount":1000,"payer":{"id":8,"name":"Alex"},"payee":{"id":7,"name":"Viewer"},
                     "createdAt":"2026-12-23T10:00:00Z"}
                ],"nextCursor":null}
                """
                    .trimIndent()
            )
        assertEquals(6172L, page.items[0].yourShare)
        assertEquals(TransactionType.Settlement, page.items[1].type)
        assertNotEquals(page.items[0].key, page.items[1].key)
        assertNull(page.items[0].payee)
        assertNull(page.items[1].yourShare)
        assertNull(page.nextCursor)
    }
}
