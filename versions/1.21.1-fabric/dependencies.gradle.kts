import org.gradle.api.tasks.SourceSetContainer

dependencies {
    add("modCompileOnlyApi", "maven.modrinth:controlify:WtY06yYw")
    add("modCompileOnlyApi", "maven.modrinth:midnightcontrols:bwBto4CW")
    add("modCompileOnly", "maven.modrinth:midnightlib:1.0.0-fabric")
    add("modCompileOnly", "org.aperlambda:lambdajcommon:1.8.1")
    add("modCompileOnly", "maven.modrinth:litematica:0.19.61")
}

tasks.named("shadowJar") {
    withGroovyBuilder {
        "from"(project.extensions.getByType<SourceSetContainer>().named("client").get().output)
    }
}
