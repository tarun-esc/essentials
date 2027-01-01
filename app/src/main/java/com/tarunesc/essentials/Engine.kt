package com.tarunesc.essentials

enum class Press(val title: String) {
    SINGLE("Single press"), DOUBLE("Double press"), HOLD("Press and hold")
}
enum class Shortcut(val title: String) {
    NONE("None"), SOUND("Ring, vibrate, mute"), FLASH("Flashlight"), CAMERA("Camera"),
    QR("QR code scanner"), APP("Open an app"), SCREENSHOT("Screenshot"),
    CIRCLE("Circle to Search"), ASSISTANT("Google Assistant"), POWER("Power menu"), SPACE("Essential Space");
    fun allowed(p: Press) = this != SOUND || p == Press.SINGLE
}
enum class Phone(val code: String, val title: String, val codename: String) {
    A("A059","Nothing Phone (3a)","asteroids"),
    AP("A059P","Nothing Phone (3a) Pro","asteroidspro"),
    LITE("A001T","Nothing Phone (3a) Lite","galaxian"),
    THREE("A024","Nothing Phone (3)","metroid"),
    FOUR("A069","Nothing Phone (4a)","frogger"),
    FOURP("A069P","Nothing Phone (4a) Pro","froggerpro"),
    B("A009P","Nothing Phone (4b)","supercontra"),
    CMF("A001","CMF Phone 2 Pro","galaga");
    companion object {
        fun detect(brand: String, model: String, device: String): Phone? {
            fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
            val m = norm(model)
            val b = norm(brand)
            if (!b.contains("nothing") && !b.contains("cmf")) return null
            return entries.firstOrNull {
                m == norm(it.code) || m == norm(it.title) ||
                    m == norm(it.title).removePrefix("nothing").removePrefix("cmf") ||
                    m == "nothing" + norm(it.code)
            } ?: entries.firstOrNull { it != A && it.codename == norm(device) }
        }
    }
}

class GestureEngine(
    private val doubleMs: Long = 300,
    private val holdMs: Long = 500,
    private val doubleMapped: Boolean = true,
    private val emit: (Press) -> Unit
) {
    private var down: Long? = null
    private var waitUntil: Long? = null
    private var second = false
    private var held = false
    val deadline: Long? get() = waitUntil ?: down?.takeUnless { held }?.plus(holdMs)
    fun reset() {
        down = null
        waitUntil = null
        held = false
        second = false
    }
    fun advance(time: Long) {
        val due = deadline ?: return
        if (time < due) return
        if (down != null) {
            held = true
            emit(Press.HOLD)
        } else {
            waitUntil = null
            emit(Press.SINGLE)
        }
    }
    fun input(isDown: Boolean, time: Long) {
        advance(time)
        if (isDown) {
            if (down != null) return
            second = waitUntil != null
            waitUntil = null
            down = time
            held = false
        } else {
            if (down == null) return
            down = null
            if (!held) {
                when {
                    !doubleMapped -> emit(Press.SINGLE)
                    second -> emit(Press.DOUBLE)
                    else -> waitUntil = time + doubleMs
                }
            }
            second = false
            held = false
        }
    }
}
