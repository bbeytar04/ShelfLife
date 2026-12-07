
package com.berra.shelflife.repository

import com.berra.shelflife.model.HouseholdJoinRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.security.SecureRandom

class HouseholdRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val random = SecureRandom()

    private val codeCharacters =
        "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private fun generateInviteCode(): String {
        return (1..6)
            .map {
                codeCharacters[random.nextInt(codeCharacters.length)]
            }
            .joinToString("")
    }

    fun createHousehold(
        name: String,
        onSuccess: (String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        val trimmedName = name.trim()

        if (trimmedName.length !in 2..50) {
            onError("Ev adı 2-50 karakter olmalıdır.")
            return
        }

        val households = firestore.collection("households")
        val inviteCodes =
            firestore.collection("householdInviteCodes")

        fun attemptCreate(attempt: Int) {
            if (attempt >= 10) {
                onError("Davet kodu oluşturulamadı. Tekrar deneyin.")
                return
            }

            val inviteCode = generateInviteCode()
            val householdRef = households.document()
            val inviteCodeRef =
                inviteCodes.document(inviteCode)

            firestore.runTransaction { transaction ->
                val existingCode =
                    transaction.get(inviteCodeRef)

                if (existingCode.exists()) {
                    return@runTransaction false
                }

                val householdData = hashMapOf(
                    "id" to householdRef.id,
                    "name" to trimmedName,
                    "ownerId" to uid,
                    "inviteCode" to inviteCode,
                    "memberIds" to listOf(uid),
                    "createdAt" to System.currentTimeMillis()
                )

                transaction.set(
                    householdRef,
                    householdData
                )

                transaction.set(
                    inviteCodeRef,
                    hashMapOf(
                        "householdId" to householdRef.id
                    )
                )

                true
            }.addOnSuccessListener { created ->
                if (created) {
                    onSuccess(householdRef.id, inviteCode)
                } else {
                    attemptCreate(attempt + 1)
                }
            }.addOnFailureListener { exception ->
                onError(
                    exception.localizedMessage
                        ?: "Ev oluşturulurken bir hata oluştu."
                )
            }
        }

        attemptCreate(0)
    }

    fun approveJoinRequest(
        householdId: String,
        userId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val ownerId = auth.currentUser?.uid

        if (ownerId == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        val householdRef = firestore
            .collection("households")
            .document(householdId)

        val requestRef = householdRef
            .collection("joinRequests")
            .document(userId)

        firestore.runTransaction { transaction ->
            val household =
                transaction.get(householdRef)

            val joinRequest =
                transaction.get(requestRef)

            if (!household.exists() || !joinRequest.exists()) {
                throw IllegalStateException(
                    "Ev veya katılma isteği bulunamadı."
                )
            }

            if (household.getString("ownerId") != ownerId) {
                throw IllegalStateException(
                    "Bu işlemi yalnızca ev sahibi yapabilir."
                )
            }

            if (joinRequest.getString("status") != "pending") {
                throw IllegalStateException(
                    "Bu istek artık beklemede değil."
                )
            }

            if (
                joinRequest.getString("userId") != userId ||
                joinRequest.getString("householdId") != householdId ||
                joinRequest.getString("inviteCode") !=
                household.getString("inviteCode")
            ) {
                throw IllegalStateException(
                    "Katılma isteği bilgileri geçersiz."
                )
            }

            val memberIds =
                household.get("memberIds") as? List<*>
                    ?: throw IllegalStateException(
                        "Üye listesi bulunamadı."
                    )

            if (userId in memberIds) {
                throw IllegalStateException(
                    "Kullanıcı zaten evin üyesi."
                )
            }

            transaction.update(
                householdRef,
                "memberIds",
                memberIds.filterIsInstance<String>() + userId
            )

            transaction.update(
                requestRef,
                "status",
                "approved"
            )

            null
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { exception ->
            onError(
                exception.localizedMessage
                    ?: "Katılma isteği onaylanamadı."
            )
        }
    }

    fun requestToJoinHousehold(
        inviteCode: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        val code = inviteCode.trim().uppercase()

        if (!code.matches(Regex("^[A-HJ-NP-Z2-9]{6}$"))) {
            onError("Geçerli bir 6 karakterli davet kodu girin.")
            return
        }

        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener userSuccess@{ userDocument ->

                if (!userDocument.exists()) {
                    onError("Kullanıcı profili bulunamadı.")
                    return@userSuccess
                }

                val userName =
                    userDocument.getString("name")
                        ?.trim().orEmpty()

                val userEmail =
                    userDocument.getString("email")
                        ?.trim().orEmpty()

                if (userName.isBlank() || userEmail.isBlank()) {
                    onError(
                        "Kullanıcı adı veya e-posta bilgisi eksik."
                    )
                    return@userSuccess
                }

                val codeRef = firestore
                    .collection("householdInviteCodes")
                    .document(code)

                codeRef.get()
                    .addOnSuccessListener codeSuccess@{ codeDocument ->

                        val householdId =
                            codeDocument.getString("householdId")

                        if (householdId.isNullOrBlank()) {
                            onError("Davet kodu bulunamadı.")
                            return@codeSuccess
                        }

                        val requestRef = firestore
                            .collection("households")
                            .document(householdId)
                            .collection("joinRequests")
                            .document(uid)

                        val requestData = hashMapOf(
                            "userId" to uid,
                            "householdId" to householdId,
                            "inviteCode" to code,
                            "status" to "pending",
                            "createdAt" to System.currentTimeMillis(),
                            "userName" to userName,
                            "userEmail" to userEmail
                        )

                        requestRef.set(requestData)
                            .addOnSuccessListener {
                                onSuccess()
                            }
                            .addOnFailureListener { exception ->
                                onError(
                                    exception.localizedMessage
                                        ?: "Katılma isteği gönderilemedi."
                                )
                            }
                    }
                    .addOnFailureListener { exception ->
                        onError(
                            exception.localizedMessage
                                ?: "Davet kodu kontrol edilemedi."
                        )
                    }
            }
            .addOnFailureListener { exception ->
                onError(
                    exception.localizedMessage
                        ?: "Kullanıcı bilgileri alınamadı."
                )
            }
    }

    fun getPendingJoinRequests(
        householdId: String,
        onSuccess: (List<HouseholdJoinRequest>) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        val householdRef = firestore
            .collection("households")
            .document(householdId)

        householdRef.get()
            .addOnSuccessListener { household ->

                if (household.getString("ownerId") != uid) {
                    onError(
                        "Katılma isteklerini yalnızca ev sahibi görebilir."
                    )
                    return@addOnSuccessListener
                }

                householdRef.collection("joinRequests")
                    .whereEqualTo("status", "pending")
                    .get()
                    .addOnSuccessListener { snapshot ->

                        val requests =
                            snapshot.documents.mapNotNull { document ->
                                document.toObject(
                                    HouseholdJoinRequest::class.java
                                )
                            }

                        onSuccess(requests)
                    }
                    .addOnFailureListener { exception ->
                        onError(
                            exception.localizedMessage
                                ?: "Katılma istekleri alınamadı."
                        )
                    }
            }
            .addOnFailureListener { exception ->
                onError(
                    exception.localizedMessage
                        ?: "Ev bilgileri alınamadı."
                )
            }
    }

    fun rejectJoinRequest(
        householdId: String,
        userId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val ownerId = auth.currentUser?.uid

        if (ownerId == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        val householdRef = firestore
            .collection("households")
            .document(householdId)

        val requestRef = householdRef
            .collection("joinRequests")
            .document(userId)

        firestore.runTransaction { transaction ->
            val household =
                transaction.get(householdRef)

            val request =
                transaction.get(requestRef)

            if (!household.exists() || !request.exists()) {
                throw IllegalStateException(
                    "Ev veya katılma isteği bulunamadı."
                )
            }

            if (household.getString("ownerId") != ownerId) {
                throw IllegalStateException(
                    "Bu işlemi yalnızca ev sahibi yapabilir."
                )
            }

            if (request.getString("status") != "pending") {
                throw IllegalStateException(
                    "Bu katılma isteği artık beklemede değil."
                )
            }

            if (
                request.getString("userId") != userId ||
                request.getString("householdId") != householdId ||
                request.getString("inviteCode") !=
                household.getString("inviteCode")
            ) {
                throw IllegalStateException(
                    "Katılma isteği bilgileri geçersiz."
                )
            }

            transaction.update(
                requestRef,
                "status",
                "rejected"
            )

            null
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { exception ->
            onError(
                exception.localizedMessage
                    ?: "Katılma isteği reddedilemedi."
            )
        }
    }

    fun getOwnedHouseholdId(
        onSuccess: (String?) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        firestore.collection("households")
            .whereEqualTo("ownerId", uid)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                onSuccess(
                    snapshot.documents.firstOrNull()?.id
                )
            }
            .addOnFailureListener { exception ->
                onError(
                    exception.localizedMessage
                        ?: "Ortak ev bilgisi alınamadı."
                )
            }
    }

    fun getMemberHouseholdId(
        onSuccess: (String?) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        firestore.collection("households")
            .whereArrayContains("memberIds", uid)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                onSuccess(
                    snapshot.documents.firstOrNull()?.id
                )
            }
            .addOnFailureListener { exception ->
                onError(
                    exception.localizedMessage
                        ?: "Ortak ev üyeliği kontrol edilemedi."
                )
            }
    }

    fun leaveHousehold(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("Önce giriş yapmalısınız.")
            return
        }

        firestore.collection("households")
            .whereArrayContains("memberIds", uid)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->

                val householdDocument =
                    snapshot.documents.firstOrNull()

                if (householdDocument == null) {
                    onError(
                        "Üye olduğunuz bir ortak ev bulunamadı."
                    )
                    return@addOnSuccessListener
                }

                val householdRef =
                    householdDocument.reference

                firestore.runTransaction { transaction ->
                    val household =
                        transaction.get(householdRef)

                    if (!household.exists()) {
                        throw IllegalStateException(
                            "Ortak ev bulunamadı."
                        )
                    }

                    if (household.getString("ownerId") == uid) {
                        throw IllegalStateException(
                            "Ev sahibi ortak evden ayrılamaz."
                        )
                    }

                    val memberIds =
                        household.get("memberIds") as? List<*>
                            ?: throw IllegalStateException(
                                "Üye listesi bulunamadı."
                            )

                    if (uid !in memberIds) {
                        throw IllegalStateException(
                            "Bu ortak evin üyesi değilsiniz."
                        )
                    }

                    transaction.update(
                        householdRef,
                        "memberIds",
                        memberIds.filterIsInstance<String>()
                            .filter { it != uid }
                    )

                    null
                }.addOnSuccessListener {
                    onSuccess()
                }.addOnFailureListener { exception ->
                    onError(
                        exception.localizedMessage
                            ?: "Ortak evden ayrılırken hata oluştu."
                    )
                }
            }
            .addOnFailureListener { exception ->
                onError(
                    exception.localizedMessage
                        ?: "Ortak ev üyeliği kontrol edilemedi."
                )
            }
    }
}
