# LMili Plugin Template

（[ENGLISH](/README-EN.md)） / （[中文](/README.md)）

> 一键起步的 **LMili** 插件开发模版，大幅减少从 Bukkit 迁移到 LMili 的工作量。
> 适配 **LMili 26.2**（依赖 `io.github.xucy10:lmili-api:26.2-R0.3` + `paper-api`）。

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
├── build.gradle.kts                 # Gradle 配置（paper-api + lmili-api 26.2-R0.3、jar 打包、占位符展开）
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
| 依赖 | `spigot-api` 或 `paper-api` | `io.papermc.paper:paper-api` + `io.github.xucy10:lmili-api:26.2-R0.3`（均 compileOnly） |
| `plugin.yml` 关键字段 | `name / version / main / api-version` | + `folia-supported: true` + `mili-supported: true` |
| 元数据文件 | 仅 `plugin.yml` | + `lmili.json`（jar 根目录，与 plugin.yml 同级） |
| 主类 | `extends JavaPlugin` | `extends JavaPlugin` + `Mili.isSupported()` 软检测 |
| 调度 | Bukkit `BukkitScheduler` | Folia 区域模型下不可用；全部走 `Mili.scheduler()` 统一调度（禁止自建线程） |
| 构建工具链 | JDK 17/21 | **JDK 25+**（LMili 26.2 要求） |
| 跨区操作 | 不存在概念（单线程 Bukkit） | 用 `EntityTaskContext.awaitCrossRegion()` 挂起式跨区 |

---

## 验证步骤

```bash
# 编译验证
./gradlew compileJava

# 打 jar（产物 build/libs/my-lmili-plugin-1.0.0.jar）
./gradlew jar

# 部署：把 jar 拷到 LMili 服务端 plugins/ 目录，启动时观察日志
# 应该看到：
#   [LMili][PluginID] Registered MyLmiliPlugin (lmili.json) id=example.myplugin ...
```

---

## 常见问题

### Q1. 没有 `lmili.json` 能跑吗？
不能。LMili 会在启动阶段直接禁用，除非在配置文件中启用不受支持的禁用 lmili 插件兼容检查

### Q2. `lmili.json` 字段写错了会怎样？
LMili 不会让整个服务器崩溃，而是：

1. 解析失败 → 该文件被忽略

详见 [`docs/lmili-json-schema.md`](docs/lmili-json-schema.md)。

### Q3. 我原本就是 Bukkit 插件，迁移要做哪些事？
请阅读 [`docs/migration-from-bukkit.md`](docs/migration-from-bukkit.md)。通常只需：

1. 拆分版（`26.2-R0.3` 起 / `26.3-R0.4` 起）：声明 `compileOnly("io.github.xucy10:lmili-api:<对应线拆分版>")` 与 `compileOnly("io.papermc.paper:paper-api:<同 MC 线版本>")`——此版本起 lmili-api 仅含 `fun.bm.mili.*` 自有 API，Bukkit/Paper 类型由 paper-api 提供。旧版（`26.2-R0.2` 及更早、`26.3-R0.2`）仍内置 Paper/Folia/Bukkit 面，**只写 lmili-api** 即可，不要再加 paper-api（capability 冲突）；注意 `26.3-R0.3` 是误发的 26.2 内容，勿用
2. 把跨实体/跨区块操作换成 `Mili.scheduler()` 统一调度，删除自建线程/线程池（LMili 禁止插件自建线程）
3. 加一份 `lmili.json` 到资源根目录，`id` 用两段小写格式（如 `example.myplugin`）
4. 在 `plugin.yml` 加 `folia-supported: true` 和 `mili-supported: true`
5. 用 `./gradlew jar` 构建（本模板没有 shadowJar 任务，`lmili-api` 由服务端提供、不打进 jar）

想一份 jar 同时跑 Bukkit / Paper / Folia / LMili，直接用 [`universal/`](universal/README.md) 跨平台模板。

### Q4. 不在 LMili 上运行时，`Mili.scheduler()` 怎么办？
在非 LMili 服务端上 `Mili.isSupported()` 返回 `false`，`Mili.scheduler()` 返回 no-op 实现，
调用静默无操作、不抛异常。在 LMili 26.2 上统一调度恒启用（并行 tick 无模式开关），
不需要为「调度器没开」写降级代码；跨平台插件请用 [`universal/`](universal/README.md) 的调度抽象层。

### Q5. STARTUP 插件能在 `onEnable` 里用统一调度吗？
能。LMili 26.2 的统一调度器在插件加载（loadPlugins）前完成初始化，
STARTUP 与 POSTWORLD 插件在 `onEnable` 中即可调用 `Mili.scheduler()`，不存在「太早调用变 no-op」。

### Q6. 能自己开线程/线程池做异步任务吗？
不能。LMili 是代码级统一调度，禁止插件自建线程/线程池；异步与延迟任务全部走
`Mili.scheduler()`（跨平台模板走 `SchedulerAdapter`），这样调度域与区域归属才可控。

### Q7. `lmili.json` **的** `id` 怎么写？
`id` 至少两段：`publisher.plugin`（如 `example.myplugin`），全小写、无空格/中文。
普通插件写这两段就够了。只有 addon 才在后面再加段（如 `example.myplugin.market`），
并且必须把 `parent` 写成父插件的 id（即去掉最后一段的 `example.myplugin`）。
只有通用性插件（同一 jar 跑 Bukkit/Paper/Folia/LMili）还需要在 `lmili.json` 里声明主类：
`"mainClass": "com.example.MyPlugin"`（全限定类名，也可写类名数组，`"all"` 表示全量校验），
LMili 据此检查插件的调用范围；原生 LMili 插件不需要声明 `mainClass`。
详见 [`docs/lmili-json-schema.md`](docs/lmili-json-schema.md)。

### Q8. 构建用 shadowJar 还是 jar？
用`./gradlew jar` 就够了。原因是本模板没有第三方运行时依赖，没什么需要打包进 jar：
`paper-api` 与 `lmili-api`（26.2-R0.3 / 26.3-R0.4 起的拆分版）都是 `compileOnly`，
运行时由服务端提供，本来就不该打进去。
等以后你加了第三方库、需要把库一起打进 jar 时，才需要上 shadow 插件并做 relocate。

---

## 引用

- LMili 文档：<https://github.com/MiliMCL/LMili/tree/ver/26.2/docs>
- Plugin Identity System 设计：<https://github.com/MiliMCL/LMili/blob/ver/26.2/docs/Plugin-Identity-System-zh.md>
- LMili Plugin Dev Guide：<https://github.com/MiliMCL/LMili/blob/ver/26.2/docs/LMili核心插件开发指南.md>
