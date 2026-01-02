import org.jetbrains.gradle.ext.settings
import org.jetbrains.gradle.ext.taskTriggers

plugins {
    java
    eclipse
    id("io.freefair.lombok") version "8.11"
    id("org.jetbrains.gradle.plugin.idea-ext") version "1.1.8"
    id("com.gradleup.shadow") version "9.1.0"
}

group = "gg.mylittleplanet"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
    annotationProcessor("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")

    implementation("gg.mylittleplanet:MLPCommons:0.1-SNAPSHOT:all")
    implementation("gg.mylittleplanet:MLPEvents:0.1-SNAPSHOT")
    implementation("org.reflections:reflections:0.10.2")
    implementation("dev.jorel:commandapi-velocity-shade:11.1.0")
}

val targetJavaVersion = 21
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(targetJavaVersion))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(targetJavaVersion)
}

val templateSource = file("src/main/templates")
val templateDest = layout.buildDirectory.dir("generated/sources/templates")
val generateTemplates by tasks.registering(Copy::class) {
    val props = mapOf("version" to project.version)
    inputs.properties(props)

    from(templateSource)
    into(templateDest)
    expand(props)
}

sourceSets.main.get().java.srcDir(generateTemplates.map { it.outputs })

project.idea.project.settings.taskTriggers.afterSync(generateTemplates)
project.eclipse.synchronizationTasks(generateTemplates)

tasks {
    shadowJar {
        relocate("org.reflections", "gg.mylittleplanet.reflections")
    }

    assemble {
        dependsOn(shadowJar)
    }
}