# lmili.json 字段说明

`lmili.json` 放在 **jar 根目录**，与 `plugin.yml` 同级，由 LMili 服务端在
`PluginEnableEvent` 时读取并解析。

> **重要**：LMili 自带的 MiniJson 解析器**不支持** `//` 或 `/* */` 注释，也
> **不接受无引号的 key**。所有字段名都必须是带双引号的合法 JSON 字符串。
> 这意味着你不能像 `plugin.yml` 那样直接在 `lmili.json` 里写注释。
>
> 如果你需要带注释的"参考版"，请阅读本文档；实际放进 jar 根目录的
> `lmili.json` 必须是本文档末尾给出的"干净 JSON 示例"中的某种。

---

## 字段一览

| 字段 | 必填 | 类型 | 取值范围 | 默认 | 说明 |
|------|------|------|----------|------|------|
| `id`           | ✅ | string | `publisher.plugin[.addon...]` 规范格式 | — | 插件规范 ID |
| `name`         | ✅ | string | 任意 UTF-8 字符串 | — | 可读的显示名 |
| `version`      | ✅ | string | 任意字符串，建议 SemVer | — | 版本号 |
| `publisher`    | ✅ | string | 任意 ASCII 字符串 | — | 发布者标识（当前仅元数据） |
| `type`         | ❌ | string | `"plugin"` \| `"addon"` | `plugin` | 插件类型 |
| `parent`       | addon 必填 | string | 规范 ID | — | addon 的父插件 ID |
| `dependencies` | ❌ | string[] | 任意字符串列表 | `[]` | 依赖的 addon id 列表 |
| `trust`        | ❌ | string | `UNKNOWN` \| `LOCAL` \| `RESTRICTED` | `UNKNOWN` | 信任等级（运行时不会自动提升到 VERIFIED） |
| `mainClass`    | 仅通用插件必填 | string \| string[] | 全限定类名 / 类名数组 / `"all"` | — | 通用性插件的主类声明，LMili 据此检查调用范围；`"all"` 为全量校验。原生 LMili 插件不需要声明 |

---

## 字段详解

### `id` —— 规范插件 ID

格式：`publisher.plugin[.addon[.addon...]]`

规则（**V2 严格版**）：

- 每段必须匹配正则 `[a-z0-9][a-z0-9._-]*`（首字符小写字母或数字，后续允许 `.` `_` `-`）
- 至少 **2 段**（必须有 publisher 和 plugin 两段）
- 总长 **≤ 255 字节**（UTF-8）
- **严格小写**：`Xucy.Mili` 直接被拒绝，**不会**自动转小写
- 禁止：空格、中文、大写、`/`、`\`、`:`、`;`、`@`、`#`、`$`
- 禁止：连续两个 `.`（空段），禁止首尾 `.`

> ⚠️ 不要把 Bukkit `plugin.yml` 的 `name` 字段直接当 `id` 用。`name` 可以是大写、带下划线，
> 例如 `My_Plugin`。LMili 在没有 `lmili.json` 时会通过 `PluginId.normalize()` 把它
> 兜底成 `legacy.my-plugin` —— 这是为了兼容，不是推荐做法。

合法示例：

```
example.myplugin
example.myplugin.market
example.my-market
example.myplugin.deep.feature
```

非法示例：

```
MyPlugin              ❌ 没有点号
example.MyPlugin      ❌ 大写
.example.plugin      ❌ 首字符是点
example..plugin      ❌ 空段
example.my plugin    ❌ 含空格
example/插件          ❌ 非 ASCII
```

### `name` —— 显示名

任意字符串，仅用于日志和 UI 展示。LMili 不会解析。

### `version` —— 版本

任意字符串。LMili 只做字符串比较，**不**解析 SemVer。
推荐 SemVer（如 `1.0.0`、`2.3.1-beta.1`），便于人类阅读。

### `publisher` —— 发布者

应当与 `id` 的第一段一致（规范上），但 LMili 当前不做强制校验。
未来签名子系统启用后，`publisher` 将参与验签，建议保持一致。

### `type` —— 插件类型

可选，默认 `plugin`：

- `plugin` —— 主插件
- `addon` —— 主插件的扩展，必须额外声明 `parent`

> `type` 不接受其它值。写 `"library"` 或 `"service"` 都会被解析器拒绝。

### `parent` —— addon 的父插件 ID

**仅当 `type=addon` 时必填**。

`parent` 必须等于 `id.parentId()`，否则构建期抛 `InvalidAddonParentException`。
即 `id="example.myplugin.market"` 时 `parent` 必须是 `"example.myplugin"`。

addon 自动共享父插件的 SchedulerDomain。

### `dependencies` —— addon 依赖列表

可选。声明此插件依赖的 addon id 列表。

LMili 当前阶段**不会**强制解析或自动加载；它只是一个自由格式字段，
留待未来扩展。

### `trust` —— 信任等级声明

可选，取值范围：`UNKNOWN`（默认）/ `LOCAL` / `RESTRICTED`。

LMili **永远不会**基于 metadata 自动把 trust 提升到 `VERIFIED`——
`VERIFIED` 必须由未来的签名子系统签发。如果你在 `lmili.json` 里写
`"trust": "VERIFIED"`，运行时仍然以 `UNKNOWN` 起步。

> `trust` 字段是"声明"而非"自报"——它影响 LMili 日志与未来配额分配策略，
> 但不会让插件绕过任何安全校验。

---

## 字段缺失/非法时的行为

`lmili.json` 是 LMili 26.2 的硬性要求（PluginIdentityBootstrap 严格模式）：

1. 没有 `lmili.json` → 插件被**强制禁用**并在日志报告原因，不再走
   Bukkit legacy 兜底路径。
2. `lmili.json` 解析失败 / 身份字段非法 → 拿不到有效身份，同样无法通过
   准入、会被禁用。
3. 正常声明身份 → 进入身份注册流程；未声明 `schedulerDelegation` 时
   默认 `LMILI_REQUIRED`。

所以每个要在 LMili 上运行的插件（原生与通用性插件都一样）都必须在 jar
根目录带合法的 `lmili.json`；通用性插件另外还要声明 `mainClass` 供
LMili 检查，原生 LMili 插件不需要。

---

## 干净 JSON 示例

> 这些示例**没有注释**，是真正能放进 jar 根目录的合法 `lmili.json`。
> 拷贝后修改字段即可。

### 1. 最小主插件（4 个必填字段）

```json
{
  "id":        "example.myplugin",
  "name":      "MyLmiliPlugin",
  "version":   "1.0.0",
  "publisher": "example"
}
```

### 2. 主插件（含全部可选字段）

```json
{
  "id":           "example.myplugin",
  "name":         "MyLmiliPlugin",
  "version":      "1.0.0",
  "publisher":    "example",
  "type":         "plugin",
  "dependencies": [],
  "trust":        "LOCAL"
}
```

通用性插件（同一 jar 跑 Bukkit/Paper/Folia/LMili）在此基础上还要声明主类，
供 LMili 检查调用范围；原生 LMili 插件不需要：

```json
{
  "id":        "example.myplugin",
  "name":      "MyUniversalPlugin",
  "version":   "1.0.0",
  "publisher": "example",
  "mainClass": "com.example.MyUniversalPlugin"
}
```

### 3. Addon（强制 parent 校验）

```json
{
  "id":        "example.myplugin.market",
  "name":      "Market",
  "version":   "1.0.0",
  "publisher": "example",
  "type":      "addon",
  "parent":    "example.myplugin"
}
```

参考文件位于 `docs/lmili-json-examples/`，可直接拷贝使用。
