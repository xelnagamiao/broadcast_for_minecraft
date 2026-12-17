# broadcast_for_minecraft 开发文档

[简体中文](README.md) | [English](README.en.md) | [日本語](README.ja.md)

## 项目简介

Broadcast for Minecraft 是一款基于 Fabric 的 Minecraft 实时转播模组，提供可拼接的转播屏幕、壁挂式摄像机和立式摄像机。屏幕可显示摄像机采集的场景，也可直接转播麻将桌、棋盘和演示挂盘的对局画面。

- [Salasasa 官网下载页](https://salasasa.cn/minecraft-download)
- Salasasa for Minecraft 玩家 QQ 群：1136412504

## 项目功能

### 1. 屏幕拼接

同一平面内相邻且朝向一致的转播方块会自动拼接为一块屏幕，共同显示完整画面。屏幕在绑定转播源前显示待机画面。

![拼接屏幕的待机画面](docs/features/01-screen.jpg)

### 2. 转播源管理

转播源列表显示当前世界已加载区块中的设备及其坐标，支持按麻将、将棋、围棋／五子棋、中国象棋、国际象棋、立式摄像机和壁挂式摄像机筛选。各屏幕可独立绑定或切换转播源。

![转播源分类、设备坐标与拍照设置](docs/features/02-source.jpg)

### 3. 对局转播

屏幕可直接绑定麻将桌、棋桌或演示挂盘。绑定棋桌后，屏幕以俯视视角实时显示棋盘布局及着法变化。比赛棋桌与演示挂盘可分别转播，用于同步展示对局和讲解。

![国际象棋对局转播](docs/features/03-game.jpg)

### 4. 摄像机视角

支持壁挂式和立式两种摄像机。水平角、俯仰角和视场角均可独立调整。「对准我当前方向」可将镜头朝向同步至当前玩家的视线方向。

![立式摄像机与壁挂式摄像机](docs/features/04-camera.jpg)

### 5. 定时拍照

已绑定转播源的屏幕支持 5、10、15、20 和 30 秒倒计时拍照。倒计时在屏幕上显示，结束时截取转播画面。照片以 PNG 格式保存至发起拍照的客户端实例目录，文件路径为 `screenshots/broadcast-*.png`。

![屏幕上的拍照倒计时](docs/features/05-countdown.jpg)

![从转播画面保存的国际象棋棋局截图](docs/features/06-photo.jpg)

## 安装与部署教程

- **运行环境**：Minecraft Java 版 `1.21.1`、Java `21`、Fabric Loader `0.19.5` 及以上。
- **Fabric API**：从 `0.0.2.1` 起，通用 JAR 已内嵌 Fabric API `0.116.18+1.21.1`，无需额外安装。
- **单独安装**：将 `broadcast_for_minecraft_0.0.2.1.jar` 放入实例的 `mods/` 目录。多人联机时，客户端与服务端均需安装。
- **整合包安装**：在支持 Modrinth 整合包的启动器中导入 `boardgames-and-broadcast-0.0.2.1.mrpack`，其中包含棋类和转播两个模组，两者均已内嵌 Fabric API。转播麻将桌需另行安装 Salasasa for Minecraft。

### 基本操作

创造模式下，转播方块和摄像机位于「我的世界转播」物品栏。右键摄像机打开视角设置，右键转播屏幕打开转播源列表。选择设备后，屏幕显示对应画面。

### 合成配方

![转播方块、壁挂式摄像机和立式摄像机的工作台配方](docs/features/07-recipes.jpg)

- **转播方块**：工作台正中放红石粉，四角各放一个铁锭，剩余四格放玻璃。
- **壁挂式摄像机**：正中放红石粉，左边放玻璃，上、下、右各放一个铁锭。
- **立式摄像机**：在同一列从上到下依次放入壁挂式摄像机、铁栏杆和石台阶。

### 转播源的加载条件

屏幕与转播源须位于同一维度，且转播源所在区块须处于加载状态。区块加载后可通过「刷新列表」重新获取设备信息。「清理绑定」可解除当前关联，使屏幕恢复待机状态。

## 项目说明

### 1. 模组依赖与转播源

屏幕拼接、摄像机转播和定时拍照均可独立使用。牌桌、棋桌及演示挂盘由以下模组提供。

- **Salasasa for Minecraft** 提供麻将桌。
- **Boardgames for Minecraft** 提供围棋、五子棋、中国象棋、国际象棋、将棋及演示挂盘。

### 2. 相关项目

- [open_mahjong_unity](https://github.com/xelnagamiao/open_mahjong_unity) · Salasasa 开源麻将平台
- [Salasasa for Minecraft](https://github.com/xelnagamiao/salasasa_for_minecraft) · 麻将模组的安装说明与功能展示
- [Salasasa 网页端](https://salasasa.cn) ｜ [Discord](https://discord.gg/RqvxDDgdFH)

## 来源与许可说明

本模组在 `fabric.mod.json` 中声明采用 MIT 许可证。文中图片来自 Salasasa 项目的 Minecraft 实机画面。

*最后更新：2026 年 12 月 13 日 · dev ver 0.0.2.1*
