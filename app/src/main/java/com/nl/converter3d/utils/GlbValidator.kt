package com.nl.converter3d.utils

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Validasi header GLB 2.0 (spesifikasi Khronos). Dipakai untuk mengecek hasil export sebelum dinyatakan sukses. */
object GlbValidator {

    sealed class Result {
        object Valid : Result()
        data class Invalid(val reason: String) : Result()
    }

    private const val MAGIC_GLTF = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"

    fun validate(bytes: ByteArray): Result {
        if (bytes.size < 20) return Result.Invalid("File terlalu kecil untuk menjadi GLB")

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (buf.getInt(0) != MAGIC_GLTF) return Result.Invalid("Header 'glTF' tidak ditemukan")

        val version = buf.getInt(4)
        if (version != 2) return Result.Invalid("Versi GLB $version tidak didukung (harus 2)")

        val declaredLength = buf.getInt(8).toLong() and 0xFFFFFFFFL
        if (declaredLength != bytes.size.toLong()) {
            return Result.Invalid("Panjang di header ($declaredLength) tidak sama dengan ukuran file (${bytes.size})")
        }

        val chunkLength = buf.getInt(12).toLong() and 0xFFFFFFFFL
        val chunkType = buf.getInt(16)
        if (chunkType != CHUNK_JSON) return Result.Invalid("Chunk pertama harus berisi JSON")
        if (chunkLength <= 0 || 20L + chunkLength > bytes.size) {
            return Result.Invalid("Panjang chunk JSON tidak valid")
        }
        return Result.Valid
    }
}
