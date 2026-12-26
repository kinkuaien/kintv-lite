<p align="center"><img src="app/src/main/res/drawable-nodpi/kintv_banner.png" width="300" alt="kintv lite"></p>

# kintv lite

面向 Android 7.0 及以上电视的轻量桌面。打开电视，用遥控器就能回到最近看的应用、切到 HDMI 或继续读本地 PDF。适合想保留原厂桌面、又希望简化日常操作的家庭。

**[下载 v0.5.4 预览版 APK](https://github.com/kinkuaien/kintv-lite/releases/tag/v0.5.4)** · [更新记录](CHANGELOG.md) · [测试与设置](docs/M1-预览版说明.md) · [第三方声明](THIRD_PARTY.md)

## 实机截图

以下画面来自运行 kintv lite v0.5.4 的索尼 BRAVIA 电视。点击图片可查看原图。

| 主页 · 最近使用的应用 | 应用列表 · 展开网格 |
| :---: | :---: |
| [![主页与最近使用的应用](docs/screenshots/home.png)](docs/screenshots/home.png) | [![应用列表与全部应用入口](docs/screenshots/apps.png)](docs/screenshots/apps.png) |
| **信号源 · HDMI 与视频输入** | **设置 · 壁纸、遥控器与插件** |
| [![信号源选择面板](docs/screenshots/inputs.png)](docs/screenshots/inputs.png) | [![桌面设置侧栏](docs/screenshots/settings.png)](docs/screenshots/settings.png) |

## 用遥控器操作

| 在哪里 | 按键 | 效果 |
| --- | --- | --- |
| 首页 | 左右、确定 | 选择并打开应用。最近从桌面启动的应用排在前面 |
| 首页 | 下 | 展开应用网格，末尾的「全部应用」还能找到隐藏的系统工具 |
| 首页 | 上、确定 | 打开右上角设置，可管理常用应用、壁纸和插件 |
| 首页 | 连按两次上 | 查看电视提供的信号源，按下回到设置图标 |
| PDF 阅读器 | 确定 | 切换双页、适宽、放大和整页。左右翻页，上下滚动 |
| 首页 | 长按返回 3 秒 | 确认退出桌面模式 |

## 安装和恢复

1. 下载发布页中的 APK，用 U 盘或电视文件管理器安装。当前提供调试签名的预览包，仅建议在自己的测试设备上使用。
2. 先作为普通应用打开，检查遥控器、应用列表和信号源。无需停用原厂桌面。若电视隐藏了图标，可通过已授权的 ADB 启动。
3. 想让主菜单键直接回到这里，可在电视支持时选择默认桌面。若系统仍优先打开原厂桌面，再按需开启主页键兼容模式和直达功能。不同固件对主页键、开机启动和 HDMI 切换的支持不同。
4. 恢复时先退出桌面模式，在系统无障碍设置中关闭「极简主页」，如有必要将默认桌面改回原厂桌面，再卸载。

```sh
adb shell am start -n com.kinkuaien.kintv.lite.preview/.HomeActivity
```

### 导入 PDF

预览版支持用已授权的电脑导入。把下方的 book.pdf 换成本地文件，导入后重新打开阅读器。卸载会删除应用私有目录中的文件，请保留原件。

```sh
adb shell run-as com.kinkuaien.kintv.lite.preview mkdir -p no_backup/books
adb exec-in run-as com.kinkuaien.kintv.lite.preview sh -c "'cat > no_backup/books/book.pdf'" < book.pdf
```

## 权限与资源占用

- 主页键兼容模式需要用户授权无障碍服务。直达模式请求按键过滤，只处理 HOME，其余按键放行。服务不读取窗口内容。
- Clash 插件用于联动独立安装的 Clash Meta 客户端。客户端、节点、订阅和视频服务账号均需自行准备。系统 VPN 状态仅表示连接状态。
- 主页短时保留图标和壁纸，内存紧张时提前释放。可用省资源模式减少视觉效果。后台进程回收受 Android 版本和厂商限制。

## 从源码构建

准备 JDK 21、Android SDK Platform 36 和 Build Tools 36.0.0，设置 ANDROID_HOME。项目附带 Gradle Wrapper，在 macOS 或 Linux 上运行以下命令。

```sh
./gradlew assembleDebug
# 输出 app/build/outputs/apk/debug/app-debug.apk
ANDROID_SERIAL=emulator-5554 ./scripts/check-core.sh
```

最后一行需要正在运行的 Android 模拟器。性能测试脚本见 [scripts](scripts)。自行构建的签名可能与发布包不同，建议使用独立测试设备。

本仓库从 v0.5.4 的源码快照开始，早期设计见[项目策划](kintv%20lite%20项目策划.md)。第三方组件沿用各自许可，项目原创部分尚未指定开源许可证。
