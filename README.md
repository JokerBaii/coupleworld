# 小世界

“小世界”是一个遵循双方知情授权、按需状态快照与主动互动原则的情侣 Android App。本仓库当前完成首个可运行 UI 增量：Compose 设计系统、欢迎/配对/权限流程、五个主 Tab、趋势、消息、日记和本地演示状态。

## 本地运行

要求：JDK 17、Android SDK Platform 37、Build Tools 36.0.0。

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
./gradlew assembleDebug
```

Debug APK：`app/build/outputs/apk/debug/app-debug.apk`。

## 验证

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew validateDebugScreenshotTest
./gradlew compileDebugAndroidTestKotlin
```

截图基线位于 `app/src/screenshotTestDebug/reference/`。视觉验收必须同时覆盖 393×698dp
原稿参考画布，以及 Pixel 9 Pro XL 的 448×997dp 正常字体和 1.3 倍字体画布。长屏页面必须
完整铺满；禁止把按宽度生成的固定高度画布停在屏幕上方并用纯色填补余量。

Hero 场景的设计来源、像素锁定规则、素材分层、点击动效和扩展边界见
[`docs/05_Hero场景分层与交互动效规范.md`](docs/05_Hero场景分层与交互动效规范.md)。
原始设计截图与当前实现的三联像素审计使用 `scripts/design_audit.sh` 生成；原始截图是视觉真源，golden 只是回归门禁。

像素模板可以重复构建，并使用独立门禁检查动态遮罩外的固定像素：

```bash
./scripts/build_pixel_templates.sh
./scripts/verify_pixel_templates.sh
```

`docs/assets/doc03/media/image2.png`–`image10.png` 始终是视觉真源。功能文字、数值、二维码、位置、图表、筛选、开关和导航由 Compose 覆盖；清洁素材只能进入明确的动态遮罩区域。

## 当前边界

当前使用 `DemoStateStore` 提供确定性本地数据。Supabase、真实账号、跨设备配对、Room、厂商 Push 与后台同步将在后续增量中接入。
