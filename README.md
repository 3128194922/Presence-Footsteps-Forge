# Presence Footsteps [Forge]

![License](https://img.shields.io/github/license/Sollace/Presence-Footsteps)
![](https://img.shields.io/badge/api-forge-orange.svg)

An overly complicated footstep sound enhancement mod for Minecraft, ported to Forge.

Originally authored by Hurricaaane, now updated past Minecraft 1.15.2 by Sollace.

本仓库是 **Minecraft 1.20.1 Forge** 分支，并在上游基础上增加了与
**Superior Combat Sounds** 的装甲移动音效兼容。

## 版本与依赖

| 项目 | 版本 |
|------|------|
| Minecraft | 1.20.1 |
| Forge | 47.4.28（编译基线，运行要求 `[47.2.19,)`） |
| Java | 17 |
| 当前版本 | `1.20.1-1.9.1-beta.2` |
| 安装侧 | 客户端 |

## 本分支改动

### Superior Combat Sounds 装甲移动音效兼容

**现象**

同时启用 Presence Footsteps 与 Superior Combat Sounds 时，PF 的脚步声正常，
但穿甲行走没有装甲移动音效；单独关闭 PF 后，装甲音效恢复。

**原因**

Superior Combat Sounds 的装甲移动音效依赖本机玩家原版脚步产生的
`PlayLevelSoundEvent.AtEntity`。PF 生成脚步后会把 `Entity.nextStep` 设为
`MAX_VALUE` 抑制原版脚步，因此该事件不再发生，装甲音效也就没有触发入口。

**修复**

- PF 生成本地玩家脚步时，优先反射调用 Superior 的
  `SoundEventHandlers#playArmorMovementAccents(LocalPlayer)`。
- 按 `level.getGameTime()` 每 tick 去重，避免同一 tick 左右脚重复播放。
- 仅当 `superior_sounds` 已加载、且实体是本机玩家时执行。
- Superior 内部入口不可用时，自动回退到补发
  `ForgeEventFactory.onPlaySoundAtEntity(...)`，不影响其他监听脚步事件的模组。

Superior Combat Sounds 未公开源码，本兼容层按 `0.1.x` 反编译结果对接；
若后续版本改名或移除该内部方法，会走 Forge 事件回退。

**验证状态**

- 游戏内实测：穿甲行走时，PF 脚步声与 Superior 装甲移动音效可以同时触发。
- `TestClient` 启动通过，`MSoundSystem` mixin 正常应用，无 `MixinApplyError`。
- 相关代码：`src/main/java/eu/ha3/presencefootsteps/compat/SuperiorCombatSoundsCompat.java`。
- 调用点：`src/main/java/eu/ha3/presencefootsteps/sound/generator/TerrestrialStepSoundGenerator.java`。

### 相关配置

- PF 音量与开关：`config/presencefootsteps/userconfig.json`
- Superior 装甲音效开关与音量：`config/superior_sounds-client.toml`
  - `enableArmorMovementSounds`
  - `armorMovementVolumePercent`（默认 100，基础音量较低时可调到 200 试听）

## 构建

需要 Java 17：

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
.\gradlew.bat build
```

产物位于：

```text
build/libs/PresenceFootsteps-<version>.jar
```

本分支在整合包内按自制/魔改 mod 规则部署为：

```text
2PresenceFootsteps-1.20.1-1.9.1-beta.2.jar
```

## 安装

1. 安装 Minecraft 1.20.1 + Forge 47.4.28 或更高版本。
2. 将构建出的 jar 放入客户端 `mods` 目录。
3. 启动客户端；默认配置即可工作。

## 目录结构

```text
src/main/java/eu/ha3/presencefootsteps/
  compat/          第三方模组兼容
  events/          Forge 事件入口
  mixins/          客户端 Mixin
  sound/           脚步生成、声学与声音播放
  world/           方块/实体映射与求解
src/main/resources/
  assets/          音效、配置与语言文件
  META-INF/        mods.toml
```

## 许可证

本项目沿用上游 **MIT License**。原始作者与维护者信息见 `LICENSE` 与
`META-INF/mods.toml`。
