package com.voiceos.app.core.device

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.voiceos.app.core.accessibility.VoiceOSAccessibilityService
import java.util.Locale

class CallController(private val context: Context) {

    fun prepareContactAction(
        contactName: String,
        actionKind: ContactActionKind,
        prefillMessage: String? = null,
        allowPermissionPrompt: Boolean = true,
        allowCallPrompt: Boolean = true
    ): ExecutionResult {
        val trimmed = contactName.trim()
        if (trimmed.isEmpty()) {
            return ExecutionResult.Failure("Please specify a contact name.")
        }

        val hasContactsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasContactsPermission) {
            if (allowPermissionPrompt) {
                return ExecutionResult.ContactsPermissionRequired(trimmed)
            }
            val actionLabel = when (actionKind) {
                ContactActionKind.CALL -> "phone dialer"
                ContactActionKind.SMS -> "SMS app"
                ContactActionKind.WHATSAPP -> "WhatsApp"
                ContactActionKind.EMAIL -> "email app"
            }
            return ExecutionResult.ConfirmationRequired(
                title = "Contacts Permission Denied",
                message = "Contacts permission was not granted. Open the $actionLabel anyway for \"$trimmed\"?",
                contactName = trimmed,
                matches = emptyList(),
                actionKind = actionKind,
                prefillMessage = prefillMessage
            )
        }

