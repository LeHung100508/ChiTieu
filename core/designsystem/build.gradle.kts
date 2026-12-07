plugins {
    id("chitieu.android.library.compose")
}

android {
    namespace = "hung.lct.chitieu.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.core)
    api(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
}
