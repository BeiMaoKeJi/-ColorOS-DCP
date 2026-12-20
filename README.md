<div align="center">
  <img src="docs/images/banner.png" alt="ColorOS DCP演示" width="100%">
</div>

<div align="center">

**ColorOS DCP演示 · `com.beimao.dcp`**

基于 Shizuku（ADB 权限）与官方 `DevicePolicyManager` 公开 API 的设备托管**外观演示**应用，适配一加 11 / ColorOS。

`Kotlin` · `Material 3` · `minSdk 26` · `targetSdk 34` · 无 root · 无 LSPosed · 无 hook · 无悬浮窗

</div>

> ⚠️ **免责声明**：本项目仅用于玩机学习与界面外观演示，**不具备任何实际监管、监控或设备管控能力**，仅限在**自用设备**上使用。请勿用于他人设备或任何非法用途，后果由使用者自行承担。

---

## 这是什么

一个能把自己注册成 **设备所有者（Device Owner）** 的 DPC 小工具，用来演示 Android 企业托管在 ColorOS 上到底能改哪些东西：

| 目标效果 | 实现方式 |
| --- | --- |
| 企业托管安全弹窗带上组织信息 | `setOrganizationName()` |
| 锁屏底部显示支持消息 | `setDeviceOwnerLockScreenInfo()` |
| 受限设置弹窗 / 应用详情显示支持信息 | `setShortSupportMessage()` / `setLongSupportMessage()` |
| 系统「受管理设备信息」页面 | 官方 `android.settings.ENTERPRISE_PRIVACY_SETTINGS` 入口 |

**不做**：注入布局、修改 SystemUI、hook 系统进程、申请多余权限。

## 页面结构（Material 3）

- **概览** — Shizuku 运行 / 授权状态卡片、设备所有者状态卡片；快速操作：应用配置、跳转系统托管详情。
- **托管配置** — 组织名称、短支持消息、长支持消息、锁屏提示文字四项独立输入 + 实时预览；改动只保存在本机，点「应用配置」才写入系统。
- **操作管理** — 展示当前托管状态，提供「移除设备所有者」（含二次确认与异常捕获）。
- **关于** — 项目信息、GitHub 仓库入口、开发者署名、许可证与免责声明。

## 工作原理

1. Shizuku 授权后，应用 `bindUserService` 绑定一个运行在 **shell（uid 2000）** 的 `DpcShellService`。
2. 该进程内反射取得 `device_policy` 系统服务的 Binder（`IDevicePolicyManager$Stub.asInterface`），依次调用 `setActiveAdmin` 与 `setDeviceOwner`，效果等价于 `adb shell dpm set-device-owner`。
3. Android 16 起 `setActiveAdmin` 增加 `String provisioningContext` 参数，代码做了 3 参 / 4 参动态匹配；Binder 路径失败时，在同一 shell 进程内兜底执行 `/system/bin/dpm set-device-owner <component>`。
4. 成为设备所有者后，才用公开的 `DevicePolicyManager` API 写入四项托管文案。

## 使用步骤

1. 安装并激活 [Shizuku](https://shizuku.rikka.app/)（无线调试或 ADB 启动）。
2. 打开本应用，授予 Shizuku 权限。
3. 在「托管配置」页填写文案并保存。
4. 回「概览」页点 **应用配置**。
5. 需要确认效果时点 **跳转系统托管详情**（设置 → 安全与隐私 → 更多安全与隐私设置 → 受管理设备信息）。
6. 想恢复原状：到「操作管理」页点 **移除设备所有者**。

> 激活失败的常见原因：设备上已存在其他账号、开启了多用户 / 应用双开、已有其他设备所有者。请先清理后再试。

## 构建

```bash
git clone https://github.com/BeiMaoKeJi/-ColorOS-DCP.git
cd ColorOS-DCP
# local.properties 写入 sdk.dir=<你的 Android SDK 路径>
./gradlew :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

- Gradle 8.7 · AGP 8.5.2 · Kotlin 2.0.20 · JDK 17
- 依赖：`androidx.core:core-ktx`、`androidx.appcompat:appcompat`、`com.google.android.material`（M3）、`dev.rikka.shizuku:api` / `:provider`（13.1.5）
- 合并后权限只有两项：`moe.shizuku.manager.permission.API_V23` 与自用的 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`

## 目录

```
ColorOS-DCP/
├── app/src/main/
│   ├── java/com/beimao/dcp/
│   │   ├── MainActivity.kt          # 单 Activity + 底部导航
│   │   ├── OverviewFragment.kt      # 概览页
│   │   ├── ConfigFragment.kt        # 托管配置页
│   │   ├── OperationsFragment.kt    # 操作管理页
│   │   ├── AboutFragment.kt         # 关于页
│   │   ├── DpcController.kt         # DPM 调用与文案写入
│   │   ├── DpcShellService.kt       # 运行在 shell 的 Binder 服务
│   │   ├── DpcAdminReceiver.kt      # 设备管理员接收器
│   │   └── ManagedInfoCenter.kt     # 托管信息重同步与页面跳转
│   ├── aidl/com/beimao/dcp/IDpcShellService.aidl
│   └── res/                          # M3 布局、导航、图标
├── docs/images/                      # 仓库展示图与图标
├── LICENSE
└── README.md
```

## 已知限制

- 系统状态栏的托管标识文字 / 图标由 ColorOS 与 SystemUI 控制，**公开 DPC API 无法修改**。
- 部分 ColorOS 版本的锁屏提示文字会被系统锁屏策略隐藏或替换。
- 本项目只调用官方 API，不同系统版本的字段展示位置可能略有差异。

## 许可证

本项目采用自定义的 **[ColorOS-DCP 自定义许可协议 v1.0（中英双语）](LICENSE)**，核心条款：

- ✅ 允许个人学习、研究、自用修改，允许免费转载
- ✅ 转载 / 分支 / 二次分发须完整保留**原仓库地址**、**版权归属 BeiMaoKeJi**、**组织地址**与**来源声明**
- ❌ **禁止任何商业化**
- ❌ **禁止倒卖、转卖、售卖、付费下载、代装代配置收费及任何变相收费**
- ❌ 商用须事先取得版权持有人书面许可

版权归属：**BeiMaoKeJi** · 组织地址：<https://github.com/BeiMaoKeJi> · 原仓库：<https://github.com/BeiMaoKeJi/-ColorOS-DCP>
