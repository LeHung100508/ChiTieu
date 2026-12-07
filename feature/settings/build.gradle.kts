plugins {
    id("chitieu.android.library")
    id("chitieu.android.library.compose")
    id("chitieu.android.hilt")
}

android {
    namespace = "hung.lct.chitieu.feature.settings"
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.appcompat)
    testImplementation(project(":core:testing"))
    testImplementation(libs.app.cash.turbine)
}
