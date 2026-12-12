plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    api(libs.androidx.sqlite)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.androidx.sqlite.bundled)
    testImplementation(libs.junit)
}

tasks.test {
    maxHeapSize = "256m"
}
