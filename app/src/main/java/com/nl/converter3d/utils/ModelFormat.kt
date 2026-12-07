package com.nl.converter3d.utils

/** Format impor yang didaftarkan di spesifikasi. Belum tentu semuanya sudah bisa dikonversi. */
enum class ModelFormat(val extensions: List<String>) {
    OBJ(listOf("obj")),
    FBX(listOf("fbx")),
    STL(listOf("stl")),
    DAE(listOf("dae")),
    PLY(listOf("ply")),
    GLTF(listOf("gltf"));

    companion object {
        fun fromFileName(name: String): ModelFormat? {
            val ext = name.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { ext in it.extensions }
        }
    }
}
