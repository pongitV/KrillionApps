package com.krillion.gallery

import com.krillion.gallery.model.BlazeFaceDecoder
import com.krillion.gallery.model.EventPhotoRecord
import com.krillion.gallery.model.FaceEmbeddingRecord
import com.krillion.gallery.model.SmartGroupingClusterer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class SmartGroupingClustererTest {
    @Test
    fun clustersSamePersonFacesAndSeparatesDistinctPeople() {
        val alice1 = FaceEmbeddingRecord("p1", "f1", floatArrayOf(1f, 0.05f, 0f, 0f), 5f, 2000, "/a1.jpg")
        val alice2 = FaceEmbeddingRecord("p2", "f2", floatArrayOf(0.98f, 0.10f, 0.02f, 0f), 2f, 3500, "/a2.jpg")
        val bob1 = FaceEmbeddingRecord("p3", "f3", floatArrayOf(0f, 0f, 1f, 0.04f), 8f, 1800, "/b1.jpg")
        val bob2 = FaceEmbeddingRecord("p4", "f4", floatArrayOf(0.05f, 0f, 0.99f, 0.08f), 1f, 2500, "/b2.jpg")

        val clusters = SmartGroupingClusterer.clusterFaces(
            faces = listOf(alice1, bob1, alice2, bob2),
            customNames = mapOf("person_f2" to "Alice"),
        )
        assertEquals(2, clusters.size)
        val aliceCluster = clusters.first { it.customName == "Alice" }
        assertEquals(setOf("p1", "p2"), aliceCluster.photoUris.toSet())
        assertEquals("/a2.jpg", aliceCluster.avatarPath)
    }

    @Test
    fun preventsTransitiveChainingBetweenDistinctFaces() {
        // fA -> fBridge similarity ~0.70, fBridge -> fC ~0.70, but fA -> fC = 0.0 (< min threshold 0.44)
        val fA = FaceEmbeddingRecord("p1", "a", floatArrayOf(1f, 0f, 0f), 0f, 1000, "/a.jpg")
        val fBridge = FaceEmbeddingRecord("p2", "b", floatArrayOf(0.707f, 0.707f, 0f), 0f, 1000, "/b.jpg")
        val fC = FaceEmbeddingRecord("p3", "c", floatArrayOf(0f, 1f, 0f), 0f, 1000, "/c.jpg")

        val clusters = SmartGroupingClusterer.clusterFaces(listOf(fA, fBridge, fC))
        assertTrue(clusters.size >= 2)
        val sameCluster = clusters.any { "p1" in it.photoUris && "p3" in it.photoUris }
        assertEquals(false, sameCluster)
    }

    @Test
    fun clustersEventsExcludingScreenshotsAndSplittingOnGpsJump() {
        val base = 1_767_000_000L
        val vis = floatArrayOf(1f, 0f, 0f, 0f)
        val records = listOf(
            // Screenshots must be excluded
            EventPhotoRecord("s1", "Screenshots", base, null, null, vis),
            EventPhotoRecord("s2", "Screenshots", base + 60, null, null, vis),
            EventPhotoRecord("s3", "WhatsApp Images", base + 120, null, null, vis),
            // Event 1 in Sao Paulo
            EventPhotoRecord("e1", "Camera", base + 1000, -23.5505, -46.6333, vis),
            EventPhotoRecord("e2", "Camera", base + 1600, -23.5510, -46.6340, vis),
            EventPhotoRecord("e3", "Camera", base + 2200, -23.5520, -46.6350, vis),
            // Immediate GPS jump to Rio de Janeiro (>350 km away) must split!
            EventPhotoRecord("r1", "Camera", base + 3000, -22.9068, -43.1729, vis),
            EventPhotoRecord("r2", "Camera", base + 3600, -22.9070, -43.1730, vis),
            EventPhotoRecord("r3", "Camera", base + 4200, -22.9075, -43.1735, vis),
        )
        val events = SmartGroupingClusterer.clusterEvents(records, ZoneOffset.UTC)
        assertEquals(2, events.size)
        val rioEvent = events.first()
        val spEvent = events.last()
        assertEquals(setOf("r1", "r2", "r3"), rioEvent.photoUris.toSet())
        assertEquals(setOf("e1", "e2", "e3"), spEvent.photoUris.toSet())
    }

    @Test
    fun blazeFaceGeneratesExact896AnchorsInUnitBounds() {
        val anchors = BlazeFaceDecoder.generateShortRangeAnchors()
        assertEquals(896, anchors.size)
        assertTrue(anchors.all { it.xCenter in 0f..1f && it.yCenter in 0f..1f })
    }

    @Test
    fun blazeFaceDecodesSuppressesOverlapAndEstimatesYaw() {
        val anchors = BlazeFaceDecoder.generateShortRangeAnchors()
        val regs = Array(anchors.size) { FloatArray(16) }
        val scores = Array(anchors.size) { floatArrayOf(-10f) }

        // Anchor 272 (stride 8, center-ish cell 8,8): strong frontal face
        scores[272][0] = 5f
        regs[272] = floatArrayOf(0f, 0f, 40f, 40f, -10f, -5f, 10f, -5f, 0f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)
        // Anchor 273 (same cell): overlapping lower-score duplicate -> must be suppressed by NMS
        scores[273][0] = 3f
        regs[273] = floatArrayOf(1f, 1f, 40f, 40f, -10f, -5f, 10f, -5f, 0f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)
        // Anchor 728 (stride 16, center-ish cell 4,4): distinct turned face -> kept (lower score than 272)
        scores[728][0] = 4f
        regs[728] = floatArrayOf(35f, 35f, 36f, 36f, -9f, -4f, 9f, -4f, 8f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)

        val dets = BlazeFaceDecoder.decodeDetections(regs, scores, anchors, scoreThreshold = 0.65f, iouThreshold = 0.30f)
        assertEquals(2, dets.size)
        val frontalYaw = BlazeFaceDecoder.estimateYawDegrees(dets[0])
        val turnedYaw = BlazeFaceDecoder.estimateYawDegrees(dets[1])
        assertTrue(kotlin.math.abs(frontalYaw) < 2f)
        assertTrue(kotlin.math.abs(turnedYaw) > 30f)
    }
}
