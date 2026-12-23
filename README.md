# Raw's Visual Keybinder（Minecraft 26.3 / NeoForge）

给《我的世界》提供一个可视化的键位管理界面：用真实键盘/鼠标布局查看哪些键空闲、已绑定或冲突，直接点选键位筛选并改键，同时支持按键预设、预设快捷键和首次启动自动加载。

![Visual Keybinder 界面](docs/screenshot.png)

- **Minecraft**：26.3
- **NeoForge**：26.3.0.119（`[26.3.0.119, 26.4)`）
- **Java**：25
- **加载侧**：仅客户端

## 相对于 1.21.1 / 0.1.x 版本的变化

26.3 版本移除了旧的 Mixin 注入，改用 NeoForge 公开事件 API，因此不再依赖 `Options` / `ControlsScreen` 的内部实现。界面与脚本（预设、布局文件）保持兼容，同时修复了旧版的多处交互问题：

- 布局上的修饰键现在会列出**所有使用它的绑定**（例如左 Shift 会同时列出 `Shift + J` 和潜行），选中修饰键也会按这个规则筛选。
- 改键时捕获界面会显示当前按住的修饰键；在开始捕获前或捕获期间按住 Shift/Ctrl/Alt 再按键或点击鼠标，都能绑定组合键。
- 冲突检测同时考虑主键、修饰键、按键上下文的 NeoForge 冲突规则。
- 预设名称会校验路径分隔符、Windows 保留名和长度；新建时重名会先确认覆盖；只读预设给出明确提示。
- 预设列表会高亮“列出的绑定都与当前一致”的预设，只读标记改为可读文本并附带提示。
- 默认的鼠标布局不再互相重叠，并使用宽按钮完整显示左键/中键/右键等名称。
- 修复 Windows 游戏目录包含中文等非 ASCII 字符时，读取内置默认布局触发 NeoForge 资源 URI 异常并导致启动崩溃的问题；现在直接从模组文件内容读取内置资源。
- 重置按钮在“恢复默认值会与其他绑定冲突”时会变成橙色并在提示中说明。
- 动作名称只是标签，必须点击右侧的按键按钮才会进入改键，避免误触后按 Esc 解绑。
- “全部重置 / 全部解绑”在没有可执行内容时会禁用。
- 界面使用 `vk.*` 翻译键，完整支持中文与英文。
- 配置键名和文件路径保持旧版兼容。

## 安装

1. 安装 Minecraft 26.3、NeoForge 26.3.0.119 和 Java 25。
2. 将构建出的 `visual_keybinder-26.3-0.2.2-neoforge.jar` 放入 `.minecraft/mods/`。
3. 启动游戏。模组仅需安装在客户端。

构建产物位于 `build/libs/`；如需自行构建，参见下方“开发”。

## 使用

### 打开界面

- 在“选项 → 按键控制”（Controls）界面左上角点击 Visual Keybinder 图标；位置可通过配置中的 `menu_button_offset_x` / `menu_button_offset_y` 微调。
- 游戏内按 **F10** 打开（可在按键控制中修改）。
- 另有 5 个“切换至预设 N”的快捷键，默认未绑定，可在按键控制中设置。

### 主界面

- 顶部：**预设**、当前布局选择器（显示序号/总数）、**完成**。
- 键盘/鼠标布局：**青绿色 = 已绑定，橙色 = 冲突，灰色 = 空闲**。悬停查看该键的所有绑定；使用修饰键的绑定会附上实际组合，例如 `向前移动 (Shift + J)`。
- 点击一个没有绑定的键会选中它并显示“没有动作使用此按键”的提示；再次点击该键或点击“清空筛选”即可恢复。
- 点击布局上的键：只显示使用该键（作为主键或修饰键）的绑定；再点一次或点击“清空筛选”取消。
- 搜索框：按动作名称、分类实时过滤（不区分大小写）。
- 列表：按原版按键顺序排列，显示修改后的按键；有冲突的按键会以橙色显示。
- 改键：点击某项右侧的按键按钮，再按新按键（或鼠标按钮）。捕获时按 `Esc` 解绑；按住 Shift/Ctrl/Alt 再按其他键或点击鼠标可绑定组合键；单独敲击修饰键则会把修饰键本身绑定给该动作。开始捕获前已经按住的修饰键也会被识别。
- **重置**：恢复该项默认值。
- **全部重置 / 全部解绑**：影响所有按键（包括当前未显示的项），操作前会确认；无效果时按钮禁用。
- 使用鼠标滚轮翻页。