        if (actionKind == ContactActionKind.CALL && allowCallPrompt) {
            val hasCallPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CALL_PHONE
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasCallPermission) {
                return ExecutionResult.CallPhonePermissionRequired(trimmed)
            }
        }

        val matches = if (actionKind == ContactActionKind.EMAIL) {
            findSavedEmails(trimmed)
        } else {
            findSavedContacts(trimmed)
        }
        return when {
            matches.size == 1 -> {
                val match = matches.first()
                executeConfirmedAction(
                    actionKind = actionKind,
                    phoneNumber = match.phoneNumber,
                    prefillMessage = prefillMessage,
                    displayName = match.name
                )
            }
            matches.size > 1 -> {
                ExecutionResult.ConfirmationRequired(
                    title = "Choose Saved Contact",
                    message = "Found ${matches.size} saved contacts matching \"$trimmed\". Select one below:",
                    contactName = trimmed,
                    matches = matches,
                    actionKind = actionKind,
                    prefillMessage = prefillMessage
                )
            }
            else -> {
                ExecutionResult.ConfirmationRequired(
                    title = "Contact Not Found",
                    message = "No saved contact matched \"$trimmed\". Open the app anyway?",
                    contactName = trimmed,
                    matches = emptyList(),
                    actionKind = actionKind,
                    prefillMessage = prefillMessage
                )
            }
        }
    }

    fun executeConfirmedAction(
        actionKind: ContactActionKind,
        phoneNumber: String?,
        prefillMessage: String? = null,
        displayName: String? = null
    ): ExecutionResult = when (actionKind) {
        ContactActionKind.CALL -> openDialer(phoneNumber, displayName)
        ContactActionKind.SMS -> openSms(phoneNumber, prefillMessage, displayName)
        ContactActionKind.WHATSAPP -> openWhatsApp(phoneNumber, prefillMessage, displayName)
        ContactActionKind.EMAIL -> openEmail(phoneNumber, prefillMessage)
    }

    fun openDialer(phoneNumber: String?, displayName: String? = null): ExecutionResult {
        val label = displayName ?: phoneNumber ?: "contact"
        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCallPermission && !phoneNumber.isNullOrBlank()) {
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:${Uri.encode(phoneNumber)}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (callIntent.resolveActivity(context.packageManager) != null) {
                return launchSafely(
                    callIntent,
                    "Calling $label.",
                    "No phone app found to place call."
                )
            }
        }

        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            if (!phoneNumber.isNullOrBlank()) {
                data = Uri.parse("tel:${Uri.encode(phoneNumber)}")
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchSafely(
            dialIntent,
            if (phoneNumber != null) "Dialer opened for $label." else "Phone dialer opened.",
            "No phone dialer app found on this device."
        )
    }

    private fun openSms(phoneNumber: String?, message: String?, displayName: String? = null): ExecutionResult {
        val label = displayName ?: phoneNumber ?: "contact"
        val targetUri = if (!phoneNumber.isNullOrBlank()) {
            Uri.parse("smsto:${Uri.encode(phoneNumber)}")
        } else {
            Uri.parse("smsto:")
        }
        val intent = Intent(Intent.ACTION_SENDTO, targetUri).apply {
            if (!message.isNullOrBlank()) {
                putExtra("sms_body", message)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canAutoSend = !message.isNullOrBlank() && VoiceOSAccessibilityService.instance != null
        val successMsg = when {
            canAutoSend -> "Sending SMS to $label."
            !message.isNullOrBlank() -> "Messages opened for $label with your message typed."
            else -> "Messages opened for $label."
        }
        return launchSafely(
            intent,
            successMsg,
            "No SMS app found on this device.",
            autoSendPending = canAutoSend
        )
    }

    private fun openWhatsApp(phoneNumber: String?, message: String?, displayName: String? = null): ExecutionResult {
        val label = displayName ?: phoneNumber ?: "contact"
        val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg) != null
        }

        if (phoneNumber.isNullOrBlank()) {
            val pkg = waPackage
                ?: return ExecutionResult.Failure("WhatsApp is not installed on this device.")
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                ?: return ExecutionResult.Failure("WhatsApp could not be opened.")
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return launchSafely(launch, "WhatsApp opened.", "WhatsApp could not be opened.")
        }

        val digitsOnly = formatWhatsAppDigits(phoneNumber)
        val textParam = message?.let { "&text=${Uri.encode(it)}" }.orEmpty()
        val deepLinkUri = Uri.parse("whatsapp://send?phone=$digitsOnly$textParam")
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
            if (waPackage != null) setPackage(waPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canAutoSend = !message.isNullOrBlank() && VoiceOSAccessibilityService.instance != null
        val successMsg = when {
            canAutoSend -> "Sending WhatsApp message to $label."
            !message.isNullOrBlank() -> "Opened WhatsApp chat for $label with your message typed."
            else -> "Opened WhatsApp chat for $label."
        }
        if (deepLinkIntent.resolveActivity(context.packageManager) != null) {
            return launchSafely(
                deepLinkIntent,
                successMsg,
                "Could not open WhatsApp.",
                autoSendPending = canAutoSend
            )
        }

        val webUri = Uri.parse("https://wa.me/$digitsOnly${if (!message.isNullOrBlank()) "?text=${Uri.encode(message)}" else ""}")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchSafely(
            webIntent,
            successMsg,
            "Could not open WhatsApp.",
            autoSendPending = canAutoSend
        )
    }

    private fun formatWhatsAppDigits(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    private fun openEmail(emailAddress: String?, subject: String?): ExecutionResult {
        val targetUri = if (!emailAddress.isNullOrBlank()) {
            Uri.parse("mailto:${Uri.encode(emailAddress)}")
        } else {
            Uri.parse("mailto:")
        }
        val intent = Intent(Intent.ACTION_SENDTO, targetUri).apply {
            if (!subject.isNullOrBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchSafely(
            intent,
            if (emailAddress != null) "Email compose opened for $emailAddress." else "Email app opened.",
            "No email app found on this device."
        )
    }

    private fun launchSafely(
        intent: Intent,
        successMsg: String,
        missingMsg: String,
        autoSendPending: Boolean = false
    ): ExecutionResult {
        return try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                ExecutionResult.Success(successMsg, autoSendPending = autoSendPending)
            } else {
                ExecutionResult.Failure(missingMsg)
            }
        } catch (e: Exception) {
            ExecutionResult.Failure("Could not complete action: ${e.message ?: "Unknown error"}")
        }
    }

    private fun findSavedContacts(query: String): List<ContactMatch> {
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$query%")
        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"

        val results = mutableListOf<ContactMatch>()
        val seenNumbers = mutableSetOf<String>()
        val lowerQuery = query.lowercase(Locale.ROOT)

        try {
            context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                while (cursor.moveToNext() && results.size < 8) {
                    val name = cursor.getString(0)?.trim() ?: continue
                    val number = cursor.getString(1)?.trim() ?: continue
                    val normalizedNum = number.filter { it.isDigit() || it == '+' }
                    if (normalizedNum.isNotEmpty() && seenNumbers.add(normalizedNum)) {
                        results.add(ContactMatch(name = name, phoneNumber = number))
                    }
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return results.sortedWith(
            compareByDescending<ContactMatch> { it.name.lowercase(Locale.ROOT) == lowerQuery }
                .thenByDescending { it.name.lowercase(Locale.ROOT).startsWith(lowerQuery) }
        ).take(5)
    }

    private fun findSavedEmails(query: String): List<ContactMatch> {
        val uri = ContactsContract.CommonDataKinds.Email.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Email.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Email.ADDRESS
        )
        val selection = "${ContactsContract.CommonDataKinds.Email.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$query%")
        val sortOrder = "${ContactsContract.CommonDataKinds.Email.DISPLAY_NAME} ASC"

        val results = mutableListOf<ContactMatch>()
        val seenEmails = mutableSetOf<String>()
        val lowerQuery = query.lowercase(Locale.ROOT)

        try {
            context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                while (cursor.moveToNext() && results.size < 8) {
                    val name = cursor.getString(0)?.trim() ?: continue
                    val email = cursor.getString(1)?.trim() ?: continue
                    if (email.isNotEmpty() && seenEmails.add(email.lowercase(Locale.ROOT))) {
                        results.add(ContactMatch(name = name, phoneNumber = email))
                    }
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return results.sortedWith(
            compareByDescending<ContactMatch> { it.name.lowercase(Locale.ROOT) == lowerQuery }
                .thenByDescending { it.name.lowercase(Locale.ROOT).startsWith(lowerQuery) }
        ).take(5)
    }
}
