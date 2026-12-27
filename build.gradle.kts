plugins {
    id("com.android.application") version "8.13.1" apply false
    id("com.android.library") version "8.13.1" apply false
    id("org.jetbrains.kotlin.android") version "2.3.21" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.21" apply false
    id("org.jetbrains.compose") version "1.12.2" apply false
}

// Compose Multiplatform 1.12.2 在 Android 上默认映射到 androidx.compose 1.12.1，
// 而 1.12.1 要求 AGP 9.1 / compileSdk 37。mochi-compose-android 0.7.1 是按
// androidx compose-bom 2026.02.00（1.10.3）编译的，且本任务要求 AGP 8.13 / compileSdk 36，
// 因此 Android 侧统一对齐到 BOM 2026.02.00 的 1.10.3；桌面端仍使用 Compose 1.12.2。
subprojects {
    if (name == "androidApp") {
        configurations.configureEach {
            resolutionStrategy.eachDependency {
                if (requested.group.startsWith("androidx.compose.") && requested.version != null) {
                    useVersion("1.10.3")
                }
            }
        }
    }
}
