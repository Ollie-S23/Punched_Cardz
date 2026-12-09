package com.example.punched_cardz.morse

/** How an encoded message is played back. */
enum class MorseOutput(val label: String) {
    SOUND("Sound"),
    FLASHLIGHT("Flashlight"),
    BOTH("Sound + flashlight");

    val usesSound: Boolean get() = this != FLASHLIGHT
    val usesTorch: Boolean get() = this != SOUND
}
