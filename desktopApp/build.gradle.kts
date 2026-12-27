import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(project(":shared"))
    implementation("io.github.feice11:mochi-compose:0.7.1")
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
}

compose.desktop {
    application {
        mainClass = "com.zaktodo.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Pkg)
            packageName = "ZakTodo"
            packageVersion = "1.0.0"
            description = "ZakTodo — mochi 风格待办与任务管理"
            vendor = "ZakTodo"
            // sqlite-jdbc 需要 java.sql / java.naming 与 jdk.unsupported
            modules("java.sql", "java.naming", "jdk.unsupported")
            macOS {
                bundleID = "com.zaktodo.desktop"
                dockName = "ZakTodo"
                iconFile.set(project.file("src/main/resources/zaktodo-icon.icns"))
            }
            windows {
                menuGroup = "ZakTodo"
                upgradeUuid = "2a8d5f62-1a1f-4a1e-9f55-3b7d9c1e5a01"
            }
            linux {
                menuGroup = "ZakTodo"
            }
        }
    }
}
