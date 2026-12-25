# 从 Bukkit / Paper 插件迁移到 LMili

> 写给已经写过 Bukkit 插件、现在想把项目跑到 LMili 上的开发者。

---

## TL;DR — 最小迁移路径（5 步）

1. **改依赖**：把 `spigot-api` / `paper-api` / `bukkit` 替换为
   `io.github.xucy10:lmili-api:<版本>`（`compileOnly` 或 `<scope>provided</scope>`）；
   若用拆分版（`26.2-R0.3` 起 / `26.3-R0.4` 起），还需同时声明 `paper-api`
   （纯 Bukkit/Paper）或 `folia-api`（通用/Folia 调度接口）。旧版（≤R0.2）仍内置
   Paper/Folia/Bukkit，只写 lmili-api 即可。
2. **加元数据**：把 `src/main/resources/lmili.json` 加入你的资源目录（参考
   [`docs/lmili-json-examples/`](lmili-json-examples/) 的 3 个示例之一）。
3. **标记兼容性**：在 `plugin.yml` 加上 `folia-supported: true` 和 `mili-supported: true`。
4. **改调度代码**：事件、命令、配置读写等标准 Bukkit 代码保持原样；但 `BukkitScheduler`
   在 Folia 区域模型下不可用（调用抛 `UnsupportedOperationException`），定时/延迟/异步任务
   必须改走 `Mili.scheduler()`，自建线程/线程池必须删除。
5. **可选升级**：把需要跨区/延迟执行的关键路径升级到 `Mili.scheduler()` API，享受
   virtual thread 挂起式调度。

```kotlin
// build.gradle.kts —— 拆分版（26.2-R0.3 / 26.3-R0.4 起）
compileOnly("io.github.xucy10:lmili-api:26.2-R0.3")
compileOnly("io.papermc.paper:paper-api:26.2.build.135-stable")

// 旧版（≤26.2-R0.2、≤26.3-R0.2）：lmili-api 已含 Paper/Folia/Bukkit，只声明它即可，
// 不要再叠加 paper-api/folia-api（capability 冲突）。
// ⚠️ 26.3-R0.3 是误发的 26.2 内容，勿用。
```

```diff
# plugin.yml
+ folia-supported: true
+ mili-supported: true
```

```diff
# src/main/resources/  (新增文件)
+ lmili.json
```

完成上述改动后，你的插件：

- ✅ 在 LMili 上加载（引用 `Mili` API 的插件不能在纯 Bukkit/Paper 上加载；要一份 jar
  跨 Bukkit / Paper / Folia / LMili，用仓库根目录的 `universal/` 模板）
- ✅ 在 LMili 上获得规范的 Plugin ID（不再是 `legacy.<sanitized>`）
- ✅ 可以在 LMili 上被识别为 addon 父插件
- ✅ 为未来升级到 LMili 调度器 API 做好准备

---

## 为什么 LMili 兼容 Bukkit？

LMili 维护了完整的 Bukkit API 接口（连同 Paper / Folia 扩展），所以**所有**你熟悉的：

- `org.bukkit.event.Listener`
- `org.bukkit.command.CommandExecutor`
- `org.bukkit.scheduler.BukkitScheduler`
- `org.bukkit.configuration.file.FileConfiguration`

……都还在（LMili 服务端运行时提供完整的 Bukkit / Paper / Folia API）。
编译依赖方面，自 **`26.2-R0.3`（26.2 线）/ `26.3-R0.4`（26.3 线）** 起
**lmili-api 只含 `fun.bm.mili.*` 自有 API**，不再打包 Paper / Folia / Bukkit，
按下面组合声明：

| 模块 | 来源 | 怎么引入 |
|------|------|----------|
| `fun.bm.mili.api.*` | LMili 自有 | `compileOnly("io.github.xucy10:lmili-api:<对应线拆分版>")` |
| `org.bukkit.*` 与全部 Paper / Folia API（含调度接口） | Paper + Folia | `compileOnly("dev.folia:folia-api:26.2.build.7-beta")`（自包含，勿再叠加 paper-api：两者 `org.spigotmc:spigot-api` capability 冲突） |

