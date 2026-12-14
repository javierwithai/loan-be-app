package com.javiermediavillavegas.loanapp.controller

import jakarta.servlet.http.HttpServletRequest

/**
 * The requesting user as it may be written in a log line: the number of the `Requesting-User-Id` header, `none`
 * without the header, and `invalid` for anything else, so a caller cannot put text of their own into the logs.
 */
internal fun requestingUserForLog(request: HttpServletRequest): String {
    val header = request.getHeader("Requesting-User-Id") ?: return "none"
    return header.toLongOrNull()?.toString() ?: "invalid"
}
