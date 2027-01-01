package com.capixabaapps.dsxtrose.core

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

// A URI permanece estável ao reimportar a mesma entrada, mesmo com outro ID Room.
fun romSaveKey(uri: String, entry: String?, crc: Int): String {
    val identity = "$uri\u0000${entry.orEmpty()}\u0000$crc"
    return MessageDigest.getInstance("SHA-256").digest(identity.toByteArray())
        .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
}

internal fun atomicWrite(target: File, write: (FileOutputStream) -> Unit) {
    val dir = requireNotNull(target.parentFile)
    check(dir.isDirectory || dir.mkdirs())
    val temp = File.createTempFile("dsx", ".tmp", dir)
    try {
        FileOutputStream(temp).use {
            write(it)
            it.fd.sync()
        }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING)
    } finally {
        temp.delete()
    }
}

internal fun writeSnapshot(target: File, bytes: ByteArray) {
    val input = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    require(input.remaining() >= 16 && input.int == 0x54535344) { "Cabeçalho DSST inválido" }
    require(input.int > 0 && input.getInt(8) == 0x44414548) { "Estado sem HEAD" }
    while (input.hasRemaining()) {
        require(input.remaining() >= 8) { "Bloco DSST incompleto" }
        input.int // tag
        val length = input.int
        require(length in 0..input.remaining()) { "Estado truncado" }
        input.position(input.position() + length)
    }
    atomicWrite(target) { it.write(bytes) }
}

internal fun migrateBattery(dir: File, code: String, key: String) {
    if (code.isBlank() || '/' in code || '\\' in code || '\u0000' in code) return
    for (suffix in listOf(".sav", ".sav.bak")) {
        val old = File(dir, code + suffix)
        val dest = File(dir, key + suffix)
        if (old.isFile && old.length() > 0 && !dest.exists()) {
            atomicWrite(dest) { out -> old.inputStream().use { it.copyTo(out) } }
        }
    }
}

internal fun writeBattery(file: File, data: ByteArray) {
    require(data.isNotEmpty())
    if (file.length() > 0) {
        atomicWrite(File(file.path + ".bak")) { out -> file.inputStream().use { it.copyTo(out) } }
    }
    atomicWrite(file) { it.write(data) }
}

// Nunca iniciar uma bateria nova sobre um arquivo danificado ou backup órfão.
internal fun readBattery(file: File): ByteArray? {
    if (!file.exists() && !File(file.path + ".bak").exists()) return null
    check(file.isFile && file.length() > 0) {
        "Save ausente ou vazio. Confira o backup .sav.bak antes de continuar."
    }
    return file.readBytes().also { check(it.isNotEmpty()) { "Save vazio" } }
}
