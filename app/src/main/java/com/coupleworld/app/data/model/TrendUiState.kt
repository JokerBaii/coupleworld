package com.coupleworld.app.data.model

data class TrendMetricUiState(val title: String, val mine: String, val partner: String)

/** Design-reference demo values; replace this state when real device statistics are connected. */
data class TrendUiState(
    val metrics: List<TrendMetricUiState> = listOf(
        TrendMetricUiState("屏幕使用时长", "4小时32分钟", "3小时28分钟"),
        TrendMetricUiState("充电次数", "2次", "1次"),
        TrendMetricUiState("平均充电时长", "1小时08分", "0小时48分"),
        TrendMetricUiState("健康指数", "86分", "72分"),
    ),
    val hourlyUsage: List<Float> = listOf(.18f, .42f, .29f, .58f, .36f, .66f, .81f, 1f, .72f, .68f, .51f, .63f, .71f, .94f, .74f, .64f, .51f, .46f, .85f, .66f, .53f, .71f, .57f, .48f),
    val mineWeeklyHours: List<Float> = listOf(4.6f, 5.2f, 5.8f, 4.9f, 6.1f, 4.2f, 3.9f),
    val partnerWeeklyHours: List<Float> = listOf(3.2f, 3.6f, 4.1f, 3.7f, 4.3f, 3.1f, 2.8f),
    val chargingCounts: List<Float> = listOf(2f, 1f),
    val averageChargingHours: List<Float> = listOf(1.13f, .8f),
    val healthScores: List<Float> = listOf(86f, 72f),
)
