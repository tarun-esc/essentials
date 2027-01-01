package com.tarunesc.essentials

import org.junit.Assert.*
import org.junit.Test

class ShortcutTest {
    private val actions=mutableListOf<Press>()
    private val engine=GestureEngine(doubleMapped=false) { actions.add(it) }
    @Test fun rapidReleaseRunsEveryTime() {
        for(i in 0L..4L) {
            engine.input(true,i*80)
            engine.input(false,i*80+42)
            assertNull(engine.deadline)
            assertEquals(List(i.toInt()+1){Press.SINGLE},actions)
        }
        engine.advance(9999)
        assertEquals(5,actions.size)
    }
    @Test fun singleThenHold() {
        engine.input(true,0)
        engine.input(false,30)
        engine.input(true,90)
        engine.input(true,150)
        engine.advance(590)
        engine.input(false,920)
        assertEquals(listOf(Press.SINGLE,Press.HOLD),actions)
    }
    @Test fun waitsWhenDoubleAssigned() {
        val mapped=GestureEngine(doubleMapped=true) { actions.add(it) }
        mapped.input(true,0); mapped.input(false,40)
        mapped.advance(339)
        assertTrue(actions.isEmpty())
        mapped.input(true,339); mapped.input(false,400)
        mapped.advance(1400)
        assertEquals(listOf(Press.DOUBLE),actions)
    }
    @Test fun newActions() {
        listOf(Shortcut.CIRCLE,Shortcut.SCREENSHOT,Shortcut.ASSISTANT).forEach { action ->
            assertTrue(Press.entries.all { action.allowed(it) })
        }
    }
    @Test fun hardwareFilter() {
        assertEquals(true,essentialEdge("0001 00fa 00000001"))
        assertEquals(false,essentialEdge("0001 00FA 00000000"))
        listOf("0001 00fa 00000002","0001 0072 00000001","0000 00fa 00000001","0001 00fa","").forEach {
            assertNull(essentialEdge(it))
        }
    }
}
