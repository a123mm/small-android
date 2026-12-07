# 怎么参与

这个项目的门槛很低：**一个 App 就是一个目录**。

## 加一个新 App

```bash
mkdir -p apps/myapp/src/com/example/myapp
# 写 apps/myapp/AndroidManifest.xml
# 写 apps/myapp/src/.../MainActivity.java
./build.sh apps/myapp
adb install -r apps/myapp/myapp.apk
```

构建脚本会自己处理 javac / aapt2 / d8 / 对齐 / 签名。

## 几条硬规矩

1. **体积优先**：能用几 KB 解决就别引依赖。现在没有 Gradle、没有 AndroidX、没有第三方库，就是这个原因。
2. **不建索引、不常驻**：像 finder 那样现搜现出，省内存也省电。
3. **targetSdk 必须给**：构建脚本已经统一传 `--target-sdk-version 34`，别改掉。
4. **签名文件不入库**：`debug.keystore` 自动生成，`.gitignore` 已排除。
5. **提交前跑一次** `./build.sh apps/<你的 App>`，确认能出 APK。

## 想加什么

看 README 的路线图，或者直接开 issue 说"我想要 PC 上的 XX 工具"。
