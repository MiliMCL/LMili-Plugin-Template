# Universal Plugin Template

一份能同时运行在 **Bukkit、Paper、Folia、LMili** 上的插件模板：同一个 jar，
运行时探测平台，调度统一走 `SchedulerAdapter` 抽象层。
LMili 侧适配 **LMili 26.2**（依赖 `io.github.xucy10:lmili-api:26.2-R0.3`）。

## 平台探测与调度映射

探测顺序：LMili（基于 Folia，必须先查）→ Folia → Paper → Bukkit。
探测只用类名字符串 + 反射，Folia/LMili 的适配器类只在确认平台后才加载，
所以纯 Bukkit 上不会因为缺 Paper/LMili 类而报错。

| 抽象方法 | Bukkit / Paper | Folia | LMili |
|---|---|---|---|
| `runGlobal` | BukkitScheduler 主线程 | GlobalRegionScheduler | Bukkit 兼容桥接 GlobalRegionScheduler（全局 tick；统一调度 `runAsync` 是异步设施，不冒充全局 tick） |
| `runDelayed` / `runRepeating` | `runTaskLater` / `runTaskTimer` | GlobalRegionScheduler `runDelayed` / `runAtFixedRate` | 兼容桥接 GlobalRegionScheduler `runDelayed`，周期任务自重调度（异常保活、提交被拒停链） |
| `runAt(location)` | 主线程 | RegionScheduler | `Mili.scheduler().runAt` |
| `runForEntity(entity)` | 主线程 | EntityScheduler | `Mili.scheduler().forEntity` |
| `runAsync` / `runAsyncDelayed` | BukkitScheduler 异步 | AsyncScheduler | 统一调度 `runAsyncCancellable` / 延迟 |

## 规则

- **禁止自建线程/线程池。** 所有任务走 `SchedulerAdapter`。LMili 要求代码级
  统一调度；Folia 区域模型下自建线程碰世界状态也不安全。
- 碰世界/实体状态只在 `runAt` / `runForEntity` 里，或事件/命令处理器里
  （它们本来就在所属线程上）。`runGlobal`/延迟/周期/异步只做不碰世界的工作。
- 延迟与周期单位是 tick（20 tick = 1 秒）。

## 启动顺序差异

- **LMili 26.2**：统一调度在插件加载（loadPlugins）之前就已初始化，STARTUP 与
  POSTWORLD 插件的 `onEnable` 里都能直接用（26.2 已与 26.3 对齐此启动顺序）。
  平台探测（`Mili.isSupported()`）要在 `onEnable` 里做，不要放在静态初始化或
  构造器里，否则调度器未注册时会把 LMili 误判为普通 Folia。
- **Folia**：区域调度器随服务端启动可用，`onEnable` 里可直接调度；没有主线程，
  全局工作走 GlobalRegionScheduler。
- **Paper / Bukkit**：`onEnable` 在主线程执行，BukkitScheduler 即可用；
  `onLoad` 阶段不要调度任务。

## 描述文件

jar 根目录三份齐全，各平台读自己的：

- `plugin.yml` — Bukkit/Spigot 读；Folia/LMili 也读，`folia-supported: true`
  必填，另带 `mili-supported: true` 标记。
- `paper-plugin.yml` — Paper 优先读它（存在时忽略 plugin.yml），Bukkit 忽略。
  name/main 与 plugin.yml 保持一致；注意 Paper 不从 paper-plugin.yml 的
  `commands:` 段注册命令（那是 plugin.yml 语法），Paper 上 `/universal` 由
  `PaperCommandRegistrar` 用 Brigadier 生命周期 API 在代码里注册，
  Bukkit/Folia/LMili 走 plugin.yml + `getCommand`。
- `lmili.json` — LMili 读，`id` 为两段小写 `publisher.plugin`；只有通用性插件必须声明
  `"mainClass": "${main}"`（构建时展开为插件主类全限定名），LMili 据此检查调用范围；
  原生 LMili 插件不需要声明 `mainClass`。

## 构建

依赖均为 compileOnly，运行时由各平台服务端提供。**lmili-api 自
`26.2-R0.3`（26.2 线）/ `26.3-R0.4`（26.3 线）起只含 `fun.bm.mili.*` 自有 API**，
不再打包 Paper / Folia / Bukkit，按下面两件套声明：

```kotlin
dependencies {
    compileOnly("dev.folia:folia-api:26.2.build.7-beta")       // 完整 Paper/Bukkit API + Folia 调度接口
    compileOnly("io.github.xucy10:lmili-api:26.2-R0.3")         // Mili 自有 API（Mili.scheduler() 等）
}
```

> `dev.folia:folia-api` 是自包含的完整 API 面（`org.bukkit`、`io.papermc.paper.**`、
> `GlobalRegionScheduler` 等都在其中），**不要**再额外添加
> `io.papermc.paper:paper-api`——两者都声明 capability
> `org.spigotmc:spigot-api`，同块混用会被 Gradle 拒绝解析
> （`Cannot select module with conflict on capability ...`）。

**版本分界**（lmili-api 何时需要搭配 folia-api / paper-api）：

| lmili-api 版本 | 结构 | 怎么引 |
|---|---|---|
| `26.2-R0.3`、`26.3-R0.4` 及以后 | 仅 `fun.bm.mili.*` | 按上面的两件套（本模板） |
| `26.2-R0.2` 及更早、`26.3-R0.2` | 仍打包 Paper/Folia/Bukkit 面 | **只声明 lmili-api**，不要再加 folia-api/paper-api（capability 冲突） |
| `26.3-R0.3` | ⚠️ 误发：内容为 26.2 拆分版（缺 26.3 特有的 content tick / BlockScheduler 等），勿在新项目使用，建议改用 `26.3-R0.4` | — |

> 提示：拆分版的起始号两条线不同（26.2 线首个拆分版是 R0.3；26.3 线因 R0.3 被占用，
> 首个正确拆分版是 R0.4）。判断标准看**结构**而非号段：`jar` 约 240KB、只含
> `fun/bm/mili/**` 的才是拆分版。

```bash
./gradlew jar   # 仓库根目录的 wrapper，或把 universal/ 拷出去用 Gradle 9.x + JDK 25
```

产物 `build/libs/universal-plugin-1.0.0.jar` 直接放进各平台的 `plugins/`。

## 改成自己的插件

1. 改 `gradle.properties` 的 id/name/version/publisher/main。
2. 改包名与主类，同步三份描述文件。
3. 业务代码只依赖 `SchedulerAdapter`，不要直接引用 Folia/LMili 类型，
   否则纯 Bukkit 上会类加载失败；确需平台专属 API 时按
   `PlatformDetector` 的方式反射隔离。
