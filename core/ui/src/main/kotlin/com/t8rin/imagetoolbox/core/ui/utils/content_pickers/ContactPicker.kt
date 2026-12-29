/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *  
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

@file:Suppress("unused")

package com.t8rin.imagetoolbox.core.ui.utils.content_pickers

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsPickerSessionContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Person
import com.t8rin.imagetoolbox.core.ui.theme.mixedContainer
import com.t8rin.imagetoolbox.core.ui.theme.onMixedContainer
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.isInstalledFromPlayStore
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.isPermissionDeclared
import com.t8rin.imagetoolbox.core.ui.utils.permission.PermissionUtils.hasPermissionAllowed
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalComponentActivity
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.logger.makeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
@Immutable
fun interface ContactPicker : ResultLauncher {
    fun pickContact()
    override fun launch() = pickContact()
}

@Composable
fun rememberContactPicker(
    phoneOnly: Boolean = false,
    onFailure: () -> Unit = {},
    onSuccess: (Contact) -> Unit,
): ContactPicker {
    val scope = rememberCoroutineScope()
    val context = LocalComponentActivity.current
    val useContactPermission = remember(context) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN &&
                !context.isInstalledFromPlayStore() &&
                context.isPermissionDeclared(Manifest.permission.READ_CONTACTS)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode != Activity.RESULT_OK || uri == null || uri == Uri.EMPTY) {
            onFailure()
            return@rememberLauncherForActivityResult
        }

        scope.launch {
            val contact = runSuspendCatching {
                uri.parseContact(useContactPermission)
            }.onFailure(AppToastHost::showFailureToast).getOrNull()

            if (contact == null || contact.isEmpty() || phoneOnly && contact.phones.isEmpty()) {
                onFailure()
            } else onSuccess(contact)
        }
    }

    val picker = remember(launcher, useContactPermission, phoneOnly, onFailure) {
        val intent = createContactPickerIntent(useContactPermission, phoneOnly)
        ContactPicker {
            "Pick Contact Start".makeLog()
            runCatching {
                launcher.launch(intent)
            }.onFailure {
                it.makeLog("Pick Contact Failure")
                onFailure()
                AppToastHost.showFailureToast(it)
            }.onSuccess {
                "Pick Contact Success".makeLog()
            }
        }
    }

    if (!useContactPermission) return picker

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            picker.pickContact()
        } else {
            AppToastHost.showToast(
                message = getString(R.string.grant_contact_permission),
                icon = Icons.Outlined.Person
            )
        }
    }

    return remember(context, picker, requestPermissionLauncher) {
        ContactPicker {
            if (context.hasPermissionAllowed(Manifest.permission.READ_CONTACTS)) {
                picker.pickContact()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        }
    }
}

private fun createContactPickerIntent(
    useContactPermission: Boolean,
    phoneOnly: Boolean
): Intent {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN) {
        return Intent(Intent.ACTION_PICK).setType(
            if (useContactPermission) Contacts.CONTENT_TYPE else Phone.CONTENT_TYPE
        )
    }

    val fields = arrayListOf(Phone.CONTENT_ITEM_TYPE)
    if (!phoneOnly) {
        fields.add(StructuredName.CONTENT_ITEM_TYPE)
        fields.add(Email.CONTENT_ITEM_TYPE)
        fields.add(StructuredPostal.CONTENT_ITEM_TYPE)
        fields.add(Organization.CONTENT_ITEM_TYPE)
        fields.add(Website.CONTENT_ITEM_TYPE)
    }

    return Intent(ContactsPickerSessionContract.ACTION_PICK_CONTACTS).putStringArrayListExtra(
        ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_REQUESTED_DATA_FIELDS,
        fields
    )
}

@Composable
fun ContactPickerButton(
    phoneOnly: Boolean = false,
    onPicked: (Contact) -> Unit
) {
    val contactPicker = rememberContactPicker(
        phoneOnly = phoneOnly,
        onSuccess = onPicked
    )

    EnhancedButton(
        onClick = contactPicker::pickContact,
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.mixedContainer,
        contentColor = MaterialTheme.colorScheme.onMixedContainer
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.pick_contact)
            )
        }
    }
}

data class Contact(
    val addresses: List<Address>,
    val emails: List<Email>,
    val name: PersonName,
    val organization: String,
    val phones: List<Phone>,
    val title: String,
    val urls: List<String>
) {
    constructor() : this(
        addresses = emptyList(),
        emails = emptyList(),
        name = PersonName(),
        organization = "",
        phones = emptyList(),
        title = "",
        urls = emptyList()
    )

    data class Address(
        val addressLines: List<String>,
        val type: Int
    )

    data class PersonName(
        val first: String,
        val formattedName: String,
        val last: String,
        val middle: String,
        val prefix: String,
        val pronunciation: String,
        val suffix: String
    ) {
        constructor() : this(
            first = "",
            formattedName = "",
            last = "",
            middle = "",
            prefix = "",
            pronunciation = "",
            suffix = ""
        )

        fun isEmpty() = first.isBlank() &&
                formattedName.isBlank() &&
                last.isBlank() &&
                middle.isBlank() &&
                prefix.isBlank() &&
                pronunciation.isBlank() &&
                suffix.isBlank()
    }

    data class Email(
        val address: String,
        val body: String,
        val subject: String,
        val type: Int
    ) {
        constructor() : this(
            address = "",
            body = "",
            subject = "",
            type = 0
        )

        fun isEmpty(): Boolean = address.isBlank() && body.isBlank() && subject.isBlank()
    }

    data class Phone(
        val number: String,
        val type: Int
    ) {
        constructor() : this(
            number = "",
            type = 0
        )

        fun isEmpty(): Boolean = number.isBlank()
    }

    fun isEmpty(): Boolean =
        addresses.isEmpty() && emails.isEmpty() && name.isEmpty() && organization.isBlank() && phones.isEmpty() && title.isBlank() && urls.isEmpty()
}

