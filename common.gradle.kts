import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import me.modmuss50.mpp.ModPublishExtension
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.task.RemapJarTask
import org.gradle.api.JavaVersion
import org.gradle.api.artifacts.Configuration
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.file.FileCollection
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.plugins.ide.eclipse.model.EclipseModel
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.api.tasks.bundling.Jar
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("dev.architectury.loom") apply false
    id("com.gradleup.shadow") apply false
    id("com.diffplug.spotless") apply false
    id("xyz.wagyourtail.jvmdowngrader") apply false
    id("me.modmuss50.mod-publish-plugin") apply false
    id("maven-publish")
}

apply(plugin = "eclipse")
apply(plugin = "dev.architectury.loom")
apply(plugin = "com.gradleup.shadow")
apply(plugin = "me.modmuss50.mod-publish-plugin")
apply(plugin = "com.diffplug.spotless")

val mcVersion = property("minecraft_version").toString()
val stonecutter = extensions.getByType<StonecutterBuildExtension>()
val needsDowngrade = stonecutter.eval(mcVersion, "<= 1.20.4")
if (needsDowngrade) {
    println("Applying JVM Downgrader for Minecraft version $mcVersion")
    apply(plugin = "xyz.wagyourtail.jvmdowngrader")
}

val loom = extensions.getByType<LoomGradleExtensionAPI>()
val modBrand = loom.platform.get().name.lowercase()
assert(modBrand in listOf("fabric", "forge", "neoforge"))
assert(name.endsWith("-$modBrand"))
stonecutter.constants.match(modBrand, "fabric", "neoforge", "forge")
val versionMetadata = gradle.extensions.extraProperties["versionMetadata"] as String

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

val sourceSets = extensions.getByType<SourceSetContainer>()
val mainSourceSet = sourceSets.named("main").get()

apply(from = rootProject.file("gradle/transition-sanitizer.gradle.kts"))
val sanitizedTransition = extra["sanitizedTransitionCoordinate"].toString()

loom.splitEnvironmentSourceSets()

loom.mods {
    create("itemswapper") {
        sourceSet(mainSourceSet)
        sourceSet(sourceSets.named("client").get())
    }
}

if (!(modBrand == "neoforge" || (modBrand == "forge" && stonecutter.eval(mcVersion, ">= 1.20.5")))) {
    println("Creating refmap for version $mcVersion")
    loom.mixin {
        useLegacyMixinAp.set(true)
        defaultRefmapName.set("itemswapper.refmap.mixins.json")
    }
}

loom.runConfigs.configureEach {
    setIdeConfigGenerated(true)
    runDir = "../../run"
}

loom.silentMojangMappingsLicense()

listOf(
    rootProject.file("src/main/resources/itemswapper.accesswidener"),
    file("src/main/resources/itemswapper.accesswidener"),
).firstOrNull { it.exists() }?.let { loom.accessWidenerPath.set(it) }

val eclipseProjectName = "${project.parent?.name}-${project.name}"
extensions.configure<EclipseModel> {
    project {
        name = eclipseProjectName
        comment = "Gradle project $eclipseProjectName"
    }
}

val pmdEnabled = modBrand == "fabric" && stonecutter.eval(mcVersion, ">= 26.2")
if (pmdEnabled) {
    apply(plugin = "pmd")
    extensions.configure<org.gradle.api.plugins.quality.PmdExtension> {
        setConsoleOutput(true)
        toolVersion = "7.16.0"
        rulesMinimumPriority.set(5)
        ruleSets = emptyList()
        ruleSetFiles = files(rootProject.file("pmd-rules.xml"))
        isIgnoreFailures = true
        threads.set(Runtime.getRuntime().availableProcessors())
    }
}

