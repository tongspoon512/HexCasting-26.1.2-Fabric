# Hex Casting — Minecraft 26.1.2 / Fabric & NeoForge

**简体中文** | [English](./README.en.md)

Hex Casting 的 **Minecraft 26.1.2（Fabric / NeoForge 双平台）** 移植分支。原模组由 petrak@（gamma-delta）开发，是一个「在空中绘制图案来施法」的魔法模组，灵感来自 PSI。

本仓库基于上游 0.11.4 代码，把 1.20.1 时代的实现迁移到 26.1 的新 API 体系：官方名直出（无混淆、无 remap）、Java 25、渲染走 render state / submit 管线、网络走 payload 体系。`Common` 为共享实现，`Fabric` 与 `NeoForge` 各自只保留平台接线、mixin 与资源条件。

> **26.1.2 拆分说明**：所有非上游内容（HexDebug 剪接台、HexCassettes 磁带、MoreIotas、HexCreating、领域/生活等自有法术、探知透镜组、缓释锯、Hexcessible 施法界面、HexParse、自有配置项）已从本仓库移出，成为独立仓库 **[HexSpoon](https://github.com/tongspoon512/hexspoon)**（目录与本体并列：`../hexspoon`）。本 jar 现在只包含 HexCasting 上游内容，需要这些玩法请同时安装 HexSpoon。

> **个人移植项目声明**
>
> 本仓库是个人学习与存档用途的**非官方移植分支**，与 FallingColors、petrak@（gamma-delta）、object-Object 及 YukkuriC 均无隶属或合作关系，也不代表上述项目的质量与立场。
>
> - 这里的改动**不会提交给上游仓库**，也不建议把本仓库的问题反馈到上游 issue 区。
> - 上游项目本身请以各自官方仓库与文档为准；本仓库只保证「能在 26.1.2 上跑起来」。
> - 仅供个人存档与继续移植使用，并非官方发布版本。遇到问题时请附上完整日志。
> - 上游的 GitHub Actions 工作流（`build_docs.yml`、`pr.yml`）已从本仓库移除，本分支不使用上游 CI。

## 内容拆分：HexSpoon

非上游玩法已抽离到独立仓库 **[HexSpoon](https://github.com/tongspoon512/hexspoon)**（与本体并列的 `../hexspoon`，mod id `hexspoon`，Fabric + NeoForge 双端），并改为依赖本仓库产出的 HexCasting jar：

| 原本在本仓库 | 现在的位置 |
| --- | --- |
| `gay.object.hexdebug`（剪接台、个人媒质、调度） | `hexspoon/*/src/main/java/gay/object/hexdebug` |
| `miyucomics.hexcassettes`（磁带） | `hexspoon/*/src/main/java/miyucomics/hexcassettes` |
| `ram.talia.moreiotas`（MoreIotas） | `hexspoon/*/src/main/java/ram/talia/moreiotas` |
| `pub.pigeon.yggdyy.hexcreating`（Create 联动） | `hexspoon/*/src/main/java/pub/pigeon/yggdyy/hexcreating` |
| 领域/生活/粒子/移形换位/无下限等法术 | `hexspoon/Common/.../common/casting/actions/spells`、`api/casting/area` |
| 探知透镜组、缓释锯、网格间距界面 | `hexspoon/Common/.../common/items`、`client/gui` |
| Hexcessible 施法界面（键盘/补全/别名） | `hexspoon/Common/.../dev/hexspoon/client/gui/HexSpoonSpellcastingScreen.kt` |
| HexParse（`/hexparse` 与剪贴板） | `hexspoon/Common/.../common/lib/hexparse` |
| 指南书中附属/自有内容书页（除 Pehkui） | `hexspoon/Common/src/main/resources/assets/hexcasting/patchouli_books/thehexbook` |
| 自有配置项 | HexSpoon 仓库的 Cloth Config（`config/hexspoon/*.json`） |

深度耦合点改由 HexSpoon 通过 Mixin 注入本仓库的 `PlayerBasedCastEnv`、`CastingEnvironment`、`MediaHelper`、`ClientMessageHandlers` 等类，本仓库不再反向依赖附属代码。

## 状态一览

| 项 | 状态 |
| --- | --- |
| Minecraft | 26.1.2（`fabric.loom.disableObfuscation=true`，源码名 = 官方名 = 线上名） |
| 加载器 | Fabric Loader ≥ 0.20.1；NeoForge ≥ 26.1.2.85 |
| Java | 25 |
| 构建 | `:Fabric:build`、`:Fabric:jar`、`:NeoForge:jar` 均通过，产出可安装 jar |
| 运行验证 | Fabric：已实机进入世界，施法、内联图案、剪接台、磁带界面均已验证；NeoForge：客户端已启动至主菜单，模组/资源/mixin 加载正常（指南书改由 Patchouli 渲染后，两端均需安装 Patchouli ≥ 26.1-94） |
| Forge（1.20.1） | **已移除**；当前只维护 Fabric 与 NeoForge 两个平台 |

`Common` 为共享源码，`Fabric/build.gradle` 与 `NeoForge/build.gradle` 分别把它并入各自的 `compileJava`，因此 `Common` 不是独立的编译产物。`settings.gradle` 当前纳入 `Common`、`Fabric`、`NeoForge` 三个模块。

## 特色改动（拆分前存档，实现已移入 hexspoon）

### 1. 剪接台（移植自 HexDebug）

新增方块与物品 `hexdebug:splicing_table`，代码位于 `gay.object.hexdebug` 包，资源命名空间为 `hexdebug`，但**不新增 mod id**，仍随主 jar 一起加载。

- **方块实体**：4 个槽位——列表槽、剪贴板槽、介质槽、法杖槽；列表/剪贴板只接受持有 iota 数据的物品，法杖槽只接受 `hexcasting:staves` 标签物品。
- **列表视图**：一次显示 9 个 iota，左右翻页按钮与滚轮/方向键/PageUp/PageDown/Home/End 均可移动视图。
- **选择**：点击 iota 选中单元格，点击格子之间的窄条选中「边缘」；支持 Shift 扩展选择、Ctrl+Shift 移动选择。
- **编辑动作**：左移/右移、删除、退格、复制、剪切、粘贴（`Ctrl+V` 普通粘贴、`Ctrl+Shift+V` 原样粘贴）、复制条目、撤销/重做，全部经服务端执行并回推数据。
- **迷你法杖网格**：把法杖放进法杖槽后，界面左侧出现 160×160 的绘咒网格。在网格内绘制完成的图案会写入当前选区，并把选区右移到图案之后；网格只提供绘制与音效，不施法、不消耗介质。
- **其他**：网格下方有清空按钮（仅清空客户端绘制的视觉内容，不改列表数据）；绘制过程中按 ESC 会取消当前图案而不是关闭界面；点击法杖槽区域不会误触绘制。

实现位置：

- [SplicingTableBlock.kt](Fabric/src/main/java/gay/object/hexdebug/blocks/SplicingTableBlock.kt)
- [SplicingTableBlockEntity.kt](Fabric/src/main/java/gay/object/hexdebug/blocks/splicing/SplicingTableBlockEntity.kt)
- [SplicingTableMenu.kt](Fabric/src/main/java/gay/object/hexdebug/gui/splicing/SplicingTableMenu.kt) / [SplicingTableScreen.kt](Fabric/src/main/java/gay/object/hexdebug/gui/splicing/SplicingTableScreen.kt)
- [splicing 数据模型](Fabric/src/main/java/gay/object/hexdebug/splicing/)
- [HexDebugMessages.kt](Fabric/src/main/java/gay/object/hexdebug/networking/HexDebugMessages.kt)

合成配方（对应上游）：

```
P C P        P = 磨制木板（hexcasting:edified_planks）
A F A        C = 充能紫水晶（hexcasting:charged_amethyst）
S G S        A = 紫水晶碎片      F = 焦点（hexcasting:focus）
             S = 板岩块          G = 金锭
```

配方、战利品表与配方解锁进度分别位于 `data/hexdebug/recipe/`、`data/hexdebug/loot_table/`、`data/hexdebug/advancement/`。

### 2. 指南书（Patchouli）

26.1 的 Patchouli 已发布（`26.1-94`，Fabric / NeoForge 均有构建），本分支的教程书回归上游做法：**由 Patchouli 渲染，内容直接使用上游 `thehexbook` 资源**，不再维护自带 GUI。

- 依赖：`patchouli` 为**必需**依赖（Fabric 见 `fabric.mod.json`，NeoForge 见 `neoforge.mods.toml`，要求 ≥ `26.1-94`）。
- 入口：`patchouli:guide_book`，带 `patchouli:book = hexcasting:thehexbook` 组件；配方为「书 + 紫水晶粉」无序合成（`data/hexcasting/recipe/patchi_book.json`），并保留首次 tick 的 advancement 奖励表。
- 书定义：`data/hexcasting/patchouli_books/thehexbook/book.json`；分类、条目与模板：`assets/hexcasting/patchouli_books/thehexbook/en_us/`。
- 自定义页型沿用上游的 Patchouli「模板」机制：`hexcasting:pattern`、`manual_pattern`、`manual_pattern_nosig`、`brainsweep`、`crafting_multi`，组件/处理器位于 `Common/src/main/java/at/petrak/hexcasting/interop/patchouli/`。
- 图案补全的说明文本由 [PatternDocs.kt](Common/src/main/java/at/petrak/hexcasting/client/gui/PatternDocs.kt) 直接读取同一份书 JSON 建索引；换成 Patchouli 界面后，补全里的输入/输出、描述与解锁过滤保持不变。

与上游 0.11.4 的书的对照结果：分类、模板与 `book.json` 完全一致；条目在上游基础上新增了本分支的新内容（领域、三相、更多 Iota 等），共享条目只新增了 `boolean_plane`、`fall_block` 两个图案页，并把 `numbers.json` 的 `patterns` 由单对象改为数组（Patchouli 的 `asListOrSingleton` 两种写法都兼容）。

### 3. 内联图案渲染

26.1 没有可用的 Inline 版本，本仓库自行实现了一个最小内核，让 HexCasting 的图案语法可以直接显示在 GUI 文本里（聊天栏、物品提示框、物品名等）。

支持的写法（与上游 Inline 的图案匹配器一致）：

```
{west aqw}          {east qqqqq}
[west aqw]          <west aqw>
{w aqw}             {north_east aqwqew}
```

- 匹配到的整段文本被折叠成一个图案字形，宽度按图案实际宽度推进，后续文字正常接排；
- 图案颜色取自文本颜色；
- 图案字形通过 `Font.getGlyphSource` 提供（同时覆盖渲染与量宽），因此排版/换行不会错位。

实现位置：

- [InlinePatternFont.java](Common/src/main/java/at/petrak/hexcasting/interop/inline/InlinePatternFont.java)
- [InlineTextProcessor.java](Common/src/main/java/at/petrak/hexcasting/interop/inline/InlineTextProcessor.java)
- [InlinePatternTextRenderable.java](Common/src/main/java/at/petrak/hexcasting/interop/inline/InlinePatternTextRenderable.java)
- [MixinFontInline.java](Common/src/main/java/at/petrak/hexcasting/mixin/client/MixinFontInline.java)、[MixinGuiTextRenderStateInline.java](Common/src/main/java/at/petrak/hexcasting/mixin/client/MixinGuiTextRenderStateInline.java)

### 4. 施法界面透明背景与网格间距

- 施法 GUI（`GuiSpellcasting`）会清空 `extractBackground`，只绘制图案与 UI 元素，背景保持透明，便于叠加在任意场景上。
- 新增客户端配置项「咒术网格间距」（`gridSpacing`），缩放施法界面中网格相邻两点的距离，取值范围 0.5–2.0，**默认 1.0**。可通过 ModMenu 或 `config/hexcasting/client.json` 调整。

### 5. 个人媒质池与拖延（移植自 HexOverpowered）

从 [YukkuriC/HexOverpowered](https://github.com/YukkuriC/HexOverpowered) 只移植了「个人媒质条」与「拖延」两部分，未引入心灵堆栈、Factor Cut 等内容。

**个人媒质池**

- 玩家新增 3 个可同步属性：`hexdebug:personal_media`、`hexdebug:personal_media_max`、`hexdebug:personal_media_regen`。
- 施法取介质时个人池**优先**被消耗（优先级 `Int.MAX_VALUE`），但不参与「造电池」。
- 每隔 `personalMediaRegenInterval` tick 自动回充 `personalMediaRegenStep`，默认 20 tick / 1 紫水晶碎片，上限默认 10 充能紫水晶（1,000,000 粉）。
- 默认需完成「启蒙」进度才会启用；可在服务端配置中关闭该限制。
- 血条上方显示粉紫色媒质条（带缓慢呼吸透明度），值为 0 或池未启用时隐藏。

相关配置（`config/hexcasting/server.json`）：`personalMediaPool`、`personalMediaMax`、`personalMediaRegenStep`、`personalMediaRegenInterval`、`personalMediaAfterEnlightened`。

**拖延图案**

| 图案 | 签名 / 起始方向 | 参数 | 说明 |
| --- | --- | --- | --- |
| `hexdebug:get_personal_media` | `qqaqqea` / east | 0 | 返回当前个人媒质 |
| `hexdebug:get_personal_media_max` | `qqaqqqd` / east | 0 | 返回个人媒质上限 |
| `hexdebug:mind_env/schedule` | `waawedaqqqqdeaqq` / south_west | 2（代码、延迟 tick） | 延迟执行代码；延迟 ≤0 时立刻执行 |
| `hexdebug:mind_env/running_code` | `wqaqwweeeeeqdeaqq` / south_west | 0 | 返回当前待执行代码，无则返回 Null |

- 同一施法者再次排程会取消旧任务；延迟执行使用静默施法环境，避免每 tick 刷屏。
- 保留上游的同 tick 递归保护（同一 tick 最多 10 次「无用」调用、100000 次普通调用）。
- 新增服务端配置：`enablesMindEnvActions`（默认开）、`bypassesSilencedEnvRestrictions`（默认关，开启后延迟法术使用原始环境并正常输出消息）。

实现位置：

- [HexDebugAttributes.java](Common/src/main/java/gay/object/hexdebug/media/HexDebugAttributes.java) / [PersonalManaHolder.kt](Common/src/main/java/gay/object/hexdebug/media/PersonalManaHolder.kt) / [PersonalMediaRegen.kt](Common/src/main/java/gay/object/hexdebug/media/PersonalMediaRegen.kt)
- [OpGetPersonalMedia.kt](Common/src/main/java/gay/object/hexdebug/actions/OpGetPersonalMedia.kt) / [OpScheduleCall.kt](Common/src/main/java/gay/object/hexdebug/actions/OpScheduleCall.kt) / [OpScheduledCode.kt](Common/src/main/java/gay/object/hexdebug/actions/OpScheduledCode.kt)
- [SilencedCastingEnv.kt](Common/src/main/java/gay/object/hexdebug/ext/SilencedCastingEnv.kt)
- [PersonalMediaHud.kt](Fabric/src/main/java/gay/object/hexdebug/client/PersonalMediaHud.kt)（贴图 `assets/hexdebug/textures/gui/media_bar.png`）
- [HexDebugActions.kt](Common/src/main/java/gay/object/hexdebug/actions/HexDebugActions.kt)：动作注册

> 延迟任务仅存在于内存中，服务器重启（`SERVER_STARTING`）会清空队列；玩家退出时未执行的任务也不会保留。

### 6. MoreIotas（移植自 FallingColors/MoreIotas）

上游 [MoreIotas](https://github.com/FallingColors/MoreIotas)（作者 Talia，MIT）是一套 iota 扩展库，本分支把它的全部玩法并入单 jar，并保持注册命名空间 `moreiotas:*` 以兼容旧存档。

- **6 种新 iota**：`moreiotas:string`、`moreiotas:matrix`、`moreiotas:iota_type`、`moreiotas:entity_type`、`moreiotas:item_type`、`moreiotas:stack`（物品组，用 26.1 数据组件序列化）。
- **45 个图案**：17 个字符串图案、12 个矩阵图案（含 4 个元素级运算符）、6 个类型/实体图案、4 个物品图案，另含 6 个算子改写的图案（`moreiotas:altadd` 等）。
- **三套算术**：`moreiotas:string`（10 个）、`moreiotas:matrix`（12 个，含矩阵指数）、`moreiotas:type`（3 个），注册 id 与上游一致。
- **聊天前缀**：`moreiotas:chat_prefix_holder` 组件 + 聊天事件处理；`Sifter's Gambit` 设置前缀后，带前缀的消息只对「耳语之精思」可见。
- **服务端配置**：`maxMatrixSize`（默认 144）、`maxStringLength`（默认 1728）、`setBlockStringCost` / `nameCost`（默认各 0.01 粉），随 hexcasting 的 Cloth 配置界面展示。
- **指南书条目**：字符串、矩阵、类型、物品、物品 Iota 共 5 个条目已并入内置指南书。

相关代码位于 `Common/src/main/java/ram/talia/moreiotas/`，Fabric 侧组件与事件在 `Fabric/src/main/java/ram/talia/moreiotas/fabric/`。

### 7. HexParse 文本咒术（`/hexParse`）

26.1 没有可用的 HexParseMod，本分支按它的命令格式自行实现了一套「文本 ↔ iota」的双向转换，方便把长法术写成文本保存、分享，再用命令写回物品。

- **导入**：`/hexParse "<代码>" [改名]` 把文本解析成 iota，写入主手可写容器（Focus、法术书等），可同时改物品名。
- **导出**：`/hexParse read` 读取手持容器并输出可点击复制的文本；`/hexParse read_signatures` 只输出 `<起始方向,角度串>` 形式的签名。
- **传播**：`/hexParse share` 向全服广播手持咒术文本。
- **剪贴板**：`/hexParse clipboard [改名]` 用剪贴板原文导入，`clipboard_angles [改名]` 只导入引号内的角度串；客户端与服务端往返走新增的 `MsgPullClipboardS2C` / `MsgPushClipboardC2S`。
- **语法要点**：顶层本身即列表；`(` `)` 是 Introspection/Retrospection，在运行期构造列表；裸数字是 `DoubleIota` **字面量**，要被 `eval` 执行必须写成 `num_<n>` 图案；`vec_x_y_z` 与 `mask_` 有专用写法；图案可用名称、别名或方向签名书写；实体、字符串、矩阵、类型 iota 均支持。`read` 输出的文本可再次 `/hexParse` 回写，嵌套列表、图案方向与掩码都会保留。

实现位置：

- [HexParseCommand.java](Common/src/main/java/at/petrak/hexcasting/common/lib/hexparse/HexParseCommand.java)：命令树、读写目标与聊天输出
- [IotaCode.kt](Common/src/main/java/at/petrak/hexcasting/common/lib/hexparse/IotaCode.kt)：分词、解析、反向输出、数字/掩码图案角度算法
- [MsgPullClipboardS2C.java](Common/src/main/java/at/petrak/hexcasting/common/msgs/MsgPullClipboardS2C.java) / [MsgPushClipboardC2S.java](Common/src/main/java/at/petrak/hexcasting/common/msgs/MsgPushClipboardC2S.java)：剪贴板往返

示例法术文档见 [hexparse/连锁挖掘.md](hexparse/连锁挖掘.md)：3×3 平面、3×3×3 立方、直线钻探，以及「同种矿物 + 自引用（quine）」的连锁挖掘。

### 8. 探知透镜组（`hexcasting:lens_assembly`）

- 新增物品 `hexcasting:lens_assembly`，手持右键打开网格间距调节界面（`GridSpacingScreen`）。
- 界面中央实时预览当前网格密度，滑块范围 0.5–2.0；关闭界面时把结果写回客户端配置 `gridSpacing`，与 ModMenu、`config/hexcasting/client.json` 完全等价。
- 该间距同时作用于施法界面与剪接台的迷你法杖网格。
- 附带自制贴图、配方（金锭 + 充能紫水晶 + 探知透镜）与指南书条目。

实现位置：

- [ItemScryingLensAssembly.java](Common/src/main/java/at/petrak/hexcasting/common/items/ItemScryingLensAssembly.java)
- [GridSpacingScreen.kt](Common/src/main/java/at/petrak/hexcasting/client/gui/GridSpacingScreen.kt)
- [HexConfig.java](Common/src/main/java/at/petrak/hexcasting/api/mod/HexConfig.java) 中的 `gridSpacing()`

### 9. 物品 iota 提示自适应换行

聚焦器、法术书、思想结、算盘等物品的物品提示里，列表 iota 不再挤成一条长行：

- 按 `font.width` 实测每个 iota（含逗号）的渲染像素宽度，超出预算才换行；图案 iota 也按真实字宽计入。
- 预算取 GUI 缩放宽度减去 32 像素边距，并扣掉首行 `Contains:` 前缀宽度；后续行四空格缩进。
- 收窄窗口或调大 GUI 缩放后，下一次悬停即按新宽度重排；单行 `display()`（法术书界面内等场景）行为不变。

实现位置：[IotaType.java](Common/src/main/java/at/petrak/hexcasting/api/casting/iota/IotaType.java) 的 `displayLines`、[ListIota.java](Common/src/main/java/at/petrak/hexcasting/api/casting/iota/ListIota.java)、[IotaHolderItem.java](Common/src/main/java/at/petrak/hexcasting/api/item/IotaHolderItem.java)。

### 10. 键盘施法、图案补全与别名（移植自 Hexcessible）

参考 [tizu69/Hexcessible](https://github.com/tizu69/Hexcessible) 的纯客户端无障碍层，在施法界面内实现了一套不改变原有鼠标绘制的键盘操作：

- **空闲悬停提示**：鼠标停在已绘制图案上 0.5 秒，显示 `<起始方向, 角度串>` 与该图案的本地化名称；数字之精思与簿记员之策略会显示计算出的具体值（如「数字之精思：4.00」「簿记员之策略：-v--v」）。
- **右键图案列表**：空闲时在绘图区右键，打开可滚动的全部已注册图案列表，直接输入即可搜索，`↑/↓` 选择、`Enter`/`Tab` 施放；列表只显示已解锁图案并标注锁定数量。
- **键盘绘制**：空闲时按 `q/w/e/a/d` 直接开始输入相对角度，`Backspace`/`s` 撤销，`Enter`/`Tab`/空格 施放，`H/J/K/L` 与方向键移动落点，`R`/`Shift+R` 或滚轮旋转；绘制中显示灰色幽灵图案与蓝色实际落点，并在每个可延伸方向标注下一个按键，空间不足时红字提示。
- **绘制中实时预览**：鼠标拖着画图案时，在落点旁实时显示「假如现在就松手会画出什么」——当前角度串与图案名称（数字之精思/簿记员之策略显示计算出的具体值）。
- **模糊补全**（`Ctrl+Space`）：按名称、别名与动作 id 做逐字符模糊匹配，`↑/↓` 或滚轮选择，`Enter`/`Tab` 直接进入键盘绘制，`Esc` 退出；空查询时鼠标移出 1.75 格半径自动收起。
- **JustEnoughCharacters 兼容**：安装 JEC 后，补全与右键图案列表可以直接用拼音搜索中文图案名（如 `shuzi`、`zhisi` 匹配「数字之精思」）；兼容层通过反射调用 JEC 的 `HexcessibleHooks.mergeScore`，未安装 JEC 时自动退回原有模糊匹配。
- **指南书说明**：补全列表会展示选中图案的输入/输出与指南书说明文本，`←/→` 在同一图案的多条实现说明之间切换；尚未解锁的图案不会出现在列表中，只显示「另有 N 个图案尚未解锁」。
- **别名**（`Ctrl+E`）：在悬停图案或补全列表上改名，`Enter`/`Tab` 保存、留空清除、`Esc` 取消；别名保存在 `config/hexcasting_aliases.json`，并立即用于悬停提示与模糊搜索。
- **客户端配置**：`config/hexcasting/client.json` 新增「图案补全条数」（`patternAutocompleteCount`，默认 5，取值 3–20）与「图案补全显示指南书说明」（`showPatternDocsInAutocomplete`，默认开），也可在 ModMenu 中调整。

实现位置：[GuiSpellcasting.kt](Common/src/main/java/at/petrak/hexcasting/client/gui/GuiSpellcasting.kt)（状态机与绘制）、[PatternKeyboard.kt](Common/src/main/java/at/petrak/hexcasting/client/gui/PatternKeyboard.kt)（键位/签名/模糊搜索）、[PatternDocs.kt](Common/src/main/java/at/petrak/hexcasting/client/gui/PatternDocs.kt)（指南书说明与解锁过滤）、[PatternAliases.kt](Common/src/main/java/at/petrak/hexcasting/client/gui/PatternAliases.kt)（别名持久化）。

文字输入走 26.1 的 `charTyped` 与 `preeditUpdated`：支持输入法直接输入中文，组字过程中提示框会显示「输入中：…」，非美式键盘布局也按实际字符接收；拼音搜索需要安装 JustEnoughCharacters。

### 11. 磁带与延迟施法（移植自 hexcassettes）

移植 [miyucomics/hexcassettes](https://github.com/miyucomics/hexcassettes)，把咒术延迟到未来某个 tick 再施放：

- **磁带物品**：`hexcassettes:cassette`，可食用；吃下后按 `ServerConfig.maxCassettes`（默认 6）获得对应数量的槽位，死亡时清空队列但保留槽位。配方为任意音乐唱片 + 4 个充能紫水晶。
- **八个图案**：入队列（带延迟与可选标签）、出队列、终止队列、线程之精思（槽位总数）、运作之精思（忙碌列表）、程序之馏化（查询）、先知之纯化（剩余延迟）、状态之精思（当前标签）。没有空闲磁带时入队列会招致「并行处理」事故并清空全部磁带。
- **状态与同步**：槽位与队列通过 Cardinal Components 玩家组件持久化，服务端每 tick 递减延迟；忙碌槽位变化时自动同步到客户端，登录时也会请求一次全量同步。
- **磁带界面**：按 `G`（`key.hexcassettes.ponder_cassette`）打开 32×16 的槽位总览，显示每个忙碌磁带的标签；左键点击忙碌磁带会将其移除并播放弹出音，点击空槽只播放失败音。
- **进度与指南书**：新增「异步咒术」「守护进程」两篇指南书条目，以及 `tape_worm`、`full_arsenal`、`quinio` 三项进度。
- **顺带修复**：26.1 移除了 `minecraft:music_discs` 标签，原版「造物」（`hexcasting:artifact`）配方一度退化为只接受苦力怕掉落唱片；现已与磁带配方共用 `hexcassettes:music_discs`（全部 21 张原版唱片）。

实现位置：[CassetteState.kt](Fabric/src/main/java/miyucomics/hexcassettes/data/CassetteState.kt)、[CassetteCastEnv.kt](Fabric/src/main/java/miyucomics/hexcassettes/CassetteCastEnv.kt)、[HexCassetteActions.kt](Fabric/src/main/java/miyucomics/hexcassettes/actions/HexCassetteActions.kt)、[CassetteScreen.kt](Fabric/src/main/java/miyucomics/hexcassettes/client/CassetteScreen.kt)、[HexCardinalComponents.java](Fabric/src/main/java/at/petrak/hexcasting/fabric/cc/HexCardinalComponents.java)。

### 12. HexCreating（Create 软依赖内容）

移植 [yggdyy/hexcreating](https://github.com/yggdyy/hexcreating) 的 Create 联动内容：排版板、紫水晶灯、液态媒质/灵魂、法术环输入/输出与增幅器、iota 网络方块、分析机、列车传送门方块，以及 10 个新图案和 4 个 Ponder 场景。

- **软依赖**：Fabric 的 `fabric.mod.json` 只声明 `recommends.create`，NeoForge 的 `neoforge.mods.toml` 把 `create` 声明为可选依赖；Create 缺席时零注册、零类加载。配方与指南书条目分别带 `fabric:all_mods_loaded` / `neoforge:mod_loaded` 条件，缺少 Create 时自动隐藏。
- **双平台实现**：Fabric 侧对接 Create-Fly（包名 `com.zurrtum.create`），NeoForge 侧对接 Create 6（`com.simibubi.create`）；两侧共用 `Common` 里的模型、贴图、语言与指南书资源，平台差异集中在流体能力、显示源注册与 Ponder 接线。
- **流体单位**：NeoForge Create 以 mB 计量（1000 mB = 1 桶）；Fabric Create-Fly 以液滴计量（81000 液滴 = 1 桶，81 液滴 = 1 mB）。因此 Fabric 配方中的流体量按 ×81 换算，领域咒核的流体罐也在液滴与 mB 之间做转换，保证「1 紫水晶粉 = 81 mB = 6561 液滴」在两端一致。
- **媒质立方组装线**：`hexcreating:media_cube` 的 `create:sequenced_assembly` 循环次数为 **100 次**（两端一致）。
- **Create 集成**：方块接入应力系统（法术环增幅器 4.0 SU、iota 网络终端 1.0 SU、分析机动力接口 8.0 SU）；新增 4 个显示源（Impetus 媒质、排版板图案、排版板 iota、石板图案），可接 Create 翻转显示器。
- **Ponder**：4 个「思维之匙」场景（咒法简介、Iota 基础、向量、栈），仅在安装 Create 时注册。
- **法术环输入/输出配方**（本轮补齐）：

  ```
  B T B        B = create:brass_sheet        黄铜板
  S A S        T = create:electron_tube      电子管
  B D B        S = hexcasting:slate          板岩
               A = hexcasting:charged_amethyst 充能紫水晶
               D = hexcasting:amethyst_dust   紫水晶粉
               → 法术环输入器
  ```

  ```
  B Q B        B = create:brass_sheet          黄铜板
  S A S        Q = create:polished_rose_quartz 抛光玫瑰石英
  B T B        S = hexcasting:slate            板岩
               A = hexcasting:charged_amethyst 充能紫水晶
               T = create:electron_tube        电子管
               → 法术环输出器
  ```

- **列车传送门**：当前只实现方块、结构与门位设置，暂不包含列车传送逻辑。
- **贴图**：为法术环输入/输出、媒质/灵魂流体等缺失资源补齐了自制贴图与模型，未重绘已有贴图。

实现位置：[HexCreatingCompat.java](Fabric/src/main/java/pub/pigeon/yggdyy/hexcreating/HexCreatingCompat.java)、[HexCreatingRegistration.java](Fabric/src/main/java/pub/pigeon/yggdyy/hexcreating/HexCreatingRegistration.java)、[HexCreatingPonder.java](Fabric/src/main/java/pub/pigeon/yggdyy/hexcreating/client/HexCreatingPonder.java)、[HexCreatingActions.kt](Fabric/src/main/java/pub/pigeon/yggdyy/hexcreating/cast/HexCreatingActions.kt)、[HexCreatingDisplaySources.java](Fabric/src/main/java/pub/pigeon/yggdyy/hexcreating/create/HexCreatingDisplaySources.java)。

### 13. NeoForge 平台移植

`NeoForge/` 与 `Fabric/` 平级，复用 `Common` 的 API、施法 VM、方块/物品/实体、客户端逻辑与资源，只补齐平台接线：

- **入口与注册**：[NeoForgeHexInitializer.kt](NeoForge/src/main/java/at/petrak/hexcasting/neoforge/NeoForgeHexInitializer.kt) 负责物品、方块、方块实体、图案、iota 类型、流体、创造模式页签与能力注册；客户端入口为 [NeoForgeClientSetup.kt](NeoForge/src/main/java/at/petrak/hexcasting/neoforge/client/NeoForgeClientSetup.kt)。
- **Kotlin 运行时**：使用**外部** Kotlin for Forge（≥ 6.5.0），不做 jar-in-jar；`neoforge.mods.toml` 将其声明为必需依赖，jar 内不再包含 `kotlin/` 类。
- **Create 联动**：对接 Create 6 / Create Adapted（包名 `com.simibubi.create`），可选依赖；该包中的 Ponder、Flywheel、Catnip 以 jarjar 形式由 Create 自身提供，编译期从 `libs/create-adapted-deps/` 引用。
- **mixin 配置**：`hexplat.mixins.json`（Common 共享）、`hexcreating.mixins.json`（Create 灌注/灵魂）、`hexcasting.neoforge.mixins.json`（Altiora 翅膀层、咒术粒子渲染顺序）。最后者不能命名为 `neoforge.mixins.json`，否则会与 NeoForge 内置配置同名冲突并在启动阶段报 `ModLoadingException`。
- **26.1 能力与事件**：流体方块通过 `ResourceHandler<FluidResource>` + `Capabilities.Fluid.BLOCK` 暴露给 Create 管道；物品模型属性、物品/方块 tint、鼠标滚轮、粒子等改用 NeoForge 公开事件，不再复制 Fabric 的客户端注入 mixin。
- **数据条件**：`data/hexcreating` 由 Fabric 资源转换而来，条件改为 `neoforge:conditions` / `neoforge:mod_loaded`，并适配 Create 6 的配方 schema（`ingredients` / `results`、流体 `amount` 为 mB）。

## 安装

### Fabric

1. 安装 Fabric Loader ≥ 0.20.1（对应 26.1.2）。
2. 把构建产物放入实例的 `mods/`：

   ```
   hexcasting-fabric-26.1.2-0.11.4.jar
   ```

3. 同时安装以下前置模组（缺失会直接报硬依赖错误）：

   | 模组 | 最低版本 | 说明 |
   | --- | --- | --- |
   | Fabric API | ≥ 0.155.3+26.1.2 | 26.1 起 mod id 为 `fabric-api`，旧 `fabric` 别名已不存在 |
   | Fabric Language Kotlin | ≥ 1.14.2+kotlin.2.4.21 | 运行时必需 |
   | Cardinal Components API | ≥ 8.0.1 | 需要 base / entity / item / block 等子模块 |
   | Cloth Config | ≥ 26.1.154 | 配置界面 |

   可选：ModMenu（提供配置入口）；Create-Fly（≥ 6.0.9-4，安装后启用 HexCreating 的排版板、法术环、Ponder 等全部联动内容，不安装则完全隐形）。

### NeoForge

1. 安装 NeoForge ≥ 26.1.2.85（对应 Minecraft 26.1.2）。
2. 把构建产物放入实例的 `mods/`：

   ```
   hexcasting-neoforge-26.1.2-0.11.4.jar
   ```

3. 同时安装以下前置模组：

   | 模组 | 最低版本 | 说明 |
   | --- | --- | --- |
   | Kotlin for Forge | ≥ 6.5.0 | **必需**；本 jar 不自带 Kotlin 运行时 |
   | Cloth Config | ≥ 26.1.154 | 配置界面 |

   可选：Create Adapted（26.1.2 移植版，安装后启用 HexCreating 全部联动内容；其 Ponder / Flywheel / Catnip 由 Create 自身以 jarjar 提供）。

> 仓库内以源码形式内嵌了 Inline、Trinkets、Paucal 等依赖的桩件，**不要**再单独安装这些同名模组，否则会出现同名类冲突。**Patchouli 不再内嵌**：它是必需依赖，必须安装真实的 Patchouli（≥ 26.1-94，Fabric / NeoForge 对应版本），否则本模组不会加载。剪接台已并入本 jar，也不需要单独安装 HexDebug。

## 构建

需要 JDK 25（`build.gradle` 中 `release = 25`、`jvmTarget = 25`）。

```bash
./gradlew :Fabric:build      # Fabric 完整构建，含 sources / javadoc jar
./gradlew :Fabric:jar        # Fabric 可安装 jar
./gradlew :NeoForge:jar      # NeoForge 可安装 jar
./gradlew :Fabric:clean      # 清理 Fabric 构建产物
```

产物：

```
Fabric/build/libs/hexcasting-fabric-26.1.2-0.11.4.jar
Fabric/build/libs/hexcasting-fabric-26.1.2-0.11.4-sources.jar
Fabric/build/libs/hexcasting-fabric-26.1.2-0.11.4-javadoc.jar
NeoForge/build/libs/hexcasting-neoforge-26.1.2-0.11.4.jar
```

NeoForge 默认使用本机实例中的 patched jar 进行离线编译，可用 `-PneoForgeLocalPatchedJar=...` 等属性覆盖（见 `gradle.properties`）；Create 集成默认读取实例 `mods/` 下的 Create Adapted jar，可用 `-PcreateNeoForgeJar=...` 覆盖，Kotlin for Forge 同理可用 `-PkotlinForForgeJar=...`。

开发期运行（需要图形环境）：

```bash
./gradlew :Fabric:runClient
./gradlew :Fabric:runServer
./gradlew :Fabric:runDatagen   # 输出到 Fabric/src/generated/resources
```

## 项目结构

```
Common/    平台无关代码：API、施法 VM、方块/物品/实体、数据生成、mixin、客户端 GUI
Fabric/    平台实现：入口、网络、CCA 组件、事件、interop、datagen 接线
NeoForge/  平台实现：入口、注册、网络、能力、事件、平台 mixin
           └─ at/petrak/hexcasting/neoforge/  入口、客户端初始化、mixin、xplat、存储
hexspoon/  独立附属模组 HexSpoon（自己的 Common/Fabric/NeoForge 三个子工程）
Forge/     旧 1.20.1 平台，已移除；当前仅维护 Fabric 与 NeoForge
doc/       原版文档源
```

## 26.1 移植要点

迁移过程中主要对齐了以下断裂点，方便后续继续维护：

- **网络**：`registerGlobalReceiver(Identifier, …)` 已移除，全部消息改走 `CustomPacketPayload` + `PayloadTypeRegistry.serverboundPlay()/clientboundPlay()`，由 `FabricPacketHandler` 统一注册 codec 与收发。
- **数据包目录**：26.1 起数据包目录改为单数（`recipe/`、`loot_table/`、`advancement/`），复数旧目录不会被加载。
- **属性**：所有属性查询/注入改用 `Holder<Attribute>`，`HexAttributes.holder(...)` 负责把裸 `Attribute` 桥接回注册表。
- **装备**：`Item.Properties.equipmentSlot(...)` 与 `ArmorMaterial` 旧体系被移除，改用 `equippable(EquipmentSlot)` 与 `net.minecraft.world.item.equipment.*`。
- **战利品**：`LootTableReference` → `NestedLootTable.lootTableReference`；`LootTable.functions` 由数组变为 `List`；服务端重载资源改用 `ReloadableServerResources.fullRegistries()`。
- **渲染**：`BakedModel`、`BlockRenderDispatcher`、`ItemColor`、`ItemProperties`、`LightTexture`、`PlayerRenderer` 等均已移除或改名，改为 render state + `SubmitNodeCollector` 管线（`AvatarRenderer`、`AltioraLayer` 等已重写）。GUI 元素必须提交 4 顶点一组的三角形并归一化绕序，否则会被固定 QUADS 索引缓冲与背面剔除吞掉。
- **GUI**：`Screen` 由 `render` 改为 `extractRenderState(GuiGraphicsExtractor, …)`；`GuiGraphicsExtractor` 提供 `fill`、`text`、`centeredText`、`blit`、`item`、`pose()` 等绘制入口。
- **输入**：`Screen` 的鼠标回调改为 `MouseButtonEvent` / `KeyEvent`，`GuiSpellcasting` 可嵌入其他界面（剪接台迷你网格即复用此能力）。
- **CCA v8**：item component 形式的附加数据被删除，物品附加数据改为直接构造 adapter；`CardinalComponent` 读写走 `ValueInput` / `ValueOutput`。
- **Datagen**：配方/战利品构建器 codec 化，`RecipeBuilder` 不再有 `getResult()`，`RecipeProvider.buildRecipes()` 的可见性也变了。
- **NeoForge 流体**：26.1 的能力类型为 `ResourceHandler<FluidResource>`（`Capabilities.Fluid.BLOCK`），Create 管道通过事务式 `insert` / `extract` 读写领域咒核。
- **NeoForge 客户端**：物品模型属性改用 `RegisterRangeSelectItemModelPropertyEvent` / `RegisterConditionalItemModelPropertyEvent`，物品/方块 tint 改用 `RegisterColorHandlersEvent.ItemTintSources` / `BlockTintSources`，粒子与鼠标滚轮也有公开事件；只有 Altiora 翅膀层与粒子渲染顺序仍需 mixin。
- **NeoForge 资源条件**：26.1 只加载单数数据目录，条件改用 `neoforge:conditions`（配方扁平结构，战利品表用 `neoforge:value` 包装）。

## 已知限制

- **剪接台**：仅移植到 P2 阶段——列表编辑与迷你法杖网格可用，但**还不能在剪接台直接施法**（P3 未实现），因此介质槽目前不参与任何逻辑，也不会消耗介质。未移植 Enlightened 剪接台、调试杖、Focus Holder 与调试器（DAP）等功能。
- **拖延**：延迟任务只存在于内存，不随存档持久化；服务器重启或重置时队列被清空，玩家离线时待执行任务也不会保留。
- **指南书**：由 Patchouli 渲染，已读进度、advancement 锁定、配方页与 `spotlight` 页均沿用 Patchouli 的行为；若某条配方在 26.1 移植中缺失（如 `amethyst_dust_packing`），对应页只显示文字不显示网格。
- **Patchouli**：26.1 已发布（`26.1-94`），为必需依赖；本仓库不再内嵌 Patchouli API 桩件。
- **Inline**：仅实现了图案内联，其余 Inline 功能（物品/实体/头像匹配、尺寸修饰、叠加渲染）未实现；世界空间文本（告示牌、名字标签等）会显示占位符。
- **Trinkets**：未移植，`dev/emi/trinkets` 为桩件，饰品渲染器是空实现（功能可用，视觉不显示）。
- **Pehkui**：Fabric 侧使用 [Pehkui Rebuilt](https://github.com/wuhenqiubai/Pehkui-Rebuilt)（mod id 仍为 `pehkui`，支持 26.1.2）；安装后自动启用缩放图案，未安装时不注册。
- **EMI / JEI**：保留编译期集成与插件入口；EMI 相关代码基于内嵌桩件，NeoForge 侧只接入了 JEI 的 common API。
- **渲染保真度**：26.1 渲染管线重写后，部分特效（画笔、光效、饰品/鞘翅覆盖层等）是按新管线近似实现的，与原版观感可能有差异。
- **MoreIotas**：移植 Common 玩法与 Fabric / NeoForge 平台侧，未引入上游的 Forge 端、Paucal/Inline/Fiber 软依赖、JBLAS 与 Mixin/AW；`moreiotas:stack` 已改为 26.1 数据组件序列化，书与笔/成书的页 iota holder 以 `CCItemIotaHolder.Static` 形式恢复。
- **验证程度**：Fabric 构建与基础实机流程已通过；NeoForge 已启动到主菜单并确认模组 / 资源 / mixin 加载正常，进入世界后的玩法回归与专用服务器测试仍待补做；启动阶段的问题请附日志。

## 玩法与文档

- 原版在线手册：https://hexcasting.hexxy.media/
- HexDebug 在线手册：https://hexdebug.hexxy.media/
- HexParse 法术示例：[hexparse/连锁挖掘.md](hexparse/连锁挖掘.md)
- 项目架构与源码导航：[hexparse/项目架构表.md](hexparse/项目架构表.md)
- 更新日志：见 [CHANGELOG.md](./CHANGELOG.md)
- 贡献指南：见 [CONTRIBUTING.md](./CONTRIBUTING.md)

## 致谢与许可

- 原项目：[FallingColors/HexMod](https://github.com/FallingColors/HexMod)，作者 petrak@（gamma-delta）
- 剪接台来源：[object-Object/HexDebug](https://github.com/object-Object/HexDebug)
- 个人媒质池与拖延来源：[YukkuriC/HexOverpowered](https://github.com/YukkuriC/HexOverpowered)（MIT）
- 字符串/矩阵/类型/物品 iota 与相关图案来源：[FallingColors/MoreIotas](https://github.com/FallingColors/MoreIotas)，作者 Talia（MIT）
- 本移植分支遵循原项目许可：[MIT](./LICENSE.txt)
