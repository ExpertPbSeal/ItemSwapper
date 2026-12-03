import org.gradle.api.JavaVersion
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

plugins {
    java
    `maven-publish`
}

extensions.configure<BasePluginExtension> {
    archivesName.set(rootProject.property("archives_base_name").toString() + "-versionless")
}

repositories {
    mavenCentral()
    maven {
        name = "tr7zw-proxy"
        url = uri("https://maven.tr7zw.dev/repository/maven-public/")
    }
}

val lombokVersion = rootProject.property("lombok_version").toString()
val transitionVersion = rootProject.property("transition_version").toString()

dependencies {
    compileOnly("org.projectlombok:lombok:$lombokVersion")
    annotationProcessor("org.projectlombok:lombok:$lombokVersion")

    testCompileOnly("org.projectlombok:lombok:$lombokVersion")
    testAnnotationProcessor("org.projectlombok:lombok:$lombokVersion")

    compileOnly("dev.tr7zw:TRansition-versionless:$transitionVersion-SNAPSHOT@jar")

    compileOnly("com.google.code.gson:gson:2.10.1")
    compileOnly("org.apache.logging.log4j:log4j-core:2.20.0")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

extensions.configure<PublishingExtension> {
    publications {
        create<MavenPublication>("mavenJava") {
            groupId = "dev.tr7zw"
            artifactId = "ItemSwapperNeoForge-versionless"
            version = "${rootProject.property("mod_version")}-SNAPSHOT"

            artifact(tasks.named("jar")) {
                extension = "jar"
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
