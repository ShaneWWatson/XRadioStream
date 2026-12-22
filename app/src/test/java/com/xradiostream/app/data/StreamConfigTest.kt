package com.xradiostream.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for [StreamConfig] and [StreamConfigValidator]. */
class StreamConfigTest {

    @Test
    fun defaults_useHttpsAndStreamMount() {
        val config = StreamConfig()
        assertTrue(config.useHttps)
        assertEquals("", config.host)
        assertEquals("", config.port)
        assertEquals("stream", config.mountPath)
        assertFalse(config.isComplete)
        assertFalse(config.isValid)
    }

    @Test
    fun url_buildsHttpAndHttpsAndNormalizesLeadingSlashesAndWhitespace() {
        val httpsConfig = StreamConfig(
            useHttps = true,
            host = "  radio.example.com ",
            port = " 8443 ",
            mountPath = "///live/radio.mp3 ",
        )
        assertEquals("https://radio.example.com:8443/live/radio.mp3", httpsConfig.url)

        val httpConfig = StreamConfig(
            useHttps = false,
            host = "192.168.1.50",
            port = "8000",
            mountPath = "stream",
        )
        assertEquals("http://192.168.1.50:8000/stream", httpConfig.url)
    }

    @Test
    fun isValidHost_acceptsValidDomainsLocalhostAndIpv4() {
        assertTrue(StreamConfigValidator.isValidHost("radio.example.com"))
        assertTrue(StreamConfigValidator.isValidHost("sub.domain.co.uk"))
        assertTrue(StreamConfigValidator.isValidHost("a.co"))
        assertTrue(StreamConfigValidator.isValidHost("  nas.local  "))
        assertTrue(StreamConfigValidator.isValidHost("localhost"))
        assertTrue(StreamConfigValidator.isValidHost("LOCALHOST"))
        assertTrue(StreamConfigValidator.isValidHost("0.0.0.0"))
        assertTrue(StreamConfigValidator.isValidHost("127.0.0.1"))
        assertTrue(StreamConfigValidator.isValidHost("192.168.1.50"))
        assertTrue(StreamConfigValidator.isValidHost("255.255.255.255"))
    }

    @Test
    fun isValidHost_rejectsInvalidIpsSingleLabelsAndMaliciousInputs() {
        assertFalse(StreamConfigValidator.isValidHost(""))
        assertFalse(StreamConfigValidator.isValidHost("   "))
        assertFalse(StreamConfigValidator.isValidHost("myserver"))
        assertFalse(StreamConfigValidator.isValidHost("::1"))
        assertFalse(StreamConfigValidator.isValidHost("256.0.0.1"))
        assertFalse(StreamConfigValidator.isValidHost("999.999.999.999"))
        assertFalse(StreamConfigValidator.isValidHost("192.168.1"))
        assertFalse(StreamConfigValidator.isValidHost("http://radio.example.com"))
        assertFalse(StreamConfigValidator.isValidHost("radio.example.com/path"))
        assertFalse(StreamConfigValidator.isValidHost("user@radio.example.com"))
        assertFalse(StreamConfigValidator.isValidHost("radio.example.com\r\n"))
        assertFalse(StreamConfigValidator.isValidHost("a.".repeat(127) + "com"))
    }

    @Test
    fun isValidPort_accepts1To65535AndRejectsOthers() {
        assertTrue(StreamConfigValidator.isValidPort("1"))
        assertTrue(StreamConfigValidator.isValidPort("8000"))
        assertTrue(StreamConfigValidator.isValidPort("65535"))
        assertTrue(StreamConfigValidator.isValidPort(" 443 "))

        assertFalse(StreamConfigValidator.isValidPort(""))
        assertFalse(StreamConfigValidator.isValidPort("0"))
        assertFalse(StreamConfigValidator.isValidPort("65536"))
        assertFalse(StreamConfigValidator.isValidPort("-1"))
        assertFalse(StreamConfigValidator.isValidPort("abc"))
        assertFalse(StreamConfigValidator.isValidPort("80a"))
    }

    @Test
    fun isValidMountPath_acceptsSafePathsAndRejectsUnsafeInputs() {
        assertTrue(StreamConfigValidator.isValidMountPath("stream"))
        assertTrue(StreamConfigValidator.isValidMountPath("/stream"))
        assertTrue(StreamConfigValidator.isValidMountPath("live/radio.mp3"))
        assertTrue(StreamConfigValidator.isValidMountPath(";"))
        assertTrue(StreamConfigValidator.isValidMountPath("stream?token=abc"))

        assertFalse(StreamConfigValidator.isValidMountPath(""))
        assertFalse(StreamConfigValidator.isValidMountPath("   "))
        assertFalse(StreamConfigValidator.isValidMountPath("/"))
        assertFalse(StreamConfigValidator.isValidMountPath("///"))
        assertFalse(StreamConfigValidator.isValidMountPath("stream with spaces"))
        assertFalse(StreamConfigValidator.isValidMountPath("stream\r\nX: y"))
        assertFalse(StreamConfigValidator.isValidMountPath("../secret"))
        assertFalse(StreamConfigValidator.isValidMountPath("live/../secret"))
        assertFalse(StreamConfigValidator.isValidMountPath("a\\b"))
        assertFalse(StreamConfigValidator.isValidMountPath("stream#frag"))
    }

    @Test
    fun isValid_requiresAllThreeComponents() {
        assertTrue(
            StreamConfig(
                useHttps = true,
                host = "radio.example.com",
                port = "8000",
                mountPath = "stream",
            ).isValid,
        )
        assertFalse(
            StreamConfig(
                useHttps = true,
                host = "256.0.0.1",
                port = "8000",
                mountPath = "stream",
            ).isValid,
        )
        assertFalse(
            StreamConfig(
                useHttps = true,
                host = "radio.example.com",
                port = "0",
                mountPath = "stream",
            ).isValid,
        )
        assertFalse(
            StreamConfig(
                useHttps = true,
                host = "radio.example.com",
                port = "8000",
                mountPath = "../bad",
            ).isValid,
        )
    }
}