> 兼容旧版：`26.2-R0.2` 及更早、`26.3-R0.2` 仍打包 Paper/Folia API 面，且其
> `com.destroystokyo.paper:paper-mojangapi` capability 与 folia-api
> 冲突——如需指向旧版，**只声明 lmili-api**（勿混用）。
> `26.3-R0.3` 为误发（内容是 26.2 的拆分版，缺 26.3 特有的 content tick /
> BlockScheduler 等），请勿在新项目使用。

---

## Plugin ID 命名 —— 最容易踩的坑

### Bukkit 风格的 `name`

传统 Bukkit `plugin.yml` 是这样：

```yaml
name: MyAwesomePlugin
version: 1.0.0
main: com.example.MyAwesomePlugin
```

`name` 可以是任意大小写、带下划线、空格。

### LMili 风格的 `id`

LMili 要求规范 ID，格式 `publisher.plugin[.addon...]`，**严格小写**、禁止大写/空格/中文。

如果你的旧 `name` 是 `MyAwesomePlugin`，那么 LMili 在没有 `lmili.json` 时会兜底成：

```
legacy.myawesomeplugin    (PluginId.normalize 把 MyAwesomePlugin → myawesomeplugin)
```

这是"能跑"，但**不是** LMili 推荐的命名空间。你应该在 `lmili.json` 里显式声明：

```json
{
  "id": "example.my-awesome-plugin",
  ...
}
```

> ID 的 publisher 段（`example`）建议与你的组织/账号/域名绑定；
> plugin 段（`my-awesome-plugin`）建议与原 Bukkit `name` 表达相同含义但**全小写、连字符分隔**。

---

## 调度 API 的三种写法

| 写法 | 适用场景 | 在 LMili 上的行为 |
|------|----------|------------------|
| `Bukkit.getScheduler().runTask(plugin, runnable)` | 旧 Bukkit 全局任务 | ❌ 不可用，抛 `UnsupportedOperationException`，必须迁移 |
| `entity.getScheduler().run(plugin, task, retired)` | Folia 标准：绑定实体执行 | ✅ 直接生效 |
| `Mili.scheduler().forEntity(e).run(ctx -> {...})` | LMili 挂起式 API；虚拟线程后端 | ✅ 享受 virtual thread + EntityTaskContext |

### 升级路径示意

```java
// 旧：Bukkit 全局定时器
Bukkit.getScheduler().runTaskTimer(plugin, () -> {
    for (Player p : Bukkit.getOnlinePlayers()) {
        // 注意：这个循环跨了所有玩家所在的 region，可能不安全
        p.setFoodLevel(20);
    }
}, 20L, 20L);

// 改进（Folia 风格）：逐玩家在自己的 region 执行
for (Player p : Bukkit.getOnlinePlayers()) {
    p.getScheduler().run(plugin, t -> {
        t.getEntity().setFoodLevel(20);
    }, null);
}

// LMili 推荐：挂起式 API
for (Player p : Bukkit.getOnlinePlayers()) {
    Mili.scheduler().forEntity(p).runDelayed(ctx -> {
        try {
            ((Player) ctx.getEntity()).setFoodLevel(20);
        } catch (EntityOrphanedException ignored) { /* player gone */ }
    }, 20L);
}
```

---

## `lmili.json` 字段速查

```json
{
  "id":        "example.myplugin",
  "name":      "MyPlugin",
  "version":   "1.0.0",
  "publisher": "example",
  "type":       "plugin",
  "dependencies": [],
  "trust":       "LOCAL"
}
```

完整字段说明：[`lmili-json-schema.md`](lmili-json-schema.md)。

| 字段 | 是否必需 | 典型值 |
|------|----------|--------|
| `id`        | ✅ | `example.myplugin` |
| `name`      | ✅ | `MyPlugin` |
| `version`   | ✅ | `1.0.0` |
| `publisher` | ✅ | `example` |
| `type`      | ❌（默认 `plugin`） | `plugin` 或 `addon` |
| `parent`    | addon 必填 | `example.parentplugin` |
| `dependencies` | ❌ | `["example.other"]` |
| `trust`     | ❌（默认 `UNKNOWN`） | `LOCAL` / `RESTRICTED` |

