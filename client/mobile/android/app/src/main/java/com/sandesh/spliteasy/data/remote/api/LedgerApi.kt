package com.sandesh.spliteasy.data.remote.api

import com.sandesh.spliteasy.data.remote.dto.*
import com.sandesh.spliteasy.data.remote.dto.ExpenseHistoryPageDTO
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface LedgerApi {
    @PUT("api/groups/{group}/photos/{photo}")
    suspend fun uploadPhoto(
        @Path("group") group: Long,
        @Path("photo") photo: String,
        @Body body: RequestBody,
    )

    @GET("api/groups/{group}/photos/{photo}")
    suspend fun photo(@Path("group") group: Long, @Path("photo") photo: String): ResponseBody

    @GET("api/groups/{group}/members")
    suspend fun members(@Path("group") group: Long, @Query("limit") limit: Int): List<MemberDTO>

    @PATCH("api/groups/{group}")
    suspend fun rename(@Path("group") group: Long, @Body request: RenameGroupRequest): GroupDTO

    @DELETE("api/groups/{group}") suspend fun deleteGroup(@Path("group") group: Long)

    @POST("api/groups/{group}/members")
    suspend fun addMember(@Path("group") group: Long, @Body request: MemberRequest): MemberDTO

    @DELETE("api/groups/{group}/members/{user}")
    suspend fun removeMember(@Path("group") group: Long, @Path("user") user: Long)

    @GET("api/groups/{group}/expenses")
    suspend fun expenses(@Path("group") group: Long, @Query("offset") offset: Int): List<ExpenseDTO>

    @GET("api/groups/{group}/expense-history")
    suspend fun expenseHistory(
        @Path("group") group: Long,
        @Query("offset") offset: Int,
        @Query("section") section: String,
        @Query("checkpointId") checkpointId: Long?,
    ): ExpenseHistoryPageDTO?

    @GET("api/groups/{group}/expenses/{id}")
    suspend fun expense(@Path("group") group: Long, @Path("id") id: Long): ExpenseDTO

    @POST("api/groups/{group}/expenses")
    suspend fun createExpense(
        @Path("group") group: Long,
        @Header("Idempotency-Key") key: String,
        @Body request: ExpenseRequest,
        @Header("Authorization") authorization: String? = null,
    ): ExpenseDTO

    @PUT("api/groups/{group}/expenses/{id}")
    suspend fun updateExpense(
        @Path("group") group: Long,
        @Path("id") id: Long,
        @Header("Expense-Version") version: Long,
        @Body request: ExpenseRequest,
    ): ExpenseDTO

    @DELETE("api/groups/{group}/expenses/{id}")
    suspend fun deleteExpense(
        @Path("group") group: Long,
        @Path("id") id: Long,
        @Header("Expense-Version") version: Long,
        @Header("Authorization") authorization: String? = null,
    )

    @GET("api/groups/{group}/balances")
    suspend fun balances(@Path("group") group: Long): BalancesDTO

    @GET("api/groups/{group}/settlements")
    suspend fun settlements(
        @Path("group") group: Long,
        @Query("offset") offset: Int,
    ): List<SettlementDTO>

    @POST("api/groups/{group}/settlements")
    suspend fun settle(@Path("group") group: Long, @Body payment: PaymentDTO): SettlementDTO

    @DELETE("api/groups/{group}/settlements/{id}")
    suspend fun undoSettlement(@Path("group") group: Long, @Path("id") id: Long)

    @GET("api/groups/{group}/analytics")
    suspend fun analytics(
        @Path("group") group: Long,
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("interval") interval: String = "day",
    ): LedgerAnalyticsDTO

    @GET("api/groups/{group}/budgets")
    suspend fun budgets(@Path("group") group: Long, @Query("offset") offset: Int): List<BudgetDTO>

    @POST("api/groups/{group}/budgets")
    suspend fun createBudget(@Path("group") group: Long, @Body request: BudgetRequest): BudgetDTO

    @PUT("api/groups/{group}/budgets/{id}")
    suspend fun updateBudget(
        @Path("group") group: Long,
        @Path("id") id: Long,
        @Header("Budget-Version") version: Long,
        @Body request: BudgetRequest,
    ): BudgetDTO

    @DELETE("api/groups/{group}/budgets/{id}")
    suspend fun deleteBudget(
        @Path("group") group: Long,
        @Path("id") id: Long,
        @Header("Budget-Version") version: Long,
    )
}