val parchmentMcVersion = when {
    stonecutter.eval(mcVersion, ">= 1.21.5") -> rootProject.property("parchment_mc_version_21_5").toString()
    stonecutter.eval(mcVersion, ">= 1.21.4") -> rootProject.property("parchment_mc_version_21_4").toString()
    stonecutter.eval(mcVersion, ">= 1.21.0") -> rootProject.property("parchment_mc_version_21").toString()
    stonecutter.eval(mcVersion, ">= 1.20.4") -> rootProject.property("parchment_mc_version_20_4").toString()
    stonecutter.eval(mcVersion, ">= 1.20.2") -> rootProject.property("parchment_mc_version_20_2").toString()
    else -> rootProject.property("parchment_mc_version_20_1").toString()
}
val parchmentVersion = when {
    stonecutter.eval(mcVersion, ">= 1.21.5") -> rootProject.property("parchment_version_21_5").toString()
    stonecutter.eval(mcVersion, ">= 1.21.4") -> rootProject.property("parchment_version_21_4").toString()
    stonecutter.eval(mcVersion, ">= 1.21.0") -> rootProject.property("parchment_version_21").toString()
    stonecutter.eval(mcVersion, ">= 1.20.4") -> rootProject.property("parchment_version_20_4").toString()
    stonecutter.eval(mcVersion, ">= 1.20.2") -> rootProject.property("parchment_version_20_2").toString()
    else -> rootProject.property("parchment_version_20_1").toString()
}

val fabricLoaderVersion = rootProject.property("fabric_loader_version").toString()
val lombokVersion = rootProject.property("lombok_version").toString()
val trnderVersion = rootProject.property("trender_version").toString()
val trnderCoordinate = "dev.tr7zw:TRender:$trnderVersion-${mcVersion.split("-")[0]}-$modBrand-SNAPSHOT@jar"

dependencies {
    add("minecraft", "com.mojang:minecraft:$mcVersion")
    add(
        "mappings",
        loom.layered {
            officialMojangMappings()
            if (stonecutter.eval(mcVersion, ">= 1.20.1")) {
                parchment("org.parchmentmc.data:parchment-$parchmentMcVersion:$parchmentVersion@zip")
            }
        },
    )

    add("compileOnly", "org.projectlombok:lombok:$lombokVersion")
    add("annotationProcessor", "org.projectlombok:lombok:$lombokVersion")
    add("testCompileOnly", "org.projectlombok:lombok:$lombokVersion")
    add("testAnnotationProcessor", "org.projectlombok:lombok:$lombokVersion")

    add("modImplementation", sanitizedTransition) {
        isChanging = true
    }
    add("include", sanitizedTransition) {
        isChanging = true
    }
    add("modImplementation", trnderCoordinate) {
        isChanging = true
    }
    add("include", trnderCoordinate) {
        isChanging = true
    }

    if (modBrand == "fabric") {
        add("modImplementation", "net.fabricmc:fabric-loader:$fabricLoaderVersion")
        add("modImplementation", "net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
        add("modImplementation", "maven.modrinth:modmenu:${property("mod_menu_release")}")
        add("testImplementation", "net.fabricmc:fabric-loader-junit:$fabricLoaderVersion")
        add("testImplementation", "org.objenesis:objenesis:3.4")
    } else if (modBrand == "forge") {
        add("forge", "net.minecraftforge:forge:$mcVersion-${property("forge_version")}")
        add("forgeRuntimeLibrary", project(":XTVersionless"))
    } else if (modBrand == "neoforge") {
        add("neoForge", "net.neoforged:neoforge:${property("neoforge_version")}")
        add("forgeRuntimeLibrary", project(":XTVersionless"))
    }

    add("inc", project(":XTVersionless"))
}

if (modBrand == "fabric" && !rootProject.file("src/main/resources/fabric.mod.json").exists()) {
    mainSourceSet.resources.srcDir(rootProject.file("src/main/fabric-resources"))
}
if (modBrand == "forge") {
    mainSourceSet.resources.srcDir(rootProject.file("src/main/forge-resources"))
}
if (modBrand == "neoforge") {
    mainSourceSet.resources.srcDir(rootProject.file("src/main/neoforge-resources"))
}

val optionalDependencies = file("dependencies.gradle.kts")
if (optionalDependencies.exists()) {
    apply(from = optionalDependencies)
}

tasks.named<ShadowJar>("shadowJar") {
    duplicatesStrategy = DuplicatesStrategy.FAIL
    configurations = listOf(inc)
    relocate("dev.tr7zw.util", "dev.tr7zw.itemswapper.util")
    relocate("dev.tr7zw.config", "dev.tr7zw.itemswapper.config")
    if (needsDowngrade) {
        finalizedBy("shadeDowngradedApi")
    }
}

tasks.named<RemapJarTask>("remapJar") {
    dependsOn("processTestResources", "shadowJar")
    if (needsDowngrade) {
        dependsOn("shadeDowngradedApi")
        input.set(tasks.named("shadeDowngradedApi", AbstractArchiveTask::class.java).flatMap { it.archiveFile })
    } else {
        input.set(tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile })
    }
    if (modBrand == "forge") {
        manifest {
            attributes("MixinConfigs" to "itemswapper.mixins.json")
        }
    }
    doLast {
        delete(tasks.named<ShadowJar>("shadowJar").get().archiveFile)
        if (needsDowngrade) {
            delete(tasks.named("shadeDowngradedApi", AbstractArchiveTask::class.java).get().archiveFile)
            delete(tasks.named("downgradeJar", AbstractArchiveTask::class.java).get().archiveFile)
        }
    }
}

