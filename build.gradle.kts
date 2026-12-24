// =====================================================================
//  LMili Plugin Template — Gradle (Kotlin DSL) build script
// =====================================================================
//
//  适配目标：LMili 26.2 (基于 Folia) 服务端
//  依赖坐标：io.github.xucy10:lmili-api:26.2-R0.2
//  构建工具：Gradle 9.x + JDK 25（与主仓库一致）
//
//  使用方法：
//    1. 把 `plugin-template/` 整个目录复制到新仓库，改名（如 my-lmili-plugin/）
//    2. 修改 settings.gradle.kts 的 rootProject.name
//    3. 修改 gradle.properties 的 id/name/version/publisher/main
//    4. 把主类放到 src/main/java/ 对应包内
//    5. 修改 src/main/resources/plugin.yml 与 lmili.json
//    6. 执行 `./gradlew jar` 打包，产物在 build/libs/
//
//  从旧 Bukkit 项目迁移：
//    - 把原 src/ 拷到 src/main/java/
//    - 把原 plugin.yml 放进 src/main/resources/，并在末尾加
//          folia-supported: true
//          mili-supported: true
//    - 把 lmili.json 模板放进 src/main/resources/（jar 根目录）
//    - 把依赖换成 compileOnly("io.github.xucy10:lmili-api:26.2-R0.2")
//
// =====================================================================

plugins {
    `java`
    `maven-publish`
}

group = "com.example"
version = "1.0.0"

// Java 25+（LMili 26.2 要求；不要降到 21）
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    // lmili-api 的部分传递依赖（如 bungeecord-chat）只发布在 PaperMC 仓库
    maven("https://repo.papermc.io/repository/maven-public/")
}

// ---------------------------------------------------------------
//  依赖
// ---------------------------------------------------------------
//
//  lmili-api 使用 compileOnly（运行时由服务端提供）。
//
//  ⚠️ 过渡期说明（当前已发布的 26.2-R0.2）：lmili-api 目前仍打包 Paper /
//  Folia / Bukkit API 面，因此这里**只声明 lmili-api 即可**，不要再加
//  paper-api / folia-api —— 它们与 lmili-api 声明的 paper-mojangapi
//  capability 冲突，Gradle 会直接拒绝解析。
//
//  后续版本（lmili-api 拆分为仅 fun.bm.mili.* 之后）：请改为同时声明
//    compileOnly("io.papermc.paper:paper-api:...")        // Bukkit/Paper 类型
//    compileOnly("dev.folia:folia-api:...")                // 通用/Folia 调度接口
//    compileOnly("io.github.xucy10:lmili-api:<新版本>")     // Mili 自有 API
//  届时 lmili-api 不再自带 Paper 类型，必须由上面两者提供。
//
//  如果需要捆绑第三方运行时依赖（HikariCP、OkHttp 等），把它们声明为
//  `implementation` 只是让它们参与编译与运行期类路径，并不会自动打进
//  jar；要随插件分发必须再用 Shadow 插件（可 relocate）或手动配置
//  fat jar（见下方 jar 任务注释），否则运行时 ClassNotFoundException。
//
dependencies {
    compileOnly("io.github.xucy10:lmili-api:26.2-R0.2")

    // 示例：第三方运行时依赖（按需启用）
    // implementation("com.zaxxer:HikariCP:5.1.0")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// ---------------------------------------------------------------
//  编译选项
// ---------------------------------------------------------------
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-processing", "-Xlint:-options"))
}

tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

// ---------------------------------------------------------------
//  主类（plugin.yml 的 main 字段）
// ---------------------------------------------------------------
// 默认：com.example.lmiliplugin.MyLmiliPlugin
// 修改后请同步更新 src/main/resources/plugin.yml 的 main 字段
//
val pluginMain = providers.gradleProperty("plugin.main")
    .orElse("com.example.lmiliplugin.MyLmiliPlugin")

// ---------------------------------------------------------------
//  processResources —— 将资源的 ${...} 占位符替换为真实值
// ---------------------------------------------------------------
//  plugin.yml / lmili.json 里出现的 ${id} ${name} ${version} ${main} ${publisher}
//  均来自 gradle.properties（或 -Pplugin.xxx=... 覆盖）。
//
//  ⚠️ 资源文件里不要出现「裸 $」（即 ${...} 之外的美元符）：expand() 使用 Groovy
//  模板引擎，裸 $ 会让模板解析失败（报 SimpleTemplateScript 语法错误）。需要
//  字面美元符时请写成 \$ 或干脆避开。
//
val pluginId      = providers.gradleProperty("plugin.id").orElse("example.myplugin")
val pluginName    = providers.gradleProperty("plugin.name").orElse("MyLmiliPlugin")
val pluginVersion = providers.gradleProperty("plugin.version").orElse(version.toString())
val publisher     = providers.gradleProperty("plugin.publisher").orElse("example")

tasks.processResources {
    filesMatching(listOf("plugin.yml", "lmili.json")) {
        expand(
            "id"        to pluginId.get(),
            "name"      to pluginName.get(),
            "version"   to pluginVersion.get(),
            "main"      to pluginMain.get(),
            "publisher" to publisher.get(),
        )
    }
}

// ---------------------------------------------------------------
//  jar —— 产出可分发的插件 jar
// ---------------------------------------------------------------
//  compileOnly 的 lmili-api 不会被打入（运行时由服务端提供）。
//  注意：Gradle 默认 jar 任务只打包本项目自己的 classes 与 resources，
//  `implementation` 依赖不会被自动打进 jar。需要分发第三方依赖时，
//  用 Shadow 插件（推荐，可 relocate 防冲突）或启用下方注释的 fat jar
//  配置；两者都不做，运行时就会缺类。
//
tasks.jar {
    archiveBaseName.set(project.name)
    // 默认 [name]-[version].jar，例如 my-lmili-plugin-1.0.0.jar

    manifest {
        attributes(
            "Implementation-Title"    to project.name,
            "Implementation-Version"  to project.version,
            "Implementation-Vendor"   to pluginId.get().substringBefore('.'),
        )
    }

    // 可选：把 runtime classpath 里的第三方依赖打进 jar（fat jar）。
    // 注释掉这段则只打包本插件自己的类与资源。
    // from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) }) {
    //     exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/LICENSE*", "META-INF/NOTICE*")
    // }
    // duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

// shadow 插件（若需 relocate 依赖防止冲突）：
//   plugins { id("com.gradleup.shadow") version "9.0.0" }
//   tasks.shadowJar { relocate("com.zaxxer.hikari", "com.example.lib.hikari") }
//   注：模板默认不引入 shadow，普通插件用上方 jar 配置即可。