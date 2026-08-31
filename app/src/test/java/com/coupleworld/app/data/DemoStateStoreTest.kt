package com.coupleworld.app.data

import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DemoStateStoreTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun inviteCode_isAlwaysSixDigits() {
        repeat(100) { seed ->
            val code = DemoStateStore.generateInviteCode(Random(seed))
            assertEquals(6, code.length)
            assertTrue(code.all(Char::isDigit))
        }
    }

    @Test
    fun inviteCode_isDeterministicWithSeededRandom() {
        assertEquals(
            DemoStateStore.generateInviteCode(Random(23)),
            DemoStateStore.generateInviteCode(Random(23)),
        )
    }

    @Test
    fun sharingToggle_changesOnlySelectedField() = runTest(dispatcher) {
        val store = DemoStateStore()
        val before = store.state.value.sharing
        store.toggleSharing("共享位置")
        assertEquals(!before.getValue("共享位置"), store.state.value.sharing.getValue("共享位置"))
        assertEquals(before.getValue("共享电量"), store.state.value.sharing.getValue("共享电量"))
        store.closeForTest()
    }

    @Test
    fun refreshTimesOutToStaleAfterTenSeconds() = runTest(dispatcher) {
        val store = DemoStateStore()
        store.refreshPartner()
        assertTrue(store.state.value.partnerSnapshot is Loadable.Loading)
        advanceTimeBy(10_000)
        runCurrent()
        assertTrue(store.state.value.partnerSnapshot is Loadable.Stale)
        store.closeForTest()
    }

    @Test
    fun publishDiary_prependsNewEntry() = runTest(dispatcher) {
        val store = DemoStateStore()
        val count = store.state.value.diaryEntries.size
        store.publishDiary("一起看晚霞。", Mood.CALM)
        assertEquals(count + 1, store.state.value.diaryEntries.size)
        assertEquals("一起看晚霞。", store.state.value.diaryEntries.first().body)
        store.closeForTest()
    }
}
