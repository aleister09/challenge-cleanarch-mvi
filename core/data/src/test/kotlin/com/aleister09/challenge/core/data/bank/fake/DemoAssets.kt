package com.aleister09.challenge.core.data.bank.fake

import java.io.File

/** Reads the JSON files that ship with the app. Gradle runs the tests of a module from the folder of that module. */
internal fun readBankAsset(path: String): String = File("src/main/assets/bank/$path").readText()
