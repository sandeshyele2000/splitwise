package com.sandesh.spliteasy.feature.account

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme

@Preview(name = "Account", showBackground = true)
@Preview(
    name = "Account with large text",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    fontScale = 2f,
    widthDp = 320,
)
@Composable
private fun AccountPreview() {
    SplitEasyTheme {
        AccountScreen(
            user = UserDTO(1, "Morgan Avery", "morgan@example.test", "2025-04-17T12:00:00Z"),
            isSigningOut = false,
            isRefreshing = false,
            profileRefreshFailed = false,
            logoutFailed = false,
            onRefresh = {},
            onSignOut = {},
        )
    }
}
