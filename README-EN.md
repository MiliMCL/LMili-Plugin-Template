# LMili Plugin Template

（[英文](/README-EN.md)） / （[CHINESE](/README.md)）
> A ready-to-use **LMili plugin development template** designed to significantly reduce the effort required to migrate Bukkit plugins to LMili.

[LMili](https://github.com/MiliMCL/LMili) is a high-performance Minecraft server core based on Folia. This template provides everything you need to get started:

* ✅ Complete Gradle project structure using Kotlin DSL
* ✅ Preconfigured `lmili.json` template integrated with the LMili Plugin Identity System V2
* ✅ `plugin.yml` compatible with Bukkit / Paper / Folia / LMili, including `folia-supported` and `mili-supported`
* ✅ Four example Java files: main class, listener, command, and scheduler
* ✅ Placeholder-based project configuration — change the plugin metadata in `gradle.properties`
* ✅ `jar` packaging — `lmili-api` is not bundled by default and is provided by the server
* ✅ `docs/lmili-json-schema.md` — complete documentation for all `lmili.json` fields
* ✅ `docs/lmili-json-examples/` — three valid JSON examples for common use cases
* ✅ `docs/migration-from-bukkit.md` — Bukkit → LMili migration guide
* ✅ [`universal/`](universal/README.md) — cross-platform template: one jar for Bukkit / Paper / Folia / LMili, runtime platform detection with a scheduler abstraction

> Scheduling: the unified scheduler is initialised before plugins are loaded, so STARTUP and POSTWORLD plugins can use `Mili.scheduler()` directly in `onEnable`. Plugins must not create their own threads/executors.

---

## Get Started in 5 Minutes

```bash
# 1. Copy the template
cp -r plugin-template/ my-lmili-plugin/
cd my-lmili-plugin/

# 2. Rename the project
# Edit rootProject.name
$EDITOR settings.gradle.kts

# 3. Configure plugin metadata
# Edit id / name / version / publisher / main
$EDITOR gradle.properties

# 4. Rename and modify the main class
mv src/main/java/com/example/lmiliplugin/MyLmiliPlugin.java \
   src/main/java/your/package/path/YourPlugin.java

$EDITOR src/main/java/your/package/path/YourPlugin.java

# 5. Build the plugin
./gradlew jar
```

The generated JAR will be located in `build/libs/`.

Simply place the JAR into the LMili server's `plugins/` directory.

---

## Project Structure

```text
plugin-template/
├── build.gradle.kts                 # Gradle configuration
│                                     # paper-api + lmili-api 26.2-R0.3,
│                                     # jar packaging, placeholder expansion
├── settings.gradle.kts              # Project name
├── gradle.properties                # Plugin metadata
│                                     # id / name / version / publisher / main
├── .gitignore
├── src/main/
│   ├── java/com/example/lmiliplugin/
│   │   ├── MyLmiliPlugin.java       # Main plugin class
│   │   ├── MyCommand.java           # Command example
│   │   ├── MyListener.java          # Event listener + Mili.scheduler example
│   │   └── ModuleBootstrap.java     # Scheduler lifecycle management
│   └── resources/
│       ├── plugin.yml               # Bukkit / Paper / Folia / LMili metadata
│       └── lmili.json               # Required for LMili Plugin Identity System
├── docs/
│   ├── lmili-json-schema.md         # lmili.json field documentation
│   ├── lmili-json-examples/
│   │   ├── 01-minimal-plugin.json
│   │   ├── 02-full-plugin.json
│   │   └── 03-addon.json
│   └── migration-from-bukkit.md     # Bukkit → LMili migration guide
└── universal/                       # Cross-platform template (see universal/README.md)
```

---

## Standard Differences from a Bukkit Plugin Template

| Aspect                  | Standard Bukkit Template                  | LMili Enhanced Template                                                            |
| ----------------------- | ----------------------------------------- | ---------------------------------------------------------------------------------- |
| Dependency              | `spigot-api` or `paper-api`               | `io.papermc.paper:paper-api` + `io.github.xucy10:lmili-api:26.2-R0.3` (both compileOnly) |
| `plugin.yml`            | `name / version / main / api-version`     | + `folia-supported: true` + `mili-supported: true`                                 |
| Metadata                | `plugin.yml` only                         | + `lmili.json` at the JAR root                                                     |
| Main class              | `extends JavaPlugin`                      | `extends JavaPlugin` + optional `Mili.isSupported()` detection                     |
| Scheduling              | Bukkit `BukkitScheduler`                  | Not usable under Folia's region model; route everything through `Mili.scheduler()` (no plugin-created threads) |
| Cross-region operations | No explicit concept in traditional Bukkit | Use `EntityTaskContext.awaitCrossRegion()` for suspendable cross-region operations |
| Java version            | JDK 17 / 21                               | **JDK 25+** for LMili 26.2                                                         |

---

## Verification

### Compile

```bash
./gradlew compileJava
```


### Build the Plugin

```bash
./gradlew jar
```

The resulting file should look like:

```text
build/libs/my-lmili-plugin-1.0.0.jar
```

### Deploy

Copy the generated JAR into the LMili server's:

```text
plugins/
```

directory.

After starting the server, you should see a log entry similar to:

```text
[LMili][PluginID] Registered MyLmiliPlugin (lmili.json)
id=example.myplugin
```

---

## Frequently Asked Questions

### Q1. Can my plugin run without `lmili.json`?

Yes.

LMili will fall back to `plugin.yml` and treat the plugin as a **LEGACY** plugin using a namespace such as:

```text
legacy.example-myplugin
```

However, without `lmili.json`, your plugin will not be able to take advantage of features such as:

* Addon parent-child relationships
* Shared scheduling domains
* Trust levels
* Future signature-based admission
* Other LMili Plugin Identity System features

Therefore, including `lmili.json` is strongly recommended.

---

### Q2. What happens if an `lmili.json` field is invalid?

LMili is designed to fail safely rather than crash the entire server.

The process is:

1. `lmili.json` fails validation or parsing.
2. The invalid file is ignored.
3. LMili falls back to `plugin.yml`.
4. The plugin is loaded as a `LEGACY` plugin.
5. A warning is written to the server log.

See [`docs/lmili-json-schema.md`](docs/lmili-json-schema.md) for the complete schema and field documentation.

---

### Q3. I already have a Bukkit plugin. What do I need to change?

See [`docs/migration-from-bukkit.md`](docs/migration-from-bukkit.md).

In most cases, the migration involves:

1. Replace your existing `pom.xml` / `build.gradle` dependencies with:

   ```kotlin
   compileOnly("io.github.xucy10:lmili-api:26.2-R0.3")      // split releases: 26.2-R0.3 / 26.3-R0.4+
   compileOnly("io.papermc.paper:paper-api:<same MC line>") // Bukkit/Paper types
   ```

   Since `26.2-R0.3` (and `26.3-R0.4` on the 26.3 line) lmili-api only ships
   `fun.bm.mili.*`; declare `paper-api` alongside. Older versions
   (`<=26.2-R0.2`, `26.3-R0.2`) still bundle Paper/Folia/Bukkit — declare only
   lmili-api there, never together with paper-api (capability conflict).
   Avoid `26.3-R0.3`: a misfired release containing the 26.2 API.

2. Replace cross-entity or cross-region operations with the unified `Mili.scheduler()` APIs, and remove any threads/executors your plugin creates itself (LMili forbids plugin-created threads).

3. Add `lmili.json` to the root of your plugin resources, with a two-segment lowercase `id` (e.g. `example.myplugin`).

4. Add the following to `plugin.yml`:

   ```yaml
   folia-supported: true
   mili-supported: true
   ```

5. Build with `./gradlew jar` (this template has no shadowJar task; `lmili-api` is provided by the server and must not be bundled).

For one jar that runs on Bukkit / Paper / Folia / LMili, use the [`universal/`](universal/README.md) template.

---

### Q4. What happens to `Mili.scheduler()` when not running on LMili?

On a non-LMili server, `Mili.isSupported()` returns `false` and `Mili.scheduler()` returns a no-op implementation; calls are safely ignored without exceptions. On LMili 26.2 the unified scheduler is always enabled (parallel tick has no mode switch), so no fallback for a "disabled scheduler" is needed; cross-platform plugins should use the [`universal/`](universal/README.md) scheduler abstraction.

---

### Q5. Can a STARTUP plugin use the unified scheduler in `onEnable`?

Yes. On LMili 26.2 the unified scheduler is initialised before plugins are loaded (loadPlugins), so both STARTUP and POSTWORLD plugins can call `Mili.scheduler()` directly in `onEnable`.

---

### Q6. Can my plugin create its own threads or executors?

No. LMili uses code-level unified scheduling and forbids plugin-created threads/executors; route all async and delayed work through `Mili.scheduler()` (or `SchedulerAdapter` in the universal template).

---

### Q7. How should the `lmili.json` `id` be written?

The `id` has at least two segments: `publisher.plugin` (e.g. `example.myplugin`), all lowercase. That is all a regular plugin needs. Only an addon adds further segments (e.g. `example.myplugin.market`), and then `parent` must be set to the parent plugin's id — the same id without the last segment (`example.myplugin`). Only a universal plugin (one jar for Bukkit/Paper/Folia/LMili) must also declare its main class in `lmili.json`: `"mainClass": "com.example.MyPlugin"` (fully-qualified class name; an array of class names also works, and `"all"` means full checking). LMili uses it to check the plugin's call scope. A native LMili plugin does not need to declare `mainClass`. See [`docs/lmili-json-schema.md`](docs/lmili-json-schema.md).

---

### Q8. Should I build with shadowJar or jar?

`./gradlew jar` is enough. The template has no third-party runtime dependencies, so there is nothing extra to bundle: both `paper-api` and `lmili-api` (split releases from `26.2-R0.3` / `26.3-R0.4`) are `compileOnly` and provided by the server at runtime, so they must not go into the jar. You only need the shadow plugin (with relocation) later, if you add a third-party library that has to ship inside your jar.

---

## Design Philosophy

This template is intended to make LMili plugin development feel familiar to Bukkit developers while still exposing LMili's modern scheduling model when needed.

Existing Bukkit plugins should be able to migrate incrementally instead of being forced to rewrite their entire architecture.

The recommended approach is:

```text
Existing Bukkit Plugin
        │
        ▼
   Add LMili API
        │
        ▼
Enable LMili Metadata
        │
        ▼
Replace unsafe cross-region operations
        │
        ▼
Adopt Mili.scheduler()
        │
        ▼
Optional LMili-specific optimization
```

You can keep using the Bukkit-compatible API where appropriate and gradually adopt LMili-specific functionality as your plugin requires it.

---

## Documentation

* [LMili Documentation](https://github.com/MiliMCL/LMili/tree/ver/26.2/docs)
* [Plugin Identity System Design](https://github.com/MiliMCL/LMili/blob/ver/26.2/docs/Plugin-Identity-System-zh.md)
* [LMili Plugin Development Guide](https://github.com/MiliMCL/LMili/blob/ver/26.2/docs/LMili核心插件开发指南.md)
