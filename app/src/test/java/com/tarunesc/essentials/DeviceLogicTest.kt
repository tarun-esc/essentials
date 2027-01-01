package com.tarunesc.essentials
import org.junit.Assert.*
import org.junit.Test
class DeviceLogicTest {
    @Test fun explicitModelIdentifiers() {
        val values = listOf("A059" to Phone.A,"A059P" to Phone.AP,"A001T" to Phone.LITE,"A024" to Phone.THREE,"A069" to Phone.FOUR,"A069P" to Phone.FOURP,"A009P" to Phone.B,"A001" to Phone.CMF)
        values.forEach { (code,expected) ->
            assertEquals(expected,Phone.detect("NothingNothing",code,""))
            assertEquals(expected,Phone.detect("nothing",code.lowercase(),""))
            assertEquals(expected,Phone.detect("Nothing","Nothing $code",""))
            assertEquals(expected,Phone.detect("Nothing",expected.title,""))
            assertEquals(expected,Phone.detect("Nothing",expected.title.removePrefix("Nothing ").removePrefix("CMF "),""))
            assertNull(Phone.detect("Samsung",code,""))
        }
        assertEquals(Phone.CMF,Phone.detect("NothingCMF","A001","galaga"))
    }
    @Test fun fallbackAndAmbiguity() {
        assertEquals(Phone.AP,Phone.detect("Nothing","A059P","asteroids"))
        assertEquals(Phone.A,Phone.detect("Nothing","A059","asteroids"))
        assertEquals(Phone.FOUR,Phone.detect("Nothing","A069","frogger"))
        assertEquals(Phone.FOURP,Phone.detect("Nothing","A069P","frogger"))
        assertNull(Phone.detect("Nothing","UNKNOWN","asteroids"))
        assertNull(Phone.detect("Nothing","UNKNOWN","unrelated"))
        assertNull(Phone.detect("Samsung","A059","asteroids"))
        listOf(Phone.LITE,Phone.THREE,Phone.FOUR,Phone.FOURP,Phone.B,Phone.CMF).forEach {
            assertEquals(it,Phone.detect("Nothing","UNKNOWN",it.codename))
        }
    }
}
