# AreaTitle

在玩家第一次进入 **新群系 / 新维度 / 自定义 3D 区域** 时，于屏幕前方弹出终末地风格的大字标题卡：群系只显示素色标题且静音，维度/区域显示完整卡片并播放发现音效。初次进入世界只弹一次当前维度（通常是“主世界”），不会同时叠群系/区域标题。

- Minecraft **1.20.1**
- Forge **47.3.0**
- Java **17**
- 客户端与服务端都需要安装

## 玩法

### 1. 框出 3D 区域

用新增物品 **区域魔杖（Region Wand）**：

1. 普通右键一个方块 → 设置角点 1（会显示亮黄色半透明面 + 线框）；
2. 普通右键另一个方块 → 设置角点 2，并自动打开区域编辑器；
3. 在编辑器里填写名称、是否每次进入都显示、完整特效/素色卡、音效开关与音效 ID，点“保存”。

- 水平范围 X/Z 默认上限 **64×64**，可在 `areatitle-common.toml` 的 `maxRegionSize` 调整（1–1024）；
- 右键空气 → 打开“我的区域”管理器：可编辑、改名、删除，也能查看别人进入时看到的重复/样式/音效设置；
- 潜行 + 右键方块 = 清空旧选区并重新设置起点。

区域是一个包含 **X / Y / Z** 三个轴的轴对齐长方体（AABB），进入范围时触发标题卡。
区域按世界（存档）持久化，服务器重启后仍然存在。

> 区域标题会覆盖同一位置的群系提示：玩家进入任意自定义区域时，只显示区域标题，即使该群系尚未发现；区域内的群系仍会被记录为已发现，离开区域后不会补弹。`/areatitle` 仍可命令行查看、删除、重命名、传送。

### 2. 标题卡

