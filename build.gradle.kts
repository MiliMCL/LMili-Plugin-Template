// =====================================================================
//  LMili Plugin Template — Gradle (Kotlin DSL) build script
// =====================================================================
//
//  适配目标：LMili 26.2 / 26.3 (基于 Folia) 服务端
//  依赖坐标：io.papermc.paper:paper-api + io.github.xucy10:lmili-api
//            （拆分版：26.2 线自 R0.3、26.3 线自 R0.4 起，lmili-api 仅含 fun.bm.mili.*）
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
//    - 拆分版（26.2-R0.3 起 / 26.3-R0.4 起）：
//        compileOnly("io.github.xucy10:lmili-api:<版本>")
//        compileOnly("io.papermc.paper:paper-api:<同 MC 线版本>")
//      旧版（≤26.2-R0.2 等）lmili-api 已内置 Paper API 面，只声明 lmili-api 即可；
//      26.3-R0.3 为误发版本，勿用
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
//  lmili-api（compileOnly，运行时由服务端提供）自 26.2-R0.3（26.3 线为 R0.4）
//  起只含 fun.bm.mili.* 自有 API，不再打包 / 传递 Paper / Folia / Bukkit。
//  因此这里显式声明 paper-api 提供 org.bukkit 类型，lmili-api 提供 Mili API。
//  （R0.2 及更早版本仍打包 Paper API 面，且其 paper-mojangapi capability 与
//  paper-api 冲突——若需兼容旧版，只声明 lmili-api 即可；26.3-R0.3 为误发，勿用。）
//
//  如果需要捆绑第三方运行时依赖（HikariCP、OkHttp 等），把它们声明为
//  `implementation` 只是让它们参与编译与运行期类路径，并不会自动打进
//  jar；要随插件分发必须再用 Shadow 插件（可 relocate）或手动配置
//  fat jar（见下方 jar 任务注释），否则运行时 ClassNotFoundException。
//
dependencies {
    compileOnly("io.github.xucy10:lmili-api:26.2-R0.3")
    compileOnly("io.papermc.paper:paper-api:26.2.build.135-stable")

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