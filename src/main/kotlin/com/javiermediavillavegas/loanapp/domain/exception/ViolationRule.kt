package com.javiermediavillavegas.loanapp.domain.exception

/**
 * The kind of rule a value broke. It names the rule, not the words a user reads: the controller turns it, with the
 * rule's limits, into a sentence.
 */
enum class ViolationRule {
    /** The value is not written the way it has to be (e.g. a code with lowercase letters). */
    INVALID_FORMAT,

    /** Longer than allowed: `max`. */
    TOO_LONG,

    /** Empty or only spaces. */
    BLANK,

    /** Outside the allowed range, limits included: `min` and `max`. */
    OUT_OF_RANGE,

    /** Not greater than `limit`. */
    NOT_GREATER_THAN,

    /** Not greater than the value of another property, named by `field`. */
    NOT_GREATER_THAN_FIELD,

    /** A date before today. */
    NOT_IN_THE_PAST,

    /** It contains an emoji. */
    HAS_EMOJI,

    /** Less than the minimum, which is allowed: `min`. */
    AT_LEAST,

    /** More than the maximum, which is allowed: `max`. */
    AT_MOST,
}
