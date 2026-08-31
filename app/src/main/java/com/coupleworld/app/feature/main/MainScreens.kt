package com.coupleworld.app.feature.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.DiaryEntryCard
import com.coupleworld.app.core.ui.DiarySceneHero
import com.coupleworld.app.core.ui.DynamicMapHero
import com.coupleworld.app.core.ui.FootprintSceneHero
import com.coupleworld.app.core.ui.HomeSceneHero
import com.coupleworld.app.core.ui.LocationSummaryCard
import com.coupleworld.app.core.ui.LoveBurst
import com.coupleworld.app.core.ui.MetricChartCard
import com.coupleworld.app.core.ui.MoodSelector
import com.coupleworld.app.core.ui.NotificationRow
import com.coupleworld.app.core.ui.NotificationsSceneHero
import com.coupleworld.app.core.ui.PartnerDeviceCard
import com.coupleworld.app.core.ui.ShareSettingRow
import com.coupleworld.app.core.ui.SettingsSceneHero
import com.coupleworld.app.core.ui.TimelineEventCard
import com.coupleworld.app.core.ui.TrendsSceneHero
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldFilterRow
import com.coupleworld.app.core.ui.WorldPrimaryButton
import com.coupleworld.app.core.ui.WorldRoundIcon
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.data.model.DemoContent
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.Mood
import com.coupleworld.app.data.model.NoticeFilter
import com.coupleworld.app.data.model.TimelineFilter
import com.coupleworld.app.data.model.WorldUiState

@Composable
fun HomeScreen(
    state: WorldUiState,
    onMood: (Mood) -> Unit,
    onRefresh: () -> Unit,
    onTrends: () -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    PixelHomeScreen(state, onMood, onRefresh, onTrends, onNotifications, onLove)
}

@Composable
fun FootprintScreen(
    state: WorldUiState,
    onFilter: (TimelineFilter) -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    PixelFootprintScreen(state, onFilter, onNotifications, onLove)
}

@Composable
fun MapScreen(state: WorldUiState, onNotifications: () -> Unit, onLove: () -> Unit) {
    PixelMapScreen(state, onNotifications, onLove)
}

@Composable
private fun MapStatusCard(title: String, headline: String, detail: String, footer: String, modifier: Modifier) {
    WorldCard(modifier) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = WorldColors.SageDark)
            Text(headline, style = MaterialTheme.typography.labelLarge)
            Text(detail, style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
            Text(footer, style = MaterialTheme.typography.labelSmall, color = WorldColors.Sage)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(state: WorldUiState, onPublish: (String, Mood) -> Unit) {
    var composerOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var draftMood by remember { mutableStateOf(state.selectedMood) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { WorldTopBar("我们的日记 💗", "把说不完的话，慢慢写进共同的时光") }
        item { DiarySceneHero(Modifier.height(174.dp)) }
        item { WorldPrimaryButton("写一篇小记", { composerOpen = true }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Edit) }
        items(state.diaryEntries, key = { it.id }) { DiaryEntryCard(it, Modifier.fillMaxWidth().height(100.dp)) }
    }
    if (composerOpen) {
        ModalBottomSheet(onDismissRequest = { composerOpen = false }, containerColor = WorldColors.Cream) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("记录这一刻", style = MaterialTheme.typography.headlineMedium, color = WorldColors.SageDark)
                MoodSelector(draftMood) { draftMood = it }
                OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth().height(140.dp), label = { Text("今天想记录什么？") })
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = {}) { Icon(Icons.Rounded.Photo, null); Text("照片") }
                    TextButton(onClick = {}) { Icon(Icons.Rounded.Mic, null); Text("语音") }
                }
                WorldPrimaryButton("保存日记", { onPublish(draft, draftMood); draft = ""; composerOpen = false }, Modifier.fillMaxWidth(), enabled = draft.isNotBlank())
            }
        }
    }
}

@Composable
fun SettingsScreen(state: WorldUiState, onToggle: (String) -> Unit, onTrends: () -> Unit, onNotifications: () -> Unit, onLove: () -> Unit) {
    PixelSettingsScreen(state, onToggle, onNotifications, onLove)
}

internal fun sharingDescription(label: String): String = when (label) {
    "共享电量" -> "让对方查看你的电量情况"
    "共享充电状态" -> "让对方知道你是否正在充电"
    "共享今日使用时长" -> "展示今日设备使用时长"
    "共享应用使用详情" -> "展示已授权的应用统计"
    "共享位置" -> "分享带时间戳的位置快照"
    else -> "让彼此记录的心情日记同步可见"
}

@Composable
private fun SettingsLink(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 20.sp)
        Column(Modifier.padding(horizontal = 9.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = WorldColors.Muted)
    }
}

@Composable
private fun SettingsDevice(avatar: String, name: String, model: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(avatar, fontSize = 23.sp)
        Text(name, Modifier.padding(start = 9.dp).weight(1f), style = MaterialTheme.typography.labelLarge)
        Text(model, style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
        Text("  ●", color = WorldColors.Sage)
    }
}

@Composable
fun TrendsScreen(onBack: () -> Unit) {
    PixelTrendsScreen(onBack)
}

@Composable
private fun WeeklyTrendCard() {
    WorldCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("⌁ 屏幕使用时长趋势（本周）", style = MaterialTheme.typography.titleMedium, color = WorldColors.SageDark)
            Canvas(Modifier.fillMaxWidth().height(112.dp)) {
                val mine = listOf(.52f, .62f, .72f, .58f, .78f, .5f, .44f)
                val partner = listOf(.34f, .42f, .52f, .44f, .55f, .36f, .28f)
                fun draw(values: List<Float>, color: Color) {
                    values.zipWithNext().forEachIndexed { i, (a, b) ->
                        val x1 = size.width * i / 6f
                        val x2 = size.width * (i + 1) / 6f
                        drawLine(color, Offset(x1, size.height * (1 - a)), Offset(x2, size.height * (1 - b)), 6f)
                        drawCircle(color, 7f, Offset(x1, size.height * (1 - a)))
                    }
                    drawCircle(color, 7f, Offset(size.width, size.height * (1 - values.last())))
                }
                draw(mine, WorldColors.Sage)
                draw(partner, WorldColors.Pink)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日").forEach { Text(it, style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}

@Composable
fun NotificationsScreen(state: WorldUiState, onFilter: (NoticeFilter) -> Unit, onBack: () -> Unit) {
    PixelNotificationsScreen(state, onFilter, onBack)
}
