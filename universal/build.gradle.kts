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
    // 只声明 lmili-api（过渡期：26.2-R0.2 仍打包 Paper / Folia / Bukkit API 面，
    // 通用模板所需的 org.bukkit、threadedregions.scheduler、brigadier、lifecycle
    // 等类型都能从中解析）。
    //
    // ⚠️ 不要再额外添加 io.papermc.paper:paper-api 或 dev.folia:folia-api：
    // 两者都声明 capability com.destroystokyo.paper:paper-mojangapi，与 lmili-api
    // R0.2 声明的同名 capability 冲突，Gradle 会直接拒绝解析
    // （Cannot select module with conflict on capability ...）。
    //
    // 后续版本（lmili-api 拆分为仅 fun.bm/mili.* 之后）请改为同时声明：
    //   compileOnly("io.papermc.paper:paper-api:...")      // Bukkit/Paper 类型
    //   compileOnly("dev.folia:folia-api:...")              // 本模板还需 Folia 调度接口
    //   compileOnly("io.github.xucy10:lmili-api:<新版本>")   // Mili 自有 API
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
