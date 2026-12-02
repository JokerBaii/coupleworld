**DESIGN SYSTEM**

**03 · UI/UX 设计规范**

把 AI 概念稿收敛成可以真实实现的 Compose 设计系统：统一网格、组件尺寸、页面层级、动效与素材规则。

<table>
<colgroup>
<col style="width: 100%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>目标设备：小米 15 Pro（HyperOS） + iQOO（OriginOS）<br />
核心原则：双方知情授权 · 不常驻后台 · 主动互动实时推送 · 前台自动同步设备状态</strong></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

版本：V1.0 方案基线  
用途：直接交给 Codex / Android Studio 作为开发约束与验收基准

# 1. 设计定位

- 视觉关键词：鼠尾草绿、奶油白、低饱和粉、Clay 3D、微拟物、治愈感、自然小世界。

- 情绪目标：像“共同生活空间”，而不是“监控仪表盘”。设备状态只是生活信息的一部分。

- 3D 元素多样化：树屋、热气球、小屋、日记本、地图建筑、信箱、月亮、花草、相机、帐篷；避免每页重复小车。

- `docs/assets/doc03/media/image2.png`–`image10.png` 是对应页面的静止视觉真源：构图、元素位置、尺寸比例、颜色、圆角、层级和插画裁切必须向截图逐像素收敛。只允许 Android 系统栏、系统 Sans Serif、真实可变文案/数据、原生可交互控件以及文档明确要求修正的假二维码/畸形文字产生差异；这些例外不得改变原稿的外接矩形和视觉重心。

<img src="assets/doc03/media/image1.png" style="width:5.98425in;height:10.21251in" />

图 1 9 个核心页面概念稿总览

# 2. Canonical Layout Grid（必须统一）

| **Token**                 | **值**               | **规则**                                      |
|---------------------------|----------------------|-----------------------------------------------|
| Base grid                 | 8 dp                 | 所有主要间距使用 8 的倍数；微调只允许 4 dp。  |
| Screen horizontal padding | 20 dp                | 所有主页面左右边界固定，不因页面而变。        |
| Section gap               | 20–24 dp             | 标题区 → Hero → 卡片组等主区块。              |
| Card gap                  | 12 dp                | 同组卡片之间统一。                            |
| Card padding              | 16 dp                | 普通卡片；信息密集型最小 14 dp。              |
| Bottom navigation height  | 76 dp + system inset | 5 个一级 Tab，固定结构。                      |
| Top safe area             | system inset + 12 dp | 不手写 9:41 状态栏；真实 App 使用系统状态栏。 |

<table>
<colgroup>
<col style="width: 100%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>对齐修正规则<br />
</strong>之前概念图“不太齐”的问题，在代码里统一为：同级卡片等高、同列左边界一致、标题基线一致、按钮同宽、每个区块只使用定义好的 spacing token。</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

# 3. 色彩系统

| **角色**     | **HEX**  | **用途**                 |
|--------------|----------|--------------------------|
| Sage Primary | \#7E9B69 | 主按钮、选中态、关键图标 |
| Sage Dark    | \#3F5A38 | 大标题、强调文本         |
| Sage Light   | \#E7EEDC | 绿色淡底、提示卡         |
| Cream        | \#FBF7EE | 主卡片背景               |
| Pink         | \#ECAAAA | TA/情绪/爱心强调         |
| Pink Light   | \#FBE9E5 | TA 卡片淡底              |
| Yellow       | \#F4D77B | 疲惫/提醒/太阳装饰       |
| Text         | \#2E362B | 正文                     |
| Muted        | \#6D7568 | 辅助文字、更新时间       |

# 4. 字体与排版

| **样式** | **推荐大小** | **字重** | **用途**                |
|----------|--------------|----------|-------------------------|
| Display  | 30–36 sp     | Bold     | 欢迎页/大标题，数量极少 |
| H1       | 26–30 sp     | Bold     | 页面标题                |
| H2       | 20–22 sp     | SemiBold | 区块标题                |
| Title    | 16–18 sp     | SemiBold | 卡片标题                |
| Body     | 14–16 sp     | Regular  | 正文、说明              |
| Caption  | 12–13 sp     | Regular  | 更新时间、权限说明      |
| Metric   | 28–36 sp     | Bold     | 电量、天数等关键数字    |

- 第一版使用 Android 系统 Sans Serif，避免因为自带字体增加包体与授权风险。

- 不得在位图中烘焙功能性文字；功能文本全部原生 Compose，便于适配、无障碍与动态字号。

- 大标题最多两行；卡片正文最多三行，超出使用 ellipsis 或详情页。

# 5. 圆角、阴影与材质

| **组件**       | **圆角**     | **Elevation** | **说明**             |
|----------------|--------------|---------------|----------------------|
| 大 Hero / 容器 | 28–32 dp     | 0–4 dp        | 插画区域尽量轻阴影   |
| 主卡片         | 24 dp        | 2–6 dp        | 奶油白底，弱边界     |
| 小卡片/Chip    | 16–20 dp     | 0–3 dp        | 避免过度漂浮         |
| 主按钮         | 28 dp / pill | 4–8 dp        | 绿色，最主要 CTA     |
| 底部导航       | 28 dp        | 6–10 dp       | 悬浮但不使用实时模糊 |

# 6. 核心组件库

