package com.aleister09.challenge.core.data.file

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Replaces the file in one step, so that closing the app halfway cannot damage it. */
@Throws(IOException::class)
internal fun File.replaceContents(bytes: ByteArray) {
    val temporary = File("$path.tmp")
    temporary.writeBytes(bytes)
    Files.move(temporary.toPath(), toPath(), StandardCopyOption.REPLACE_EXISTING)
}
