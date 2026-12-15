plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(libs.libphonenumber)

    testImplementation(libs.junit)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}
