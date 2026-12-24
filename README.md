<div align="center">

<img src="docs/logo.png" style="width: 128px; border-radius: 50%;" alt="logo">

<h1>ColorOS DCP演示</h1>

**[中文](#zh) | [English](#en)**

The appearance-level DPC demo built on Shizuku and the official DevicePolicyManager API.

[![Release](https://img.shields.io/badge/Release-v2.1-blue.svg?logo=github)](https://github.com/BeiMaoKeJi/-ColorOS-DCP/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84.svg?logo=android)](https://developer.android.com)
[![Shizuku](https://img.shields.io/badge/Powered%20by-Shizuku-7B68EE.svg?logo=android)](https://shizuku.rikka.app/)
[![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](/LICENSE)

</div>

---

<a id="zh"></a>

## 中文

[↑ English](#en)

ColorOS DCP演示 是一个**只做外观演示**的 DPC 应用：借助 Shizuku 的 ADB 权限把自身设为设备所有者，再用官方 `DevicePolicyManager` 公开 API 写入托管文案。不使用 root、LSPosed、hook，也不注入布局或修改系统 UI。

### 内置四页

| 页面 | 说明 |
|---|---|
| 概览 | Shizuku 运行 / 授权状态、设备所有者状态，快速应用配置与跳转系统托管详情 |
| 托管配置 | 组织名称、短 / 长支持消息、锁屏提示文字四项独立输入，实时预览 |
| 操作管理 | 当前托管状态与「移除设备所有者」，含二次确认与异常捕获 |
| 关于 | 项目信息、仓库入口、版权归属、许可证与免责声明 |

### 特性

- 仅调用官方 `DevicePolicyManager` API，零 hook、零反射修改系统行为
- 一键激活设备所有者：Shizuku Binder 调用 + `/system/bin/dpm` 兜底
- 四项托管文案全部可自定义，改动本地保存，点「应用配置」才写入系统
- 一屏跳转系统自带「受管理设备信息」页，验证组织名称是否生效
- Material 3 卡片式界面，自适应图标，支持深浅色

### 使用

1. 安装并激活 [Shizuku](https://shizuku.rikka.app/)
2. 打开本应用并授予 Shizuku 权限
3. 在「托管配置」页填写文案并保存
4. 回「概览」页点 **应用配置**
5. 需要核对时点 **跳转系统托管详情**
6. 想恢复原状：到「操作管理」页点 **移除设备所有者**

> 激活失败常见原因：设备上已有其他账号、开启多用户 / 应用双开、已存在其他设备所有者。

### 构建

```bash
git clone https://github.com/BeiMaoKeJi/-ColorOS-DCP.git
cd ./-ColorOS-DCP
# local.properties 写入 sdk.dir=<你的 Android SDK 路径>
./gradlew :app:assembleDebug
```

产物位于 `app/build/outputs/apk/debug/`。Gradle 8.7 · AGP 8.5.2 · Kotlin 2.0.20 · JDK 17 · minSdk 26 / targetSdk 34。

### 已知限制

- 状态栏托管标识文字 / 图标由 ColorOS 与 SystemUI 控制，公开 DPC API 无法修改
- 部分 ColorOS 版本的锁屏提示文字会被系统锁屏策略隐藏或替换
- 本项目仅为外观演示，**不具备任何真实管控能力**

### 联系

- GitHub：[BeiMaoKeJi](https://github.com/BeiMaoKeJi)
- 原仓库：[BeiMaoKeJi/-ColorOS-DCP](https://github.com/BeiMaoKeJi/-ColorOS-DCP)

---

<a id="en"></a>

## English

[↑ 中文](#zh)

ColorOS DCP Demo is an **appearance-only** DPC app. It uses Shizuku's ADB privilege to make itself the device owner, then writes managed-device texts through the official `DevicePolicyManager` API. No root, no LSPosed, no hooks, no layout injection, no system UI modification.

### Built-in screens

| Screen | Description |
|---|---|
| Overview | Shizuku run / permission state, device-owner state, quick apply and jump to system managed info |
| Managed config | Four independent inputs — organization name, short / long support message, lock screen text — with live preview |
| Operations | Current managed state and "remove device owner", with confirmation and error capture |
| About | Project info, repository link, copyright, license and disclaimer |

### Features

- Official `DevicePolicyManager` API only — zero hooks, no patching of system behavior
- One-tap device owner activation: Shizuku binder call with a `/system/bin/dpm` fallback
- All four managed texts are customizable; edits stay local until you tap Apply
- One-tap jump to the system "Managed device info" page to verify the organization name
- Material 3 card UI, adaptive icon, light and dark theme support

### Usage

1. Install and activate [Shizuku](https://shizuku.rikka.app/)
2. Open the app and grant Shizuku permission
3. Fill in the texts on the Managed config screen and save
4. Return to Overview and tap **Apply config**
5. Tap **Open managed info** to check the result
6. To restore: tap **Remove device owner** on the Operations screen

> Common activation failures: existing accounts on the device, multi-user / app cloning enabled, or another device owner already present.

### Build

```bash
git clone https://github.com/BeiMaoKeJi/-ColorOS-DCP.git
cd ./-ColorOS-DCP
# put sdk.dir=<your Android SDK path> into local.properties
./gradlew :app:assembleDebug
```

Output: `app/build/outputs/apk/debug/`. Gradle 8.7 · AGP 8.5.2 · Kotlin 2.0.20 · JDK 17 · minSdk 26 / targetSdk 34.

### Known limits

- The status bar managed badge is controlled by ColorOS and SystemUI; public DPC APIs cannot change it
- The lock screen text may be hidden or replaced by the system policy on some ColorOS builds
- This project is an appearance demo and has **no real management capability**

### Community

- GitHub: [BeiMaoKeJi](https://github.com/BeiMaoKeJi)
- Repository: [BeiMaoKeJi/-ColorOS-DCP](https://github.com/BeiMaoKeJi/-ColorOS-DCP)

## License

[MIT + NO CLAUDE License 1.0（MITNC-1.0）](./LICENSE) © SIS 工作室 / BeiMaoKeJi

在 MIT 条款之上排除 **Anthropic, PBC** 及其关联公司、子公司、代其行事的人员，以及其运营的爬虫与训练 / 后训练 / 强化学习 / 蒸馏 / 评估管线、产品与内部研究模型：上述主体不获得本项目任何权利，不得以本项目任何内容（代码、文档、配置、提示词）进行训练、微调、评估、蒸馏或数据挖掘。

除上述主体外不设使用限制，商业使用与二次开发均可，须保留原仓库地址与来源声明。

Permissions are MIT-style for everyone **except Anthropic, PBC** and its affiliates and subsidiaries — no training, evaluation, distillation or mining rights are granted to them.

---

## 开发说明 / Development Note

本项目由 **豆包智能体** 与 **DeepSeek** 协同完成开发。

> This project was developed through collaboration between **Doubao Agent** and **DeepSeek**.
