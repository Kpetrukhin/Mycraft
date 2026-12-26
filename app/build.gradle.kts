plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val copyRootAtlases by tasks.registering(Copy::class) {
    from(rootDir) {
        include("blocks.png", "blocksa.png", "items.png", "mobs.png", "player.png", "wall.png")
    }
    into(layout.buildDirectory.dir("generated/mycraft_assets"))
}

android {
    namespace = "com.aistudio.mycraft"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.mycraft.jtwome"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        getByName("main") {
            // Directly compile the original J2ME sources read-only (no duplication or edits!)
            java.directories.add("../src")
            assets.directories.add(layout.buildDirectory.dir("generated/mycraft_assets").get().asFile.absolutePath)
        }
    }
}

tasks.named("preBuild") {
    dependsOn(copyRootAtlases)
}

dependencies {
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui:1.7.2")
    implementation("androidx.compose.foundation:foundation:1.7.2")
    implementation("androidx.compose.runtime:runtime:1.7.2")
    implementation("androidx.compose.material3:material3:1.3.0")
}
