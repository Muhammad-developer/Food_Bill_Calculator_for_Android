package com.example.foodbill.core.domain.receipt.image

import kotlin.math.max
import kotlin.math.roundToInt

class ReceiptImageCleaner(
    private val targetWidth: Int = DEFAULT_TARGET_WIDTH,
) {
    fun clean(source: GrayImage): GrayImage {
        val paper = isolatePaper(source)
        val scale = (targetWidth.toFloat() / paper.width).coerceIn(MIN_SCALE, MAX_SCALE)
        val scaled = paper.scaledTo(
            max(1, (paper.width * scale).roundToInt()),
            max(1, (paper.height * scale).roundToInt()),
        )
        val ink = binarize(scaled)
        removeRules(ink, scaled.width, scaled.height)
        removeNoise(ink, scaled.width, scaled.height)
        return toImage(ink, scaled.width, scaled.height)
    }

    internal fun isolatePaper(source: GrayImage): GrayImage {
        val factor = minOf(1f, ANALYSIS_SIDE.toFloat() / max(source.width, source.height))
        val small = source.scaledTo(
            max(1, (source.width * factor).roundToInt()),
            max(1, (source.height * factor).roundToInt()),
        )
        val blurred = boxBlur(boxBlur(small, BLUR_RADIUS), BLUR_RADIUS)
        val threshold = otsu(blurred.pixels)
        val bright = BooleanArray(blurred.pixels.size) {
            (blurred.pixels[it].toInt() and GrayImage.BYTE_MASK) > threshold
        }
        val closed = erode(
            dilate(bright, small.width, small.height, CLOSE_RADIUS),
            small.width,
            small.height,
            CLOSE_RADIUS,
        )
        val paper = largestComponent(closed, small.width, small.height) ?: return source
        if (paper.count { it } < closed.size * MIN_PAPER_SHARE) return source
        val mask = erode(fillHoles(paper, small.width, small.height), small.width, small.height, EDGE_ERODE)

        var left = small.width
        var top = small.height
        var right = -1
        var bottom = -1
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                if (mask[y * small.width + x]) {
                    left = minOf(left, x)
                    top = minOf(top, y)
                    right = max(right, x)
                    bottom = max(bottom, y)
                }
            }
        }
        if (right < left || bottom < top) return source

        val fullLeft = (left / factor).toInt().coerceIn(0, source.width - 1)
        val fullTop = (top / factor).toInt().coerceIn(0, source.height - 1)
        val fullRight = ((right + 1) / factor).toInt().coerceIn(fullLeft + 1, source.width)
        val fullBottom = ((bottom + 1) / factor).toInt().coerceIn(fullTop + 1, source.height)
        val cropped = source.crop(fullLeft, fullTop, fullRight - fullLeft, fullBottom - fullTop)
        val pixels = cropped.pixels.copyOf()
        for (y in 0 until cropped.height) {
            val maskY = ((fullTop + y) * factor).toInt().coerceIn(0, small.height - 1)
            for (x in 0 until cropped.width) {
                val maskX = ((fullLeft + x) * factor).toInt().coerceIn(0, small.width - 1)
                if (!mask[maskY * small.width + maskX]) pixels[y * cropped.width + x] = GrayImage.WHITE.toByte()
            }
        }
        return GrayImage(cropped.width, cropped.height, pixels)
    }

    internal fun binarize(image: GrayImage): BooleanArray {
        val width = image.width
        val height = image.height
        val integral = LongArray((width + 1) * (height + 1))
        for (y in 0 until height) {
            var rowSum = 0L
            for (x in 0 until width) {
                rowSum += image[x, y]
                integral[(y + 1) * (width + 1) + x + 1] = integral[y * (width + 1) + x + 1] + rowSum
            }
        }
        val radius = ADAPTIVE_WINDOW / 2
        return BooleanArray(width * height) { index ->
            val x = index % width
            val y = index / width
            val x0 = max(0, x - radius)
            val y0 = max(0, y - radius)
            val x1 = minOf(width, x + radius + 1)
            val y1 = minOf(height, y + radius + 1)
            val sum = integral[y1 * (width + 1) + x1] - integral[y0 * (width + 1) + x1] -
                integral[y1 * (width + 1) + x0] + integral[y0 * (width + 1) + x0]
            val mean = sum.toDouble() / ((x1 - x0) * (y1 - y0))
            image[x, y] < mean - ADAPTIVE_OFFSET
        }
    }

    internal fun removeRules(ink: BooleanArray, width: Int, height: Int) {
        val rules = BooleanArray(ink.size)
        val minHorizontal = width / RULE_LENGTH_DIVIDER
        for (y in 0 until height) {
            markRuns(width, RULE_GAP, minHorizontal, { ink[y * width + it] }) { from, to ->
                for (x in from..to) {
                    for (dy in -RULE_THICKEN..RULE_THICKEN) {
                        val row = y + dy
                        if (row in 0 until height) rules[row * width + x] = true
                    }
                }
            }
        }
        val minVertical = height / VERTICAL_LENGTH_DIVIDER
        for (x in 0 until width) {
            markRuns(height, 0, minVertical, { ink[it * width + x] }) { from, to ->
                for (y in from..to) {
                    for (dx in -VERTICAL_THICKEN..VERTICAL_THICKEN) {
                        val column = x + dx
                        if (column in 0 until width) rules[y * width + column] = true
                    }
                }
            }
        }
        for (index in ink.indices) if (rules[index]) ink[index] = false
    }

    internal fun removeNoise(ink: BooleanArray, width: Int, height: Int) {
        val visited = BooleanArray(ink.size)
        val stack = IntArray(ink.size)
        val members = IntArray(ink.size)
        var used = 0
        val components = mutableListOf<Component>()
        for (start in ink.indices) {
            if (!ink[start] || visited[start]) continue
            val first = used
            var top = 0
            stack[top++] = start
            visited[start] = true
            var minX = width
            var maxX = -1
            var minY = height
            var maxY = -1
            while (top > 0) {
                val index = stack[--top]
                members[used++] = index
                val x = index % width
                val y = index / width
                minX = minOf(minX, x)
                maxX = max(maxX, x)
                minY = minOf(minY, y)
                maxY = max(maxY, y)
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val nx = x + dx
                        val ny = y + dy
                        if (nx !in 0 until width || ny !in 0 until height) continue
                        val next = ny * width + nx
                        if (ink[next] && !visited[next]) {
                            visited[next] = true
                            stack[top++] = next
                        }
                    }
                }
            }
            components += Component(first, used, minX, minY, maxX, maxY)
        }

        val removed = BooleanArray(components.size) { index ->
            val component = components[index]
            val touchesEdge = component.minX <= EDGE_MARGIN || component.minY <= EDGE_MARGIN ||
                component.maxX >= width - 1 - EDGE_MARGIN || component.maxY >= height - 1 - EDGE_MARGIN
            val flat = component.height <= FLAT_MAX_HEIGHT && component.width >= component.height * FLAT_MIN_ASPECT
            component.size < MIN_COMPONENT_AREA || touchesEdge || flat ||
                component.width > width * MAX_COMPONENT_WIDTH_SHARE
        }
        markDottedLines(components, removed)
        components.forEachIndexed { index, component ->
            if (removed[index]) for (i in component.from until component.to) ink[members[i]] = false
        }
    }

    private fun markDottedLines(components: List<Component>, removed: BooleanArray) {
        val dots = components.indices
            .filter { !removed[it] && components[it].width <= DOT_MAX_WIDTH && components[it].height <= DOT_MAX_HEIGHT }
            .sortedBy { components[it].centerX }
        val chained = BooleanArray(components.size)
        for (start in dots) {
            if (chained[start]) continue
            val chain = mutableListOf(start)
            var last = components[start]
            for (candidate in dots) {
                val next = components[candidate]
                if (next.centerX <= last.centerX || chained[candidate]) continue
                if (next.centerX - last.centerX > DOT_MAX_SPACING) break
                if (kotlin.math.abs(next.centerY - last.centerY) <= DOT_ROW_TOLERANCE) {
                    chain += candidate
                    last = next
                }
            }
            if (chain.size >= DOT_MIN_CHAIN) chain.forEach { chained[it] = true }
        }
        for (index in chained.indices) if (chained[index]) removed[index] = true
    }

    private class Component(val from: Int, val to: Int, val minX: Int, val minY: Int, val maxX: Int, val maxY: Int) {
        val size: Int get() = to - from
        val width: Int get() = maxX - minX + 1
        val height: Int get() = maxY - minY + 1
        val centerX: Int get() = (minX + maxX) / 2
        val centerY: Int get() = (minY + maxY) / 2
    }

    private inline fun markRuns(
        length: Int,
        gap: Int,
        minLength: Int,
        isInk: (Int) -> Boolean,
        onRun: (from: Int, to: Int) -> Unit,
    ) {
        var runStart = -1
        var lastInk = -1
        for (position in 0..length) {
            val inked = position < length && isInk(position)
            if (inked) {
                if (runStart == -1) runStart = position
                lastInk = position
            } else if (runStart != -1 && (position == length || position - lastInk > gap)) {
                if (lastInk - runStart + 1 >= minLength) onRun(runStart, lastInk)
                runStart = -1
            }
        }
    }

    private fun toImage(ink: BooleanArray, width: Int, height: Int): GrayImage =
        GrayImage(width, height, ByteArray(ink.size) { if (ink[it]) 0 else GrayImage.WHITE.toByte() })

    private fun boxBlur(image: GrayImage, radius: Int): GrayImage {
        val width = image.width
        val height = image.height
        val horizontal = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var sum = 0
                var count = 0
                for (dx in -radius..radius) {
                    val nx = x + dx
                    if (nx in 0 until width) {
                        sum += image[nx, y]
                        count++
                    }
                }
                horizontal[y * width + x] = sum / count
            }
        }
        val result = ByteArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var sum = 0
                var count = 0
                for (dy in -radius..radius) {
                    val ny = y + dy
                    if (ny in 0 until height) {
                        sum += horizontal[ny * width + x]
                        count++
                    }
                }
                result[y * width + x] = (sum / count).toByte()
            }
        }
        return GrayImage(width, height, result)
    }

    private fun otsu(pixels: ByteArray): Int {
        val histogram = IntArray(LEVELS)
        for (pixel in pixels) histogram[pixel.toInt() and GrayImage.BYTE_MASK]++
        val total = pixels.size.toDouble()
        val sumAll = histogram.indices.sumOf { it.toDouble() * histogram[it] }
        var sumBackground = 0.0
        var weightBackground = 0.0
        var best = 0.0
        var threshold = LEVELS / 2
        for (level in 0 until LEVELS) {
            weightBackground += histogram[level]
            if (weightBackground == 0.0) continue
            val weightForeground = total - weightBackground
            if (weightForeground == 0.0) break
            sumBackground += level.toDouble() * histogram[level]
            val meanBackground = sumBackground / weightBackground
            val meanForeground = (sumAll - sumBackground) / weightForeground
            val variance = weightBackground * weightForeground * (meanBackground - meanForeground).let { it * it }
            if (variance > best) {
                best = variance
                threshold = level
            }
        }
        return threshold
    }

    private fun dilate(mask: BooleanArray, width: Int, height: Int, radius: Int): BooleanArray =
        morph(mask, width, height, radius, expand = true)

    private fun erode(mask: BooleanArray, width: Int, height: Int, radius: Int): BooleanArray =
        morph(mask, width, height, radius, expand = false)

    private fun morph(mask: BooleanArray, width: Int, height: Int, radius: Int, expand: Boolean): BooleanArray {
        val horizontal = BooleanArray(mask.size) { index ->
            val x = index % width
            val rowStart = index - x
            val from = max(0, x - radius)
            val to = minOf(width - 1, x + radius)
            if (expand) (from..to).any { mask[rowStart + it] } else (from..to).all { mask[rowStart + it] }
        }
        return BooleanArray(mask.size) { index ->
            val x = index % width
            val y = index / width
            val from = max(0, y - radius)
            val to = minOf(height - 1, y + radius)
            if (expand) (from..to).any { horizontal[it * width + x] } else (from..to).all { horizontal[it * width + x] }
        }
    }

    private fun largestComponent(mask: BooleanArray, width: Int, height: Int): BooleanArray? {
        val labels = IntArray(mask.size)
        val stack = IntArray(mask.size)
        var bestLabel = 0
        var bestSize = 0
        var label = 0
        for (start in mask.indices) {
            if (!mask[start] || labels[start] != 0) continue
            label++
            var size = 0
            var top = 0
            stack[top++] = start
            labels[start] = label
            while (top > 0) {
                val index = stack[--top]
                size++
                val x = index % width
                val y = index / width
                if (x > 0) top = visit(mask, labels, stack, top, index - 1, label)
                if (x < width - 1) top = visit(mask, labels, stack, top, index + 1, label)
                if (y > 0) top = visit(mask, labels, stack, top, index - width, label)
                if (y < height - 1) top = visit(mask, labels, stack, top, index + width, label)
            }
            if (size > bestSize) {
                bestSize = size
                bestLabel = label
            }
        }
        return if (bestLabel == 0) null else BooleanArray(mask.size) { labels[it] == bestLabel }
    }

    private fun visit(mask: BooleanArray, labels: IntArray, stack: IntArray, top: Int, index: Int, label: Int): Int {
        if (!mask[index] || labels[index] != 0) return top
        labels[index] = label
        stack[top] = index
        return top + 1
    }

    private fun fillHoles(mask: BooleanArray, width: Int, height: Int): BooleanArray {
        val outside = BooleanArray(mask.size)
        val stack = IntArray(mask.size)
        var top = 0
        fun seed(index: Int) {
            if (!mask[index] && !outside[index]) {
                outside[index] = true
                stack[top++] = index
            }
        }
        for (x in 0 until width) {
            seed(x)
            seed((height - 1) * width + x)
        }
        for (y in 0 until height) {
            seed(y * width)
            seed(y * width + width - 1)
        }
        while (top > 0) {
            val index = stack[--top]
            val x = index % width
            val y = index / width
            if (x > 0) seed(index - 1)
            if (x < width - 1) seed(index + 1)
            if (y > 0) seed(index - width)
            if (y < height - 1) seed(index + width)
        }
        return BooleanArray(mask.size) { !outside[it] }
    }

    private companion object {
        const val DEFAULT_TARGET_WIDTH = 1800
        const val MIN_SCALE = 0.5f
        const val MAX_SCALE = 2.5f
        const val ANALYSIS_SIDE = 800
        const val BLUR_RADIUS = 3
        const val CLOSE_RADIUS = 7
        const val EDGE_ERODE = 3
        const val MIN_PAPER_SHARE = 0.15
        const val ADAPTIVE_WINDOW = 51
        const val ADAPTIVE_OFFSET = 15
        const val RULE_GAP = 8
        const val RULE_LENGTH_DIVIDER = 12
        const val RULE_THICKEN = 2
        const val VERTICAL_LENGTH_DIVIDER = 20
        const val VERTICAL_THICKEN = 3
        const val MIN_COMPONENT_AREA = 12
        const val EDGE_MARGIN = 2
        const val MAX_COMPONENT_WIDTH_SHARE = 0.5
        const val DOT_MAX_WIDTH = 18
        const val FLAT_MAX_HEIGHT = 8
        const val FLAT_MIN_ASPECT = 8
        const val DOT_MAX_HEIGHT = 12
        const val DOT_MAX_SPACING = 30
        const val DOT_ROW_TOLERANCE = 4
        const val DOT_MIN_CHAIN = 6
        const val LEVELS = 256
    }
}
