# 05 · Hero 场景分层与交互动效规范

版本：V1.0 交互实现基线  
更新：2026-08-11

本文约束“小世界”全部 Hero 插画的视觉还原、素材拆分、点击动效、代码边界和验收方式。

# 1. 设计事实来源

实现时按以下顺序裁决冲突：

1. `docs/03_UI_UX设计规范.md` 中的页面截图、页面结构和显式尺寸规则。其中 `docs/assets/doc03/media/image2.png`–`image10.png` 是静止视觉真源，不是可自由发挥的风格参考。
2. `docs/01_项目总体方案.md`、`docs/02_技术架构与实现方案.md`、`docs/04_产品需求与开发验收要求.md` 的文字约束。
3. Android 平台限制、无障碍要求和真实系统栏行为。
4. 本文列出的工程补充动效。

设计稿未定义的物体、文案、状态和业务行为不得凭空添加。工程补充动效不得改变静止帧、页面信息层级或业务含义。不确定的设计必须回到截图或显式文档取证；两者都没有答案时，保持现状并记录待确认项，不使用生成式推测填空。

功能文字、日期、地点、头像、数字、轨迹、二维码、图表、筛选、按钮和开关不得烘焙进位图，必须由 Compose 和 `UiState` 渲染。

# 2. 像素锁定原则

Hero 使用 `Pixel-locked reference + local interactive overlays`：

- 静止状态显示经过设计稿叠图验收的 Reference Layer。
- Environment、Sprite 和 Effect 图层默认透明，不改变 golden screenshot。
- 禁止点击时在整张 Reference 和另一张拆分背景之间交叉淡入；两张素材即使构图近似，也会产生先缩小/跳位后运动的视觉缺陷。
- 当前交互使用同一 Reference 上的局部光影、水波和书页 overlay；只有在获得与 Reference 同源、完全对齐的 clean plate 和 sprite 后，才允许物体大位移。
- 动画结束后的像素必须回到点击前状态，不允许累计位移、随机比例或永久循环。
- 修改 Hero 代码后先执行 `validateDebugScreenshotTest`；未经人工核对不得直接更新基线掩盖差异。

当前 30 张 golden screenshot（10 页面 × 原稿参考比例、Pixel 9 Pro XL、Pixel 9 Pro XL/1.3× 字体）是静止帧回归门禁。

Golden 不是设计真源，不得用“测试通过”代替“对齐原始截图”。修改 golden 前必须先生成原稿对照报告，证明差异在收敛。

## 2.1 截图映射

| 原始截图 | 页面 | 对应预览 |
|---|---|---|
| `image2.png` | 欢迎 | `WelcomePreview` |
| `image3.png` | 配对 | `PairingPreview` |
| `image4.png` | 授权 | `PermissionsPreview` |
| `image5.png` | 首页 | `HomePreview` |
| `image6.png` | 足迹 | `FootprintPreview` |
| `image7.png` | 地图 | `MapPreview` |
| `image8.png` | 趋势 | `TrendsPreview` |
| `image9.png` | 消息 | `NotificationsPreview` |
| `image10.png` | 设置 | `SettingsPreview` |

日记页没有原始截图，只能使用文档中“手账/月亮”、8dp 网格和已确认的公共组件；不得宣称该页已做原稿级像素对齐。

## 2.1.1 动态页面像素模板

像素相同不等于把整张设计稿当 UI。每个页面必须拆为：

1. **保留区**：来自设计截图的固定背景、插画、卡片材质和装饰像素；未经遮罩的像素必须逐像素保留，生成式工具不得重画这些区域。
2. **动态清理区**：只清除标题、文案、头像、数值、状态、地点、时间、图表、筛选、开关、按钮图标和底栏项目；清理后的空位由 Compose 覆盖。
3. **原生覆盖层**：所有可变内容读取不可变 `UiState`，坐标按 941×1672 原稿测量并归一化；不得在 Composable 内复制一份写死的业务状态。
4. **交互层**：命中区域和短暂效果独立于 Reference Layer；按压、动画、刷新或文字变化不得修改父布局尺寸，也不得整体缩放场景。

有静止视觉真源的 9 页（欢迎、配对、授权、首页、足迹、地图、趋势、消息、设置）均使用 `screen_<page>_content_pixel_template.png`。模板不含 iOS 系统栏；首页、足迹、地图、趋势、消息和设置均排除截图底栏，统一使用原生导航。顶部由 Android 状态栏占位，底栏的 50dp 可见内容加实际系统导航 inset 组成总高度。

