# 小世界

“小世界”是一个共享日常状态、互动与日记的情侣 Android App。Android 客户端已接入 Supabase 账号和配对，原有主界面可在演示模式预览。

## 本地运行

要求：JDK 21（Gradle 运行时）、Android SDK Platform 37、Build Tools 36.0.0。编译字节码目标为 Java 17。

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
./gradlew assembleDebug
```

Debug APK：`app/build/outputs/apk/debug/app-debug.apk`。

## 使用真实 Supabase 登录与配对

1. 使用 Supabase CLI 启动本地环境，并执行数据库测试。

   ```bash
   supabase start
   supabase test db
   ```

2. 使用 [local.properties.example](local.properties.example) 中的两个配置项。Android Studio 已生成的 `sdk.dir` 应保留。模拟器访问同一台电脑的本地服务时，将 URL 设置为 `http://10.0.2.2:54321`，密钥使用本地 Supabase 提供的 Publishable Key 或旧版 anon key。USB 真机可以通过 `adb reverse tcp:54321 tcp:54321` 后使用 `http://127.0.0.1:54321`。正式项目使用 HTTPS 项目 URL 和 Publishable Key。服务端的 Secret Key 和 service_role key 不得加入客户端配置。
3. 重新构建并安装 APK。用两个不同邮箱申请验证码，本地环境可在 `supabase status` 显示的邮件收件箱中查看。登录后，一台设备生成邀请码，另一台设备输入邀请码或扫码并确认。两台设备会自动进入已配对状态，随后测试进程重启恢复登录和任一方解除配对。

正式项目需要在 Supabase 启用 Email 登录、配置 SMTP，并将确认注册和 Magic Link 邮件模板都设置为 [验证码模板](supabase/templates/email_code.html)。数据库迁移位于 `supabase/migrations/`，应用前应先在测试项目验证。环境变量中的同名设置优先于 `local.properties`，便于在 CI 分离正式和测试环境。

Android 使用与仓库 Kotlin 2.3.10 兼容的 Supabase Kotlin 3.4.0，并通过 Ktor OkHttp 连接 Auth、PostgREST、Realtime 和 Storage。扫码使用 ZXing。在未配置 Supabase 时，Debug 包打开现有演示界面。配置后的应用进入真实登录与配对页面。

配对后，电量、充电状态、今日亮屏时长和近似位置可分别开启共享。App 在前台自动提交已开启的设备状态并读取伴侣快照，切到其他页签时也会同步。开启亮屏时长共享会引导至系统的使用情况访问设置。开启位置共享会直接请求系统定位权限，坐标以两位小数共享，24 小时后显示过期。

旧版曾使用「请求伴侣刷新」。如果两台设备还在使用这个版本，先升级客户端，再应用移除旧接口的数据库迁移。

## 配对后的主页与互动

配对后，「首页」可发送心情、晚安、想你和抱抱，并查看设备状态。「消息」显示当前配对的最近互动，支持按类型筛选和查看留言。「设置」可管理配对、退出登录并分别设置互动与心情的通知偏好。新消息通过 Realtime 更新，连接中断时自动补读。

互动从 Android 的 WorkManager 一次性队列发送。系统恢复网络后会补传，每条工作使用同一个事件 UUID，服务端对重试去重，并限制短时间连续发送。后台无需持续轮询。退出账号或解除对应配对后，旧任务无法以其他账号或向旧伴侣发送。

双端验收时可先快速连点「想你」并检查伴侣只收到一条，再断网发送「抱抱」，确认待发送状态，结束 App 进程后联网并重新打开。最后检查「消息」的类型筛选、留言详情，以及解除配对后原伴侣的访问权限。

## vivo / iQOO 推送接入

Android 构建通过 vivo 官方 Maven 仓库载入 Push SDK 4.1.7.0。在开放平台为 `com.coupleworld.app` 开通服务后，把客户端 App ID 和 App Key 配入 `local.properties` 或同名环境变量。AppSecret 用于服务端鉴权，只放在服务端。

