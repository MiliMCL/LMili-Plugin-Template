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
│                                     # lmili-api 26.2-R0.2, jar packaging,
│                                     # and placeholder expansion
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
└── docs/
    ├── lmili-json-schema.md         # lmili.json field documentation
    ├── lmili-json-examples/
    │   ├── 01-minimal-plugin.json
    │   ├── 02-full-plugin.json
    │   └── 03-addon.json
    └── migration-from-bukkit.md     # Bukkit → LMili migration guide
```

---

## Standard Differences from a Bukkit Plugin Template

| Aspect                  | Standard Bukkit Template                  | LMili Enhanced Template                                                            |
| ----------------------- | ----------------------------------------- | ---------------------------------------------------------------------------------- |
| Dependency              | `spigot-api` or `paper-api`               | `io.github.xucy10:lmili-api` — includes Paper, Folia, and LMili APIs               |
| `plugin.yml`            | `name / version / main / api-version`     | + `folia-supported: true` + `mili-supported: true`                                 |
| Metadata                | `plugin.yml` only                         | + `lmili.json` at the JAR root                                                     |
| Main class              | `extends JavaPlugin`                      | `extends JavaPlugin` + optional `Mili.isSupported()` detection                     |
| Scheduling              | Bukkit `BukkitScheduler`                  | Compatible; new code should prefer `Mili.scheduler().forEntity(e).run(ctx -> ...)` |
| Cross-region operations | No explicit concept in traditional Bukkit | Use `EntityTaskContext.awaitCrossRegion()` for suspendable cross-region operations |
| Java version            | JDK 17 / 21                               | **JDK 25+** for LMili 26.2                                                         |

---

## Verification

### Compile

```bash
./gradlew compileJava
```

### Run Tests

```bash
./gradlew test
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

1. Replace your existing `pom.xml` / `build.gradle` dependency with:

   ```text
   io.github.xucy10:lmili-api
   ```

2. Replace cross-entity or cross-region operations that rely on traditional Bukkit scheduling with the appropriate `Mili.scheduler()` APIs.

3. Add `lmili.json` to the root of your plugin resources.

4. Add the following to `plugin.yml`:

   ```yaml
   mili-supported: true
   ```

---

### Q4. What happens if RegionTickPool is disabled in LMili?

If LMili's RegionTickPool is not enabled:

```java
Mili.isSupported()
```

returns:

```text
false
```

and:

```java
Mili.scheduler()
```

returns a no-op implementation.

Calls to the scheduler are therefore safely ignored without throwing exceptions.

This means plugins do **not** need to implement additional fallback logic solely for this case.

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

* [LMili Documentation](https://github.com/MiliMCL/LMili/tree/main/docs)
* [Plugin Identity System Design](https://github.com/MiliMCL/LMili/blob/main/docs/Plugin-Identity-System-zh.md)
* [LMili Plugin Development Guide](https://github.com/MiliMCL/LMili/blob/main/docs/LMili核心插件开发指南.md)

---

## License

This template follows the license of the repository in which it is distributed.