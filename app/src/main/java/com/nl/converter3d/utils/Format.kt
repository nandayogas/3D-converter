package com.nl.converter3d.utils

fun formatSize(bytes: Long?): String {
    if (bytes == null) return "tidak diketahui"
    return when {
        bytes >= 1024L * 1024L -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}
