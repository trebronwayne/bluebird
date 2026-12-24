package io.github.norbertweb.bluebird.edition

/** What happened to a feedback message sent through [Edition.submitFeedback]. */
enum class FeedbackDelivery {
    /** The server confirmed it. */
    SENT,

    /** Saved on the device; it is delivered automatically once there is a network. */
    QUEUED,

    /** This edition has no feedback service: use the email route. */
    UNAVAILABLE
}
