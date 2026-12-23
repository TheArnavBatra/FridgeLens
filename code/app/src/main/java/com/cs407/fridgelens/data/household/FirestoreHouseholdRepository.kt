package com.cs407.fridgelens.data.household

import com.cs407.fridgelens.data.InviteCode
import com.cs407.fridgelens.data.local.HouseholdDao
import com.cs407.fridgelens.data.local.HouseholdEntity
import com.cs407.fridgelens.data.local.MemberEntity
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.data.model.Member
import com.cs407.fridgelens.data.remote.FirestorePaths
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException

/**
 * Households in Cloud Firestore (layout in [FirestorePaths]), with the current
 * household cached in Room so the Household tab still opens offline.
 *
 * Create, join and leave run as transactions, so they fail with
 * [HouseholdError.Network] when offline instead of queueing a half-done change.
 */
class FirestoreHouseholdRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val cache: HouseholdDao,
) : HouseholdRepository {

    override fun currentUser(): HouseholdUser? = auth.currentUser?.let { user ->
        HouseholdUser(
            uid = user.uid,
            displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore('@').orEmpty(),
        )
    }

    override suspend fun createHousehold(name: String, user: HouseholdUser): Household =
        firestoreCall {
            val householdName = name.trim()
            repeat(MAX_CODE_ATTEMPTS) {
                val code = InviteCode.generate()
                val householdId = db.collection(FirestorePaths.HOUSEHOLDS).document().id
                try {
                    db.runTransaction { tx -> createInTransaction(tx, householdId, householdName, code, user) }
                        .await()
                    return@firestoreCall Household(
                        id = householdId,
                        name = householdName,
                        inviteCode = code,
                        members = listOf(Member(user.uid, user.displayName)),
                        createdBy = user.uid,
                    ).also { saveToCache(it) }
                } catch (e: Exception) {
                    // Another household already uses this code: draw a new one.
                    if (e.causeChain().none { it is CodeTaken }) throw e
                }
            }
            throw HouseholdError.Unknown(IllegalStateException("No free invite code after $MAX_CODE_ATTEMPTS tries"))
        }

    override suspend fun joinHousehold(code: String, user: HouseholdUser): Household =
        firestoreCall {
            val household = db.runTransaction { tx -> joinInTransaction(tx, InviteCode.normalize(code), user) }
                .await()
            saveToCache(household)
            household
        }

    override fun currentHousehold(): Flow<Household?> =
        signedInUid().flatMapLatest { uid ->
            if (uid == null) flowOf(null) else householdFor(uid)
        }.distinctUntilChanged()

    override suspend fun leaveHousehold() {
        firestoreCall {
            val uid = auth.currentUser?.uid ?: throw HouseholdError.NotSignedIn
            db.runTransaction { tx -> leaveInTransaction(tx, uid) }.await()
            // Only once the server has let the user go, so a failed leave changes nothing.
            cache.clearAfterLeaving()
        }
    }

    // --- Transactions. All reads come before any write, as Firestore requires. ---

    private fun createInTransaction(
        tx: Transaction,
        householdId: String,
        name: String,
        code: String,
        user: HouseholdUser,
    ) {
        val inviteRef = doc(FirestorePaths.inviteCode(code))
        val userRef = doc(FirestorePaths.user(user.uid))
        if (tx.get(inviteRef).exists()) throw CodeTaken()
        val previous = previousHousehold(tx, userRef, keepId = householdId)

        tx.set(
            doc(FirestorePaths.household(householdId)),
            HouseholdMapper.newHouseholdData(name, code, user) + (CREATED_AT to FieldValue.serverTimestamp()),
        )
        tx.set(inviteRef, mapOf(HOUSEHOLD_ID to householdId))
        tx.set(userRef, mapOf(HOUSEHOLD_ID to householdId), SetOptions.merge())
        previous?.let { tx.update(it, removeMember(user.uid)) }
    }

    private fun joinInTransaction(tx: Transaction, code: String, user: HouseholdUser): Household {
        val householdId = tx.get(doc(FirestorePaths.inviteCode(code))).getString(HOUSEHOLD_ID)
            ?: throw HouseholdError.InvalidCode
        val householdRef = doc(FirestorePaths.household(householdId))
        val householdSnap = tx.get(householdRef)
        val household = householdSnap.data?.let { HouseholdMapper.fromData(householdId, it) }
            ?: throw HouseholdError.InvalidCode
        val userRef = doc(FirestorePaths.user(user.uid))
        val previous = previousHousehold(tx, userRef, keepId = householdId)

        tx.update(
            householdRef,
            mapOf(
                HouseholdMapper.MEMBER_UIDS to FieldValue.arrayUnion(user.uid),
                "${HouseholdMapper.MEMBER_NAMES}.${user.uid}" to user.displayName,
            ),
        )
        tx.set(userRef, mapOf(HOUSEHOLD_ID to householdId), SetOptions.merge())
        previous?.let { tx.update(it, removeMember(user.uid)) }
        return HouseholdMapper.withMember(household, user)
    }

    private fun leaveInTransaction(tx: Transaction, uid: String) {
        val userRef = doc(FirestorePaths.user(uid))
        val previous = previousHousehold(tx, userRef, keepId = null)
        previous?.let { tx.update(it, removeMember(uid)) }
        tx.set(userRef, mapOf(HOUSEHOLD_ID to FieldValue.delete()), SetOptions.merge())
    }

    /**
     * The household the user belongs to now, if it still exists and is not
     * [keepId], so they can be taken out of it when they move to another one.
     */
    private fun previousHousehold(tx: Transaction, userRef: DocumentReference, keepId: String?): DocumentReference? {
        val previousId = tx.get(userRef).getString(HOUSEHOLD_ID)?.takeIf { it != keepId } ?: return null
        val previousRef = doc(FirestorePaths.household(previousId))
        return previousRef.takeIf { tx.get(it).exists() }
    }

    private fun removeMember(uid: String): Map<String, Any> = mapOf(
        HouseholdMapper.MEMBER_UIDS to FieldValue.arrayRemove(uid),
        "${HouseholdMapper.MEMBER_NAMES}.$uid" to FieldValue.delete(),
    )

    // --- Live household: Room cache first, then Firestore listeners. ---

    private fun householdFor(uid: String): Flow<Household?> = flow {
        cachedFor(uid)?.let { emit(it) }
        emitAll(remoteHousehold(uid).onEach { saveToCache(it) })
    }.catch {
        emit(cachedFor(uid))
    }

    /** users/{uid}.householdId, then that household's document, each as a snapshot listener. */
    private fun remoteHousehold(uid: String): Flow<Household?> =
        listen(FirestorePaths.user(uid)) { it.getString(HOUSEHOLD_ID) }
            .distinctUntilChanged()
            .flatMapLatest { householdId ->
                if (householdId == null) {
                    flowOf(null)
                } else {
                    listen(FirestorePaths.household(householdId)) { snap ->
                        snap.data?.let { HouseholdMapper.fromData(householdId, it) }
                    }
                }
            }

    private fun <T> listen(path: String, read: (DocumentSnapshot) -> T?): Flow<T?> =
        callbackFlow {
            // Metadata changes too, so the switch from a local copy to the
            // server's copy is seen even when the fields look the same.
            val registration = doc(path).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                when {
                    error != null -> close(error)
                    snapshot == null -> Unit
                    // A copy with unsent local writes can lack fields the server
                    // has: signing in writes users/{uid} before the server's copy,
                    // with householdId, has arrived. Wait for the confirmed copy.
                    snapshot.metadata.hasPendingWrites() -> Unit
                    // "Not there" from the phone's cache may only mean it was never
                    // downloaded (new install, another account on this phone).
                    snapshot.metadata.isFromCache && !snapshot.exists() -> Unit
                    else -> trySend(snapshot.takeIf { it.exists() }?.let(read))
                }
            }
            awaitClose { registration.remove() }
        }

    private fun signedInUid(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    // --- Room cache ---

    /** The cached household, only if [uid] is one of its members, so a previous user's cache never shows. */
    private suspend fun cachedFor(uid: String): Household? {
        val household = cache.observeHousehold().first() ?: return null
        val members = cache.observeMembers(household.id).first()
        if (members.none { it.uid == uid }) return null
        return Household(
            id = household.id,
            name = household.name,
            inviteCode = household.inviteCode,
            members = members.map { Member(it.uid, it.displayName) },
            createdBy = household.createdBy,
        )
    }

    private suspend fun saveToCache(household: Household?) {
        if (household == null) {
            cache.clearHouseholds()
            return
        }
        cache.cacheHousehold(
            HouseholdEntity(household.id, household.name, household.inviteCode, household.createdBy),
            household.members.map { MemberEntity(it.uid, household.id, it.displayName) },
        )
    }

    // --- Helpers ---

    private fun doc(path: String): DocumentReference = db.document(path)

    /** Thrown inside the create transaction when the invite code is already in use. */
    private class CodeTaken : Exception()

    private companion object {
        const val HOUSEHOLD_ID = "householdId"
        const val CREATED_AT = "createdAt"
        const val MAX_CODE_ATTEMPTS = 5
        const val OPERATION_TIMEOUT_MS = 15_000L
    }

    /** Runs [block], turning Firestore and timeout failures into [HouseholdError]s. */
    private suspend fun <T> firestoreCall(block: suspend () -> T): T = try {
        withTimeout(OPERATION_TIMEOUT_MS) { block() }
    } catch (e: TimeoutCancellationException) {
        throw HouseholdError.Network
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw e.causeChain().filterIsInstance<HouseholdError>().firstOrNull()
            ?: e.toHouseholdError()
    }

    private fun Throwable.toHouseholdError(): HouseholdError {
        val firestore = causeChain().filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        return when (firestore?.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> HouseholdError.Network
            else -> HouseholdError.Unknown(this)
        }
    }

    private fun Throwable.causeChain(): Sequence<Throwable> = generateSequence(this) { it.cause }
}
