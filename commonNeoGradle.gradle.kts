import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import me.modmuss50.mpp.ModPublishExtension
import net.neoforged.moddevgradle.dsl.NeoForgeExtension
import org.gradle.api.JavaVersion
import org.gradle.api.artifacts.Configuration
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.file.FileCollection
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.bundling.Jar
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("net.neoforged.moddev") apply false
    id("com.gradleup.shadow") apply false
    id("com.diffplug.spotless") apply false
    id("me.modmuss50.mod-publish-plugin") apply false
    id("maven-publish")
}

apply(plugin = "eclipse")
apply(plugin = "com.gradleup.shadow")
apply(plugin = "me.modmuss50.mod-publish-plugin")
apply(plugin = "com.diffplug.spotless")
apply(plugin = "net.neoforged.moddev")

val modBrand = "neoforge"
assert(name.endsWith("-neoforge"))
val mcVersion = property("minecraft_version").toString()
val versionMetadata = gradle.extensions.extraProperties["versionMetadata"] as String
val stonecutter = extensions.getByType<StonecutterBuildExtension>()
stonecutter.constants.match(modBrand, "neoforge")

listOf("replacements.gradle.kts", "globalReplacements.gradle.kts").forEach { name ->
    val replacements = rootProject.file(name)
    if (replacements.exists()) {
        apply(from = replacements)
    }
}

val inc: Configuration by configurations.creating
configurations.named("implementation") {
    extendsFrom(inc)
}
configurations.all {
    resolutionStrategy.cacheChangingModulesFor(1, "minutes")
    resolutionStrategy.cacheDynamicVersionsFor(1, "minutes")
}

val sourceSets = extensions.getByType<org.gradle.api.tasks.SourceSetContainer>()
val mainSourceSet = sourceSets.named("main").get()
stonecutter.tasks.configureSource(mainSourceSet)

val clientSourceSet = sourceSets.create("client")
clientSourceSet.java.srcDir("src/client/java")
stonecutter.tasks.configureSource(clientSourceSet)

tasks.named<JavaCompile>("compileJava") {
    dependsOn("stonecutterGenerate")
    source = fileTree(layout.buildDirectory.dir("generated/stonecutter/main/java"))
}
tasks.named<JavaCompile>("compileClientJava") {
    dependsOn("stonecutterGenerateClient")
    source = fileTree(layout.buildDirectory.dir("generated/stonecutter/client/java"))
}
clientSourceSet.compileClasspath += mainSourceSet.output
clientSourceSet.runtimeClasspath += mainSourceSet.output
clientSourceSet.compileClasspath += configurations["compileClasspath"]
clientSourceSet.runtimeClasspath += configurations["runtimeClasspath"]
configurations.named("clientImplementation") {
    extendsFrom(configurations["implementation"])
}
configurations.named("clientCompileOnly") {
    extendsFrom(configurations["compileOnly"])
}

apply(from = rootProject.file("gradle/transition-sanitizer.gradle.kts"))
val sanitizedTransition = extra["sanitizedTransitionCoordinate"].toString()

