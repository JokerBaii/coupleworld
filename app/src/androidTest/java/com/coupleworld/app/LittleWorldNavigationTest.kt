package com.coupleworld.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue

class LittleWorldNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingCanReachMainWorld() {
        composeRule.onNodeWithText("开始使用").performClick()
        composeRule.onNodeWithText("连接彼此").assertIsDisplayed()
        composeRule.onNodeWithText("稍后再说").performClick()
        composeRule.onNodeWithText("开启温柔陪伴").assertIsDisplayed()
        composeRule.onNodeWithText("我知道了，继续").performClick()
        composeRule.onNodeWithText("晚上好呀，宝贝").assertIsDisplayed()
    }

    @Test
    fun exploreCanSwitchAcrossMainTabs() {
        composeRule.onNodeWithText("看看功能").performClick()
        composeRule.onNodeWithText("23").assertIsDisplayed()
        composeRule.onNodeWithText("足迹").performClick()
        composeRule.onNodeWithText("我们的足迹").assertIsDisplayed()
        composeRule.onNodeWithText("地图").performClick()
        composeRule.onNodeWithText("位置动态").assertIsDisplayed()
        composeRule.onAllNodesWithText("市图书馆").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("回宿舍的路上").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("日记").performClick()
        composeRule.onNodeWithText("我们的日记").assertIsDisplayed()
        composeRule.onNodeWithText("设置").performClick()
        composeRule.onAllNodesWithText("设置").onFirst().assertIsDisplayed()
    }

    @Test
    fun loveFeedbackDisappearsWithinSixHundredMilliseconds() {
        composeRule.onNodeWithText("看看功能").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("发送想念").performClick()
        composeRule.mainClock.advanceTimeBy(120)
        composeRule.onNodeWithText("已把想念送给 TA").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(650)
        composeRule.onNodeWithText("已把想念送给 TA").assertDoesNotExist()
    }

    @Test
    fun layeredHeroElementsExposeExplicitClickInteractions() {
        composeRule.onNodeWithContentDescription("水面").assertHasClickAction().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("看看功能").performClick()
        composeRule.onNodeWithContentDescription("首页湖面").assertHasClickAction().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("足迹").performClick()
        composeRule.onNodeWithContentDescription("拍一张照片").assertHasClickAction().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("地图").performClick()
        composeRule.onNodeWithContentDescription("今日轨迹").assertHasClickAction().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("日记").performClick()
        composeRule.onNodeWithContentDescription("翻一页").assertHasClickAction().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("翻一页").assertIsDisplayed()
    }

    @Test
    fun homeDeviceRowsDoNotOverlap() {
        composeRule.onNodeWithText("看看功能").performClick()
        val battery = composeRule.onNodeWithText("78%").fetchSemanticsNode().boundsInRoot
        val charging = composeRule.onNodeWithText("正在充电").fetchSemanticsNode().boundsInRoot
        val usageLabel = composeRule.onAllNodesWithText("今日屏幕使用").onFirst().fetchSemanticsNode().boundsInRoot
        val usageValue = composeRule.onNodeWithText("2小时18分").fetchSemanticsNode().boundsInRoot
        val updated = composeRule.onAllNodesWithText("最后更新").onFirst().fetchSemanticsNode().boundsInRoot
        // Adjacent source coordinates can differ by one physical pixel after dp rounding.
        assertTrue("电量与充电状态不应重叠", battery.bottom <= charging.top + 1f)
        assertTrue("使用时长标题与数值不应重叠", usageLabel.bottom <= usageValue.top + 1f)
        assertTrue("使用时长与更新时间不应重叠", usageValue.bottom <= updated.top + 1f)
    }
}
