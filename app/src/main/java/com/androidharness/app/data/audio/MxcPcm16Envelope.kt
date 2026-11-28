package com.androidharness.app.data.audio

import java.util.Base64

/** Transport only. Does not attest to speaker identity, liveness or authorization. */
object MxcPcm16Envelope {
    const val MAX_BYTES = 2_097_152
    private val sampleRates = setOf(8000, 16000, 24000, 32000, 44100, 48000)

    fun encode(pcm: ByteArray, sampleRate: Int): String {
        require(pcm.isNotEmpty() && pcm.size <= MAX_BYTES && pcm.size % 2 == 0) {
            "Bounded mono PCM16 samples required"
        }
        require(sampleRate in sampleRates) { "Unsupported PCM16 sample rate" }
        val encoded = Base64.getEncoder().encodeToString(pcm)
        return """{"type":"audio","encoding":"base64","format":"pcm16","sample_rate":$sampleRate,"channels":1,"data":"$encoded"}"""
    }
}
