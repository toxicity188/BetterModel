plugins {
    alias(libs.plugins.convention.bukkit)
}

dependencies {
    shade(project(":bettermodel-api")) { isTransitive = false }
    shade(project(":bettermodel-api:bettermodel-bukkit-api")) { isTransitive = false }
    shade(project(":bettermodel-core")) { isTransitive = false }

    shade(project(":purpur"))
    rootProject.project("nms").subprojects.forEach {
        compileOnly(it)
    }

    shade(libs.bundles.shadedLibrary) {
        exclude("com.google.code.gson")
        exclude("org.joml")
        exclude("net.kyori")
        exclude("org.ow2.asm")
        exclude("io.leangen.geantyref")
    }

    compileOnly(libs.bundles.manifestLibrary)
    compileOnly(libs.ordel.bukkit)

    compileOnly("net.citizensnpcs:citizens-main:2.0.45-SNAPSHOT") {
        exclude("net.byteflux")
    }
    compileOnly("net.skinsrestorer:skinsrestorer-api:15.12.6")
    compileOnly("io.lumine:Mythic-Dist:5.14.0")
    compileOnly("com.nexomc:nexo:1.31.0")
}
