plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    api(project(":core:numberengine"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
}

kotlin {
    jvmToolchain(17)
}
