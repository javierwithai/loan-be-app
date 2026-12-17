package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule

/**
 * An emoji: a pictograph (which includes symbols such as © and ™), a character shown as an emoji by default (such as
 * the letters of a flag), or the mark that turns a digit into a keycap. Plain digits and text emoticons are not.
 */
private val EMOJI = Regex("[\\p{IsExtended_Pictographic}\\p{IsEmoji_Presentation}\\u20E3]")

private const val MAX_NAME_LENGTH = 100

internal fun hasEmoji(text: String): Boolean = EMOJI.containsMatchIn(text)

/** The rules of the name of a person or a business: only the first one it breaks is reported. */
internal fun nameViolation(property: String, name: String): DomainViolation? =
    when {
        name.isBlank() -> DomainViolation(property, ViolationRule.BLANK)
        name.length > MAX_NAME_LENGTH ->
            DomainViolation(property, ViolationRule.TOO_LONG, mapOf("max" to MAX_NAME_LENGTH))

        hasEmoji(name) -> DomainViolation(property, ViolationRule.HAS_EMOJI)
        else -> null
    }