### 预设

点击“预设”进入预设管理：

![预设管理界面](docs/presets.png)

- 输入名称后点击 **保存** 保存当前全部按键；名称已存在时会询问是否覆盖。
- 列表每行可 **加载 / 保存（覆盖）/ 删除**；当预设中列出的每一条映射都与当前绑定一致时，预设名称会用蓝色标出（未列出的按键不影响判断，因此多个部分预设可能同时匹配）。
- 只读预设：在其 `.preset.txt` 第一行写入 `readonly`。只读预设不能覆盖或删除，但可以加载，列表中会标注“只读”。
- 名称限制：1–64 个字符，不能包含 `\ / : * ? " < > |`、控制字符，也不能使用 Windows 保留设备名（如 `CON`、`NUL`）。不符合规则的历史文件不会显示在列表中。
- 预设按文件名排序；1–5 号切换快捷键按这个顺序加载第 1–5 个预设。
- 预设加载是**部分应用**：只写入预设中列出的映射，未列出的按键保持当前状态。一个预设中只要有一行非注释内容格式错误，整次加载都会失败且不改动任何按键。
- 保存使用临时文件加移动，避免写入一半时损坏已有预设。

### 首次启动自动加载

编辑 `visual_keybinder/preset to load on first startup.txt`，在**第二行**写入预设名称（不带 `.preset.txt`）。仅当 `visual_keybinder/initialized.dat` 不存在时，启动后会加载一次。即使名称写错或预设文件损坏，也只会记录一次警告并照常创建 `initialized.dat`；修正后删除 `initialized.dat` 即可重试。

## 文件与格式

所有数据位于游戏目录下的 `visual_keybinder/`：

```
visual_keybinder/
├── layouts/                       # 键盘/鼠标布局
│   ├── 1.Full Keyboard and mouse.layout.txt
│   ├── 2.Mouse.layout.txt
│   ├── 3.Keyboard.layout.txt
│   ├── 4.Keypad.layout.txt
│   └── 5.Function keys.layout.txt
├── presets/                       # 预设（.preset.txt）
├── initialized.dat                # 首次启动标记
└── preset to load on first startup.txt
```

### 布局文件

文件名格式：`[排序序号].[名称].layout.txt`；按序号排序，名称会去掉序号前缀显示。启动时如果 `layouts/` 中没有布局文件，会自动复制内置的 5 个默认布局。

每行一个按键：

```
key.keyboard.a;0;0;
key.keyboard.space;51;96;wide
key.mouse.left;0;16;
```

- 字段：`按键名;x;y;` 或 `按键名;x;y;wide`。
- 普通键宽 16，高度 16；`wide` 键宽 60。
- `x`、`y` 必须在 ±10000 内并被自动居中显示；允许负坐标。
- 空行、`//` 开头的注释、无效条目会被忽略（无效条目会写入日志）；UTF-8 BOM 会被自动去除。
- 按键名使用原版 `InputConstants` 名称（如 `key.keyboard.space`、`key.mouse.left`、`key.keyboard.keypad.7`）。
- 默认布局可以从模组 jar 的 `defaults/` 中找回；删除 `layouts/` 下全部文件并重启会重新复制。已有文件不会被覆盖。
- 旧版默认的 `2.Mouse.layout.txt`（60 像素宽按键、32 像素间距，会互相重叠）会在启动时自动升级为新版；只有内容与旧默认完全一致时才会替换，自定义布局不受影响。

### 预设文件

每行一个映射：

```
key.forward:key.keyboard.w
key.jump:key.keyboard.space:SHIFT
```

