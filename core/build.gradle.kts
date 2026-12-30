plugins {
    alias(libs.plugins.convention.publish)
}

dependencies {
    api(project(":bettermodel-api"))

    compileOnly(libs.bundles.minecraft)
    testImplementation(libs.bundles.minecraft)
    compileOnly("com.mojang:authlib:7.0.61")

    testImplementation(libs.playermodel)
    compileOnly(libs.bundles.core)
    compileOnly(libs.ordel.core)
    testImplementation(libs.ordel.core)
    testRuntimeOnly(libs.brigadier)
}
