package com.aleister09.challenge.core.data.bank.fake

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject

/** Reads the JSON files of the simulated server. */
internal fun interface BankAssets {
    @Throws(IOException::class)
    fun read(path: String): String
}

internal class AndroidBankAssets
@Inject
constructor(@param:ApplicationContext private val context: Context) :
    BankAssets {
    override fun read(path: String): String = context.assets.open("bank/$path").bufferedReader().use { it.readText() }
}
