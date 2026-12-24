// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Uptodown ("full") edition only. The F-Droid recipe deletes the two lines below (see FDROID.md).
    id("com.google.gms.google-services") version "4.4.2" apply false // FULL-FLAVOR-ONLY
    id("com.google.firebase.crashlytics") version "3.0.2" apply false // FULL-FLAVOR-ONLY
}
