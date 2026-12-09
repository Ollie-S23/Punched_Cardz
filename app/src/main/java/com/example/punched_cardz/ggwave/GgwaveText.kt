package com.example.punched_cardz.ggwave

/** "DualToneFastest" -> "Dual Tone Fastest" (for showing protocol names in the dropdown). */
fun friendlyProtocolName(name: String): String = name.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")

/** Size of [text] as sent over the air (UTF-8 bytes; accented and non-Latin characters take more than one). */
fun utf8Size(text: String): Int = text.toByteArray(Charsets.UTF_8).size
