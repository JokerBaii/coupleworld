package com.coupleworld.app.data.diary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.InputStream
import java.io.OutputStream

class DiaryVideoTest {
    @Test
    fun copiesVideoAtTheFiftyMegabyteLimit() {
        val target = object : OutputStream() {
            var bytesWritten = 0L

            override fun write(value: Int) {
                bytesWritten++
            }

            override fun write(buffer: ByteArray, offset: Int, length: Int) {
                bytesWritten += length
            }
        }

        copyDiaryVideo(videoWithSize(50_000_000), target)

        assertEquals(50_000_000L, target.bytesWritten)
    }

    @Test
    fun rejectsVideoOneByteOverTheLimit() {
        val error = assertThrows(DiaryVideoException::class.java) {
            copyDiaryVideo(videoWithSize(50_000_001), OutputStream.nullOutputStream())
        }

        assertEquals("视频最大支持 50 MB", error.message)
    }

    private fun videoWithSize(size: Int): InputStream = object : InputStream() {
        private var remaining = size

        override fun read(): Int {
            if (remaining == 0) return -1
            remaining--
            return 0
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (remaining == 0) return -1
            val count = minOf(remaining, length)
            buffer.fill(0, offset, offset + count)
            remaining -= count
            return count
        }
    }
}
