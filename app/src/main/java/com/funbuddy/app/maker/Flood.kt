package com.funbuddy.app.maker

/**
 * Tap Erase: clears the connected patch around ([x], [y]) whose color is close to the touched one.
 * [mask] holds one byte per pixel, 0 for removed, in rows of [stride] bytes. [tolerance] is the
 * average difference allowed per color channel, 0..255. Returns how many pixels were cleared.
 */
fun floodErase(pixels: IntArray, mask: ByteArray, width: Int, height: Int, stride: Int, x: Int, y: Int, tolerance: Int): Int {
    if (x !in 0 until width || y !in 0 until height || mask[y * stride + x] == 0.toByte()) return 0
    val seed = pixels[y * width + x]
    val limit = 3 * tolerance * tolerance
    // A pixel is cleared when it is queued, so it is queued once and this size is always enough.
    val queue = IntArray(width * height)
    var count = 0
    fun visit(px: Int, py: Int) {
        if (px !in 0 until width || py !in 0 until height) return
        val at = py * stride + px
        if (mask[at] == 0.toByte() || distance(pixels[py * width + px], seed) > limit) return
        mask[at] = 0
        queue[count++] = py * width + px
    }
    visit(x, y)
    var next = 0
    while (next < count) {
        val px = queue[next] % width
        val py = queue[next++] / width
        visit(px - 1, py)
        visit(px + 1, py)
        visit(px, py - 1)
        visit(px, py + 1)
    }
    return count
}

private fun distance(a: Int, b: Int): Int {
    val red = (a shr 16 and 255) - (b shr 16 and 255)
    val green = (a shr 8 and 255) - (b shr 8 and 255)
    val blue = (a and 255) - (b and 255)
    return red * red + green * green + blue * blue
}
