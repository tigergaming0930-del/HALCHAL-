package com.example.util

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code matrix generator (Byte mode, Error Correction L).
 * Supports payloads up to 154 bytes (Versions 1..7), covering UPI payment URIs cleanly.
 */
object QrCodeGenerator {

    private val CAPACITY_L = intArrayOf(
        0, 17, 32, 53, 78, 106, 134, 154
    )
    private val TOTAL_CODEWORDS = intArrayOf(
        0, 26, 44, 70, 100, 134, 172, 196
    )
    private val ECC_CODEWORDS_PER_BLOCK = intArrayOf(
        0, 7, 10, 15, 20, 26, 18, 20
    )
    private val NUM_BLOCKS = intArrayOf(
        0, 1, 1, 1, 1, 1, 2, 2
    )
    private val ALIGNMENT_POSITIONS = arrayOf(
        intArrayOf(),
        intArrayOf(),
        intArrayOf(6, 18),
        intArrayOf(6, 22),
        intArrayOf(6, 26),
        intArrayOf(6, 30),
        intArrayOf(6, 34),
        intArrayOf(6, 22, 38)
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(content: String): Array<BooleanArray> {
        val bytes = content.toByteArray(Charsets.UTF_8)
        val version = (1..7).firstOrNull { bytes.size <= CAPACITY_L[it] } ?: 7
        val cappedBytes = if (bytes.size > CAPACITY_L[version]) bytes.copyOf(CAPACITY_L[version]) else bytes
        val size = version * 4 + 17

        val totalCw = TOTAL_CODEWORDS[version]
        val eccPerBlock = ECC_CODEWORDS_PER_BLOCK[version]
        val blocks = NUM_BLOCKS[version]
        val dataCwTotal = totalCw - eccPerBlock * blocks

        // Encode bits: Mode 0100 (Byte), 8-bit char count, payload, terminator, padding
        val bits = mutableListOf<Int>()
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        appendBits(0b0100, 4)
        appendBits(cappedBytes.size, 8)
        for (b in cappedBytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        val maxDataBits = dataCwTotal * 8
        val terminator = minOf(4, maxDataBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val dataBytes = MutableList(bits.size / 8) { idx ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[idx * 8 + b]
            }
            v
        }
        var padToggle = true
        while (dataBytes.size < dataCwTotal) {
            dataBytes.add(if (padToggle) 0xEC else 0x11)
            padToggle = !padToggle
        }

        // Split into blocks & compute Reed-Solomon ECC
        val blockSize = dataCwTotal / blocks
        val dataBlocks = Array(blocks) { i ->
            dataBytes.subList(i * blockSize, (i + 1) * blockSize).toIntArray()
        }
        val eccBlocks = Array(blocks) { i ->
            computeEcc(dataBlocks[i], eccPerBlock)
        }

        val finalStream = mutableListOf<Int>()
        for (col in 0 until blockSize) {
            for (b in 0 until blocks) finalStream.add(dataBlocks[b][col])
        }
        for (col in 0 until eccPerBlock) {
            for (b in 0 until blocks) finalStream.add(eccBlocks[b][col])
        }

        val streamBits = mutableListOf<Int>()
        for (cw in finalStream) {
            for (i in 7 downTo 0) streamBits.add((cw ushr i) and 1)
        }

        // Build matrix
        val matrix = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun setModule(r: Int, c: Int, dark: Boolean, lock: Boolean = true) {
            if (r in 0 until size && c in 0 until size) {
                matrix[r][c] = dark
                if (lock) reserved[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until size || cc !in 0 until size) continue
                    val dark = if (r in 0..6 && c in 0..6) {
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                    } else {
                        false
                    }
                    setModule(rr, cc, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            setModule(6, i, i % 2 == 0)
            setModule(i, 6, i % 2 == 0)
        }

        // Alignment patterns
        val align = ALIGNMENT_POSITIONS[version]
        for (ar in align) {
            for (ac in align) {
                if (reserved[ar][ac]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                        setModule(ar + dr, ac + dc, dark)
                    }
                }
            }
        }

        // Dark module & reserve format info areas
        setModule(size - 8, 8, true)
        for (i in 0..8) {
            if (!reserved[8][i]) reserved[8][i] = true
            if (!reserved[i][8]) reserved[i][8] = true
        }
        for (i in size - 8 until size) {
            reserved[8][i] = true
            reserved[i][8] = true
        }

        // Place data bits in zig-zag
        var bitIdx = 0
        var col = size - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (offset in 0..1) {
                    val c = col - offset
                    if (!reserved[r][c]) {
                        val bit = if (bitIdx < streamBits.size) streamBits[bitIdx++] == 1 else false
                        // Mask 0: (r + c) % 2 == 0
                        val masked = if ((r + c) % 2 == 0) !bit else bit
                        matrix[r][c] = masked
                    }
                }
            }
            col -= 2
            upward = !upward
        }

        // Write format information for EC Level L (01) + Mask 0 (000) -> 15-bit BCH
        val formatBits = computeFormatBits(ecBits = 0b01, maskId = 0b000)
        for (i in 0..5) {
            val dark = ((formatBits ushr (14 - i)) and 1) == 1
            matrix[8][i] = dark
            matrix[size - 1 - i][8] = dark
        }
        matrix[8][7] = ((formatBits ushr (14 - 6)) and 1) == 1
        matrix[size - 7][8] = ((formatBits ushr (14 - 6)) and 1) == 1
        matrix[8][8] = ((formatBits ushr (14 - 7)) and 1) == 1
        matrix[8][size - 8] = ((formatBits ushr (14 - 7)) and 1) == 1
        matrix[7][8] = ((formatBits ushr (14 - 8)) and 1) == 1
        matrix[8][size - 7] = ((formatBits ushr (14 - 8)) and 1) == 1
        for (i in 9..14) {
            val dark = ((formatBits ushr (14 - i)) and 1) == 1
            matrix[14 - i][8] = dark
            matrix[8][size - 15 + i] = dark
        }

        return matrix
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun computeEcc(data: IntArray, eccCount: Int): IntArray {
        var gen = intArrayOf(1)
        for (i in 0 until eccCount) {
            val next = IntArray(gen.size + 1)
            val root = GF_EXP[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }

        val res = IntArray(data.size + eccCount)
        data.copyInto(res)
        for (i in data.indices) {
            val factor = res[i]
            if (factor != 0) {
                for (j in gen.indices) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return res.copyOfRange(data.size, res.size)
    }

    private fun computeFormatBits(ecBits: Int, maskId: Int): Int {
        val data = (ecBits shl 3) or maskId
        var rem = data shl 10
        val poly = 0b10100110111
        for (i in 14 downTo 10) {
            if (((rem ushr i) and 1) != 0) {
                rem = rem xor (poly shl (i - 10))
            }
        }
        val combined = (data shl 10) or rem
        return combined xor 0b101010000010010
    }
}
