// =====================================================================
//  Universal Plugin Template — one jar for Bukkit / Paper / Folia / LMili
// =====================================================================
//
//  Both APIs are compileOnly: at runtime each server provides its own.
//  Platform-specific classes (Folia/LMili adapters) are only loaded after
//  runtime detection, so the same jar starts on plain Bukkit.
//
//  Third-party runtime dependencies: declaring `implementation(...)` does
//  NOT put them in the jar (the default jar task only packs this project's
//  classes/resources). Use the Shadow plugin (with relocate) or a manual
//  fat-jar configuration if you need to ship libraries with the plugin.
//
//  Build: ./gradlew jar   (from the repository root wrapper, or copy this
//  directory out and use any Gradle 9.x + JDK 25)
// =====================================================================

plugins {
    `java`
}

group = "com.example"
version = "1.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Paper API (includes Bukkit + Folia scheduler types) for compilation.
    compileOnly("io.papermc.paper:paper-api:26.2.build.135-stable")
    // LMili unified-scheduling API.
    compileOnly("io.github.xucy10:lmili-api:26.2-R0.2")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-processing", "-Xlint:-options"))
}

tasks.withType<Test> {
    useJUnitPlatform()
}

val pluginId = providers.gradleProperty("plugin.id").orElse("example.universalplugin")
val pluginName = providers.gradleProperty("plugin.name").orElse("UniversalPlugin")
val pluginVersion = providers.gradleProperty("plugin.version").orElse(version.toString())
val publisher = providers.gradleProperty("plugin.publisher").orElse("example")
val pluginMain = providers.gradleProperty("plugin.main")
    .orElse("com.example.universalplugin.UniversalPlugin")

tasks.processResources {
    filesMatching(listOf("plugin.yml", "paper-plugin.yml", "lmili.json")) {
        expand(
            "id" to pluginId.get(),
            "name" to pluginName.get(),
            "version" to pluginVersion.get(),
            "main" to pluginMain.get(),
            "publisher" to publisher.get(),
        )
    }
}

tasks.jar {
    archiveBaseName.set(project.name)
    manifest {
        attributes(
            "Implementation-Title" to project.name,
            "Implementation-Version" to project.version,
            "Implementation-Vendor" to pluginId.get().substringBefore('.'),
        )
    }
}
