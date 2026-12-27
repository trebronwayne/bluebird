# Uptodown ("full") edition only.
# The feedback outbox is saved and read back with Gson, which relies on field names.
-keep class io.github.norbertweb.bluebird.PendingFeedback { *; }
