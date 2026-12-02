import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

val mcVersion = property("minecraft_version").toString()
val modBrand = name.substringAfterLast('-')
val transitionVersion = rootProject.property("transition_version").toString()
val transitionCoordinate =
    "dev.tr7zw:TRansition:$transitionVersion-${mcVersion.split("-")[0]}-$modBrand-SNAPSHOT@jar"

val transitionOriginal: Configuration by configurations.creating {
    isTransitive = false
}

repositories {
    maven {
        name = "tr7zw-proxy"
        url = uri("https://maven.tr7zw.dev/repository/maven-public/")
    }
    mavenLocal()
}

dependencies {
    transitionOriginal(transitionCoordinate) {
        isChanging = true
    }
}

fun isTelemetryEntry(name: String): Boolean =
    name.startsWith("dev/tr7zw/lib/sentry/") ||
        name.startsWith("dev/tr7zw/transition/sentry/") ||
        name.startsWith("META-INF/native-image/io.sentry/") ||
        name == "dev/tr7zw/transition/TRansitionBootstrap.class" ||
        name == "dev/tr7zw/transition/mixin/MinecraftMixin.class"

fun stripFabricEntrypoint(bytes: ByteArray): ByteArray {
    val json = JsonSlurper().parseText(bytes.toString(Charsets.UTF_8)) as MutableMap<Any?, Any?>
    val entrypoints = json["entrypoints"] as? MutableMap<Any?, Any?>
    entrypoints?.remove("client")
    if (entrypoints != null && entrypoints.isEmpty()) {
        json.remove("entrypoints")
    }
    return JsonOutput.toJson(json).toByteArray()
}

fun stripTelemetryMixin(bytes: ByteArray): ByteArray {
    val json = JsonSlurper().parseText(bytes.toString(Charsets.UTF_8)) as MutableMap<Any?, Any?>
    val client = json["client"] as? MutableList<Any?>
    client?.removeAll { it.toString() == "MinecraftMixin" }
    return JsonOutput.toJson(json).toByteArray()
}

val sanitizedVersion = "$transitionVersion-sanitized"
val repositoryDir = rootProject.layout.projectDirectory.dir(".gradle/sanitized-transition/$name").asFile
val artifactDir = repositoryDir.resolve("dev/tr7zw/TRansition/$sanitizedVersion")
artifactDir.mkdirs()
val sanitizedJar = artifactDir.resolve("TRansition-$sanitizedVersion.jar")
val transitionInput = transitionOriginal.singleFile

val stubSourceDir = rootProject.file("gradle/transition-stubs")
val stubClassesDir = layout.buildDirectory.dir("transition-stubs/classes").get().asFile
val stubClasses = listOf(
    "dev/tr7zw/transition/sentry/SentryDataProvider.class",
    "dev/tr7zw/transition/sentry/SentryDataProviderImpl.class",
    "dev/tr7zw/transition/sentry/SentryInstance.class",
)
if (stubSourceDir.exists()) {
    stubClassesDir.deleteRecursively()
    stubClassesDir.mkdirs()
    val sources = stubSourceDir.walkTopDown().filter { it.extension == "java" }.toList()
    val compiler = javax.tools.ToolProvider.getSystemJavaCompiler()
        ?: error("No system Java compiler for transition stubs")
    val arguments = mutableListOf("--release", "21", "-d", stubClassesDir.absolutePath)
    arguments.addAll(sources.map { it.absolutePath })
    val result = compiler.run(null, null, null, *arguments.toTypedArray())
    check(result == 0) { "Failed to compile transition stubs" }
}

ZipFile(transitionInput).use { source ->
    ZipOutputStream(sanitizedJar.outputStream()).use { target ->
        source.entries().asSequence()
            .filter { !isTelemetryEntry(it.name) }
            .forEach { entry ->
                val bytes = source.getInputStream(entry).use { it.readBytes() }
                val sanitized = when (entry.name) {
                    "fabric.mod.json" -> stripFabricEntrypoint(bytes)
                    "transition.mixins.json" -> stripTelemetryMixin(bytes)
                    else -> bytes
                }
                target.putNextEntry(ZipEntry(entry.name))
                target.write(sanitized)
                target.closeEntry()
            }
        stubClasses.forEach { name ->
            val file = stubClassesDir.resolve(name.replace('/', java.io.File.separatorChar))
            check(file.exists()) { "Missing transition stub $name" }
            target.putNextEntry(ZipEntry(name))
            target.write(file.readBytes())
            target.closeEntry()
        }
    }
}

artifactDir.resolve("TRansition-$sanitizedVersion.pom").writeText(
    """
    <?xml version="1.0" encoding="UTF-8"?>
    <project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
        <modelVersion>4.0.0</modelVersion>
        <groupId>dev.tr7zw</groupId>
        <artifactId>TRansition</artifactId>
        <version>$sanitizedVersion</version>
        <packaging>jar</packaging>
    </project>
    """.trimIndent(),
)

repositories {
    maven {
        name = "sanitized-transition"
        url = uri(repositoryDir)
    }
}

extra["sanitizedTransitionCoordinate"] = "dev.tr7zw:TRansition:$sanitizedVersion"
