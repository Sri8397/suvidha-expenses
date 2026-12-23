package com.just_sri.suvidha.expenses.domain

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProfilePhotoTest {
    @Test
    fun contentThenParseReturnsSameBytesForMatchingSizeAndKind() {
        val inputBytes: ByteArray = byteArrayOf(1, 2, 3, 4, 5)
        val inputSize: ProfilePhoto.Size = ProfilePhoto.Size.SMALL
        val inputContent: String = ProfilePhoto.content(inputBytes)
        val actualPhoto: ProfilePhoto.Photo? = ProfilePhoto.parse(
            "pubA", ProfilePhoto.KIND, ProfilePhoto.tags(inputSize), inputContent, 10L, inputSize,
        )
        assertNotNull(actualPhoto)
        assertArrayEquals(inputBytes, actualPhoto!!.jpeg)
        assertEquals("pubA", actualPhoto.pubKey)
        assertEquals(10L, actualPhoto.createdAt)
    }

    @Test
    fun nullContentParsesToPhotoWithNullJpeg() {
        val inputSize: ProfilePhoto.Size = ProfilePhoto.Size.LARGE
        val inputContent: String = ProfilePhoto.content(null)
        val actualPhoto: ProfilePhoto.Photo? = ProfilePhoto.parse(
            "pubA", ProfilePhoto.KIND, ProfilePhoto.tags(inputSize), inputContent, 20L, inputSize,
        )
        assertNotNull(actualPhoto)
        assertNull(actualPhoto!!.jpeg)
        assertEquals(20L, actualPhoto.createdAt)
    }

    @Test
    fun wrongKindReturnsNull() {
        val inputSize: ProfilePhoto.Size = ProfilePhoto.Size.SMALL
        val inputKind: Int = ProfilePhoto.KIND + 1
        val inputContent: String = ProfilePhoto.content(byteArrayOf(1))
        val actualPhoto: ProfilePhoto.Photo? = ProfilePhoto.parse(
            "pubA", inputKind, ProfilePhoto.tags(inputSize), inputContent, 1L, inputSize,
        )
        assertNull(actualPhoto)
    }

    @Test
    fun wrongDTagForOtherSizeReturnsNull() {
        val inputTagSize: ProfilePhoto.Size = ProfilePhoto.Size.LARGE
        val inputParseSize: ProfilePhoto.Size = ProfilePhoto.Size.SMALL
        val inputContent: String = ProfilePhoto.content(byteArrayOf(1))
        val actualPhoto: ProfilePhoto.Photo? = ProfilePhoto.parse(
            "pubA", ProfilePhoto.KIND, ProfilePhoto.tags(inputTagSize), inputContent, 1L, inputParseSize,
        )
        assertNull(actualPhoto)
    }

    @Test
    fun bytesLargerThanMaxBytesReturnNull() {
        val inputSize: ProfilePhoto.Size = ProfilePhoto.Size.SMALL
        val inputBytes: ByteArray = ByteArray(inputSize.maxBytes + 1)
        val inputContent: String = ProfilePhoto.content(inputBytes)
        val actualPhoto: ProfilePhoto.Photo? = ProfilePhoto.parse(
            "pubA", ProfilePhoto.KIND, ProfilePhoto.tags(inputSize), inputContent, 1L, inputSize,
        )
        assertNull(actualPhoto)
    }

    @Test
    fun malformedJsonContentReturnsNull() {
        val inputSize: ProfilePhoto.Size = ProfilePhoto.Size.SMALL
        val inputContent: String = "{not json"
        val actualPhoto: ProfilePhoto.Photo? = ProfilePhoto.parse(
            "pubA", ProfilePhoto.KIND, ProfilePhoto.tags(inputSize), inputContent, 1L, inputSize,
        )
        assertNull(actualPhoto)
    }

    @Test
    fun latestByAuthorKeepsNewestPhotoPerKeyAcrossAuthors() {
        val inputPhotos: List<ProfilePhoto.Photo> = listOf(
            ProfilePhoto.Photo("pubA", 100L, byteArrayOf(1)),
            ProfilePhoto.Photo("pubA", 200L, byteArrayOf(2)),
            ProfilePhoto.Photo("pubB", 150L, byteArrayOf(3)),
            ProfilePhoto.Photo("pubB", 120L, byteArrayOf(4)),
        )
        val actualLatest: Map<String, ProfilePhoto.Photo> = ProfilePhoto.latestByAuthor(inputPhotos)
        assertEquals(2, actualLatest.size)
        assertEquals(200L, actualLatest.getValue("pubA").createdAt)
        assertArrayEquals(byteArrayOf(2), actualLatest.getValue("pubA").jpeg)
        assertEquals(150L, actualLatest.getValue("pubB").createdAt)
        assertArrayEquals(byteArrayOf(3), actualLatest.getValue("pubB").jpeg)
    }

    @Test
    fun filterAddsDTagDistinctAuthorsAndScaledLimit() {
        val inputAuthors: List<String> = listOf("pubA", "pubB", "pubA")
        val inputSize: ProfilePhoto.Size = ProfilePhoto.Size.LARGE
        val actualFilter: JSONObject = ProfilePhoto.filter(inputAuthors, inputSize)
        val actualDTags: JSONArray = actualFilter.getJSONArray("#d")
        val actualAuthors: JSONArray = actualFilter.getJSONArray("authors")
        assertEquals(1, actualDTags.length())
        assertEquals(inputSize.dTag, actualDTags.getString(0))
        assertEquals(2, actualAuthors.length())
        assertEquals("pubA", actualAuthors.getString(0))
        assertEquals("pubB", actualAuthors.getString(1))
        assertEquals(2 * 4, actualFilter.getInt("limit"))
    }
}