全部视口使用 941px 横轴与页面内容高度纵轴的二维归一化映射，使 Reference、原生覆盖层和交互命中层始终使用同一变换。此前只对长屏切换二维映射会使较短的可用视口溢出到底栏，现已移除该分支。页面边界和每个动态控件均裁剪到其明确范围；文字使用独立行高和边界内自适应字号，禁止依赖 Material 默认行高撑开小控件。禁止切割、平铺或补色扩图，也禁止只按宽度计算固定画布高度后留下纯色空白。

`scripts/build_pixel_templates.sh` 可重复构建全部模板；`scripts/verify_pixel_templates.sh` 验证遮罩外固定像素。任何页面模板合入前必须满足未遮罩可见像素变更数小于 1 个 ImageMagick 量化子像素（即实际整数像素为 0）。

动态区域源坐标记录在 `scripts/pixel_mask_regions.json`。`scripts/repair_pixel_plates.py` 仅在这些区域内确定性地清除文字/控件，保留原稿插画、照片、手机、卡片与装饰；头像按原稿拆成独立原生 Image 图层，不在背景与覆盖层重复绘制。重建该清理步骤需要 Python 的 `numpy` 与 `opencv-python-headless`；通常只需运行已有模板构建和像素门禁脚本。

页面层实现分为 `PixelWelcomeScreen`、`PixelPairingScreen`、`PixelPermissionsScreen`、`PixelHomeScreen`、`PixelFootprintScreen`、`PixelMapScreen` 和 `PixelSecondaryScreens`。这些组件只声明 941px 原稿坐标和 `UiState` 映射；模板构建、交互动效、业务状态分别位于脚本、`core/ui`、`DemoStateStore`，禁止相互持有可变实现细节。

## 2.2 唯一允许差异

1. Android 真实状态栏和导航栏，不复制原稿中的 iOS 系统栏。
2. Android 系统 Sans Serif 替代概念稿中无法授权或畸形的字体，但文字外接矩形、基线和对齐关系必须保持。
3. 文案、日期、地点、头像、数字、轨迹、二维码和图表由 Compose/`UiState` 动态渲染。
4. 按钮、开关、筛选、输入和权限入口是真实原生控件，但其静止外形仍必须对齐截图。
5. 文档显式要求修正的假二维码、畸形文字或失真结构。

除上述五项外，任何差异都按缺陷处理。

## 2.3 可复现视觉审计

运行 `scripts/design_audit.sh` 后生成：

- `app/build/reports/design-audit/source-app-diff.png`：原稿、当前 golden 和原始像素差分的三联图。
- `app/build/reports/design-audit/metrics.tsv`：逐页 raw RMSE，只用于观察收敛趋势。

Raw RMSE 包含上述允许差异，因此不单独作为通过阈值；人工叠图必须同时核对外接矩形、基线、视觉重心、颜色、圆角和裁切。
如果 `validateDebugScreenshotTest` 已生成 rendered candidate，脚本优先审计 candidate，而不是旧 golden；这样可以在不覆盖基线的情况下验证改动是否真正向原稿收敛。

# 3. 图层模型

每个 Hero 由以下图层按顺序合成：

| 图层 | 职责 | 示例 |
|---|---|---|
| Reference Layer | 静止像素基准 | `hero_home.webp` |
| Environment Layer | 物体移动后补全背景 | `scene_lake.webp`、`scene_garden.webp` |
| Sprite Layer | 可复用独立物体；只有与 Reference 同源对齐时才可见 | `sprite_cottage.webp`、`sprite_camper.webp` |
| Native Effect Layer | 适合代码绘制的短暂效果 | 水波、地图轨迹、心形连线、书页、闪光 |
| Interaction Layer | 点击、焦点、语义与动画控制 | `clickable`、`Animatable`、content description |

共享素材位于 `app/src/main/res/drawable-nodpi/`：

- 背景：`scene_lake`、`scene_garden`、`scene_welcome`、`scene_diary`。
- 精灵：`sprite_treehouse`、`sprite_cottage`、`sprite_camper`、`sprite_balloon`、`sprite_swing`、`sprite_diary_book`、`sprite_mailbox`、`sprite_envelope`、`sprite_camera`、`sprite_picnic`。
- 地图保持独立折叠地图背景；双方地点、轨迹和标记属于原生动态层。

透明精灵必须包含真实 Alpha，不接受棋盘格或黑底伪透明；素材中不得含文字、标签、动态头像或业务数据。

# 4. 组件边界

核心实现位于 `core/ui/InteractiveScenes.kt`。

