package com.cs407.fridgelens.data.household

import com.cs407.fridgelens.data.model.Household
import kotlinx.coroutines.flow.Flow

/** The signed-in person doing a household action. */
data class HouseholdUser(
    val uid: String,
    val displayName: String,
)

/** Why a household action failed. Thrown by [HouseholdRepository] calls. */
sealed class HouseholdError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** No invite code matches a household. */
    data object InvalidCode : HouseholdError("No household matches that invite code")

    /** The server could not be reached in time. */
    data object Network : HouseholdError("Could not reach the server")

    /** Nobody is signed in. */
    data object NotSignedIn : HouseholdError("Not signed in")

    /** Anything else, such as a permission error. */
    class Unknown(cause: Throwable?) : HouseholdError("Household request failed", cause)
}

/** Households in Firestore: create one, join by invite code, watch the current one, or leave it. */
interface HouseholdRepository {
    /** The signed-in user, or null when signed out. */
    fun currentUser(): HouseholdUser?

    /** Creates a household with a fresh invite code and makes [user] its first member. */
    suspend fun createHousehold(name: String, user: HouseholdUser): Household

    /** Adds [user] to the household that [code] belongs to. Throws [HouseholdError.InvalidCode] if none does. */
    suspend fun joinHousehold(code: String, user: HouseholdUser): Household

    /** The user's household, or null when they are signed out or have not joined one. Kept live. */
    fun currentHousehold(): Flow<Household?>

    /**
     * Removes the signed-in user from their household, then takes its shared items and activity
     * off this phone. Needs a connection: throws [HouseholdError.Network] and changes nothing
     * without one.
     */
    suspend fun leaveHousehold()
}
