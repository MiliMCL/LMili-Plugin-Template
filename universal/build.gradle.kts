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
    // lmili-api 自 26.2-R0.3 起只含 fun.bm.mili.* 自有 API，不再打包
    // Paper / Folia / Bukkit；通用模板所需的服务端 API 类型需自行声明：
    //   - paper-api：org.bukkit / Paper 类型（brigadier、plugin.lifecycle…）
    //   - folia-api：GlobalRegionScheduler / RegionScheduler / AsyncScheduler
    //     等 Folia 调度接口（SchedulerAdapter 直接使用）
    // 三者互不冲突，可安全并存。
    //
    // （R0.2 及更早版本仍打包 Paper/Folia API 面，且与 paper-api/folia-api 的
    //  paper-mojangapi capability 冲突——若需兼容旧版，只声明 lmili-api。）
    compileOnly("io.github.xucy10:lmili-api:26.2-R0.3")
    compileOnly("io.papermc.paper:paper-api:26.2.build.135-stable")
    compileOnly("dev.folia:folia-api:26.2.build.7-beta")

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

// ⚠️ 资源文件里不要出现「裸 $」（即 ${...} 之外的美元符）：expand() 使用 Groovy
// 模板引擎，裸 $ 会让模板解析失败（报 SimpleTemplateScript 语法错误）。需要
// 字面美元符时请写成 \$ 或干脆避开。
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
