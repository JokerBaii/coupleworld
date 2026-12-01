package com.coupleworld.app

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class DiaryNavigationTest {
    @get:Rule val composeRule = createAndroidComposeRule<MainActivity>()

    @Test fun draftSurvivesActivityRecreationAndDiaryCanBeViewedAndDeleted() {
        val body = "一起看晚霞 ${UUID.randomUUID()}。".repeat(5)
        composeRule.onNodeWithText("看看功能").performClick()
        composeRule.onNodeWithText("日记").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText("写一篇小记") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("写一篇小记").performClick()
        composeRule.onNodeWithText("今天想记录什么？").performTextInput(body)
        composeRule.onNodeWithText("平静").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("草稿已保存到本机").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("记录这一刻").assertIsDisplayed()
        composeRule.onNodeWithText(body).assertIsDisplayed()
        composeRule.onNodeWithText("保存日记").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("记录这一刻").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText(body).performClick()
        composeRule.onAllNodesWithText(body).onLast().assertIsDisplayed()
        composeRule.onNodeWithText("删除日记").performScrollTo().performClick()
        composeRule.onNodeWithText("取消").performClick()
        composeRule.onAllNodesWithText(body).onLast().assertIsDisplayed()
        composeRule.onNodeWithText("删除日记").performScrollTo().performClick()
        composeRule.onNodeWithText("删除").performClick()
        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithText(body).fetchSemanticsNodes().isEmpty() }
    }
}
