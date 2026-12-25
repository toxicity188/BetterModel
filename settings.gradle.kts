pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()

        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/")
    }
}

buildscript {
    dependencies {
        classpath("org.jetbrains.kotlinx:kotlinx-serialization-core:1.13.0")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("net.fabricmc.fabric-loom-repositories") version "1.20-SNAPSHOT"
    id("net.neoforged.moddev.repositories") version "2.0.151"
}

dependencyResolutionManagement {
    repositories {
        // TODO Remove with the temporary Cloud Fabric build for 26.4.1.
        exclusiveContent {
            forRepository { flatDir { dirs("platform/fabric/libs") } }
            filter { includeModule("local", "cloud-fabric") }
        }
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://repo.codemc.io/repository/maven-public/")
        maven("https://repo.alessiodp.com/releases/")
        maven("https://repo.redlance.org/public")
        maven("https://repo.purpurmc.org/snapshots")
        maven("https://maven.citizensnpcs.co/repo/")
        maven("https://mvn.lumine.io/repository/maven-public/")
        maven("https://maven.nucleoid.xyz/")
        maven("https://repo.nexomc.com/releases/")
        // for development builds
        maven(url = "https://central.sonatype.com/repository/maven-snapshots/") {
            name = "central-snapshots"
            mavenContent { snapshotsOnly() }
        }
    }
}

rootProject.name = "bettermodel"

val published = setOf(
    "api",
    "api:bukkit-api",
    "api:mod-api",

    "core",
    "core:bukkit-core",

    "platform:spigot",
    "platform:paper",
    "platform:fabric",
)

include(published)
include(
    "purpur",

    //nms
    "nms:v1_21_R3", //1.21.4
    "nms:v1_21_R4", //1.21.5
    "nms:v1_21_R5", //1.21.6-1.21.8
    "nms:v1_21_R6", //1.21.9-1.21.10
    "nms:v1_21_R7", //1.21.11
    "nms:v26_R1", //26.1
    "nms:v26_R2", //26.2
    "nms:v26_R4", //26.3~26.4

    //test
    "test-plugin"
)

published.forEach { target ->
    findProject(":$target")?.let {
        it.name = "${rootProject.name}-${it.name}"
    }
}
