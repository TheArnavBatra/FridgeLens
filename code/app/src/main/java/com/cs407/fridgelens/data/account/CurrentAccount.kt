package com.cs407.fridgelens.data.account

import androidx.annotation.VisibleForTesting
import com.google.firebase.auth.FirebaseAuth

/**
 * Who is signed in, for code that picks that account's data on the phone
 * (its database, its reminder settings). Tests replace [uid] so they never
 * touch a real account's data.
 */
object CurrentAccount {
    @VisibleForTesting
    var uid: () -> String? = { FirebaseAuth.getInstance().currentUser?.uid }

    /** The name used for files when nobody is signed in. */
    const val SIGNED_OUT = "signed-out"

    fun uidOrSignedOut(): String = uid() ?: SIGNED_OUT
}
