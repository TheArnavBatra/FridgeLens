package com.cs407.fridgelens.data.remote

/**
 * Firestore layout:
 *
 * users/{uid}                          displayName, email, householdId, lastSignInAt
 * households/{householdId}             name, inviteCode, createdBy, memberUids, memberNames, createdAt
 * households/{householdId}/items/{id}  same fields as ItemEntity, minus photoPath and syncState
 * households/{householdId}/activity/{id} actorUid, actorName, action, itemId, itemName, createdAt
 * inviteCodes/{code}                   householdId
 *
 * Items with no household stay local in Room and are not uploaded.
 */
object FirestorePaths {
    const val USERS = "users"
    const val HOUSEHOLDS = "households"
    const val ITEMS = "items"
    const val ACTIVITY = "activity"
    const val INVITE_CODES = "inviteCodes"

    fun user(uid: String) = "$USERS/$uid"
    fun household(householdId: String) = "$HOUSEHOLDS/$householdId"
    fun items(householdId: String) = "$HOUSEHOLDS/$householdId/$ITEMS"
    fun activity(householdId: String) = "$HOUSEHOLDS/$householdId/$ACTIVITY"
    fun inviteCode(code: String) = "$INVITE_CODES/$code"
}
