# DaysMatter · 倒数日（Material You 改编版）

基于 [devallever/DayMatter](https://github.com/devallever/DayMatter) 改编的倒数日应用。
原项目（`DayMatterUI` 仓库名不存在，实为 `DayMatter`）依赖仓库外的本地模块、仓库外签名与已关闭的 jcenter/bintray，无法独立构建。
本版本在保留核心业务的前提下，用现代 Android 技术栈**完全重写**，可独立构建发行。

## 主要改动

### UI → Material Design 3
- 全局 `Theme.Material3.DayNight`，完整的 M3 配色令牌（primary/secondary/tertiary/surface 等），支持**浅色 / 深色 / 跟随系统**三种主题。
- `MaterialToolbar` + `BottomNavigationView`（4 个 Tab）+ `FloatingActionButton` 的标准 M3 框架。
- `MaterialCardView` 列表卡片、`Chip` 分类标签、`TextInputLayout` 表单、`MaterialSwitch`、`MaterialAutoCompleteTextView` 下拉、`MaterialAlertDialogBuilder`、`MaterialDatePicker`、带 M3 涟漪的 `MaterialButton`。
- 自适应启动图标（adaptive icon），靛蓝主色。

### 丝滑按钮动画
- `pressSpring()`：按压缩小、抬起弹性回弹（Overshoot 插值器）。
- `bounceOnClick()`：点击脉冲反馈，用于所有按钮与列表操作。
- `slideInUp()`：列表项 / 空状态交错淡入上浮。
- `animateNumber()`：剩余天数滚动计数动画。
- FAB 旋转 45° + 缩放的展开反馈；底部导航弹性入场；保存页淡出转场；页面切换动画。

### 代码优化
- Java / RxJava / EventBus / ButterKnife / LitePal / 广告 / 友盟 → **Kotlin + Coroutines + Flow + ViewBinding + Room + ViewModel**。
- MVVM 架构：`Repository` 统一数据层，`MainViewModel` 共享状态，`StateFlow`/`Flow` 驱动 UI。
- `ListAdapter` + `DiffUtil` 高效列表更新；重复的周/月/年事件天数计算封装为纯函数。
- 移除所有外部私有模块依赖，minSdk 21 / targetSdk 34，R8 混淆 + 资源压缩。

## 功能
- 倒数日：新增 / 编辑 / 删除（列表左右滑动删除，Snackbar 可撤销）/ 置顶 / 分类 / 备注 / 重复（每周、每月、每年），天数状态色区分（未到 / 今天 / 已过）。
- **桌面小组件**：长按桌面添加「倒数日」小组件，快速查看最近的倒数日与剩余天数；点条目打开 App，右上角可手动刷新（系统每 30 分钟自动刷新）。
- **到点提醒**：为每个事件开启提醒，支持「当天 / 提前 1/2/3/5/7/10/14/30 天」与自定义提醒时间（时:分）。
  基于 `WorkManager` 持久化调度（进程被杀、设备重启后仍有效），重复事件触发后自动排下一个周期。
  Android 13+ 运行时申请通知权限；含开机广播校正排程 + 独立通知渠道（Importance.High、振动）。
- **自定义铃声 / 振动**：每个提醒可单独开关振动、从系统铃声选择器挑选铃声（默认用系统通知音）。
  通知渠道按「铃声 + 振动」组合生成稳定 ID，避免 Android 8+ 渠道声音不可改的限制。
- **提醒管理**：设置 →「查看 / 管理已排程提醒」，集中查看所有开启提醒的事件及其下次触发时间，
  顶部可按分类 Chip 筛选，点击可编辑、一键关闭单个提醒，或「重新同步全部提醒」按当前数据重排。
- 分类管理：新增 / 重命名 / 删除（默认分类受保护，有关联事件的分类不可删除）。
- 日期计算器：两个日期间隔，可选包含结束日。
- 设置：主题切换（浅色/深色/跟随系统）、提醒说明、关于页面。

## 发行版
正式版 APK 在 [GitHub Releases](releases) 下载，已签名（含 R8 混淆与资源压缩），可直接安装。
签名证书指纹 SHA256：`CB:18:2A:F8:5D:1C:05:94:6F:45:93:C7:BD:15:4B:FC:8E:49:0B:08:4D:94:6E:8E:7C:1C:3B:D7:3E:47:23:13`。

> 仓库不含签名私钥，构建产物目录也不入库。如需自行构建**带签名**的 release，请在本地 `local.properties` 配置（该文件已被 gitignore）：
> ```properties
> release.keystore.file=app/your-key.jks
> release.keystore.password=你的库密码
> release.keystore.alias=你的别名
> release.keystore.keyPassword=你的密钥密码
> ```
> 未配置时 `assembleRelease` 仍能构建，只是 APK 未签名。签名证书与上面指纹一致即可覆盖安装官方版。

## 从源码构建

环境：JDK 21 + Android SDK 34/36 + Gradle 8.7（wrapper）。

> 注意：AGP 在 Windows 下对非 ASCII 路径支持不佳。若项目位于中文路径，请先将源码复制到纯英文路径（如 `C:/daymatter`）再构建，
> 再把 `app/build/outputs/apk/release/` 下的 APK 拷回。

```bash
# 设置 WINDOWS-ROOT 信任库以适配存在 TLS 拦截的网络（不动系统代理）
export JAVA_HOME="<JDK21 路径>"
export JAVA_TOOL_OPTIONS="-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT"

# 发行版（已签名、混淆、压缩）
./gradlew assembleRelease

# 调试版
./gradlew assembleDebug
```

产物位于 `app/build/outputs/apk/release/`。

## 技术栈
Kotlin 1.9.24 · AGP 8.5.2 · Gradle 8.7 · Material Components 1.12 · Room 2.6.1（含 v1→v2→v3 迁移） · WorkManager 2.9.1 · Coroutines 1.8.1 · ViewBinding · KSP · Core Library Desugaring 2.0.4 · JDK 21 · compileSdk 34 / minSdk 21

## 技术栈与构建备注
- 本机网络存在 TLS 拦截：Java 自带证书库不受信任，需通过 `JAVA_TOOL_OPTIONS=-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT`
  让 JVM 复用 Windows 证书库（curl 走 Windows 证书库可正常访问，curl 需 `--ssl-no-revoke`）。未改动系统代理。
- 项目位于中文路径，AGP 路径检查会失败；`gradle.properties` 已加入 `android.overridePathCheck=true`，且实际构建在纯 ASCII 路径下进行。
