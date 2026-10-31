plugins {
    alias(libs.plugins.mybrain.android.kmp.library)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    android {
        namespace = "com.mhss.app.ai.data"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt())
        }
        minSdk = libs.versions.minSdk.get().toInt()
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.ai.domain)
                implementation(projects.core.visualization)
                implementation(projects.core.preferences)
                implementation(projects.core.database)
                implementation(projects.core.datetime)
                implementation(projects.notes.domain)
                implementation(projects.tasks.domain)
                implementation(projects.calendar.domain)
                implementation(projects.diary.domain)
                implementation(projects.bookmarks.domain)

                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.datetime)
                implementation(libs.ktor.cio)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.koog.agents)
                implementation(libs.koog.google.client)
                implementation(libs.koog.http.client.ktor)
                implementation(libs.koog.openrouter.client)

                implementation(project.dependencies.platform(libs.koin.bom))
                implementation(libs.bundles.koin)
            }
        }
        androidMain {
            dependencies {
                implementation(libs.mlkit.genai.prompt)
                implementation(libs.mlkit.genai.schema)
            }
        }
    }
}

koinCompiler {
    compileSafety = false
}
