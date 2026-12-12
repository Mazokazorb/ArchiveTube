package com.mazokazorb.archivetube.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

data class VideoChapter(
    val title: String,
    val startMs: Long
)

object MkvChapterParser {
    private const val ID_EBML = 0x1A45DFA3L
    private const val ID_SEGMENT = 0x18538067L
    private const val ID_SEEK_HEAD = 0x114D9B74L
    private const val ID_SEEK = 0x4DBBL
    private const val ID_SEEK_ID = 0x53ABL
    private const val ID_SEEK_POSITION = 0x53ACL
    private const val ID_CHAPTERS = 0x1043A770L
    private const val ID_EDITION_ENTRY = 0x45B9L
    private const val ID_CHAPTER_ATOM = 0xB6L
    private const val ID_CHAPTER_TIME_START = 0x91L
    private const val ID_CHAPTER_DISPLAY = 0x80L
    private const val ID_CHAP_STRING = 0x85L
    private const val ID_CLUSTER = 0x1F43B675L

    suspend fun fetchChapters(url: String): List<VideoChapter> = withContext(Dispatchers.IO) {
        runCatching {
            val headBytes = fetchRange(url, 0L, 262_143L) ?: return@runCatching emptyList()
            val reader = ByteReader(headBytes)

            val ebml = reader.readElementHeader() ?: return@runCatching emptyList()
            if (ebml.id != ID_EBML) return@runCatching emptyList()
            if (ebml.size > 0) reader.skip(ebml.size)

            val seg = reader.readElementHeader() ?: return@runCatching emptyList()
            if (seg.id != ID_SEGMENT) return@runCatching emptyList()
            val segmentDataOffset = reader.pos.toLong()
            val segmentEnd = if (seg.size > 0) {
                (reader.pos.toLong() + seg.size).coerceAtMost(headBytes.size.toLong()).toInt()
            } else {
                headBytes.size
            }

            var chaptersRelativeOffset: Long? = null

            while (reader.pos < segmentEnd) {
                val elem = reader.readElementHeader() ?: break
                when (elem.id) {
                    ID_CHAPTERS -> {
                        val size = elem.size.toInt().coerceAtLeast(0)
                        val end = (reader.pos + size).coerceAtMost(headBytes.size)
                        if (reader.pos + size <= headBytes.size) {
                            return@runCatching parseChaptersElement(headBytes, reader.pos, end)
                        } else {
                            // Chapters element spans beyond initial 256KB; fetch full element
                            val absStart = reader.pos.toLong()
                            val full = fetchRange(url, absStart, absStart + size - 1L) ?: return@runCatching emptyList()
                            return@runCatching parseChaptersElement(full, 0, full.size)
                        }
                    }
                    ID_SEEK_HEAD -> {
                        val size = elem.size.toInt().coerceAtLeast(0)
                        val end = (reader.pos + size).coerceAtMost(headBytes.size)
                        val found = findChaptersOffsetInSeekHead(headBytes, reader.pos, end)
                        if (found != null) chaptersRelativeOffset = found
                        reader.pos = end
                    }
                    ID_CLUSTER -> break
                    else -> {
                        if (elem.size < 0) break
                        val next = reader.pos.toLong() + elem.size
                        if (next >= headBytes.size) break
                        reader.pos = next.toInt()
                    }
                }
            }

            val relOffset = chaptersRelativeOffset ?: return@runCatching emptyList()
            val absOffset = segmentDataOffset + relOffset
            val chapHeaderBytes = fetchRange(url, absOffset, absOffset + 131_071L) ?: return@runCatching emptyList()
            val chapReader = ByteReader(chapHeaderBytes)
            val chapHeader = chapReader.readElementHeader() ?: return@runCatching emptyList()
            if (chapHeader.id != ID_CHAPTERS) return@runCatching emptyList()

            val chapSize = chapHeader.size.toInt().coerceAtLeast(0)
            if (chapSize <= chapHeaderBytes.size - chapReader.pos) {
                parseChaptersElement(chapHeaderBytes, chapReader.pos, chapReader.pos + chapSize)
            } else {
                val fullStart = absOffset + chapReader.pos
                val full = fetchRange(url, fullStart, fullStart + chapSize - 1L) ?: return@runCatching emptyList()
                parseChaptersElement(full, 0, full.size)
            }
        }.getOrDefault(emptyList())
    }

    private fun findChaptersOffsetInSeekHead(data: ByteArray, start: Int, end: Int): Long? {
        val reader = ByteReader(data, start)
        while (reader.pos < end) {
            val elem = reader.readElementHeader() ?: break
            if (elem.size < 0) break
            val elemEnd = (reader.pos.toLong() + elem.size).coerceAtMost(end.toLong()).toInt()
            if (elem.id == ID_SEEK) {
                var seekId: Long? = null
                var seekPos: Long? = null
                while (reader.pos < elemEnd) {
                    val sub = reader.readElementHeader() ?: break
                    if (sub.size < 0) break
                    val subEnd = (reader.pos.toLong() + sub.size).coerceAtMost(elemEnd.toLong()).toInt()
                    when (sub.id) {
                        ID_SEEK_ID -> seekId = reader.readUInt(sub.size.toInt())
                        ID_SEEK_POSITION -> seekPos = reader.readUInt(sub.size.toInt())
                    }
                    reader.pos = subEnd
                }
                if (seekId == ID_CHAPTERS && seekPos != null) {
                    return seekPos
                }
            }
            reader.pos = elemEnd
        }
        return null
    }

