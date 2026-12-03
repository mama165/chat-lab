package com.example.fetchy.prototype

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * The album as a short vertical video (720 × 1280, 30 images per second, H.264 in MP4), made on the phone:
 * a title card, then each photo with a slow zoom and pan, its title, date and place, a cross-fade, and an end card.
 * Every frame is drawn on a bitmap, turned into YUV and given to the encoder with its exact time, so the video
 * plays at the right speed however long the drawing takes.
 */
class AlbumVideo(private val context: Context, private val memories: List<Memory>) {
    val width = 720
    val height = 1280
    val plan = VideoPlan(memories.size)

    private val frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(frame)
    private val pixels = IntArray(width * height)
    private val photos = memories.map { SamplePhotos.bitmap(context, it.asset) }

    private val serif = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val sans = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)

    private val night = Color.rgb(11, 15, 26)
    private val gold = Color.rgb(233, 196, 106)
    private val ink = Color.rgb(244, 241, 234)
    private val muted = Color.rgb(154, 163, 181)

    /**
     * Encodes the whole video into [output]. [onFrame] gets the progress (0..1) and, now and then, the frame just
     * drawn, to show it while it works. Returns the length in seconds.
     */
    fun encode(output: File, onFrame: (Float, Bitmap?) -> Unit): Float {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, plan.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var track = -1
        var muxing = false
        val info = MediaCodec.BufferInfo()
        val total = plan.frames
        var next = 0
        var inputDone = false
        try {
            while (true) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        if (next >= total) {
                            codec.queueInputBuffer(inIndex, 0, 0, timeOf(next), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            draw(next)
                            // The size to queue is the whole buffer: its rows can be wider than the picture.
                            val capacity = codec.getInputBuffer(inIndex)?.capacity() ?: (width * height * 3 / 2)
                            val image = codec.getInputImage(inIndex) ?: error("Cet encodeur ne donne pas d'image d'entrée")
                            frame.getPixels(pixels, 0, width, 0, 0, width, height)
                            Yuv.write(pixels, width, height, image)
                            codec.queueInputBuffer(inIndex, 0, capacity, timeOf(next), 0)
                            next++
                            onFrame(next.toFloat() / total, if (next % 6 == 0) frame else null)
                        }
                    }
                }
                val outIndex = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxing = true
                    }
                    outIndex >= 0 -> {
                        val data = codec.getOutputBuffer(outIndex)
                        val config = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                        if (data != null && info.size > 0 && muxing && !config) {
                            data.position(info.offset)
                            data.limit(info.offset + info.size)
                            muxer.writeSampleData(track, data, info)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
            if (muxing) runCatching { muxer.stop() }
            muxer.release()
        }
        return plan.totalSeconds
    }

    private fun timeOf(frame: Int): Long = frame * 1_000_000L / plan.fps

    /** Draws one frame of the plan on [frame]. */
    fun draw(index: Int): Bitmap {
        when (val shot = plan.shot(index)) {
            is VideoPlan.Shot.Title -> drawTitle(shot.progress)
            is VideoPlan.Shot.Photo -> {
                if (shot.index > 0 && shot.fadeIn < 1f) {
                    // The end of the previous photo, under the new one that fades in.
                    drawPhoto(shot.index - 1, 1f + shot.progress * 0.2f, 255)
                    drawPhoto(shot.index, shot.progress, (shot.fadeIn * 255).toInt())
                } else {
                    drawPhoto(shot.index, shot.progress, 255)
                }
                drawCaption(shot.index, shot.progress)
                drawStoryBar(shot.index, shot.progress)
            }
            is VideoPlan.Shot.End -> drawEnd(shot.progress)
        }
        return frame
    }

    private fun ease(t: Float): Float = (1f - (1f - t.coerceIn(0f, 1f)).let { it * it * it })

    private fun drawTitle(t: Float) {
        canvas.drawColor(night)
        // A soft collage of three photos, behind, that slowly drifts up.
        val alpha = (ease(t) * 90).toInt()
        listOf(0, memories.size / 2, memories.size - 1).distinct().forEachIndexed { k, i ->
            val w = width * 0.46f
            val h = w * 1.5f
            val x = width * (0.04f + k * 0.26f)
            val y = height * 0.08f + k * 70f - t * 60f
            paint.alpha = alpha
            canvas.save()
            canvas.rotate((k - 1) * 6f, x + w / 2, y + h / 2)
            cover(photos[i], RectF(x, y, x + w, y + h), 1f, 0f)
            canvas.restore()
        }
        paint.alpha = 255
        val shade = Paint().apply {
            shader = LinearGradient(0f, height * 0.3f, 0f, height * 0.75f, Color.argb(0, 11, 15, 26), night, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shade)
        val rise = (1f - ease(t)) * 40f
        text.typeface = serif
        text.textSize = 84f
        text.color = ink
        text.alpha = (ease(t * 1.4f) * 255).toInt()
        text.textAlign = Paint.Align.CENTER
        canvas.drawText("Mon année", width / 2f, height * 0.70f + rise, text)
        text.textSize = 140f
        text.color = gold
        text.alpha = (ease(t * 1.4f) * 255).toInt()
        canvas.drawText("${SampleYear.YEAR}", width / 2f, height * 0.70f + 150f + rise, text)
        text.typeface = sans
        text.textSize = 30f
        text.color = muted
        text.alpha = (ease((t - 0.3f) * 1.6f) * 255).toInt()
        val photosCount = memories.sumOf { it.sameDay }
        canvas.drawText("${memories.size} moments · $photosCount photos", width / 2f, height * 0.70f + 230f, text)
        text.alpha = 255
    }

    private fun drawPhoto(i: Int, t: Float, alpha: Int) {
        if (alpha >= 255) canvas.drawColor(night)
        paint.alpha = alpha
        // Ken Burns: a slow zoom, and a pan that changes side from one photo to the next.
        val zoom = 1.06f + 0.12f * t
        val pan = (if (i % 2 == 0) -1f else 1f) * (t - 0.5f) * 0.06f
        cover(photos[i], RectF(0f, 0f, width.toFloat(), height.toFloat()), zoom, pan)
        paint.alpha = 255
    }

    /** Draws [bitmap] so it covers [dest], zoomed and panned (pan from -1 to 1 of the spare width). */
    private fun cover(bitmap: Bitmap, dest: RectF, zoom: Float, pan: Float) {
        val scale = max(dest.width() / bitmap.width, dest.height() / bitmap.height) * zoom
        val w = bitmap.width * scale
        val h = bitmap.height * scale
        val left = dest.left + (dest.width() - w) / 2 + pan * dest.width()
        val top = dest.top + (dest.height() - h) / 2
        canvas.save()
        canvas.clipRect(dest)
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + w, top + h), paint)
        canvas.restore()
    }

    private fun drawCaption(i: Int, t: Float) {
        val memory = memories[i]
        val shade = Paint().apply {
            shader = LinearGradient(0f, height * 0.55f, 0f, height.toFloat(), Color.argb(0, 0, 0, 0), Color.argb(200, 0, 0, 0), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, height * 0.55f, width.toFloat(), height.toFloat(), shade)
        val appear = ease((t - 0.12f) * 3f)
        val slide = (1f - appear) * 30f
        text.textAlign = Paint.Align.LEFT
        text.typeface = sansBold
        text.textSize = 26f
        text.color = gold
        text.alpha = (appear * 255).toInt()
        canvas.drawText(memory.date.long().uppercase(), 56f, height - 250f + slide, text)
        text.typeface = serif
        text.textSize = 64f
        // A long title gets smaller rather than leave the picture.
        val room = width - 112f
        val measured = text.measureText(memory.title)
        if (measured > room) text.textSize = 64f * room / measured
        text.color = ink
        text.alpha = (appear * 255).toInt()
        canvas.drawText(memory.title, 56f, height - 180f + slide, text)
        text.typeface = sans
        text.textSize = 30f
        text.color = Color.rgb(220, 224, 232)
        text.alpha = (ease((t - 0.25f) * 3f) * 255).toInt()
        val line = "${memory.place} · ${memory.sameDay} photos ce jour-là"
        val lineWidth = text.measureText(line)
        if (lineWidth > room) text.textSize = 30f * room / lineWidth
        canvas.drawText(line, 56f, height - 128f + slide, text)
        text.alpha = 255
    }

    /** A thin bar on top, one segment per photo, as in stories. */
    private fun drawStoryBar(i: Int, t: Float) {
        val n = memories.size
        val gap = 8f
        val margin = 40f
        val segment = (width - margin * 2 - gap * (n - 1)) / n
        val y = 60f
        val bar = Paint(Paint.ANTI_ALIAS_FLAG)
        for (k in 0 until n) {
            val x = margin + k * (segment + gap)
            bar.color = Color.argb(90, 255, 255, 255)
            canvas.drawRoundRect(RectF(x, y, x + segment, y + 6f), 3f, 3f, bar)
            val fill = when {
                k < i -> 1f
                k == i -> t
                else -> 0f
            }
            if (fill > 0f) {
                bar.color = Color.WHITE
                canvas.drawRoundRect(RectF(x, y, x + segment * fill, y + 6f), 3f, 3f, bar)
            }
        }
    }

    private fun drawEnd(t: Float) {
        canvas.drawColor(night)
        val a = (ease(t * 2f) * 255).toInt()
        text.textAlign = Paint.Align.CENTER
        text.typeface = serif
        text.textSize = 56f
        text.color = ink
        text.alpha = a
        canvas.drawText("À l'année prochaine", width / 2f, height * 0.47f, text)
        text.typeface = sans
        text.textSize = 28f
        text.color = gold
        text.alpha = a
        canvas.drawText("Fait avec Fetchy, sans quitter le téléphone", width / 2f, height * 0.47f + 70f, text)
        text.alpha = 255
    }

    companion object {
        /**
         * Copies the finished video to Films/Fetchy, where the gallery finds it, and gives its address.
         * Before Android 10 the file stays in the app's own Movies folder and null is returned.
         */
        fun publish(context: Context, file: File): Uri? {
            if (Build.VERSION.SDK_INT < 29) {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return null
                file.copyTo(File(dir, file.name), overwrite = true)
                return null
            }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Fetchy")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri
        }
    }
}