- `LayeredHeroScene`：只负责持续渲染 Reference、裁剪和统一场景生命周期，不在点击时切换整图。
- `SceneBounds`：使用 0–1 归一化坐标描述物体位置，避免设备尺寸耦合。
- `TapSprite`：只负责单个精灵、点击语义和有限动画。
- `WaterRippleLayer`、`HeartConnection`、`FlippingBook`：各自封装一种原生效果。
- `WelcomeSceneHero` 等页面场景函数：只声明素材组合、位置和动作类型。
- 页面 Composable：只放置 Hero，不了解 sprite 的动画进度。
- ViewModel/Repository：不得依赖动画类；短暂视觉进度不进入业务 `UiState`。

因此更换某个物体的动画只影响该交互覆盖层；更换业务数据不影响场景渲染实现。非同源 sprite 只作素材储备，不得在点击后替换 Reference 中的物体。

# 5. 页面交互清单

以下均为“实现层补充”，不是对原设计稿业务需求的推断：

| 页面 | 可点击元素 | 一次性反馈 |
|---|---|---|
| 欢迎 | 水面 | 点击位置涟漪；秋千待同源 clean plate 验证后启用 |
| 配对 | 两座小屋、信箱、热气球、连接心形 | 局部光影、弹性火花、心形点亮 |
| 权限 | 打开的日记本 | 翻一页；页内地图装饰为原生图形 |
| 首页 | 水面 | 点击位置涟漪；树屋与热气球待同源 clean plate 验证后启用 |
| 足迹 | 相机 | 一次快门闪光；小屋、露营车、野餐待同源 clean plate 验证后启用 |
| 地图 | 地图功能区 | 虚线轨迹沿折叠地图播放一次 |
| 日记 | 日记本 | 翻页并切换无文字页内装饰 |
| 设置 | 两座小屋、连接心形 | 小屋局部光影、连接线点亮 |
| 趋势 | 露营车、热气球 | 局部光影和弹性火花 |
| 消息 | 信封、信箱、铃铛 | 局部光影和铃铛声波 |

# 6. 动效参数

- 所有 Hero 动效必须由点击或无障碍 click action 触发，不在页面进入时自动播放。
- 普通物体使用 press-driven 反馈：按下后 72–80 ms 内跟手，按住时保持响应，松手后使用低阻尼弹簧回落；不使用“点一下完整播放固定 540 ms 脚本”。
- 只有翻页、拍照、水波这类产生明确结果的动作允许在 onClick 后播放一次性序列。
- 翻页：230 ms + spring；地图：600 ms；水波：760 ms。
- 禁止场景整图切入/恢复动画。
- 不使用永久粒子、循环漂浮、视频背景或持续 3D 渲染。
- 连续点击由 `Animatable` 中断并从当前状态安全重启；翻页期间防止重复触发。
- 使用 Compose 动画 API，使系统动画时长缩放设置能够参与动画执行。
- 禁止用整块缩放、透明光圈或随机粒子假装物体在运动。不能从原稿无损拆分且没有同源素材的物体，宁可暂时保持静态并记录待拆分项，也不得用非同源精灵替换。

# 7. 手势、无障碍与测试

- 普通物体优先使用 `Modifier.clickable`，保留焦点、键盘操作和语义。
- 需要点击坐标的水波使用 `pointerInput`，同时提供等价 `semantics/onClick`。
- 每个元素必须提供可读的中文 `contentDescription` 或 `onClickLabel`。
- 静止视觉：`validateDebugScreenshotTest`。
- 动效：Compose UI 测试点击语义节点，推进测试时钟并验证元素归位。
- 动态数据：测试语义树中的文字；位图文字不会通过该门禁。

# 8. 参考资料

实现只采用 Android 官方资料和官方示例作为技术依据：

- [Animations in Compose](https://developer.android.com/develop/ui/compose/animation/introduction)
- [Customize animations](https://developer.android.com/develop/ui/compose/animation/customize)
- [Quick guide to animations](https://developer.android.com/develop/ui/compose/animation/quick-guide)
- [Animatable API](https://developer.android.com/reference/kotlin/androidx/compose/animation/core/Animatable)
- [Understand gestures](https://developer.android.com/develop/ui/compose/touch-input/pointer-input/understand-gestures)
- [Android Compose Samples](https://github.com/android/compose-samples)
- [Now in Android architecture](https://github.com/android/nowinandroid/blob/main/docs/ArchitectureLearningJourney.md)

采用结论：触摸驱动且可能被中断的效果使用 `Animatable`；精确的一次性序列使用有限 `tween`；不使用 `infiniteRepeatable`；通用手势优先 `clickable`，自定义指针输入必须补齐语义。
