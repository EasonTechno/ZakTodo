import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                // 全部 UI 组件来自 mochi-compose 0.7.1 官方模块（mochi-ios 提供 iOS 26 配色/液态玻璃）
                api("io.github.feice11:mochi-compose:0.7.1")
                api("io.github.feice11:mochi-icons:0.7.1")
                api("io.github.feice11:mochi-ios:0.7.1")
                api("io.github.feice11:mochi-markdown:0.7.1")

                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.ui)

                implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.5.2")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
            }
        }
        val jvmCommonMain by creating {
            dependsOn(getByName("commonMain"))
        }
        val androidMain by getting {
            dependsOn(jvmCommonMain)
            dependencies {
                implementation("androidx.activity:activity-compose:1.10.1")
                implementation("androidx.core:core-ktx:1.15.0")
            }
        }
        val desktopMain by getting {
            dependsOn(jvmCommonMain)
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("org.xerial:sqlite-jdbc:3.41.2.2")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
            }
        }
    }
}

// 仅 Android 侧配置对齐到 compose-bom 2026.02.00（1.10.3）；桌面端（配置名含 desktop）保持 CMP 1.12.2。
configurations.configureEach {
    if (!name.contains("desktop", ignoreCase = true)) {
        resolutionStrategy.eachDependency {
            if (requested.group.startsWith("androidx.compose.") && requested.version != null) {
                useVersion("1.10.3")
            }
        }
    }
}

android {
    namespace = "com.zaktodo.shared"
    compileSdk = 36

    defaultConfig {
        minSdk = 23
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}
