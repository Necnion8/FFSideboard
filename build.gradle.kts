plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.2.2"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
//    maven("https://oss.sonatype.org/content/groups/public/")
//    maven("https://repo.dmulloy2.net/repository/public/")
}

dependencies {
    // Paper API
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")

    // External plugins
    compileOnly("net.dmulloy2:ProtocolLib:5.4.0")
    compileOnly(files("libs/FunctionForge-1.0.0.jar"))

    // Libraries bundled into the plugin
    implementation("fr.mrmicky:fastboard:2.2.2")

    // Annotations
    compileOnly("org.jetbrains:annotations:23.0.0")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    shadowJar {
        archiveClassifier.set("")

        relocate(
            "fr.mrmicky.fastboard",
            "${project.group}.sideboardperplayer.lib.fastboard"
        )
    }

    processResources {
        val props = mapOf("version" to project.version)

        inputs.properties(props)
        filteringCharset = "UTF-8"

        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }
}
