package main

import (
	"net/http"

	"split-wise/internal/httputil"
)

func (api *API) routes() http.Handler {
	mux := http.NewServeMux()

	api.registerDocumentationRoutes(mux)
	api.registerHealthRoutes(mux)
	api.registerAuthRoutes(mux)
	api.registerUserRoutes(mux)
	api.registerInvitationRoutes(mux)
	api.registerGroupRoutes(mux)
	api.registerExpenseRoutes(mux)
	api.registerBalanceRoutes(mux)
	api.registerAnalyticsRoutes(mux)
	api.registerBudgetRoutes(mux)
	api.registerSettlementRoutes(mux)
	mux.HandleFunc("GET /api/me/first-use", api.authenticated(api.firstUseHandler))
	mux.HandleFunc("PUT /api/me/first-use/{guide}", api.authenticated(api.completeFirstUseHandler))
	mux.HandleFunc("GET /api/me/analytics", api.authenticated(api.personalAnalyticsHandler))
	mux.HandleFunc("GET /api/transactions", api.authenticated(api.listTransactionsHandler))

	mux.HandleFunc("/", func(res http.ResponseWriter, req *http.Request) {
		httputil.WriteError(res, http.StatusNotFound, "Endpoint not found")
	})
	return mux
}

func (api *API) registerHealthRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /api/health", healthHandler)
	mux.HandleFunc("GET /api/ready", api.readyHandler)
}

func (api *API) registerAuthRoutes(mux *http.ServeMux) {
	mux.HandleFunc("POST /api/auth/register", passwordWork(api.createUserHandler))
	mux.HandleFunc("POST /api/auth/login", passwordWork(api.loginHandler))
	mux.HandleFunc("POST /api/auth/logout", api.authenticated(api.logoutHandler))
}

func (api *API) registerUserRoutes(mux *http.ServeMux) {
	mux.HandleFunc("PUT /api/me/avatar", api.authenticated(api.saveAvatarHandler))
	mux.HandleFunc("GET /api/me", api.authenticated(api.meHandler))
}

func (api *API) registerGroupRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /api/groups/{id}/achievements", api.authenticated(api.groupAchievementsHandler))
	mux.HandleFunc("GET /api/groups", api.authenticated(api.listGroupsHandler))
	mux.HandleFunc("POST /api/groups", api.authenticated(api.createGroupHandler))
	mux.HandleFunc("GET /api/groups/{id}", api.authenticated(api.getGroupHandler))
	mux.HandleFunc("PATCH /api/groups/{id}", api.authenticated(api.updateGroupHandler))
	mux.HandleFunc("DELETE /api/groups/{id}", api.authenticated(api.deleteGroupHandler))
	mux.HandleFunc("GET /api/groups/{id}/members", api.authenticated(api.getGroupMembersHandler))
	mux.HandleFunc("POST /api/groups/{id}/members", api.authenticated(api.addGroupMemberHandler))
	mux.HandleFunc("DELETE /api/groups/{id}/members/{userID}", api.authenticated(api.removeGroupMemberHandler))
}

func (api *API) registerExpenseRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /api/groups/{id}/expense-history", api.authenticated(api.expenseHistoryHandler))
	mux.HandleFunc("PUT /api/groups/{id}/photos/{photoID}", api.authenticated(api.uploadExpensePhoto))
	mux.HandleFunc("GET /api/groups/{id}/photos/{photoID}", api.authenticated(api.getExpensePhoto))
	mux.HandleFunc("POST /api/groups/{id}/expenses", api.authenticated(api.createExpenseHandler))
	mux.HandleFunc("GET /api/groups/{id}/expenses", api.authenticated(api.listExpensesHandler))
	mux.HandleFunc("GET /api/groups/{id}/expenses/{expenseID}", api.authenticated(api.getExpenseHandler))
	mux.HandleFunc("PUT /api/groups/{id}/expenses/{expenseID}", api.authenticated(api.updateExpenseHandler))
	mux.HandleFunc("DELETE /api/groups/{id}/expenses/{expenseID}", api.authenticated(api.deleteExpenseHandler))
}

func (api *API) registerBalanceRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /api/groups/{id}/balances", api.authenticated(api.balancesHandler))
}

func (api *API) registerAnalyticsRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /api/groups/{id}/analytics", api.authenticated(api.groupAnalyticsHandler))
	mux.HandleFunc("GET /api/groups/{id}/analytics/settlements", api.authenticated(api.settlementSummaryHandler))
	mux.HandleFunc("GET /api/groups/{id}/analytics/balances", api.authenticated(api.balanceHistoryHandler))
	mux.HandleFunc("GET /api/groups/{id}/analytics/export.csv", api.authenticated(api.analyticsExportHandler))
}

func (api *API) registerSettlementRoutes(mux *http.ServeMux) {
	mux.HandleFunc("POST /api/groups/{id}/settlements", api.authenticated(api.createSettlementHandler))
	mux.HandleFunc("GET /api/groups/{id}/settlements", api.authenticated(api.listSettlementsHandler))
	mux.HandleFunc("DELETE /api/groups/{id}/settlements/{settlementID}", api.authenticated(api.deleteSettlementHandler))
}

func (api *API) registerBudgetRoutes(mux *http.ServeMux) {
	mux.HandleFunc("POST /api/groups/{id}/budgets", api.authenticated(api.createBudgetHandler))
	mux.HandleFunc("GET /api/groups/{id}/budgets", api.authenticated(api.listBudgetsHandler))
	mux.HandleFunc("GET /api/groups/{id}/budgets/{budgetID}", api.authenticated(api.getBudgetHandler))
	mux.HandleFunc("PUT /api/groups/{id}/budgets/{budgetID}", api.authenticated(api.updateBudgetHandler))
	mux.HandleFunc("DELETE /api/groups/{id}/budgets/{budgetID}", api.authenticated(api.deleteBudgetHandler))
}

func (api *API) registerInvitationRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /api/me/friend-invite", api.authenticated(api.manageInvite))
	mux.HandleFunc("POST /api/me/friend-invite", api.authenticated(api.manageInvite))
	mux.HandleFunc("DELETE /api/me/friend-invite", api.authenticated(api.manageInvite))
	mux.HandleFunc("GET /api/groups/{id}/invite", api.authenticated(api.manageInvite))
	mux.HandleFunc("POST /api/groups/{id}/invite", api.authenticated(api.manageInvite))
	mux.HandleFunc("DELETE /api/groups/{id}/invite", api.authenticated(api.manageInvite))
	mux.HandleFunc("POST /api/invites/preview", api.inviteWork(api.optionalInviteSession(api.previewInvite)))
	mux.HandleFunc("POST /api/invites/accept", api.authenticated(api.inviteWork(api.acceptInvite)))
	mux.HandleFunc("GET /api/friends", api.authenticated(api.listFriends))
	mux.HandleFunc("POST /api/friends/{id}", api.authenticated(api.addFriend))
	mux.HandleFunc("DELETE /api/friends/{id}", api.authenticated(api.removeFriend))
	mux.HandleFunc("GET /api/profiles/{id}", api.authenticated(api.getPublicProfile))
	mux.HandleFunc("POST /api/groups/{id}/friends", api.authenticated(api.addFriendsToGroup))
	mux.HandleFunc("GET /invite-assets/{asset}", serveInviteAsset)
	mux.HandleFunc("GET /invite/{kind}/{token}", api.inviteWork(api.inviteLanding))
	mux.HandleFunc("GET /.well-known/assetlinks.json", api.assetLinks)
}