| **组件**   | **Compose 名称**    | **关键状态**                                     |
|------------|---------------------|--------------------------------------------------|
| 顶部标题区 | WorldTopBar         | 标题/副标题/通知 badge/爱心按钮                  |
| 双人状态卡 | PartnerDeviceCard   | loading / fresh / stale / unavailable / charging |
| 心情选择器 | MoodSelector        | default / selected / disabled                    |
| 位置摘要   | LocationSummaryCard | fresh / stale / hidden / no-permission           |
| 足迹事件   | TimelineEventCard   | charging / location / mood / diary / home        |
| 日记卡     | DiaryEntryCard      | text / photo / voice / mixed                     |
| 共享开关   | ShareSettingRow     | on / off / requires-permission                   |
| 提醒卡     | NotificationRow     | read / unread / action available                 |
| 趋势卡     | MetricChartCard     | loading / data / empty                           |
| 底部导航   | WorldBottomBar      | 5 tabs，选中态固定绿色底                         |

# 7. 页面规范与概念稿

## 7.1 欢迎页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image2.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>不显示底部导航；只保留“开始使用”主 CTA 与“看看功能”次 CTA。</p></li>
<li><p>Hero 以树屋/湖泊为主，按钮必须落在安全区上方。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.2 配对页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image3.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>邀请码与二维码为同一逻辑的两种入口；二维码必须真实生成，概念图二维码不可直接使用。</p></li>
<li><p>“立即连接”仅在输入合法/扫码成功后可用。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.3 授权页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image4.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>按功能逐项解释，按钮只触发相应系统权限页；不在首次启动时一次弹完所有权限。</p></li>
<li><p>“继续”允许跳过非核心权限。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.4 首页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image5.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>Hero 下固定为双人设备状态卡；其后心情、位置；对方刷新时卡片显示局部 loading，而不是整页阻塞。</p></li>
<li><p>双方卡片同宽同高、Metric 基线一致。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.5 足迹页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image6.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>上方筛选全部/地点/充电/心情/日记；事件卡沿单条垂直时间线对齐。</p></li>
<li><p>右侧插画/缩略图固定尺寸，不能每卡随机宽。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.6 地图页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image7.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>地图是功能区而不是整页背景；下方“我 / TA / 今日轨迹”三列等高。</p></li>
<li><p>位置不是秒级直播；必须显示 capturedAt/更新时间。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.7 趋势页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image8.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>卡片采用 2 列网格，最后一张周趋势跨两列；图表坐标与文字统一字号。</p></li>
<li><p>健康指数如果没有明确算法，第一版不要展示虚假指标。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.8 提醒与消息

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image9.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>按“全部 / 系统 / 心情 / 位置 / 充电”筛选；未读状态用小圆点，不靠背景随机变化。</p></li>
<li><p>主动互动消息可 deep link；普通状态类默认不生成通知。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

## 7.9 设置页

<table>
<colgroup>
<col style="width: 50%" />
<col style="width: 50%" />
</colgroup>
<thead>
<tr class="header">
<th><img src="assets/doc03/media/image10.png" style="width:2.67717in;height:4.75688in" /></th>
<th><p><strong>实现规范<br />
</strong></p>
<ul>
<li><p>顶部展示配对状态；中间共享设置；底部通知/隐私/设备/解绑。</p></li>
<li><p>每个共享项都要可独立关闭，并清晰描述对方会看到什么。</p></li>
</ul>
<p><strong><br />
布局基线</strong><br />
左右 padding 20dp；区块间距 20–24dp；卡片内边距 16dp；同级元素严格等高/基线对齐。</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

# 8. 动效策略

| **场景** | **动效**                               | **时长/限制**                   |
|----------|----------------------------------------|---------------------------------|
| 页面进入 | Hero / 卡片轻微 fade + 4–8dp translate | 180–260 ms；不串行拖慢          |
| 心情选择 | 选中卡片 scale 0.96→1.0 + outline      | 150–220 ms                      |
| 刷新状态 | 仅对应状态卡出现 shimmer/进度点        | 最多 8–12 s 后转 stale          |
| 互动成功 | 爱心/叶子短暂弹出                      | ≤ 600 ms；不无限循环            |
| 3D 场景  | 静态预渲染为主                         | 禁止实时 3D、视频背景、永久粒子 |

# 9. 3D 素材规范

- 大场景：WebP/AVIF，透明或与页面背景融合；只承担氛围，不承担功能文字。

- 插画资产应按页面语义多样化：欢迎=树屋；配对=双小屋；授权=日记/地图；首页=树屋/湖；足迹=露营/相机；地图=折叠地图；日记=手账/月亮；通知=邮箱/铃铛。

- 一张主场景尽量控制在可接受的压缩体积；Android 端用 Coil 按显示尺寸解码，避免原尺寸全量加载。

- AI 生成素材上线前检查：文字、手指/结构畸变、版权/商标、重复元素、背景透明边缘。

# 10. 无障碍与适配

- 功能信息不能只靠颜色区分；例如 charging 同时显示图标 + 文本。

- 点击目标建议 ≥ 48dp；Switch、心情卡、底部导航都满足触控尺寸。

- 支持系统字体缩放，关键页面在 1.3x 字体下不重叠；极大字体允许卡片增高。

- 状态栏与导航栏使用 WindowInsets；禁止把概念图里画死的 iOS 状态栏复制进 Android。

- 浅色为第一版主主题；深色模式可后续独立设计，不要自动把奶油材质机械反色。

# 参考依据（官方文档）

\[1\] Android Developers — Jetpack Compose / Material 3 / WindowInsets / Accessibility 相关官方文档（实现阶段按当前稳定版核对）

\[2\] 本项目 9 张 App 设计截图（2026-08-11 静止视觉真源；实现规则及唯一允许差异以本文档为准）
