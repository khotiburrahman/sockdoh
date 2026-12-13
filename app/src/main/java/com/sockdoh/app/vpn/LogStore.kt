package com.sockdoh.app.vpn

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LogStore {
    private val lines = ArrayList<String>()
    private val fmt = SimpleDateFormat("hh:mm:ss a", Locale.US)

    @Synchronized
    fun append(msg: String) {
        val ts = fmt.format(Date())
        lines.add("[$ts] $msg")
        if (lines.size > 500) {
            lines.removeAt(0)
        }
    }

    @Synchronized
    fun dump(): String = lines.joinToString("\n")
}
