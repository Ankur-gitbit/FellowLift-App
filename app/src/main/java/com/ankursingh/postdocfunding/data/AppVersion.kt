package com.ankursingh.postdocfunding.data

/**
 * Single source of truth for FellowLift's iterative version / draft label.
 * Bump alongside `app/build.gradle.kts` on every build iteration.
 */
object AppVersion {
    const val VERSION_CODE = 22
    const val VERSION_NAME = "1.22.0"
    const val DRAFT_TAG = "draft-22"
    const val BUILD_DATE = "2026-12-21"
    val DISPLAY_BADGE: String get() = "v$VERSION_NAME ($DRAFT_TAG)"
}
