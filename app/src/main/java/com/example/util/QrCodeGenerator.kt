package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/**
 * Self-contained ISO/IEC 18004 QR Code encoder (Byte mode, Error Correction Level M, Versions 1..10).
 * Zero external dependencies — generates crisp, real, scannable QR codes offline.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCw: Int,
        val group2Blocks: Int = 0,
        val group2DataCw: Int = 0,
        val alignmentCoords: IntArray = intArrayOf()
    )

    // ISO/IEC 18004 Table 9 for Error Correction Level M
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 16, 10, 1, 16, alignmentCoords = intArrayOf()),
        VersionSpec(2, 28, 16, 1, 28, alignmentCoords = intArrayOf(6, 18)),
        VersionSpec(3, 44, 26, 1, 44, alignmentCoords = intArrayOf(6, 22)),
        VersionSpec(4, 64, 18, 2, 32, alignmentCoords = intArrayOf(6, 26)),
        VersionSpec(5, 86, 24, 2, 43, alignmentCoords = intArrayOf(6, 30)),
        VersionSpec(6, 108, 16, 4, 27, alignmentCoords = intArrayOf(6, 34)),
        VersionSpec(7, 124, 18, 4, 31, alignmentCoords = intArrayOf(6, 22, 38)),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, alignmentCoords = intArrayOf(6, 24, 42)),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, alignmentCoords = intArrayOf(6, 26, 46)),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, alignmentCoords = intArrayOf(6, 28, 50))
    )

    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val factor = intArrayOf(1, gfExp[i])
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                for (k in factor.indices) {
                    next[j + k] = next[j + k] xor gfMul(poly[j], factor[k])
                }
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeRemainder(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val result = IntArray(ecLen)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, ecLen - 1)
            result[ecLen - 1] = 0
            for (i in 0 until ecLen) {
                result[i] = result[i] xor gfMul(gen[i + 1], factor)
            }
        }
        return result
    }

    fun encodeToBitmap(
        content: String,
        sizePx: Int = 720,
        quietZoneModules: Int = 4,
        foregroundColor: Int = Color.parseColor("#0F172A"),
        backgroundColor: Int = Color.WHITE
    ): Bitmap? {
        val matrix = encodeToMatrix(content) ?: return null
        val moduleCount = matrix.size
        val totalModules = moduleCount + quietZoneModules * 2
        val scale = (sizePx / totalModules).coerceAtLeast(1)
        val bitmapSize = totalModules * scale

        val pixels = IntArray(bitmapSize * bitmapSize) { backgroundColor }
        for (r in 0 until moduleCount) {
            val pyBase = (r + quietZoneModules) * scale
            for (c in 0 until moduleCount) {
                if (matrix[r][c]) {
                    val pxBase = (c + quietZoneModules) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (pyBase + dy) * bitmapSize + pxBase
                        for (dx in 0 until scale) {
                            pixels[rowOffset + dx] = foregroundColor
                        }
                    }
                }
            }
        }
        return Bitmap.createBitmap(pixels, bitmapSize, bitmapSize, Bitmap.Config.ARGB_8888)
    }

    fun encodeToMatrix(content: String): Array<BooleanArray>? {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { spec ->
            val countBits = if (spec.version <= 9) 8 else 16
            val neededBits = 4 + countBits + rawBytes.size * 8
            neededBits <= spec.totalDataCodewords * 8
        } ?: return null

        val dataCodewords = buildDataCodewords(rawBytes, spec)
        val finalCodewords = interleaveWithEcc(dataCodewords, spec)
        val size = 17 + spec.version * 4

        val base = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        placeFinderPatterns(base, isFunction, size)
        placeAlignmentPatterns(base, isFunction, spec.alignmentCoords)
        placeTimingPatterns(base, isFunction, size)
        placeDarkModule(base, isFunction, spec.version)
        reserveFormatInfo(isFunction, size)
        if (spec.version >= 7) {
            placeVersionInfo(base, isFunction, spec.version, size)
        }
        placeDataBits(base, isFunction, finalCodewords, size)

        var bestMask = 0
        var bestScore = Int.MAX_VALUE
        var bestMatrix = base
        for (mask in 0..7) {
            val candidate = applyMask(base, isFunction, mask, size)
            placeFormatInfo(candidate, mask, size)
            val score = computePenalty(candidate, size)
            if (score < bestScore) {
                bestScore = score
                bestMask = mask
                bestMatrix = candidate
            }
        }
        // Keep bestMask referenced cleanly
        placeFormatInfo(bestMatrix, bestMask, size)
        return bestMatrix
    }

    private fun buildDataCodewords(rawBytes: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Boolean>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                bits.add(((value ushr i) and 1) != 0)
            }
        }
        // Mode indicator: Byte = 0100
        appendBits(0b0100, 4)
        // Character count indicator
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(rawBytes.size, countBits)
        // Byte data
        for (b in rawBytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        // Terminator (up to 4 zeros)
        val capacityBits = spec.totalDataCodewords * 8
        val terminator = (capacityBits - bits.size).coerceAtMost(4)
        appendBits(0, terminator)
        // Byte align
        while (bits.size % 8 != 0) bits.add(false)
        // Pad codewords 0xEC, 0x11
        val pads = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < capacityBits) {
            appendBits(pads[padIdx % 2], 8)
            padIdx++
        }
        return IntArray(spec.totalDataCodewords) { i ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or if (bits[i * 8 + b]) 1 else 0
            }
            v
        }
    }

    private fun interleaveWithEcc(data: IntArray, spec: VersionSpec): IntArray {
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()
        var offset = 0
        repeat(spec.group1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group1DataCw)
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, spec.ecCodewordsPerBlock))
            offset += spec.group1DataCw
        }
        repeat(spec.group2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group2DataCw)
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, spec.ecCodewordsPerBlock))
            offset += spec.group2DataCw
        }

        val maxDataLen = dataBlocks.maxOf { it.size }
        val result = ArrayList<Int>(data.size + ecBlocks.sumOf { it.size })
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) result.add(block[i])
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (block in ecBlocks) {
                result.add(block[i])
            }
        }
        return result.toIntArray()
    }

    private fun setFunction(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        r: Int,
        c: Int,
        dark: Boolean
    ) {
        matrix[r][c] = dark
        isFunction[r][c] = true
    }

    private fun placeFinderPatterns(matrix: Array<BooleanArray>, isFunction: Array<BooleanArray>, size: Int) {
        val origins = listOf(0 to 0, 0 to (size - 7), (size - 7) to 0)
        for ((sr, sc) in origins) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = sr + dr
                    val c = sc + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val dark = dr in 0..6 && dc in 0..6 && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setFunction(matrix, isFunction, r, c, dark)
                }
            }
        }
    }

    private fun placeAlignmentPatterns(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        coords: IntArray
    ) {
        if (coords.isEmpty()) return
        for (r in coords) {
            for (c in coords) {
                if (isFunction[r][c]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = maxOf(abs(dr), abs(dc)) != 1
                        setFunction(matrix, isFunction, r + dr, c + dc, dark)
                    }
                }
            }
        }
    }

    private fun placeTimingPatterns(matrix: Array<BooleanArray>, isFunction: Array<BooleanArray>, size: Int) {
        for (i in 8 until size - 8) {
            val dark = (i % 2) == 0
            if (!isFunction[6][i]) setFunction(matrix, isFunction, 6, i, dark)
            if (!isFunction[i][6]) setFunction(matrix, isFunction, i, 6, dark)
        }
    }

    private fun placeDarkModule(matrix: Array<BooleanArray>, isFunction: Array<BooleanArray>, version: Int) {
        setFunction(matrix, isFunction, 4 * version + 9, 8, true)
    }

    private fun reserveFormatInfo(isFunction: Array<BooleanArray>, size: Int) {
        for (i in 0..8) {
            isFunction[8][i] = true
            isFunction[i][8] = true
        }
        for (i in 0..7) {
            isFunction[8][size - 1 - i] = true
        }
        for (i in 0..6) {
            isFunction[size - 1 - i][8] = true
        }
    }

    private fun placeVersionInfo(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        version: Int,
        size: Int
    ) {
        var rem = version shl 12
        for (i in 5 downTo 0) {
            if ((rem ushr (i + 12)) and 1 != 0) {
                rem = rem xor (0x1F25 shl i)
            }
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = ((bits ushr i) and 1) != 0
            val a = size - 11 + (i % 3)
            val b = i / 3
            setFunction(matrix, isFunction, b, a, dark)
            setFunction(matrix, isFunction, a, b, dark)
        }
    }

    private fun placeDataBits(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        codewords: IntArray,
        size: Int
    ) {
        val totalBits = codewords.size * 8
        var bitIdx = 0
        var upward = true
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val c = right - dx
                    if (!isFunction[r][c]) {
                        val dark = if (bitIdx < totalBits) {
                            ((codewords[bitIdx ushr 3] ushr (7 - (bitIdx and 7))) and 1) != 0
                        } else {
                            false
                        }
                        matrix[r][c] = dark
                        bitIdx++
                    }
                }
            }
            upward = !upward
            right -= 2
        }
    }

    private fun applyMask(
        base: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        mask: Int,
        size: Int
    ): Array<BooleanArray> {
        return Array(size) { r ->
            BooleanArray(size) { c ->
                val v = base[r][c]
                if (isFunction[r][c]) {
                    v
                } else {
                    val invert = when (mask) {
                        0 -> (r + c) % 2 == 0
                        1 -> r % 2 == 0
                        2 -> c % 3 == 0
                        3 -> (r + c) % 3 == 0
                        4 -> ((r / 2) + (c / 3)) % 2 == 0
                        5 -> ((r * c) % 2) + ((r * c) % 3) == 0
                        6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
                        else -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
                    }
                    if (invert) !v else v
                }
            }
        }
    }

    private fun placeFormatInfo(matrix: Array<BooleanArray>, mask: Int, size: Int) {
        // Error correction level M = 00
        val data = (0b00 shl 3) or mask
        var rem = data shl 10
        for (i in 4 downTo 0) {
            if ((rem ushr (i + 10)) and 1 != 0) {
                rem = rem xor (0x537 shl i)
            }
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        fun bitAt(i: Int): Boolean = ((bits ushr i) and 1) != 0

        // Copy 1 (around top-left finder)
        for (i in 0..5) matrix[8][i] = bitAt(14 - i)
        matrix[8][7] = bitAt(8)
        matrix[8][8] = bitAt(7)
        matrix[7][8] = bitAt(6)
        for (i in 0..5) matrix[5 - i][8] = bitAt(5 - i)

        // Copy 2 (top-right and bottom-left)
        for (i in 0..6) matrix[size - 1 - i][8] = bitAt(14 - i)
        for (i in 0..7) matrix[8][size - 8 + i] = bitAt(7 - i)
    }

    private fun computePenalty(m: Array<BooleanArray>, size: Int): Int {
        var penalty = 0
        // Rule 1: 5+ consecutive modules in row/col
        for (r in 0 until size) {
            var run = 1
            for (c in 1 until size) {
                if (m[r][c] == m[r][c - 1]) {
                    run++
                } else {
                    if (run >= 5) penalty += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) penalty += 3 + (run - 5)
        }
        for (c in 0 until size) {
            var run = 1
            for (r in 1 until size) {
                if (m[r][c] == m[r - 1][c]) {
                    run++
                } else {
                    if (run >= 5) penalty += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) penalty += 3 + (run - 5)
        }
        // Rule 2: 2x2 blocks
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val v = m[r][c]
                if (m[r][c + 1] == v && m[r + 1][c] == v && m[r + 1][c + 1] == v) {
                    penalty += 3
                }
            }
        }
        // Rule 4: dark module ratio
        var darkCount = 0
        for (r in 0 until size) {
            for (c in 0 until size) if (m[r][c]) darkCount++
        }
        val pct = darkCount * 100 / (size * size)
        val fiveStep = abs(pct - 50) / 5
        penalty += fiveStep * 10
        return penalty
    }
}