extensions.configure<JavaPluginExtension> {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

extensions.configure<NeoForgeExtension> {
    version = property("neoforge_version").toString()
    validateAccessTransformers.set(true)

    runs {
        create("client") {
            client()
            sourceSet.set(clientSourceSet)
        }
        create("server") {
            server()
            programArguments.add("--nogui")
        }
        if (stonecutter.eval(mcVersion, ">= 26.1")) {
            create("clientData") {
                clientData()
            }
            create("serverData") {
                serverData()
            }
        } else {
            create("data") {
                data()
            }
        }
        configureEach {
            gameDirectory.set(file("../../run"))
        }
    }

    mods {
        create("itemswapper") {
            sourceSet(mainSourceSet)
            sourceSet(clientSourceSet)
        }
    }

    project(":XTVersionless").pluginManager.withPlugin("java") {
        val versionlessSourceSet = project(":XTVersionless").extensions.getByType<SourceSetContainer>().named("main").get()
        mods.named("itemswapper").configure {
            sourceSet(versionlessSourceSet)
        }
    }
}

val trnderVersion = rootProject.property("trender_version").toString()
val trnderCoordinate = "dev.tr7zw:TRender:$trnderVersion-${mcVersion.split("-")[0]}-$modBrand-SNAPSHOT@jar"
val lombokVersion = rootProject.property("lombok_version").toString()

dependencies {
    add("implementation", sanitizedTransition) {
        isChanging = true
    }
    add("jarJar", sanitizedTransition) {
        isChanging = true
    }

    add("implementation", trnderCoordinate) {
        isChanging = true
    }
    add("jarJar", trnderCoordinate) {
        isChanging = true
    }

    add("compileOnly", "org.projectlombok:lombok:$lombokVersion")
    add("annotationProcessor", "org.projectlombok:lombok:$lombokVersion")
    add("testCompileOnly", "org.projectlombok:lombok:$lombokVersion")
    add("testAnnotationProcessor", "org.projectlombok:lombok:$lombokVersion")
    add("clientCompileOnly", "org.projectlombok:lombok:$lombokVersion")
    add("clientAnnotationProcessor", "org.projectlombok:lombok:$lombokVersion")

    add("inc", project(":XTVersionless"))
}

mainSourceSet.resources.srcDir(rootProject.file("src/main/neoforge-resources"))

val optionalDependencies = file("dependencies.gradle.kts")
if (optionalDependencies.exists()) {
    apply(from = optionalDependencies)
}

val extractManifest = tasks.register<Copy>("extractManifest") {
    dependsOn(tasks.named("jar"))
    from(zipTree(tasks.named<Jar>("jar").get().archiveFile.get().asFile))
    include("META-INF/MANIFEST.MF")
    into(layout.buildDirectory.dir("extractManifest"))
}

configurations.matching {
    it.name in listOf("runtimeClasspath", "mainLocalRuntime", "mainLocalRunRuntime", "runs")
}.configureEach {
    extendsFrom(inc)
}

tasks.named<ShadowJar>("shadowJar") {
    duplicatesStrategy = DuplicatesStrategy.FAIL
    dependsOn(tasks.named("jar"), extractManifest)
    manifest.from(layout.buildDirectory.file("extractManifest/META-INF/MANIFEST.MF"))
    val mainSpecGetter = org.gradle.api.tasks.AbstractCopyTask::class.java.getDeclaredMethod("getMainSpec")
    mainSpecGetter.isAccessible = true
    val mainSpec = mainSpecGetter.invoke(this)
    @Suppress("UNCHECKED_CAST")
    val sourcePaths = mainSpec.javaClass.getMethod("getSourcePaths").invoke(mainSpec) as MutableSet<Any?>
    sourcePaths.clear()
    from(zipTree(tasks.named<Jar>("jar").get().archiveFile.get().asFile))
    outputs.file(tasks.named<Jar>("jar").flatMap { it.archiveFile })
    configurations = listOf(inc)
    relocate("dev.tr7zw.util", "dev.tr7zw.itemswapper.util")
    relocate("dev.tr7zw.config", "dev.tr7zw.itemswapper.config")
    doLast {
        val jarFile = tasks.named<Jar>("jar").get().archiveFile.get().asFile
        delete(jarFile)
        archiveFile.get().asFile.renameTo(jarFile)
    }
}

tasks.named<Jar>("jar") {
    dependsOn("clientClasses")
    from(clientSourceSet.output)
    finalizedBy("shadowJar")
}

val packFormat = 34

val replaceProperties = linkedMapOf<String, Any>(
    "minecraft_version" to mcVersion,
    "minecraft_version_range_neoforge" to property("minecraft_dependency").toString(),
    "loader_version_range_neoforge" to property("loader_version_range_neoforge").toString(),
    "neo_version_range" to property("neo_version_range").toString(),
    "description" to "Proof of concept mod to for a different system to swap items in the inventory.",
    "homepage_url" to "https://modrinth.com/plugin/itemswapper",
    "sources_url" to "https://github.com/tr7zw/ItemSwapper",
    "issues_url" to "https://github.com/tr7zw/ItemSwapper/issues",
    "license_name" to "tr7zw Protective License",
    "mod_id" to "itemswapper",
    "mod_name" to "ItemSwapper",
    "version" to "1.0.0-beta.3$versionMetadata",
    "mod_author" to "tr7zw",
)

tasks.named<ProcessResources>("processResources") {
    dependsOn("stonecutterGenerate")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    val expanded = LinkedHashMap(replaceProperties)
    expanded["pack_format_number"] = packFormat
    inputs.properties(expanded)
    filesMatching(
        listOf("META-INF/mods.toml", "META-INF/neoforge.mods.toml", "**/pack.mcmeta"),
    ) {
        expand(expanded + mapOf("project" to project))
    }
    from(rootProject.file("LICENSE"))
}

sourceSets.forEach {
    val dir = layout.buildDirectory.dir("sourcesSets/${it.name}")
    it.output.setResourcesDir(dir)
    it.java.destinationDirectory.set(dir)
}

tasks.withType<Test>().configureEach {
    enabled = false
}
tasks.matching {
    it.name in listOf("compileTestJava", "processTestResources", "testClasses", "check")
}.configureEach {
    enabled = false
}

extensions.configure<BasePluginExtension> {
    archivesName.set(rootProject.property("archives_base_name").toString())
}
version = "$modBrand-${rootProject.property("mod_version")}-mc$mcVersion$versionMetadata"
group = rootProject.property("maven_group").toString()

repositories {
    maven {
        name = "tr7zw-proxy"
        url = uri("https://maven.tr7zw.dev/repository/maven-public/")
    }
    maven {
        name = "Modrinth"
        url = uri("https://api.modrinth.com/maven")
        content {
            includeGroup("maven.modrinth")
        }
    }
    mavenLocal()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

extensions.configure<JavaPluginExtension> {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

val publicationTaskName = if (tasks.names.contains("reobfJar")) "reobfJar" else "jar"

extensions.configure<PublishingExtension> {
    publications {
        create<MavenPublication>("mavenJava") {
            groupId = project.group.toString()
            artifactId = "ItemSwapper"
            version = "${rootProject.property("mod_version")}-${mcVersion.split("-")[0]}-$modBrand-SNAPSHOT"
            artifact(tasks.named(publicationTaskName)) {
                extension = "jar"
                builtBy(tasks.named("shadowJar"))
            }
        }
    }
    repositories {
        maven {
            name = "NexusSnapshots"
            url = uri("https://maven.tr7zw.dev/repository/maven-snapshots/")
            credentials {
                username = if (hasProperty("nexusUsername")) property("nexusUsername").toString() else System.getenv("NEXUS_USERNAME")
                password = if (hasProperty("nexusPassword")) property("nexusPassword").toString() else System.getenv("NEXUS_PASSWORD")
            }
        }
    }
}

extensions.configure<ModPublishExtension> {
    file.set(tasks.named<Jar>(publicationTaskName).flatMap { it.archiveFile })
    changelog.set(
        if (rootProject.file("changelog.md").exists()) {
            rootProject.file("changelog.md").readText()
        } else {
            "Allan, please add details! (tr messed up the changelog)"
        },
    )
    version.set(rootProject.property("mod_version").toString())
    type.set(STABLE)
    displayName.set("${rootProject.property("mod_version")}-$mcVersion - NeoForge")
    modLoaders.add(modBrand)
    dryRun.set(
        providers.environmentVariable("MODRINTH_TOKEN").orNull == null ||
            providers.environmentVariable("CURSEFORGE_TOKEN").orNull == null,
    )
    maxRetries.set(6)

    curseforge {
        accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
        projectId.set("694358")
        projectSlug.set("itemswapper")
        minecraftVersions.add(mcVersion)
        clientRequired.set(true)
        serverRequired.set(false)
        javaVersions.add(JavaVersion.VERSION_25)
    }

    modrinth {
        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
        projectId.set("RPOSBQgq")
        minecraftVersions.add(mcVersion)
    }
}

tasks.named("publishMods") {
    onlyIf {
        !(mcVersion.contains("w") || mcVersion.contains("rc") || mcVersion.contains("pre"))
    }
    dependsOn(tasks.named("shadowJar"), tasks.named("jarJar"))
}
