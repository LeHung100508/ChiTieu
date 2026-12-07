package hung.lct.chitieu

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hung.lct.chitieu.core.designsystem.theme.ChiTieuTheme
import hung.lct.chitieu.feature.settings.SettingsRoute
import hung.lct.chitieu.feature.settings.categories.CategoriesRoute
import hung.lct.chitieu.feature.settings.wallets.WalletsRoute

/**
 * Điều hướng TẠM THỜI ở cuối S1 để mở được màn Cài đặt, Ví, Danh mục trên máy thật
 * (người dùng chọn ngày 2026-12-07, viết theo ngoại lệ). S2-01 sẽ xóa file này
 * và thay bằng Navigation 3 (NavKey, NavDisplay, back stack lưu được).
 *
 * Hạn chế đã biết: ViewModel của các màn gắn với Activity nên vẫn sống khi rời màn.
 */
private enum class TempDestination(val parent: TempDestination?) {
    HOME(parent = null),
    SETTINGS(parent = HOME),
    WALLETS(parent = SETTINGS),
    CATEGORIES(parent = SETTINGS),
}

@Composable
internal fun TempAppContent(modifier: Modifier = Modifier) {
    var destination by rememberSaveable { mutableStateOf(TempDestination.HOME) }

    BackHandler(enabled = destination.parent != null) {
        destination.parent?.let { destination = it }
    }

    when (destination) {
        TempDestination.HOME -> TempHomeScreen(
            onOpenSettings = { destination = TempDestination.SETTINGS },
            modifier = modifier,
        )

        TempDestination.SETTINGS -> SettingsRoute(
            onNavigateBack = { destination = TempDestination.HOME },
            onNavigateToWallets = { destination = TempDestination.WALLETS },
            onNavigateToCategories = { destination = TempDestination.CATEGORIES },
            modifier = modifier,
        )

        TempDestination.WALLETS -> WalletsRoute(
            onNavigateBack = { destination = TempDestination.SETTINGS },
            modifier = modifier,
        )

        TempDestination.CATEGORIES -> CategoriesRoute(
            onNavigateBack = { destination = TempDestination.SETTINGS },
            modifier = modifier,
        )
    }
}

@Composable
private fun TempHomeScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
            )
            Button(onClick = onOpenSettings) {
                Text(text = stringResource(R.string.temp_home_open_settings))
            }
        }
    }
}

@Preview(name = "Temp home - Light", showBackground = true)
@Composable
private fun TempHomeLightPreview() {
    ChiTieuTheme(darkTheme = false) { TempHomeScreen(onOpenSettings = {}) }
}

@Preview(name = "Temp home - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun TempHomeDarkPreview() {
    ChiTieuTheme(darkTheme = true) { TempHomeScreen(onOpenSettings = {}) }
}
