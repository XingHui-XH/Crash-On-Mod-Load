# COML — Crash-On-Mod-Load

> 一个用于 Mindustry 的模组黑名单检查 Mod：启动加载完成后检查已加载模组，命中黑名单时记录明确原因并安全退出游戏。

## 放在前面

- 首先说明：
    - 这只是一个 **娱乐向** 的模组！
    - 这只是一个 **娱乐向** 的模组！
    - 这只是一个 **娱乐向** 的模组！
    - 如果不想游玩某个模组，大可直接不下载之
- 它只使用了 **游戏提供的安全停止游戏** 的接口，并在游戏 **完成初始化且无其他任务时** 才请求游戏 **正常退出** ，并不会导致你的 **游戏程序 / 文件 / 存档** 发生 **任何损坏**
- 你有 **包括但不限于** 以下的办法 **解除** 它对你游戏的影响：
    - 手动删除本模组或让它变得不可读 (如重命名文件后缀名)
    - 手动删除列入黑名单的模组或让它变得不可读 (如重命名文件后缀名)
- 如果出现任何因 **操作不当（如直接删除并重装游戏）** 导致的 **游戏程序 / 文件 / 存档 损坏** ，本模组 **概不负责**

## 简介

COML 允许玩家在游戏设置中维护一份模组黑名单。游戏首次加载完成，进入主界面之前，COML 会读取黑名单并与当前已加载模组的注册名进行严格比对；一旦命中，会向日志写入退出原因及具体命中的模组，随后请求游戏安全退出

虽然名字叫 Crash-On-Mod-Load，但当前实现优先保证**可预期、可排查、可安全收尾**，而不是直接破坏进程或丢失配置

## 功能特性

- **设置内嵌 UI**：在设置菜单中新增“设置黑名单”分类，无需手动编辑配置文件
- **二级弹窗添加**：支持分别填写模组的显示名 (`displayName`) 和注册名 (`name`)
- **严格注册名匹配**：以 `mod.name` 作为唯一判定依据，区分大小写；`displayName` 仅用于展示和日志可读性
- **配置持久化**：黑名单通过 `Core.settings` 持久化：条目列表会被序列化为 JSON 字符串，保存在单个配置键 `modBlacklistEntries` 中，底层由游戏写入自身的设置文件。重启后仍生效
- **准确的检查时机**：监听 `ClientLoadEvent`，仅在客户端首次加载完成、进入主界面前检查一次，不会在退出存档返回主菜单时误触发
- **结构化日志签名**：退出前输出 `[COML]` 前缀日志，包含命中模组及其显示名
- **线程安全退出**：通过 `Core.app.post(() -> Core.app.exit())` 在主线程请求退出，确保加载收尾流程完成

## 目录结构

```text
src/coml/
├── blacklist/
│   ├── BlacklistEntry.java     # 数据结构：name + displayName
│   ├── BlacklistManager.java   # 持久化读写 + 命中判定
│   └── BlacklistUI.java        # 设置分类页与添加黑名单弹窗
└── COMLMod.java                # Mod 入口：事件监听、黑名单检查与退出
```

## 核心设计说明

### 为什么用 `name` 而不是 `displayName` 做匹配

- `name` 是 Mindustry 模组的内部注册标识，唯一且稳定
- `displayName` 面向展示，可能包含颜色代码、本地化文本，或随版本变化
- 因此：`name` **负责拦截**，`displayName` **负责让人看懂拦了谁**

匹配规则为严格字符串相等，区分大小写：
```java
entry.name.equals(mod.name)
```

### 为什么监听 `ClientLoadEvent`

`StateChangeEvent` 切到 `GameState.State.menu` 不仅在首次进入主界面时触发，从存档返回主菜单时也会触发，容易导致“一退存档游戏就被干掉”

`ClientLoadEvent` 只在客户端首次加载完成时触发一次，符合“加载完全部资源并进入主界面时直接退出”的需求

## 使用方式

1. 安装并启用 COML
2. 进入 **设置** --> **设置黑名单**
3. 点击 **添加黑名单模组**
4. 填写：
    - **模组名字**：用于展示，对应 `displayName`，留空时回退为注册名
    - **模组注册名**：用于匹配，对应 `name`，区分大小写
5. 点击 **添加** 保存
6. 重启游戏。若当前加载模组命中黑名单，COML 会在加载完成后记录日志并退出

## 日志示例

启用并重启后，如果命中黑名单，日志中会出现类似内容：

```text
[W] [COML] 模组检查到你加载了被记入黑名单的模组,游戏将自动退出
[I] [COML] 命中模组: example-mod (Example Mod)
[I] Total time to load: 1000ms
[I] [COML] 正在执行安全退出...
```
其中 `example-mod` 是注册名，括号内为去色后的 `displayName`

## 如何找到你要加入黑名单的模组

### 在本地查找

通常来说模组都会被存放在游戏的数据目录下的 `mods` 文件夹

由于 **平台自身** 的版本之间 **可能存在差异** ，所以建议 **以实际的数据目录** 为准，下表 **仅供参考**：
| 平台 | 路径 |
| :--- | :--- |
| Windows | `%APPDATA%\Mindustry\mods` |
| Windows(Steam) | `[你的Steam库路径]\steamapps\common\Mindustry\saves\mods` |
| MacOS | `~/Library/Application Support/Mindustry/mods/` |
| MacOS(Steam) | `~/Library/Application Support/Steam/steamapps/common/Mindustry/Mindustry.app/Contents/Resources/saves/mods` |
| Linux | `~/.local/share/Mindustry/mods` |
| Android| `[内部存储]/Android/data/io.anuke.mindustry/files/mods` |

再次说明：若上述路径不存在，请以 **游戏内模组管理器显示的位置** 或 **实际数据目录** 为准

模组的文件格式通常是 `.zip` 或者 `.jar`，前者可以直接解压缩，后者可以使用解压缩软件直接打开，或者修改后缀名为 `.zip` 后再进行解压缩  
解压缩后，便可以在模组根目录下发现 `mod.json` 或 `mod.hjson` 文件，打开即可找到 `name` 字段

### 在Github上查找

可以在游戏内的模组浏览器中查看模组信息，或直接搜索模组 GitHub 仓库  
进入仓库后，便可以直接在根目录下发现 `mod.json` 或 `mod.hjson` 文件，打开即可找到 `name` 字段

## 注意事项

- **区分大小写**：注册名必须与 `mod.json` 或 `mod.hjson` 中的 `name` 完全一致
- **显示名不参与判定**：修改 `displayName` 不会影响黑名单命中结果
- **退出前已完成加载收尾**：日志中的 `Total time to load` 会正常输出后再执行退出
- **安全退出而非强杀**：使用 `Core.app.exit()` ，不会直接杀进程或跳过引擎清理