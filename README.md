# LMili Plugin Template

（[ENGLISH](/README-EN.md)） / （[中文](/README.md)）

> 一键起步的 **LMili** 插件开发模版，大幅减少从 Bukkit 迁移到 LMili 的工作量。
> 适配 **LMili 26.2**（依赖 `io.github.xucy10:lmili-api:26.2-R0.2`）。

LMili（[MiliMCL/LMili](https://github.com/MiliMCL/LMili)）是基于 Folia 的高性能 Minecraft
服务端核心。本模版为你准备好了：

- ✅ 完整的 Gradle 项目骨架（Kotlin DSL）
- ✅ 预置 `lmili.json` 模板（已对接 LMili Plugin Identity System V2）
- ✅ 兼容 Bukkit/Paper/Folia/LMili 的 `plugin.yml`（含 `folia-supported` / `mili-supported`）
- ✅ 主类、监听器、命令、定时器 4 个示例 Java 文件
- ✅ 占位符化构建（`gradle.properties` 改一处即可生成新插件）
- ✅ jar 打包配置（默认不打包 `lmili-api`，由服务端提供）
- ✅ `docs/lmili-json-schema.md` —— `lmili.json` 全字段文档
- ✅ `docs/lmili-json-examples/` —— 3 种典型场景的合法 JSON 样例
- ✅ `docs/migration-from-bukkit.md` —— Bukkit → LMili 迁移指南
- ✅ [`universal/`](universal/README.md) —— 跨平台模板：同一 jar 运行在 Bukkit / Paper / Folia / LMili，运行时探测平台、调度走抽象层

> 调度说明（LMili 26.2）：统一调度器在插件加载（loadPlugins）前完成初始化，STARTUP 与 POSTWORLD 插件在 `onEnable` 中即可使用 `Mili.scheduler()`；插件禁止自建线程/线程池，全部调度走统一调度。

---

## 5 分钟上手

```bash
# 1. 拷贝模板
cp -r plugin-template/ my-lmili-plugin/
cd my-lmili-plugin/

# 2. 改名（修改 rootProject.name）
$EDITOR settings.gradle.kts

# 3. 改插件元数据（id / name / version / publisher / main）
$EDITOR gradle.properties

# 4. 改主类
mv src/main/java/com/example/lmiliplugin/MyLmiliPlugin.java \
   src/main/java/your/package/path/YourPlugin.java
$EDITOR src/main/java/your/package/path/YourPlugin.java

# 5. 构建（产物在 build/libs/）
./gradlew jar
```

构建产物 `build/libs/*.jar` 直接放进 LMili 服务端的 `plugins/` 目录即可。

---

## 目录结构

```
plugin-template/
├── build.gradle.kts                 # Gradle 配置（lmili-api 26.2-R0.2、jar 打包、占位符展开）
├── settings.gradle.kts              # 项目名（改成你的插件名）
├── gradle.properties                # 插件元数据（id / name / version / publisher / main）
├── .gitignore
├── src/main/
│   ├── java/com/example/lmiliplugin/
│   │   ├── MyLmiliPlugin.java       # 主类（JavaPlugin + LMili 检测）
│   │   ├── MyCommand.java           # 命令示例
│   │   ├── MyListener.java          # 事件监听 + Mili.scheduler 示范
│   │   └── ModuleBootstrap.java     # 集中管理定时器生命周期
│   └── resources/
│       ├── plugin.yml               # 兼容 Bukkit/Paper/Folia/LMili
│       └── lmili.json               # LMili Plugin Identity System 必需
├── docs/
│   ├── lmili-json-schema.md         # lmili.json 字段说明
│   ├── lmili-json-examples/
│   │   ├── 01-minimal-plugin.json
│   │   ├── 02-full-plugin.json
│   │   └── 03-addon.json
│   └── migration-from-bukkit.md     # 从 Bukkit 迁移的步骤与常见问题
└── universal/                       # 跨平台模板（Bukkit/Paper/Folia/LMili 同一 jar，见 universal/README.md）
```

---

## 与 Bukkit 模板的标准差异

| 维度 | 标准 Bukkit 模板 | 本模板（LMili 增强） |
|------|------------------|----------------------|
| 依赖 | `spigot-api` 或 `paper-api` | `io.github.xucy10:lmili-api`（已包含 Paper + Folia + LMili API） |
| `plugin.yml` 关键字段 | `name / version / main / api-version` | + `folia-supported: true` + `mili-supported: true` |
| 元数据文件 | 仅 `plugin.yml` | + `lmili.json`（jar 根目录，与 plugin.yml 同级） |
| 主类 | `extends JavaPlugin` | `extends JavaPlugin` + `Mili.isSupported()` 软检测 |
| 调度 | Bukkit `BukkitScheduler` | 兼容；推荐新增代码用 `Mili.scheduler().forEntity(e).run(ctx -> ...)` |
| 构建工具链 | JDK 17/21 | **JDK 25+**（LMili 26.2 要求） |
| 跨区操作 | 不存在概念（单线程 Bukkit） | 用 `EntityTaskContext.awaitCrossRegion()` 挂起式跨区 |

---

## 验证步骤

```bash
# 编译验证
./gradlew compileJava

# 运行测试
./gradlew test

# 打 jar（产物 build/libs/my-lmili-plugin-1.0.0.jar）
./gradlew jar

# 部署：把 jar 拷到 LMili 服务端 plugins/ 目录，启动时观察日志
# 应该看到：
#   [LMili][PluginID] Registered MyLmiliPlugin (lmili.json) id=example.myplugin ...
```

---

## 常见问题

### Q1. 没有 `lmili.json` 能跑吗？
能。LMili 会回退到 `plugin.yml` 兜底，把插件当成 LEGACY 类型（`legacy.example-myplugin` 命名空间）。
但你将**失去**：Addon 父子关系、调度域共享、信任等级、未来签名系统准入。
所以强烈建议带上 `lmili.json`。

### Q2. `lmili.json` 字段写错了会怎样？
LMili 不会让整个服务器崩溃，而是：

1. 解析失败 → 该文件被忽略
2. 退回 `plugin.yml` 兜底
3. 你的插件以 `LEGACY` 类型加载，日志里会有一行 warn

详见 [`docs/lmili-json-schema.md`](docs/lmili-json-schema.md)。

### Q3. 我原本就是 Bukkit 插件，迁移要做哪些事？
请阅读 [`docs/migration-from-bukkit.md`](docs/migration-from-bukkit.md)。通常只需：

1. 把 `pom.xml` / `build.gradle` 的依赖换成 `io.github.xucy10:lmili-api`
2. 把代码里 `Bukkit.getScheduler()` 之外的跨实体/跨区块操作换成 `Mili.scheduler()`
3. 加一份 `lmili.json` 到资源根目录
4. 在 `plugin.yml` 加 `mili-supported: true`

### Q4. LMili 没启用 RegionTickPool 时，`Mili.scheduler()` 怎么办？
`Mili.isSupported()` 返回 `false`，`Mili.scheduler()` 返回 no-op 实现。
所有调用静默 no-op，不会抛异常。所以**无需**额外写降级代码。

---

## 引用

- LMili 文档：<https://github.com/MiliMCL/LMili/tree/main/docs>
- Plugin Identity System 设计：<https://github.com/MiliMCL/LMili/blob/main/docs/Plugin-Identity-System-zh.md>
- LMili Plugin Dev Guide：<https://github.com/MiliMCL/LMili/blob/main/docs/LMili核心插件开发指南.md>
