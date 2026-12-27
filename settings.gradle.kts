pluginManagement {
    repositories {
        mavenLocal()
        google()
        maven(url = "https://maven.aliyun.com/repository/gradle-plugin")
        maven(url = "https://maven.aliyun.com/repository/public")
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // mochi-compose 0.7.1 通过 scripts/publish-mochi-local.sh 发布到 mavenLocal（见 README）
        mavenLocal()
        google()
        maven(url = "https://maven.aliyun.com/repository/public")
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}

rootProject.name = "ZakTodo"
include(":shared", ":androidApp", ":desktopApp")