if (modBrand == "neoforge") {
    tasks.withType<Test>().configureEach {
        enabled = false
    }
    tasks.matching {
        it.name in listOf("compileTestJava", "processTestResources", "testClasses", "check")
    }.configureEach {
        enabled = false
    }
} else {
    tasks.named<Test>("test") {
        onlyIf { modBrand == "fabric" && stonecutter.eval(mcVersion, ">= 1.18.0") }
        useJUnitPlatform()
    }
    tasks.named("compileTestJava") {
        onlyIf { modBrand == "fabric" && stonecutter.eval(mcVersion, ">= 1.18.0") }
    }
}

val packFormats = mapOf(
    "1.8.9" to 1,
    "1.12.2" to 3,
    "1.15.0" to 5,
    "1.16.5" to 6,
    "1.17.1" to 7,
    "1.18.2" to 8,
    "1.19.2" to 9,
    "1.19.3" to 12,
    "1.19.4" to 13,
    "1.20.1" to 15,
    "1.20.2" to 18,
    "1.20.3" to 21,
    "1.20.4" to 22,
    "1.20.5" to 32,
    "1.20.6" to 32,
    "1.21.1" to 34,
    "1.21.2" to 42,
    "1.21.3" to 42,
    "1.21.4" to 46,
    "1.21.5" to 55,
    "1.21.6" to 63,
    "1.21.7" to 63,
    "1.21.8" to 63,
    "1.21.9" to 69,
    "1.21.10" to 69,
    "1.21.11" to 75,
    "26.1" to 84,
    "26.1.2" to 84,
    "26.2" to 88,
    "26.3" to 97,
    "26.4" to 104,
)

val replaceProperties = linkedMapOf<String, Any>(
    "minecraft_version" to mcVersion,
    "minecraft_version_range_forge" to property("minecraft_dependency").toString(),
    "minecraft_version_range_neoforge" to property("minecraft_dependency").toString(),
    "minecraft_version_range_fabric" to property("minecraft_dependency").toString(),
    "loader_version_range_neoforge" to findProperty("loader_version_range_neoforge")?.toString().orEmpty(),
    "loader_version_range_forge" to findProperty("loader_version_range_forge")?.toString().orEmpty(),
    "neo_version_range" to findProperty("neo_version_range")?.toString().orEmpty(),
    "fabric_entrypoint" to "dev.tr7zw.itemswapper.ItemSwapperMod",
    "fabric_modmenu_entrypoint" to "dev.tr7zw.itemswapper.ItemSwapperModMenu",
    "fabric_api_name" to findProperty("fabric_api_name")?.toString().orEmpty(),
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
    val packFormat = packFormats[mcVersion] ?: packFormats[mcVersion.split("-")[0]]
    val expanded = LinkedHashMap(replaceProperties)
    expanded["pack_format_number"] = packFormat ?: 0
    inputs.properties(expanded)
    filesMatching(
        listOf("fabric.mod.json", "META-INF/mods.toml", "META-INF/neoforge.mods.toml", "**/pack.mcmeta"),
    ) {
        expand(expanded + mapOf("project" to project))
    }
    from(rootProject.file("LICENSE"))
    if (modBrand != "fabric") {
        exclude { it.file.name == "fabric.mod.json" }
    }
}

