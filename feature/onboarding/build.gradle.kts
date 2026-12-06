plugins {
    id("chitieu.android.library")
    id("chitieu.android.library.compose")
    id("chitieu.android.hilt")
}

android {
    namespace = "hung.lct.chitieu.feature.onboarding"
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:data"))
    implementation(project(":core:parser"))
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)

    testImplementation(project(":core:testing"))
    testImplementation(libs.app.cash.turbine)
}