/** From ARGB pixels to the YUV 4:2:0 planes of an encoder image, whatever their strides. */
object Yuv {
    fun write(argb: IntArray, width: Int, height: Int, image: android.media.Image) {
        val planes = image.planes
        val yPlane = planes[0]
        val yBuffer = yPlane.buffer
        val yRow = yPlane.rowStride
        val yStep = yPlane.pixelStride
        val row = ByteArray(width)
        for (j in 0 until height) {
            val base = j * width
            for (i in 0 until width) row[i] = luma(argb[base + i]).toByte()
            if (yStep == 1) {
                yBuffer.position(j * yRow)
                yBuffer.put(row)
            } else {
                for (i in 0 until width) yBuffer.put(j * yRow + i * yStep, row[i])
            }
        }
        val u = planes[1]
        val v = planes[2]
        val uBuffer = u.buffer
        val vBuffer = v.buffer
        for (j in 0 until height / 2) {
            for (i in 0 until width / 2) {
                // The mean colour of the 2 × 2 block.
                val p = argb[(j * 2) * width + i * 2]
                val q = argb[(j * 2) * width + min(i * 2 + 1, width - 1)]
                val r = argb[min(j * 2 + 1, height - 1) * width + i * 2]
                val s = argb[min(j * 2 + 1, height - 1) * width + min(i * 2 + 1, width - 1)]
                val red = (((p shr 16) and 255) + ((q shr 16) and 255) + ((r shr 16) and 255) + ((s shr 16) and 255)) / 4
                val green = (((p shr 8) and 255) + ((q shr 8) and 255) + ((r shr 8) and 255) + ((s shr 8) and 255)) / 4
                val blue = ((p and 255) + (q and 255) + (r and 255) + (s and 255)) / 4
                uBuffer.put(j * u.rowStride + i * u.pixelStride, chromaU(red, green, blue).toByte())
                vBuffer.put(j * v.rowStride + i * v.pixelStride, chromaV(red, green, blue).toByte())
            }
        }
    }

    /** BT.601, limited range, as the encoders expect. */
    fun luma(argb: Int): Int {
        val r = (argb shr 16) and 255
        val g = (argb shr 8) and 255
        val b = argb and 255
        return ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
    }

    fun chromaU(r: Int, g: Int, b: Int): Int = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
    fun chromaV(r: Int, g: Int, b: Int): Int = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
}
