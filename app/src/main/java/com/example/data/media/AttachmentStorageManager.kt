package com.example.data.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.data.local.entity.AttachmentEntity
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class AttachmentStorageManager(private val context: Context) {

    private val attachmentsDir: File
        get() = File(context.filesDir, "attachments").apply { if (!exists()) mkdirs() }

    private var activeRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartedAt: Long = 0L
    private var activePlayer: MediaPlayer? = null

    fun copyPickedMediaToPrivateStorage(uri: Uri, mediaType: String): AttachmentEntity? {
        return runCatching {
            val displayName = resolveDisplayName(uri) ?: "${mediaType.lowercase()}_${System.currentTimeMillis()}"
            val extension = when {
                displayName.contains(".") -> displayName.substringAfterLast(".", "bin")
                mediaType == "VIDEO" -> "mp4"
                mediaType == "AUDIO" -> "m4a"
                else -> "jpg"
            }
            val destFile = File(attachmentsDir, "${UUID.randomUUID()}.$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            AttachmentEntity(
                ownerType = "PENDING",
                ownerId = 0L,
                mediaType = mediaType,
                filePath = destFile.absolutePath,
                displayName = displayName,
                sizeBytes = destFile.length()
            )
        }.getOrNull()
    }

    fun startVoiceRecording(): Result<File> {
        return runCatching {
            stopVoiceRecordingInternal(discard = true)
            val dest = File(attachmentsDir, "voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(dest.absolutePath)
                prepare()
                start()
            }
            activeRecorder = recorder
            recordingFile = dest
            recordingStartedAt = System.currentTimeMillis()
            dest
        }
    }

    fun stopVoiceRecording(): AttachmentEntity? {
        val file = recordingFile ?: return null
        val duration = (System.currentTimeMillis() - recordingStartedAt).coerceAtLeast(1000L)
        stopVoiceRecordingInternal(discard = false)
        return if (file.exists() && file.length() > 0L) {
            AttachmentEntity(
                ownerType = "PENDING",
                ownerId = 0L,
                mediaType = "AUDIO",
                filePath = file.absolutePath,
                displayName = "Voice note (${duration / 1000}s)",
                sizeBytes = file.length(),
                durationMs = duration
            )
        } else {
            null
        }
    }

    private fun stopVoiceRecordingInternal(discard: Boolean) {
        runCatching {
            activeRecorder?.stop()
        }
        runCatching {
            activeRecorder?.release()
        }
        activeRecorder = null
        if (discard) {
            recordingFile?.delete()
        }
        recordingFile = null
    }

    fun playAudio(filePath: String, onCompletion: () -> Unit): Boolean {
        stopAudio()
        return runCatching {
            val file = File(filePath)
            if (!file.exists()) return false
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                setOnCompletionListener {
                    stopAudio()
                    onCompletion()
                }
                prepare()
                start()
            }
            activePlayer = player
            true
        }.getOrDefault(false)
    }

    fun stopAudio() {
        runCatching { activePlayer?.stop() }
        runCatching { activePlayer?.release() }
        activePlayer = null
    }

    fun calculateAttachmentsSizeBytes(): Long {
        return attachmentsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun calculateCacheSizeBytes(): Long {
        return context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearCache(): Long {
        val before = calculateCacheSizeBytes()
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        return before
    }

    fun deleteAllAttachmentFiles() {
        attachmentsDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }
}