    private fun parseChaptersElement(data: ByteArray, start: Int, end: Int): List<VideoChapter> {
        val reader = ByteReader(data, start)
        val chapters = mutableListOf<VideoChapter>()
        var editionParsed = false

        while (reader.pos < end) {
            val elem = reader.readElementHeader() ?: break
            if (elem.size < 0) break
            val elemEnd = (reader.pos.toLong() + elem.size).coerceAtMost(end.toLong()).toInt()
            if (elem.id == ID_EDITION_ENTRY && !editionParsed) {
                parseEditionEntry(data, reader.pos, elemEnd, chapters)
                if (chapters.isNotEmpty()) editionParsed = true
            }
            reader.pos = elemEnd
        }

        return chapters.sortedBy { it.startMs }.mapIndexed { idx, ch ->
            if (ch.title.isBlank()) ch.copy(title = "Capítulo ${idx + 1}") else ch
        }
    }

    private fun parseEditionEntry(
        data: ByteArray,
        start: Int,
        end: Int,
        out: MutableList<VideoChapter>
    ) {
        val reader = ByteReader(data, start)
        while (reader.pos < end) {
            val elem = reader.readElementHeader() ?: break
            if (elem.size < 0) break
            val elemEnd = (reader.pos.toLong() + elem.size).coerceAtMost(end.toLong()).toInt()
            if (elem.id == ID_CHAPTER_ATOM) {
                parseChapterAtom(data, reader.pos, elemEnd)?.let { out += it }
            }
            reader.pos = elemEnd
        }
    }

    private fun parseChapterAtom(data: ByteArray, start: Int, end: Int): VideoChapter? {
        val reader = ByteReader(data, start)
        var startNs: Long? = null
        var title = ""

        while (reader.pos < end) {
            val elem = reader.readElementHeader() ?: break
            if (elem.size < 0) break
            val elemEnd = (reader.pos.toLong() + elem.size).coerceAtMost(end.toLong()).toInt()
            when (elem.id) {
                ID_CHAPTER_TIME_START -> {
                    startNs = reader.readUInt(elem.size.toInt())
                }
                ID_CHAPTER_DISPLAY -> {
                    val parsed = parseChapterDisplay(data, reader.pos, elemEnd)
                    if (parsed.isNotBlank() && title.isBlank()) {
                        title = parsed
                    }
                }
            }
            reader.pos = elemEnd
        }

        val ns = startNs ?: return null
        return VideoChapter(
            title = title.trim(),
            startMs = (ns / 1_000_000L).coerceAtLeast(0L)
        )
    }

    private fun parseChapterDisplay(data: ByteArray, start: Int, end: Int): String {
        val reader = ByteReader(data, start)
        while (reader.pos < end) {
            val elem = reader.readElementHeader() ?: break
            if (elem.size < 0) break
            val elemEnd = (reader.pos.toLong() + elem.size).coerceAtMost(end.toLong()).toInt()
            if (elem.id == ID_CHAP_STRING) {
                val len = (elemEnd - reader.pos).coerceAtLeast(0)
                return String(data, reader.pos, len, Charsets.UTF_8)
            }
            reader.pos = elemEnd
        }
        return ""
    }

    private fun fetchRange(url: String, startByte: Long, endByte: Long): ByteArray? {
        val req = Request.Builder()
            .url(url)
            .header("Range", "bytes=$startByte-$endByte")
            .build()
        return ArchiveApi.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            resp.body?.bytes()
        }
    }

    private data class EbmlHeader(val id: Long, val size: Long)

    private class ByteReader(private val data: ByteArray, var pos: Int = 0) {
        fun skip(bytes: Long) {
            pos = (pos + bytes).coerceAtMost(data.size.toLong()).toInt()
        }

        fun readElementHeader(): EbmlHeader? {
            val id = readVint(maskMarker = false) ?: return null
            val size = readVint(maskMarker = true) ?: return null
            return EbmlHeader(id, size)
        }

        fun readUInt(length: Int): Long {
            if (length <= 0 || pos + length > data.size) return 0L
            var result = 0L
            for (i in 0 until length) {
                result = (result shl 8) or (data[pos + i].toLong() and 0xFFL)
            }
            pos += length
            return result
        }

        private fun readVint(maskMarker: Boolean): Long? {
            if (pos >= data.size) return null
            val first = data[pos].toInt() and 0xFF
            if (first == 0) return null

            var length = 1
            var mask = 0x80
            while (length <= 8 && (first and mask) == 0) {
                mask = mask shr 1
                length++
            }
            if (length > 8 || pos + length > data.size) return null

            var value = if (maskMarker) (first and (mask - 1)).toLong() else first.toLong()
            var allOnes = if (maskMarker) (first and (mask - 1)) == (mask - 1) else false

            for (i in 1 until length) {
                val b = data[pos + i].toInt() and 0xFF
                if (b != 0xFF) allOnes = false
                value = (value shl 8) or b.toLong()
            }
            pos += length
            return if (maskMarker && allOnes) -1L else value
        }
    }
}
