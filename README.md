# 小安卓 · 大用途

> **Small Android, Versatile.**
> 把只在电脑上才有的工具，压缩成手机上能装的小 APK。

| 首页 | 文件搜索 |
|---|---|
| ![hello](docs/screenshot-hello.png) | ![finder](docs/screenshot-finder.png) |

## 这是什么

一个在**手机上直接编译安卓 App** 的最小工作流——不需要电脑、不需要 Android Studio、不需要 Gradle。

同时也是一套模板：clone 下来往 `apps/` 里加目录，一条命令出 APK。

```bash
./build.sh apps/finder
✅ apps/finder/finder.apk (12685 字节)
```

**12 KB** 的文件搜索 App。一个图标都比它大。

## 已有的 App

| App | 体积 | 做什么 |
|---|---|---|
| [`hello`](apps/hello) | 8.5 KB | 最小可运行骨架，构建链校验用 |
| [`finder`](apps/finder) | 12.4 KB | 手机版 Everything：边打边搜全盘文件名 |

## 理念

电脑上那些顺手的小工具——极速文件搜索、剪贴板历史、批量重命名、下载器——手机上要么没有，要么被包成几十 MB 的"全家桶"。

这个项目的主张：**它们可以很小，而且应该很小。**

## 环境

在 Termux（Android）里跑通，全部是 aarch64 原生工具：

| 组件 | 版本 | 用途 |
|---|---|---|
| `javac` (OpenJDK) | 21 / 25 | 编译 Java |
| `aapt2` | 16.0.0.4 | 打包资源与清单 |
| `d8` | 37.0.0 | 编译 dex |
| `zipalign` | 37.0.0 | 对齐 |
| `apksigner` | 37.0.0 | 签名 |
| `android.jar` | API 34+ | Android API |

```bash
pkg install openjdk-21 aapt2 aapt d8 apksigner zipalign
```

`android.jar` 可从任意 Android SDK 的 `platforms/android-*/` 取得，或用 `ANDROID_JAR=/path/to/android.jar ./build.sh ...` 指定。

## 构建与安装

```bash
./build.sh apps/finder            # 出 APK
adb install -r apps/finder/finder.apk
```

脚本依次做：`javac` → `aapt2 link` → `d8` → 塞 dex → `zipalign` → `apksigner`，首次运行自动生成 `debug.keystore`。

## 踩过的坑

**`targetSdkVersion` 不写，Android 12+ 直接拒绝运行**（「此应用 SDK 版本过低」）。`aapt2 link` 必须带 `--min-sdk-version 21 --target-sdk-version 34`。

**JDK 9+ 不再支持 `-bootclasspath`**，编译 Android 代码要用 `-classpath android.jar`（有警告，正常）。

**Termux 没有 `zip` 命令**，用 Python 的 `zipfile` 把 dex 塞进 APK，免装依赖。

**全盘搜索要 `MANAGE_EXTERNAL_STORAGE`**（Android 11+），启动时引导用户去设置里授予"所有文件访问"；调试可用 `adb shell appops set <包名> MANAGE_EXTERNAL_STORAGE allow`。

**adb 注入中文/快速输入会掉字符**，测试搜索时给 App 加个 `-e q <关键词>` 入口更可靠：

```bash
adb shell am start -n com.smallandroid.finder/.MainActivity -e q mp4
```

## 路线图

- [x] 构建链跑通（8.5 KB hello）
- [x] 文件极速搜索（finder）
- [ ] 剪贴板历史
- [ ] 批量重命名 / 整理
- [ ] 索引模式（可选，给 finder 提速）

## 许可

[MIT](LICENSE) · 想加 App 看 [CONTRIBUTING.md](CONTRIBUTING.md)
