package com.tarunesc.essentials

internal val spacePackages = listOf("com.nothing.ntessentialspace", "com.nothing.ntessentialrecorder")

internal fun essentialEdge(line:String):Boolean? {
    val fields=line.trim().split(Regex("\\s+"))
    if(fields.size!=3 || fields[0]!="0001" || !fields[1].equals("00fa",true)) return null
    return when(fields[2]) {
        "00000001" -> true
        "00000000" -> false
        else -> null
    }
}

internal fun validPort(raw:String):Int?=raw.takeIf { it.length in 4..5 && it.all { c -> c in '0'..'9' } }
    ?.toIntOrNull()?.takeIf { it in 1024..65535 }

internal fun validCode(raw:String)=raw.length==6 && raw.all { it in '0'..'9' }

internal fun gpioDevice(description:String):String? {
    val path=Regex("""add device \d+: (/dev/input/event\d{1,4})""")
    var current:String?=null
    for(line in description.lineSequence().map { it.trim() }) {
        if(line.startsWith("add device")) current=path.matchEntire(line)?.groupValues?.get(1)
        if(line.startsWith("name:") && line.substringAfter(':').trim()=="\"gpio-keys\"") return current
    }
    return null
}

internal fun safeMutePolicy(output:String)=output.lineSequence().filter { it.trim().startsWith("mVolumePolicy=") }
    .singleOrNull()?.let { Regex("""(?:\[|,)\s*doNotDisturbWhenSilent=false\s*(?:,|])""").containsMatchIn(it) }==true

internal enum class RingState { RING, VIBRATE, MUTE }
internal fun nextSound(state:RingState)=when(state) {
    RingState.RING -> RingState.VIBRATE
    RingState.VIBRATE -> RingState.MUTE
    RingState.MUTE -> RingState.RING
}

internal fun spaceTargets(disable:Boolean, enabled:Set<String>, tracked:Set<String>):List<String> =
    spacePackages.filter { if(disable) it in enabled else it in tracked }
