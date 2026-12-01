pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        exclusiveContent {
            forRepository {
                maven("https://repos.vivo.com.cn/maven/repository/external-lib/")
            }
            filter { includeModule("vivo", "vpush") }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "LittleWorld"
include(":app")

