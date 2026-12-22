package com.example.foodbill.core.domain.receipt.image

class GrayImage(val width: Int, val height: Int, val pixels: ByteArray) {
    init {
        require(width > 0 && height > 0 && pixels.size == width * height)
    }

    operator fun get(x: Int, y: Int): Int = pixels[y * width + x].toInt() and BYTE_MASK

    fun crop(left: Int, top: Int, cropWidth: Int, cropHeight: Int): GrayImage {
        val result = ByteArray(cropWidth * cropHeight)
        for (y in 0 until cropHeight) {
            System.arraycopy(pixels, (top + y) * width + left, result, y * cropWidth, cropWidth)
        }
        return GrayImage(cropWidth, cropHeight, result)
    }

    fun scaledTo(targetWidth: Int, targetHeight: Int): GrayImage {
        val result = ByteArray(targetWidth * targetHeight)
        val xRatio = width.toFloat() / targetWidth
        val yRatio = height.toFloat() / targetHeight
        for (y in 0 until targetHeight) {
            val sourceY = ((y + HALF) * yRatio - HALF).coerceIn(0f, (height - 1).toFloat())
            val y0 = sourceY.toInt()
            val y1 = minOf(y0 + 1, height - 1)
            val dy = sourceY - y0
            for (x in 0 until targetWidth) {
                val sourceX = ((x + HALF) * xRatio - HALF).coerceIn(0f, (width - 1).toFloat())
                val x0 = sourceX.toInt()
                val x1 = minOf(x0 + 1, width - 1)
                val dx = sourceX - x0
                val top = get(x0, y0) * (1 - dx) + get(x1, y0) * dx
                val bottom = get(x0, y1) * (1 - dx) + get(x1, y1) * dx
                result[y * targetWidth + x] = (top * (1 - dy) + bottom * dy + HALF).toInt().toByte()
            }
        }
        return GrayImage(targetWidth, targetHeight, result)
    }

    companion object {
        const val BYTE_MASK = 0xFF
        const val WHITE = 255
        private const val HALF = 0.5f

        fun fromArgb(width: Int, height: Int, argb: IntArray): GrayImage {
            val pixels = ByteArray(width * height)
            for (index in argb.indices) {
                val color = argb[index]
                val red = color shr RED_SHIFT and BYTE_MASK
                val green = color shr GREEN_SHIFT and BYTE_MASK
                val blue = color and BYTE_MASK
                val luma = red * RED_WEIGHT + green * GREEN_WEIGHT + blue * BLUE_WEIGHT
                pixels[index] = (luma shr WEIGHT_SHIFT).toByte()
            }
            return GrayImage(width, height, pixels)
        }

        private const val RED_SHIFT = 16
        private const val GREEN_SHIFT = 8
        private const val RED_WEIGHT = 77
        private const val GREEN_WEIGHT = 150
        private const val BLUE_WEIGHT = 29
        private const val WEIGHT_SHIFT = 8
    }
}