---

## Addon 开发速通

如果你想把插件拆成"主 + 扩展"：

### 主插件

`plugin.yml` / `lmili.json`：

```yaml
# plugin.yml
name: MyPlugin
main: com.example.MyPlugin
```

```json
// lmili.json
{
  "id": "example.myplugin",
  "name": "MyPlugin",
  "version": "1.0.0",
  "publisher": "example",
  "type": "plugin"
}
```

### Addon

`plugin.yml` / `lmili.json`：

```yaml
# plugin.yml
name: MyPluginMarket
main: com.example.myplugin.market.Market
```

```json
// lmili.json
{
  "id": "example.myplugin.market",
  "name": "Market",
  "version": "1.0.0",
  "publisher": "example",
  "type": "addon",
  "parent": "example.myplugin"
}
```

> ⚠️ `parent` 字段必须等于 `id.parentId()`。
> 即 `example.myplugin.market` 的 parent 必须是 `example.myplugin`。
> 否则构建期抛 `InvalidAddonParentException`。

addon 自动共享父插件的 SchedulerDomain（即同 region 的任务共享一个调度池）。

---

## 故障排查

### 启动时控制台出现 `InvalidPluginMetadataException`

`lmili.json` 的必填字段缺失或非法。检查：

1. 是否有 `id` / `name` / `version` / `publisher` 这 4 个字段？
2. `id` 是否严格小写、至少 2 段、没有非法字符？
3. 如果 `type=addon`，是否同时声明了 `parent`？
4. 是否有意外的注释 `//` 或 `/* */`？LMili 内置 MiniJson 解析器**不支持注释**。

### 控制台出现 `PluginIdentityConflictException`

两个插件声明了相同的 `id`。LMili **不会**自动让后加载的覆盖前者。
要么改名其中一个，要么下掉冲突的版本。

### `Mili.scheduler()` 调用静默 no-op

`Mili.isSupported()` 返回 `false`。LMili 26.2 统一调度恒启用、且在插件加载（loadPlugins）前
完成初始化，STARTUP 插件在 `onEnable` 中即可用，不存在「调用太早」或「调度器被配置关掉」。
出现 no-op 基本只剩一个原因：你不在 LMili 服务端上（跨平台插件请用 `universal/` 模板的调度抽象层）。
若确在 LMili 上仍 no-op，检查服务端日志中是否有 `RegionTickBootstrap.init()` 成功信息。

### Folia `getScheduler().run(plugin, task, retired)` 仍可用

是的，**不要**把所有 Folia 代码立刻换成 LMili 风格。Folia API 在 LMili 上
完全可用，按团队节奏渐进迁移即可。

---

## 进阶：CMM / 服务端自定义

如果你需要：

- 注册 LMili 内部事件（`EntityTeleportAsyncEvent`、`PreEntityPortalEvent` 等）
  —— 这些事件在 lmili-api 里，直接 import 使用
- 读写 Bytebuf 自定义数据包 —— `org.leavesmc.leaves.bytebuf.Bytebuf`
- 创建 ReplayMod 摄影师 —— `org.leavesmc.leaves.entity.photographer.Photographer`
- 查询 tick region 状态 —— `fun.bm.mili.lmili.api.ThreadedRegionizer`

完整 API 列表参考 LMili 主仓库的 [`docs/LMili核心插件开发指南.md`](https://github.com/MiliMCL/LMili/blob/ver/26.2/docs/LMili核心插件开发指南.md)。

---

## 校验清单

迁移完成后跑一遍：

- [ ] `./gradlew jar` 产出 `build/libs/<your-plugin>.jar`
- [ ] jar 根目录同时存在 `plugin.yml` 和 `lmili.json`
- [ ] 把 jar 放进 LMili 服务端 `plugins/` 启动，控制台出现
      `[LMili][PluginID] Registered <YourPlugin> (lmili.json) id=<your.id> ...`
- [ ] 旧的 Bukkit 命令、事件、调度任务依然工作
