package com.tarunesc.essentials

import org.junit.Test
import org.junit.Assert.*

class EngineTest {
    private val events = mutableListOf<Press>()
    private val engine = GestureEngine { events.add(it) }
    private fun feed(vararg times: Long) {
        times.forEachIndexed { i, time -> engine.input(i%2 == 0, time) }
        engine.advance(5000)
    }
    @Test fun single() { feed(0,104); assertEquals(listOf(Press.SINGLE),events) }
    @Test fun doubleTap() { feed(0,89,161,249); assertEquals(listOf(Press.DOUBLE),events) }
    @Test fun longTap() { feed(0,1323); assertEquals(listOf(Press.HOLD),events) }
    @Test fun separate() { feed(0,80,420,500); assertEquals(listOf(Press.SINGLE,Press.SINGLE),events) }
    @Test fun cancel() { engine.input(true,0); engine.reset(); engine.advance(900); assertTrue(events.isEmpty()) }
    @Test fun repeat() {
        engine.input(true,0); engine.input(true,100); engine.advance(500)
        engine.input(false,750); engine.advance(900)
        assertEquals(listOf(Press.HOLD),events)
    }
    @Test fun pairHold() { feed(0,90,200,830); assertEquals(listOf(Press.HOLD),events) }
    @Test fun noOrphans() { engine.input(false,100); engine.advance(900); assertTrue(events.isEmpty()) }
    @Test fun models() {
        Phone.entries.forEach { assertEquals(it,Phone.detect("Nothing",it.code.lowercase(),"")) }
        assertEquals(Phone.AP,Phone.detect("Nothing","A059P","asteroids"))
        assertEquals(Phone.CMF,Phone.detect("CMF","CMF Phone 2 Pro",""))
        assertNull(Phone.detect("Samsung","A059",""))
        assertNull(Phone.detect("Nothing","Unknown","asteroids"))
    }
    @Test fun soundOnlySingle() {
        assertEquals(listOf(Press.SINGLE),Press.entries.filter { Shortcut.SOUND.allowed(it) })
    }
}
