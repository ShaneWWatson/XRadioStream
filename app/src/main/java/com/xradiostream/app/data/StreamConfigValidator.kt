package com.xradiostream.app.data

/**
 * Input validation and normalization helpers for [StreamConfig].
 *
 * Ensures hostnames, IPv4 addresses, ports, and mount paths form a well-formed HTTP/HTTPS stream
 * URL without whitespace, control characters, path traversal segments, or out-of-range values.
 */
object StreamConfigValidator {

    /** Maximum length of a DNS hostname per RFC 1035. */
    const val MAX_HOST_LENGTH = 253

    /** Minimum valid TCP port number. */
    const val MIN_PORT = 1

    /** Maximum valid TCP port number. */
    const val MAX_PORT = 65535

    private val HOST_REGEX = Regex(
        "^(?:" +
            "(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,}" +
            "|" +
            "(?:(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)" +
            "|" +
            "localhost" +
            ")$",
        RegexOption.IGNORE_CASE,
    )

    private val MOUNT_PATH_REGEX = Regex("^[a-zA-Z0-9\\-._~!$&'()*+,;=:@/%?]+$")

    /**
     * Returns `true` if [host] (after trimming) is a domain name with a letter TLD, a valid
     * dotted IPv4 address (each octet `0..255`), or `localhost`, within [MAX_HOST_LENGTH] chars.
     */
    fun isValidHost(host: String): Boolean {
        if (host.any { it.isISOControl() }) return false
        val trimmed = host.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_HOST_LENGTH) return false
        return HOST_REGEX.matches(trimmed)
    }

    /**
     * Returns `true` if [port] (after trimming) consists only of ASCII digits representing an
     * integer in [MIN_PORT]..[MAX_PORT].
     */
    fun isValidPort(port: String): Boolean {
        if (port.any { it.isISOControl() }) return false
        val trimmed = port.trim()
        if (trimmed.isEmpty() || !trimmed.all { it in '0'..'9' }) return false
        val portNumber = trimmed.toIntOrNull() ?: return false
        return portNumber in MIN_PORT..MAX_PORT
    }

    /**
     * Returns `true` if [mountPath] (after trimming) is non-empty after stripping leading slashes,
     * contains no whitespace, control characters, backslashes, fragments (`#`), or `..` path
     * traversal segments, and uses only RFC 3986 path/query characters.
     */
    fun isValidMountPath(mountPath: String): Boolean {
        if (mountPath.any { it.isISOControl() }) return false
        val trimmed = mountPath.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it.isWhitespace() }) return false
        if ('\\' in trimmed || '#' in trimmed) return false
        if (trimmed.trimStart('/').isEmpty()) return false
        if (trimmed.substringBefore('?').split('/').any { it == ".." }) return false
        return MOUNT_PATH_REGEX.matches(trimmed)
    }

    /**
     * Trims surrounding whitespace and strips any leading `/` characters from [mountPath].
     */
    fun normalizeMountPath(mountPath: String): String = mountPath.trim().trimStart('/')

    /**
     * Returns `true` if all components of [config] pass validation.
     */
    fun isValid(config: StreamConfig): Boolean =
        isValidHost(config.host) && isValidPort(config.port) && isValidMountPath(config.mountPath)
}
