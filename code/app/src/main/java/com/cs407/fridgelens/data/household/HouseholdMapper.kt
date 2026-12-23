package com.cs407.fridgelens.data.household

import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.data.model.Member

/** Converts between [Household] and the fields of a `households/{id}` Firestore document. */
object HouseholdMapper {
    const val NAME = "name"
    const val INVITE_CODE = "inviteCode"
    const val CREATED_BY = "createdBy"
    const val MEMBER_UIDS = "memberUids"
    const val MEMBER_NAMES = "memberNames"

    /** Fields for a new household document, except `createdAt`, which the server stamps. */
    fun newHouseholdData(name: String, inviteCode: String, creator: HouseholdUser): Map<String, Any> =
        mapOf(
            NAME to name,
            INVITE_CODE to inviteCode,
            CREATED_BY to creator.uid,
            MEMBER_UIDS to listOf(creator.uid),
            MEMBER_NAMES to mapOf(creator.uid to creator.displayName),
        )

    /** Null when the document has no name or invite code, so it is not a usable household. */
    fun fromData(id: String, data: Map<String, Any?>): Household? {
        val name = data[NAME] as? String ?: return null
        val inviteCode = data[INVITE_CODE] as? String ?: return null
        val createdBy = data[CREATED_BY] as? String ?: ""
        val uids = (data[MEMBER_UIDS] as? List<*>).orEmpty().filterIsInstance<String>()
        val names = data[MEMBER_NAMES] as? Map<*, *> ?: emptyMap<Any, Any>()
        return Household(
            id = id,
            name = name,
            inviteCode = inviteCode,
            members = uids.map { Member(it, names[it] as? String ?: "") },
            createdBy = createdBy,
        )
    }

    /** [household] with [user] listed as a member, adding them if they are not there yet. */
    fun withMember(household: Household, user: HouseholdUser): Household =
        if (household.members.any { it.uid == user.uid }) {
            household
        } else {
            household.copy(members = household.members + Member(user.uid, user.displayName))
        }
}
