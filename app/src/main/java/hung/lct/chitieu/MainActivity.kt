package hung.lct.chitieu

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import hung.lct.chitieu.core.designsystem.theme.ChiTieuTheme
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.feature.onboarding.OnboardingRoute

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val readyPrefs = (uiState as? MainUiState.Ready)?.userPreferences
            val isDarkMode = when (readyPrefs?.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM, null -> isSystemInDarkTheme()
            }
            val dynamicColor = readyPrefs?.useDynamicColor ?: false
            ChiTieuTheme(darkTheme = isDarkMode, dynamicColor = dynamicColor) {
                when (uiState) {
                    MainUiState.Loading -> Surface(Modifier.fillMaxSize()) {}

                    is MainUiState.Ready -> {
                        val onboardingCompleted =
                            (uiState as MainUiState.Ready).userPreferences.onboardingCompleted
                        if (!onboardingCompleted) {
                            OnboardingRoute(onCompleted = {})
                        } else {
                            Scaffold(Modifier.fillMaxSize()) { contentPadding ->
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(contentPadding),
                                ) {
                                    Text(stringResource(R.string.app_name))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