- **普通群系**：只显示一行居中的白色主标题（Noto Sans Hans Black），无小字、无副标题、无分隔线、无装饰代码条，仅保留很轻的主标题阴影以保证可读性，也不播放音效；
- **新维度 / 新区域**：完整标题卡，含顶部小字 `新维度 / 新区域`、主标题、英文副标题、分隔线与 Endfield 装饰代码条；
- 主标题：与 [EndfieldTextGenerator](https://github.com/RXLX-CHINA/EndfieldTextGenerator) 相同的 **Noto Sans Hans Black** 白色粗体，无描边；
- 最下方：用 **EndfieldByButan**（终末地/萨卡兹几何字母）渲染的装饰代码行；
- 中文标题会完整显示，拉丁标题可选切换为 Endfield 几何字体（客户端配置 `endfieldMainFont`）。

### 3. 音效

新维度播放一次自定义 `areatitle:discovery`（采样自你提供的视频后半段较大声的段落）；普通群系不播放音效。

- 每个区域可配置 **多个音效**，每条音效有独立的“进入区域后延时”（0–`maxSoundDelaySeconds` 秒），默认 30 秒上限，可在 `config/areatitle-common.toml` 修改；
- 区域编辑器里“音效列表”可增删音效、逐条选音效并设置延时；新建区域默认一条 `areatitle:discovery`，延时 0；
- 单条音效仍可单独开关；区域音效会按延时在进入后依次/同时播放，标题卡本身不等待音效；
- 区域放的是完整特效还是素色大字、是否每次进入都显示，也都在区域编辑器里配置。

- 服务端 / 单机世界：`config/areatitle-common.toml` 里 `playSound = false` 可全局关闭；
- 每个客户端：`config/areatitle-client.toml` 里 `muteSound = true` 可只让自己静音；
- `soundVolume` 控制音量。

## 命令

| 命令 | 说明 |
| --- | --- |
| `/areatitle` | 帮助 |
| `/areatitle list` | 列出当前维度中的区域 |
| `/areatitle remove <序号>` | 删除自己的区域（管理员可删任意区域） |
| `/areatitle rename <序号> <名称>` | 重命名自己的区域 |
| `/areatitle tp <序号>` | 传送到区域中心 |
| `/areatitle preview <dimension\|biome\|zone>` | 预览标题卡（需要 OP） |

## 配置

`config/areatitle-common.toml`：

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `playSound` | `true` | 是否播放发现音效（只有维度/区域卡有音效，群系永远静音） |
| `soundVolume` | `0.8` | 音效音量 |
| `announceBiomes` | `true` | 首次进入群系时显示 |
| `announceDimensions` | `true` | 首次进入维度时显示 |
| `announceZones` | `true` | 进入自定义区域时显示 |
| `repeatZoneTitles` | `false` | 全局兜底：区域未单独设置时是否每次进入都显示 |
| `maxRegionSize` | `64` | 区域水平 X/Z 每轴最大格数（64 表示 64×64 足迹，1–1024） |
| `maxSoundDelaySeconds` | `30` | 每个区域音效允许的最大延时秒数（1–300） |
| `maxCustomImageSize`（client） | `128` | 自定义标题 PNG 的最大边长（16–1024） |
| `titleCooldownTicks` | `60` | 同一玩家两张标题卡的最小间隔 |

`config/areatitle-client.toml`：

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `titleScale` | `1.0` | 标题卡整体缩放 |
| `titleYOffset` | `0` | 垂直偏移（GUI 像素） |
| `titleDurationTicks` | `100` | 完全显示时长 |
| `fadeOutTicks` | `16` | 淡出时长（无淡入） |
| `endfieldMainFont` | `false` | 纯拉丁标题使用 Endfield 几何字体 |
| `showCodeLine` | `true` | 显示底部装饰代码行 |
| `showShadow` | `true` | 显示主标题软阴影 |
| `showZoneBounds` | `true` | 显示当前所在区域 / 选区线框 |
| `muteSound` | `false` | 仅本客户端静音 |

## 区域编辑与音效库

区域魔杖右键第一个方块记录起点，右键第二个方块记录终点并打开编辑器；右键空气打开“我的区域”管理器，可跨维度编辑、改名或删除。

编辑器中的选项：

- **重复**：每次进入都显示 / 仅首次显示。
- **样式**：完整标题卡 / 素色大字。
- **音效**：开 / 关。
- **音效列表**：可配置多条音效，每条有独立的进入延时（0–30 秒，服务端可在 `maxSoundDelaySeconds` 放宽到 300）。
- **音效库**：用搜索框按 ID 过滤，客户端会把注册表和所有 `sounds.json` 合并成列表；支持其他模组注册的 OGG。选中的音效会立即试听。
- **回退**：如果选中的音效在当前客户端无法解析（资源包缺失、模组不同、ID 拼错），客户端自动回退到 `areatitle:discovery`。
- **短时重复**：打开后每次进入区域都允许触发音效；关闭时按“反复间隔（秒）”抑制短时间内反复进出边界造成的重复播放。

普通群系只显示素色大字且静音；维度和玩家创建的区域显示完整卡片。区域标题会覆盖群系标题：位于区域内时，群系会被标记为已发现，不会和区域卡同时出现。

界面使用 Minecraft 原版背景、原版按钮和有边框输入框，不再使用自绘卡片/红底标签；布局编辑器也改为原版控件。

只有主手或副手持有区域魔杖时，才会绘制已创建区域的线框；空手或手持其他物品时不显示任何区域框。

## 构建

```sh
# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

产物：`build/libs/areatitle-1.0.5.jar`，放入 `mods/`。

### 无 ForgeGradle 环境时的手工构建

ForgeGradle 的 AccessTransformer 依赖可写的 zipfs；某些受限环境（例如文件系统把所有路径报告为只读）会让 `gradlew build` 卡在 `_mapped_official_` 步骤。此时可直接用 JDK 17 与 ASM：

```sh
# 1. 编译（official 名称）
javac -encoding UTF-8 -proc:none -d build/classes -cp "@deps.txt" @sources.txt

# 2. official -> SRG 重映射（ReobfMod 的源码与映射表见开发用 _probe/ 目录）
java -cp "reobf;asm-9.7.jar;asm-commons-9.7.jar" ReobfMod reobf_map.tsv build/classes build/classes-srg

# 3. 复制资源并打包
jar --create --file build/libs/areatitle-1.0.5.jar -C build/dists .
```

`deps.txt` / `sources.txt` 可用 `gradle dependencies` 或 ForgeGradle 缓存生成；正常网络环境下仍推荐直接 `gradlew build`。

开发环境：

```sh
gradlew.bat runClient
gradlew.bat runServer
```

## 字体与许可

- 模组代码：**GPL-3.0-only**，见 `LICENSE`。
- `NotoSansHans-Black.otf`：Google Noto Sans CJK，SIL Open Font License 1.1，见 `THIRD_PARTY_NOTICES.md`。
- `EndfieldByButan.ttf`：来自 [lhclbt/Endfield_Font](https://github.com/lhclbt/Endfield_Font)，经 [EndfieldTextGenerator](https://github.com/RXLX-CHINA/EndfieldTextGenerator) 使用；为终末地风格的粉丝自制显示字体，见 `THIRD_PARTY_NOTICES.md`。
- 布局比例与视觉语言参考 EndfieldTextGenerator（GPL-3.0），Java 渲染实现为本项目原创。

## 目录

```
src/main/java/com/areatitle/
  Areatitle.java            模组入口
  Config.java               COMMON / CLIENT 配置
  registry/ModRegistry.java 物品、菜单、创造标签
  item/RegionWandItem.java  区域魔杖
  zone/                     Zone、ZoneData（SavedData）
  menu/ZoneNameMenu.java    命名菜单
  network/                  SimpleChannel 与 4 个包
  server/                   发现检测、标题调度、区域管理、事件
  command/ZoneCommand.java  /areatitle
  client/                   AWT 渲染、HUD、线框、命名界面
src/main/resources/assets/areatitle/
  font/title_cjk.otf        Noto Sans Hans Black
  font/title_display.ttf    EndfieldByButan
  lang/                     zh_cn / en_us
  textures/item/region_wand.png
```
