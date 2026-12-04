plugins {
    id("chitieu.android.library")
}

android {
    namespace = "hung.lct.chitieu.core.testing"
}

dependencies {
    api(project(":core:model"))
    api(project(":core:data"))
    api(libs.kotlinx.coroutines.test)
    api(libs.junit)
}
