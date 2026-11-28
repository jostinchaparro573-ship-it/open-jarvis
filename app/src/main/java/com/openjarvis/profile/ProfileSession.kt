package com.openjarvis.profile

/**
 * Single-device local profile scope for the current development stage.
 *
 * All existing Graphify data is deliberately kept in legacy-local until a real
 * profile store and account-switch lifecycle are implemented and tested.
 */
object ProfileSession {
    const val LOCAL_PROFILE_ID: String = "legacy-local"
}
