package com.cs407.fridgelens.data.household

import android.content.Context
import com.cs407.fridgelens.data.account.CurrentAccount
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Builds the [HouseholdRepository] for whoever is signed in. Each account
 * gets its own, backed by its own database, so one account's cached
 * household is never read or written while another is signed in.
 */
object Households {
    private val instances = mutableMapOf<String, HouseholdRepository>()

    @Synchronized
    fun repository(context: Context): HouseholdRepository =
        instances.getOrPut(CurrentAccount.uidOrSignedOut()) {
            FirestoreHouseholdRepository(
                auth = FirebaseAuth.getInstance(),
                db = FirebaseFirestore.getInstance(),
                cache = FridgeLensDatabase.get(context).householdDao(),
            )
        }
}
