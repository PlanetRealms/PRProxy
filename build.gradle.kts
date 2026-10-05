import org.jetbrains.gradle.ext.settings
import org.jetbrains.gradle.ext.taskTriggers

plugins {
    java
    eclipse
    id("io.freefair.lombok") version "9.5.0"
    id("org.jetbrains.gradle.plugin.idea-ext") version "1.4.1"
    id("com.gradleup.shadow") version "9.6.0"
}

group = "com.planetrealms"
version = "0.1-SNAPSHOT"

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("com.velocitypowered:velocity-api:4.1.0-SNAPSHOT")
    annotationProcessor("com.velocitypowered:velocity-api:4.1.0-SNAPSHOT")

    implementation("com.planetrealms:PRProtocol-all:0.1-SNAPSHOT")
    implementation("dev.jorel:commandapi-velocity-shade:11.2.0")
    implementation("com.planetrealms:PRTestEvents-proxy:0.1-SNAPSHOT") {
        isTransitive = false
    }

    compileOnly("net.luckperms:api:5.5")

    testImplementation(platform("org.junit:junit-bom:5.12.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.mockito:mockito-core:5.16.0")
}

tasks.test {
    useJUnitPlatform()
}

val javaVersion = 25
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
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
    assemble {
        dependsOn(shadowJar)
    }
}
