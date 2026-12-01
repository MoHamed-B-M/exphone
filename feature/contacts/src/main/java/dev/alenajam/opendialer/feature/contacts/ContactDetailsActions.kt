package dev.alenajam.opendialer.feature.contacts

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import dev.alenajam.opendialer.core.common.CommonUtils

/** Intents triggered by the Contact Details quick actions and overflow menu. */
object ContactDetailsActions {
    fun call(context: Context, number: String) {
        if (number.isBlank()) return
        context.startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun text(context: Context, number: String) {
        CommonUtils.makeSms(context, number.takeIf { it.isNotBlank() })
    }

    fun video(context: Context, number: String) {
        if (number.isBlank()) return
        context.startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                .putExtra("android.intent.extra.START_VIDEO_CALL", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun email(context: Context, address: String) {
        if (address.isBlank()) return
        context.startActivity(
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun directions(context: Context, query: String) {
        if (query.isBlank()) return
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun edit(context: Context, contactId: Int) {
        if (contactId <= 0) return
        val contactUri = Uri.withAppendedPath(
            ContactsContract.Contacts.CONTENT_URI,
            contactId.toString()
        )
        context.startActivity(
            Intent(Intent.ACTION_EDIT, contactUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun share(context: Context, contactId: Int) {
        if (contactId <= 0) return
        val contactUri = Uri.withAppendedPath(
            ContactsContract.Contacts.CONTENT_URI,
            contactId.toString()
        )
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/x-vcard")
            .putExtra(Intent.EXTRA_STREAM, contactUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(Intent.createChooser(intent, null))
    }

    fun help(context: Context) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(context.getString(R.string.contact_details_help_url)))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
