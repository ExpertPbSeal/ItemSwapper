import java.io.File

pluginManagement {
    val stonecutterVersion = settings.providers.gradleProperty("stonecutter_version").get()
    val spotlessVersion = settings.providers.gradleProperty("spotless_version").get()
    val modDevVersion = settings.providers.gradleProperty("moddevgradle_version").get()
    val shadowVersion = settings.providers.gradleProperty("shadow_version").get()
    val modPublishVersion = settings.providers.gradleProperty("mod_publish_version").get()

    repositories {
        maven {
            name = "tr7zw-proxy"
            url = uri("https://maven.tr7zw.dev/repository/maven-public/")
        }
        gradlePluginPortal()
    }

    plugins {
        id("dev.kikugie.stonecutter") version stonecutterVersion
        id("com.diffplug.spotless") version spotlessVersion
        id("net.neoforged.moddev") version modDevVersion
        id("com.gradleup.shadow") version shadowVersion
        id("me.modmuss50.mod-publish-plugin") version modPublishVersion
    }
}

plugins {
    id("dev.kikugie.stonecutter")
    id("com.diffplug.spotless") apply false
}

fun gitOutput(root: File, vararg args: String): String {
    val process = ProcessBuilder(listOf("git") + args)
        .directory(root)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
    return if (process.waitFor() == 0) output else ""
}

fun versionMetadata(): String {
    if (gradle.startParameter.projectProperties.containsKey("build.release")) {
        return ""
    }
    val id = gitOutput(settingsDir, "rev-parse", "--short", "HEAD")
    if (id.isBlank()) {
        return "+unknown"
    }
    val dirty = gitOutput(settingsDir, "status", "--porcelain").isNotBlank()
    return if (dirty) "+git.$id-dirty" else "+git.$id"
}

gradle.extensions.extraProperties["versionMetadata"] = versionMetadata()

gradle.beforeProject {
    if (this === gradle.rootProject) {
        pluginManager.apply("com.diffplug.spotless")
        repositories {
            mavenCentral()
        }
        val formatterFile = file("formatter.xml").absolutePath
        configure<com.diffplug.gradle.spotless.SpotlessExtension> {
            java {
                target("**/*.java")
                eclipse()
                    .withP2Mirrors(mapOf("https://download.eclipse.org/" to "https://mirror.umd.edu/eclipse/"))
                    .configFile(formatterFile)
                toggleOffOn()
            }
            format("misc") {
                target("**/*.gitattributes", "**/*.gitignore", "**/*.toml")
                trimTrailingWhitespace()
                endWithNewline()
            }
            yaml {
                target("**/*.yaml")
                jackson()
            }
            json {
                target("**/*.json")
                targetExclude("**/build/**", "**/.gradle/**", "**/run/**")
                gson()
            }
            flexmark {
                target("**/*.md")
                flexmark()
            }
        }
        tasks.matching { it.name == "assemble" }.configureEach {
            dependsOn("spotlessApply")
        }
    }
}

include(":XTVersionless")

stonecutter {
    kotlinController.set(true)
    centralScript.set("commonNeoGradle.gradle.kts")

    create(rootProject) {
        version("1.21.1-neoforge", "1.21.1").buildscript("commonNeoGradle.gradle.kts")
        vcsVersion.set("1.21.1-neoforge")
    }
}

rootProject.name = "itemswapper"
