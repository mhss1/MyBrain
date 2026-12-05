plugins {
    alias(libs.plugins.mybrain.android.kmp.library)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    android {
        namespace = "com.mhss.app.ai.domain"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt())
        }
        minSdk = libs.versions.minSdk.get().toInt()
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.core.datetime)
                implementation(projects.core.visualization)
                implementation(projects.core.preferences)
                implementation(projects.notes.domain)
                implementation(projects.tasks.domain)
                implementation(projects.calendar.domain)
                implementation(projects.diary.domain)
                implementation(projects.bookmarks.domain)

                api(libs.androidx.paging.common)
                implementation(libs.kotlinx.coroutines.core)

                implementation(project.dependencies.platform(libs.koin.bom))
                implementation(libs.bundles.koin)
            }
        }
    }
}

koinCompiler {
    compileSafety = false
}