- 格式：`映射ID:按键名[:修饰键]`，修饰键可选 `SHIFT`、`CONTROL`、`ALT`、`CONTROL_OR_COMMAND`。映射 ID 可以包含命名空间冒号（例如 `mymod:key.foo:key.keyboard.k`），解析时会从右侧的 `:key.` 处切分。
- 第一行可为 `readonly`；`//` 或 `#` 开头为注释；空行忽略；UTF-8 BOM 会被自动去除。
- 映射 ID 在当前游戏中不存在时忽略；全部条目都不匹配时会报错。
- 一行非法（未知按键名、非法修饰键等）会导致整个预设加载失败，所有改动在解析完成后才应用。

### 配置

位于 `config/visual_keybinder.toml`：

| 配置键 | 默认值 | 说明 |
| --- | --- | --- |
| `display_conflict_context` | `false` | 在绑定提示中显示该映射适用于菜单、游戏内还是两者 |
| `display_layout_button_tooltip` | `true` | 显示布局按键的悬停提示 |
| `display_button_tooltip` | `true` | 显示改键/重置按钮的悬停提示 |
| `menu_button_offset_x` | `0` | 按键控制界面入口按钮的水平偏移（范围 ±10000） |
| `menu_button_offset_y` | `0` | 按键控制界面入口按钮的垂直偏移（范围 ±10000） |

按钮位置会限制在屏幕范围内。

## 开发

需要 JDK 25。项目使用 Gradle Wrapper 9.9.0 与 ModDevGradle 2.0.150。

```bash
./gradlew test          # 运行 JUnit 测试
./gradlew compileJava   # 编译
./gradlew build         # 生成 build/libs/*.jar
./gradlew runClient     # 启动开发客户端（需要图形环境）
```

测试覆盖：预设保存/加载/部分应用/只读/非法名称/活动状态匹配/BOM 与注释、布局条目解析、默认布局资源完整性（无重复键、无重叠）、非 ASCII 路径下从 jar 读取内置资源、键位索引中的修饰键、冲突与重置冲突。

代码结构：

- `ClientEvents`：Controls 界面入口、F10、预设快捷键、首次启动初始化
- `screen/AlternativeKeybindScreen`：可视化键位主界面
- `screen/PresetsScreen`：预设管理
- `util/BindingIndex`：不可变的键位索引与冲突检测
- `util/PresetStore`：预设文件读写、校验和活动状态匹配
- `util/FileUtil`：布局发现、默认布局与路径封装

## 已知限制

- 预设快捷切换只有 5 个位置（对应按文件名排序的前 5 个预设）。
- NeoForge 的 `KeyMapping` 每个绑定只支持一个修饰键；不支持任意多修饰键组合。
- 布局只能在文本文件中编辑，游戏内只可选择和预览。
- 模组为纯客户端，不修改服务端逻辑。
- 旧版本默认的鼠标布局会自动升级；如果你手工改过 `2.Mouse.layout.txt` 且仍有重叠，可删除 `layouts/` 下全部文件并重启重新生成默认布局，或按上面的格式手工调整。
- 不符合当前命名规则的历史预设文件不会出现在列表中（文件仍保留在磁盘上，可手动改名）。

## 许可与致谢

- 原作者：rawlxxxviii
- NeoForge 移植 / 维护：bubin7766
- 许可：All Rights Reserved（沿用原项目）
- 26.3 版本基于原 1.21.1 代码重写界面与数据层，保留原有功能设计和文件格式。

## English overview

Raw's Visual Keybinder is a client-side NeoForge mod that adds an interactive keyboard/mouse map for managing key bindings. It supports 26.3 / NeoForge 26.3.0.119 on Java 25.

Open it from the icon at the top-left of the Controls screen or press F10 in game. Layout keys are colour-coded (green bound, orange conflict, grey free); clicking one filters the list to every binding that uses it as a primary key or modifier. Click a binding's key button to remap it; press Esc to unbind. Hold Shift/Ctrl/Alt while pressing a key or mouse button to create a modified binding. Presets can be saved, loaded, overwritten, deleted, and marked read-only; a preset is highlighted when every binding it lists matches the current keys. The five preset hotkeys load the first five presets in filename order. Pressing a preset name in `preset to load on first startup.txt` (second line) loads it once when `initialized.dat` is absent.

File formats, configuration keys, and the `visual_keybinder/` directory layout are compatible with the older 1.21.1 releases. See the Chinese sections above for full details. Build with `./gradlew build`; tests with `./gradlew test`.
