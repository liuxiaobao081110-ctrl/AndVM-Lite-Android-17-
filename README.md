# 堆叠后台 StackedRecents

给 GSI / 虚拟机（AndVM Lite 这类）用的最近任务堆叠化模块。

**注意：这不是 Magisk 模块，是 LSPosed 模块。** 原因见下文。

## 为什么不是 Magisk 模块

Magisk 只能在启动早期改系统属性、挂载覆盖文件。而 GSI 上的最近任务界面由 **Launcher3 QuickStep 的 `com.android.quickstep.views.RecentsView`** 渲染（不是 SystemUI），堆叠布局是它的代码逻辑，`build.prop` 和资源 overlay 都配不出来。

验证方法：

```sh
adb shell dumpsys activity activities | grep -i recents
# 输出 isHomeRecentsComponent=true  →  确认是桌面在画
```

## 原理

在 `RecentsView.dispatchDraw(Canvas)` 之前，遍历它的子 View，对 `TaskView` 施加：

- `setScaleX/Y` 递减（每张 -4.5%，下限 0.78）
- `setTranslationY` 依次上抬（每张 26dp）
- `setTranslationZ` 递减，形成压叠层级

不动 `translationX`，所以 PagedView 的左右翻页照常工作。

## 编译

本地：Android Studio 直接打开本目录，Build → Build APK。

手机端不方便编译的话，推到 GitHub 仓库，`.github/workflows/build.yml` 会自动出包，在 Actions 页面的 Artifacts 里下载 `StackedRecents-apk`。

## 安装

1. 装 APK
2. LSPosed → 模块 → 勾选「堆叠后台」
3. 作用域勾 `com.android.launcher3`（默认已声明）
4. 强行停止桌面或重启

## 调参

`MainHook.java` 顶部四个常量：

| 常量 | 默认 | 作用 |
|---|---|---|
| `SCALE_STEP` | 0.045 | 每张缩小比例 |
| `MIN_SCALE` | 0.78 | 最小缩放 |
| `LIFT_DP` | 26 | 每张上移 dp |
| `MAX_STACK` | 8 | 最多堆叠张数 |

## 已知风险

- 类名依赖 `com.android.quickstep.views.RecentsView`。Android 17 GSI 若改了包路径，日志会打印「未找到」，需要按实际类名改 `RECENTS_CLASS`。
- 每帧施加变换会和桌面自己的转场动画抢属性，全屏↔概览切换时可能出现轻微抖动。
- 只改视觉，不改变卡片间距、圆角、背景。
- 出问题在 LSPosed 里关掉模块即可，不动任何系统文件，重启即恢复。