private suspend fun Uri.parseContact(
    useContactPermission: Boolean
): Contact? = withContext(Dispatchers.IO) {
    val resolver = appContext.contentResolver
    val dataUri = if (useContactPermission) {
        val id = resolver.query(
            this@parseContact,
            arrayOf(Contacts._ID),
            null,
            null,
            null
        )?.use {
            if (it.moveToFirst()) it.getLong(0) else null
        } ?: return@withContext null

        Uri.withAppendedPath(
            ContentUris.withAppendedId(Contacts.CONTENT_URI, id),
            Contacts.Data.CONTENT_DIRECTORY
        )
    } else this@parseContact

    resolver.query(
        dataUri,
        arrayOf(
            Data.MIMETYPE,
            Data.DATA1,
            Data.DATA2,
            Data.DATA3,
            Data.DATA4,
            Data.DATA5,
            Data.DATA6,
            Contacts.DISPLAY_NAME,
            Contacts.PHONETIC_NAME
        ),
        null,
        null,
        null
    )?.use { it.readContact() }
}

private fun Cursor.readContact(): Contact {
    var name: Contact.PersonName? = null
    var organization: String? = null
    var title = ""
    var displayName = ""
    val phones = mutableListOf<Contact.Phone>()
    val emails = mutableListOf<Contact.Email>()
    val addresses = mutableListOf<Contact.Address>()
    val urls = mutableListOf<String>()

    while (moveToNext()) {
        when (getStringOrEmpty(Data.MIMETYPE)) {
            StructuredName.CONTENT_ITEM_TYPE -> if (name == null) {
                name = Contact.PersonName(
                    first = getStringOrEmpty(StructuredName.GIVEN_NAME),
                    formattedName = getStringOrEmpty(StructuredName.DISPLAY_NAME),
                    last = getStringOrEmpty(StructuredName.FAMILY_NAME),
                    middle = getStringOrEmpty(StructuredName.MIDDLE_NAME),
                    prefix = getStringOrEmpty(StructuredName.PREFIX),
                    pronunciation = getStringOrEmpty(Contacts.PHONETIC_NAME),
                    suffix = getStringOrEmpty(StructuredName.SUFFIX)
                )
            }

            Phone.CONTENT_ITEM_TYPE -> {
                displayName = getStringOrEmpty(Contacts.DISPLAY_NAME)
                phones.add(
                    Contact.Phone(
                        number = getStringOrEmpty(Phone.NUMBER),
                        type = getIntOrZero(Phone.TYPE)
                    )
                )
            }

            Email.CONTENT_ITEM_TYPE -> {
                emails.add(
                    Contact.Email(
                        address = getStringOrEmpty(Email.ADDRESS),
                        body = "",
                        subject = "",
                        type = getIntOrZero(Email.TYPE)
                    )
                )
            }

            StructuredPostal.CONTENT_ITEM_TYPE -> {
                val address = getStringOrEmpty(StructuredPostal.FORMATTED_ADDRESS)
                if (address.isNotBlank()) {
                    addresses.add(
                        Contact.Address(
                            addressLines = address.split("\n"),
                            type = getIntOrZero(StructuredPostal.TYPE)
                        )
                    )
                }
            }

            Organization.CONTENT_ITEM_TYPE -> if (organization == null) {
                organization = getStringOrEmpty(Organization.COMPANY)
                title = getStringOrEmpty(Organization.TITLE)
            }

            Website.CONTENT_ITEM_TYPE -> {
                val url = getStringOrEmpty(Website.URL)
                if (url.isNotBlank()) urls.add(url)
            }
        }
    }

    return Contact(
        addresses = addresses,
        emails = emails,
        name = name ?: Contact.PersonName().copy(
            first = displayName,
            formattedName = displayName
        ),
        organization = organization.orEmpty(),
        phones = phones,
        title = title,
        urls = urls
    )
}

private fun Cursor.getStringOrEmpty(column: String): String =
    runCatching { getString(getColumnIndexOrThrow(column)) }.getOrNull() ?: ""

private fun Cursor.getIntOrZero(column: String): Int =
    runCatching { getInt(getColumnIndexOrThrow(column)) }.getOrNull() ?: 0