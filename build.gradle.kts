import net.minecrell.pluginyml.paper.PaperPluginDescription.RelativeLoadOrder

plugins {
    `java-library`
    id("de.eldoria.plugin-yml.paper") version "0.9.0"
    id("io.github.apdevteam.github-packages") version "1.2.3"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven { githubPackage("apdevteam/movecraft")(this) }
    maven("https://nexus.telesphoreo.me/repository/oasis-snapshots/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.2.build.+")
    compileOnly("net.countercraft:movecraft:8.0.0_beta-6")
    compileOnly("com.oasis:oasis-api:3.0-SNAPSHOT")
}

group = "net.countercraft.movecraft.oasis"
version = "1.0.0"
description = "Movecraft-Oasis"
java.toolchain.languageVersion = JavaLanguageVersion.of(25)

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
}

tasks.jar {
    archiveBaseName = "Movecraft-Oasis"
    archiveClassifier = ""
    archiveVersion = ""
}

tasks.processResources {
    from(rootProject.file("LICENSE.md"))
}

paper {
    name = "Movecraft-Oasis"
    version = project.version.toString()
    main = "net.countercraft.movecraft.oasis.MovecraftOasis"
    apiVersion = "26.2"
    authors = listOf("Telesphoreo")
    description = "Logs Movecraft crafts to Oasis"

    serverDependencies {
        register("Movecraft") {
            required = true
            load = RelativeLoadOrder.BEFORE
        }
        register("Oasis") {
            required = true
            load = RelativeLoadOrder.BEFORE
        }
    }
}