sourceSets.forEach {
    val dir = layout.buildDirectory.dir("sourcesSets/${it.name}")
    it.output.setResourcesDir(dir)
    it.java.destinationDirectory.set(dir)
}

tasks.withType<JavaExec>().configureEach {
    if (name.startsWith("runClient")) {
        doFirst {
            val binDir = file("bin")
            if (binDir.exists()) {
                delete(binDir)
            }
        }
    }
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
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

if (needsDowngrade) {
    tasks.named("downgradeJar") {
        dependsOn("shadowJar")
        if (stonecutter.eval(mcVersion, ">= 1.18.0")) {
            withGroovyBuilder {
                setProperty("downgradeTo", JavaVersion.VERSION_17)
            }
        }
        doLast {
            val inputShadowFile = tasks.named<ShadowJar>("shadowJar").get().archiveFile.get().asFile
            val outputDirectory = inputShadowFile.parentFile
            val originalFileName = inputShadowFile.name.substring(0, inputShadowFile.name.length - 4)
            delete(tasks.named<ShadowJar>("shadowJar").get().archiveFile)
            val generatedFile = outputDirectory.resolve("$originalFileName-downgraded-shaded.jar")
            println("Renaming $generatedFile to $inputShadowFile")
            generatedFile.renameTo(inputShadowFile)
        }
    }
}

extensions.configure<PublishingExtension> {
    publications {
        create<MavenPublication>("mavenJava") {
            groupId = project.group.toString()
            artifactId = "ItemSwapper"
            version = "${rootProject.property("mod_version")}-${mcVersion.split("-")[0]}-$modBrand-SNAPSHOT"
            artifact(tasks.named("remapJar")) {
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
    file.set(tasks.named<RemapJarTask>("remapJar").flatMap { it.archiveFile })
    changelog.set(
        if (rootProject.file("changelog.md").exists()) {
            rootProject.file("changelog.md").readText()
        } else {
            "Allan, please add details! (tr messed up the changelog)"
        },
    )
    version.set(rootProject.property("mod_version").toString())
    type.set(STABLE)
    displayName.set("${rootProject.property("mod_version")}-$mcVersion - ${modBrand.replaceFirstChar { it.uppercase() }}")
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
        if (stonecutter.eval(mcVersion, ">= 1.20.5")) {
            javaVersions.add(JavaVersion.VERSION_21)
        } else if (stonecutter.eval(mcVersion, ">= 1.18.0")) {
            javaVersions.add(JavaVersion.VERSION_17)
        } else {
            javaVersions.add(JavaVersion.VERSION_1_8)
        }
        addExtraGameVersions(mcVersion, minecraftVersions)
        if (modBrand == "fabric") {
            requires("fabric-api")
        }
    }

    modrinth {
        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
        projectId.set("RPOSBQgq")
        minecraftVersions.add(mcVersion)
        addExtraGameVersions(mcVersion, minecraftVersions)
        if (modBrand == "fabric") {
            requires("fabric-api")
        }
    }
}

tasks.named("publishMods") {
    onlyIf {
        !(mcVersion.contains("w") || mcVersion.contains("rc") || mcVersion.contains("pre"))
    }
    dependsOn("shadowJar")
}

fun addExtraGameVersions(version: String, versions: org.gradle.api.provider.ListProperty<String>) {
    if (version == "1.21") {
        versions.add("1.21.1")
    }
    if (version == "1.21.6") {
        versions.add("1.21.7")
        versions.add("1.21.8")
    }
    if (version == "26.1") {
        versions.add("26.1.1")
        versions.add("26.1.2")
    }
}
