plugins {
    id("chitieu.android.library")
    id("chitieu.android.hilt")
}

android {
    namespace = "hung.lct.chitieu.core.datastore"
}

dependencies {
    api(project(":core:model"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.app.cash.turbine)
}
