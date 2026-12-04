plugins {
    id("chitieu.android.library.compose")
}

android {
    namespace = "hung.lct.chitieu.core.ui"

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    testImplementation(project(":core:database"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.junit)
}
