package fr.spotifeur.data.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Test

class TraceSummaryTest {
    @Test fun aFreezeKeepsOnlyTheMainThread() {
        val trace = "\"Signal Catcher\" prio=10\n  at a.B.c(B.kt:1)\n\n\"main\" prio=5 tid=1\n  | group=\"main\"\n  at x.Y.z(Y.kt:2)\n  - waiting to lock <0x1>\n\n\"other\" prio=5\n  at o.P.q(P.kt:3)\n"
        assertEquals("at x.Y.z(Y.kt:2) - waiting to lock <0x1>", DiagnosticLog.summarizeTrace("anr", trace.toByteArray()))
    }

    @Test fun aNativeCrashNamesEachLibraryOnce() {
        val trace = "\u0001/data/app/liborbit-jni-spotify.so\u0002libc.so\u0003libc.so"
        assertEquals("libs=liborbit-jni-spotify.so,libc.so", DiagnosticLog.summarizeTrace("native-crash", trace.toByteArray()))
    }
}
