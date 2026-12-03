package dev.alenajam.opendialer.feature.contacts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.alenajam.opendialer.core.common.telecom.CallScreeningPreferences
import dev.alenajam.opendialer.data.calls.CallsRepository
import dev.alenajam.opendialer.data.contacts.ContactsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactDetailsUiState(
    val name: String = "",
    val photoUri: String? = null,
    val phoneNumbers: List<String> = emptyList(),
    val email: String? = null,
    val isProfile: Boolean = false,
    val isBlocked: Boolean = false,
    val isSpam: Boolean = false,
)

@HiltViewModel
class ContactDetailsViewModel
@Inject constructor(
    private val repository: ContactsRepository,
    private val callsRepository: CallsRepository,
    private val callScreeningPreferences: CallScreeningPreferences,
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
                val primaryNumber = numbers.firstOrNull()
                ContactDetailsUiState(
                    name = contact?.name.orEmpty(),
                    photoUri = contact?.photoUri,
                    phoneNumbers = numbers,
                    email = emails.firstOrNull(),
                    isProfile = profile?.id == contactId,
                    isBlocked = callScreeningPreferences.isBlocked(primaryNumber),
                    isSpam = callScreeningPreferences.isSpam(primaryNumber),
                )
            }.collect { _uiState.value = it }
        }
    }

    /** Blocks or unblocks the contact's primary number in both the local and system lists. */
    fun toggleBlock(number: String) {
        val shouldBlock = !_uiState.value.isBlocked
        viewModelScope.launch {
            if (shouldBlock) {
                callsRepository.blockCaller(number)
            } else {
                callsRepository.unblockCaller(number)
            }
            refreshScreeningState()
        }
    }

    fun toggleSpam(number: String) {
        if (_uiState.value.isSpam) {
            callScreeningPreferences.removeSpam(number)
        } else {
            callScreeningPreferences.addSpam(number)
        }
        refreshScreeningState()
    }

    private fun refreshScreeningState() {
        val primaryNumber = _uiState.value.phoneNumbers.firstOrNull()
        _uiState.update {
            it.copy(
                isBlocked = callScreeningPreferences.isBlocked(primaryNumber),
                isSpam = callScreeningPreferences.isSpam(primaryNumber),
            )
        }
    }
}
