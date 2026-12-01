package com.coupleworld.app.data.model

sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data class Content<T>(val value: T) : Loadable<T>
    data class Stale<T>(val value: T, val message: String) : Loadable<T>
    data class Error(val message: String) : Loadable<Nothing>
    data class PermissionRequired(val permission: String) : Loadable<Nothing>
}

enum class Mood(val label: String) {
    HAPPY("超开心"),
    CALM("平静"),
    TIRED("有点累"),
    MISS_YOU("想你了"),
    GOOD_NIGHT("晚安咯"),
}

enum class TimelineFilter(val label: String) {
    ALL("全部"), LOCATION("地点"), CHARGING("充电"), MOOD("心情"), DIARY("日记")
}

enum class NoticeFilter(val label: String) {
    ALL("全部"), SYSTEM("系统"), MOOD("心情"), LOCATION("位置"), CHARGING("充电")
}

enum class MainTab(val label: String) {
    HOME("首页"), FOOTPRINT("足迹"), MAP("地图"), DIARY("日记"), SETTINGS("设置")
}

data class DeviceCardUiState(
    val owner: String,
    val model: String,
    val battery: Int,
    val charging: Boolean,
    val screenTime: String,
    val updatedAt: String,
    val isPartner: Boolean,
)

data class TrackEventUiState(val time: String, val place: String, val detail: String)

data class LocationUiState(
    val mine: String = "市图书馆",
    val mineDetail: String = "自习区 3 楼",
    val partner: String = "体育中心",
    val partnerDetail: String = "回宿舍的路上",
    val partnerNearby: String = "靠近樱花大道",
    val distance: String = "2.3 公里",
    val mineDistanceToPartner: String = "距 TA 1.1 km",
    val partnerDistanceToMe: String = "距你 1.2 km",
    val todayTrack: List<TrackEventUiState> = listOf(
        TrackEventUiState("08:30", "图书馆", "自习区3楼"),
        TrackEventUiState("12:00", "校内食堂", "二楼靠窗位"),
        TrackEventUiState("14:30", "回宿舍的路上", "靠近樱花大道"),
    ),
    val updatedAt: String = "21:35",
)

data class DiaryEntryUiState(
    val id: String,
    val time: String,
    val title: String,
    val body: String,
    val mood: Mood,
    val mediaLabel: String? = null,
)

data class WorldUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val selectedMood: Mood = Mood.HAPPY,
    val timelineFilter: TimelineFilter = TimelineFilter.ALL,
    val noticeFilter: NoticeFilter = NoticeFilter.ALL,
    val connectedDays: Int = 23,
    val selfDevice: DeviceCardUiState = DemoContent.selfDevice,
    val partnerSnapshot: Loadable<DeviceCardUiState> = Loadable.Content(DemoContent.partnerDevice),
    val location: LocationUiState = LocationUiState(),
    val trends: TrendUiState = TrendUiState(),
    val favoriteBurst: Int = 0,
    val inviteCode: String = "627349",
    val inviteRemainingSeconds: Int = 30 * 60,
    val isPaired: Boolean = false,
    val sharing: Map<String, Boolean> = DemoContent.defaultSharing,
)

object DemoContent {
    val selfDevice = DeviceCardUiState("我", "小米 15 Pro", 78, true, "2小时18分", "21:36", false)
    val partnerDevice = DeviceCardUiState("TA", "iQOO", 42, false, "1小时07分", "21:36", true)
    val defaultSharing = linkedMapOf(
        "共享电量" to true,
        "共享充电状态" to true,
        "共享今日使用时长" to true,
        "共享应用使用详情" to true,
        "共享位置" to true,
        "共享心情日记" to true,
    )
    val diaryEntries = listOf(
        DiaryEntryUiState("demo-1", "今天 20:10", "晚风和回家的路", "和你视频聊了很久，普通的一天也变得闪闪发亮。", Mood.HAPPY, "3 张照片"),
        DiaryEntryUiState("demo-2", "昨天 23:08", "给你说晚安", "愿你做一个柔软又香甜的梦。", Mood.GOOD_NIGHT, "语音 18 秒"),
        DiaryEntryUiState("demo-3", "周日 15:40", "想念是一种温柔的习惯", "在图书馆看见窗外的云，第一时间就想分享给你。", Mood.MISS_YOU),
    )
}
