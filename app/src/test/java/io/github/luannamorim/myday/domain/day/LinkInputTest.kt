package io.github.luannamorim.myday.domain.day

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkInputTest {
    @Test
    fun blank_isNoLink_notAnError() {
        assertNull(LinkInput.normalize("   "))
        assertTrue(LinkInput.isValid(""))
    }

    @Test
    fun withoutScheme_getsHttps() {
        assertEquals("https://meet.google.com/abc", LinkInput.normalize(" meet.google.com/abc "))
        assertEquals("http://example.com", LinkInput.normalize("http://example.com"))
        assertEquals("https://example.com:8080/x", LinkInput.normalize("example.com:8080/x"))
    }

    @Test
    fun appLinks_areKept() {
        assertEquals("spotify://playlist/1", LinkInput.normalize("spotify://playlist/1"))
    }

    @Test
    fun unsafeOrBroken_areInvalid() {
        listOf("file:///data/x", "content://x/y", "intent://scan/#Intent;end", "javascript:alert(1)", "JavaScript:alert(1)", "duas palavras", "https://").forEach {
            assertTrue(it, !LinkInput.isValid(it))
            assertNull(it, LinkInput.normalize(it))
        }
    }

    @Test
    fun label_showsTheSite() {
        assertEquals("meet.google.com", LinkInput.label("https://www.meet.google.com/abc?x=1"))
        assertEquals("spotify", LinkInput.label("spotify://playlist/1"))
    }
}
