package dev.alenajam.opendialer.feature.contacts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.alenajam.opendialer.data.contacts.ContactsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactDetailsUiState(
    val name: String = "",
    val photoUri: String? = null,
    val phoneNumbers: List<String> = emptyList(),
    val email: String? = null,
    val isProfile: Boolean = false,
)

@HiltViewModel
class ContactDetailsViewModel
@Inject constructor(
    private val repository: ContactsRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val contactId: Int = savedStateHandle["contactId"] ?: -1

    private val _uiState = MutableStateFlow(ContactDetailsUiState())
    val uiState: StateFlow<ContactDetailsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val numbers = runCatching { repository.getContactNumbers(contactId) }
                .getOrDefault(emptyList())
            val emails = runCatching { repository.getContactEmails(contactId) }
                .getOrDefault(emptyList())

            combine(
                repository.getContacts(),
                repository.getProfileContact(),
            ) { contacts, profile ->
                val contact = contacts.firstOrNull { it.id == contactId }
                ContactDetailsUiState(
                    name = contact?.name.orEmpty(),
                    photoUri = contact?.photoUri,
                    phoneNumbers = numbers,
                    email = emails.firstOrNull(),
                    isProfile = profile?.id == contactId,
                )
            }.collect { _uiState.value = it }
        }
    }
}