应用首次打开时请求系统通知权限。在 vivo 或 iQOO 真机登录并接受一次厂商推送说明后，App 自动注册后台推送。SDK 返回的 RegID 会绑定到当前登录账号的安装实例。关闭推送或退出登录会先移除服务端绑定。心情、晚安、想你和抱抱的通知通过服务端队列下发。通知栏只展示互动类型，点击后在 App 内重新验证配对权限并读取详情。关闭「互动」或「心情」会取消该类待下发通知，关闭前已被厂商接收的通知仍可能送达。[vivo 推送客户端集成指南](https://dev.vivo.com.cn/documentCenter/doc/365)

### 部署互动通知

1. 在 Supabase 项目应用数据库迁移，部署 Edge Function `interaction-push`。用 [服务端环境变量模板](supabase/functions/.env.example) 配置应用的 vivo 凭据和独立的随机调度密钥。测试时使用 `VIVO_PUSH_TEST_MODE=1`，正式下发使用 `0`。项目 API 密钥由 Edge 环境注入。
2. 在项目的 Vault 创建 `interaction_push_project_url` 和 `interaction_push_secret`，分别存放项目 HTTPS URL 和与 Edge 环境相同的调度密钥。执行 [调度脚本](supabase/ops/enable_interaction_push.sql)，让新任务提交后立即触发调度。定时补偿每分钟按可领取的积压量发起至多四批，每批最多 12 条。已启用调度的项目在应用迁移后重新执行脚本即可更新原有定时任务。
3. 用已开通服务的 vivo 或 iQOO 真机登录，分别验证晚安、心情的通知栏送达和点击详情。覆盖锁屏、清理后台、省电模式、关闭单类通知和解绑。小米通道配置见下一节。[vivo 服务端 API](https://dev.vivo.com.cn/documentCenter/doc/362) · [Supabase Edge Functions 调度](https://supabase.com/docs/guides/functions/schedule-functions)

调度脚本只向 HTTP 队列写入时间戳和 HMAC 签名，签名在生成 60 秒后过期。从旧版升级时，为 Vault 和 Edge 环境换用同一份新的随机密钥，部署 Edge Function 后立即重新执行调度脚本。升级间隔内产生的互动仍会入库，待推送任务由定时调度补偿。

本地可运行 `deno test supabase/functions/interaction-push` 验证请求契约。厂商接口测试使用模拟响应，数据库路由测试可通过 `supabase test db` 运行。

部署后可在 Edge Function 日志中按 `event=interaction_push_failure` 筛选。日志包含失败阶段、原因、适用的厂商与状态码。调度响应中的 `accepted` 统计厂商已受理且数据库已结算的任务，`failed` 统计本批数据库结算调用失败的任务。实际送达需要在真机确认。

调度调用等待 25 秒。Edge Function 给每次数据库调用 3 秒、每次厂商调用 6 秒，最长串行网络等待为 21 秒。日志中的 `request_timeout` 标明发生超时的阶段。发送前的超时会尝试按队列策略重试，结算超时则由下一次可领取的调度处理。

## 小米 / Redmi / POCO 推送接入

解压小米开放平台下载的中国大陆版 SDK，将其中的 AAR 放到 `app/vendor/mipush.aar`，也可用 `MIPUSH_SDK_AAR` 指定路径。客户端 App ID 和 App Key 使用 [本地配置模板](local.properties.example) 中的 `MIPUSH_APP_ID`、`MIPUSH_APP_KEY`。AAR 是本地厂商依赖，不随源码提交。当前已用官方 7.12.4 AAR 构建。

在带小米系统推送服务的真机登录并接受一次厂商推送说明后，App 自动注册后台推送。获取的 RegID 绑定到当前账号。关闭推送或退出登录会先移除服务端绑定。

服务端沿用同一个 `interaction-push` Edge Function。将 `MIPUSH_APP_SECRET`、`MIPUSH_CHANNEL_ID` 和 `MIPUSH_TEMPLATE_ID` 放入服务端环境。无变量模板保持 `MIPUSH_TEMPLATE_KIND_VARIABLE` 为空。有变量的模板只配置一个互动提示变量，并用该参数填写审核通过的变量名。通知正文模板和渠道需在小米平台绑定到同一个私信分类。AppSecret 不写入客户端。 [小米 Android SDK 指南](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1544) · [小米模板推送指南](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2314)

推送验收使用小米 15 Pro 和 vivo/iQOO 的已配对账号。逐一覆盖终端注册、在前台和锁屏状态下发送互动、最近任务划掉后的送达、重复通知去重，以及点击后进入同一条互动详情。关闭某类通知和解绑后，校验待发任务不再出队。

## 两人自用安装包

使用本地或自托管 Supabase。两台手机安装同一个 APK，再使用各自的邮箱登录。与运行本地服务的电脑通过 USB 连接时，分别执行 `adb -s <设备序列号> reverse tcp:54321 tcp:54321`，配置 `SUPABASE_URL=http://127.0.0.1:54321` 和本地 Publishable Key。模拟器也可以使用 `http://10.0.2.2:54321`。如果两台手机需要离开电脑继续联机，可将自托管服务配置在两台手机都能访问的 HTTPS 域名上。

使用下面的命令生成有签名的自用 APK。签名环境变量与下方商店版相同。再次打包升级时沿用同一个签名文件和别名。小米和 vivo 配置可留空，双方仍可在应用内交换消息，并在其他页签收到前台通知。锁屏或退到后台时的通知依赖已部署并开通的厂商通道。

```bash
./gradlew -PprivateRelease=true :app:assembleRelease
```

自用 APK 位于 `app/build/outputs/apk/release/app-release.apk`。本地 HTTP 只开放给 Android 本机地址和模拟器的宿主机地址。

## 打包商店版

商店包使用 `./gradlew -PstoreRelease=true :app:bundleRelease`。构建会检查非本地 HTTPS Supabase 配置、小米和 vivo 客户端配置及签名文件。通过环境变量 `ANDROID_RELEASE_STORE_FILE`、`ANDROID_RELEASE_STORE_PASSWORD`、`ANDROID_RELEASE_KEY_ALIAS` 和 `ANDROID_RELEASE_KEY_PASSWORD` 提供签名。AAB 位于 `app/build/outputs/bundle/release/app-release.aab`。如需签名 APK，同样带 `-PstoreRelease=true` 执行 `:app:assembleRelease`。

## 验证

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew compileDebugAndroidTestKotlin
SUPABASE_URL= SUPABASE_PUBLISHABLE_KEY= ./gradlew connectedDebugAndroidTest
```

截图基线保存在本地的 `app/src/screenshotTestDebug/reference/`。首次做视觉回归时，先用已验收的代码执行
`./gradlew updateDebugScreenshotTest` 生成基线，再用 `./gradlew validateDebugScreenshotTest` 验证待测代码。
视觉验收必须同时覆盖 393×698dp
原稿参考画布，以及 Pixel 9 Pro XL 的 448×997dp 正常字体和 1.3 倍字体画布。长屏页面必须
完整铺满；禁止把按宽度生成的固定高度画布停在屏幕上方并用纯色填补余量。

Hero 场景的设计来源、像素锁定规则、素材分层、点击动效和扩展边界见
[`docs/05_Hero场景分层与交互动效规范.md`](docs/05_Hero场景分层与交互动效规范.md)。
原始设计截图与当前实现的三联像素审计使用 `scripts/design_audit.sh` 生成；原始截图是视觉真源，golden 只是回归门禁。

设计校对模板存放在 `docs/assets/pixel-templates/`。下面的命令可重建模板并检查动态遮罩外的固定像素。

```bash
./scripts/build_pixel_templates.sh
./scripts/verify_pixel_templates.sh
```

`docs/assets/doc03/media/image2.png`–`image10.png` 始终是视觉真源。功能文字、数值、二维码、位置、图表、筛选、开关和导航由 Compose 覆盖；清洁素材只能进入明确的动态遮罩区域。

## 共享日记

已配对账号可在日记中分享文字和一段 MP4 或 WebM 视频，单段视频最大 50 MB（50,000,000 字节）。两人可查看同一份日记，作者可删除自己的条目。升级前的本机日记可从「本机旧日记」打开。

更新 Android 前先应用数据库迁移，其中包括消息实时订阅、共享日记表与视频存储桶。线上项目的 Storage 全局文件大小上限须至少为 50 MB。[Supabase 文件大小限制](https://supabase.com/docs/guides/storage/uploads/file-limits)

在两台已配对设备上发布文字和视频，确认伴侣能自动看到并播放，再检查删除和解除配对。演示模式仍用 Room 存储本机日记与草稿。
