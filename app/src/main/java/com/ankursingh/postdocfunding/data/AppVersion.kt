package com.ankursingh.postdocfunding.data

/**
 * Single source of truth for FellowLift's iterative version / draft label.
 * Bump alongside `app/build.gradle.kts` on every build iteration.
 */
object AppVersion {
    const val VERSION_CODE = 33
    const val VERSION_NAME = "1.33.0"
    const val DRAFT_TAG = "draft-33"
    const val BUILD_DATE = "2026-12-22"
    const val CREATOR = "made by- Ankur Singh"
    val DISPLAY_BADGE: String get() = "v$VERSION_NAME ($DRAFT_TAG)"
}
