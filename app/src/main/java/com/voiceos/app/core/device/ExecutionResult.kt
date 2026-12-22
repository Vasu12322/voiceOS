package com.voiceos.app.core.device

data class ContactMatch(
    val name: String,
    val phoneNumber: String
)

enum class ContactActionKind {
    CALL,
    SMS,
    WHATSAPP,
    EMAIL
}

sealed interface ExecutionResult {
    data class Success(val message: String, val autoSendPending: Boolean = false) : ExecutionResult
    data class Failure(val message: String) : ExecutionResult
    data class ContactsPermissionRequired(val queryName: String) : ExecutionResult
    data class CallPhonePermissionRequired(val queryName: String) : ExecutionResult
    data class ConfirmationRequired(
        val title: String,
        val message: String,
        val contactName: String,
        val matches: List<ContactMatch>,
        val actionKind: ContactActionKind,
        val prefillMessage: String? = null
    ) : ExecutionResult
}
