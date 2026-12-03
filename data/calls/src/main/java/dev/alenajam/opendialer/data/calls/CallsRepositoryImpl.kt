package dev.alenajam.opendialer.data.calls

import android.app.Application
import android.database.ContentObserver
import android.provider.BlockedNumberContract
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.exception.Failure
import dev.alenajam.opendialer.core.common.telecom.CallScreeningPreferences
import dev.alenajam.opendialer.core.common.functional.Either
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallsRepositoryImpl @Inject constructor(
    private val app: Application,
    private val voicemailNumberProvider: VoicemailNumberProvider,
    private val callScreeningPreferences: CallScreeningPreferences,
) : CallsRepository {

    @OptIn(FlowPreview::class)
    override fun observeCallLogChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }

        app.contentResolver.registerContentObserver(CallsData.getUri(app), true, observer)
        awaitClose {
            app.contentResolver.unregisterContentObserver(observer)
        }
    }.debounce(CALL_LOG_CHANGE_DEBOUNCE_MILLIS).conflate()

    override suspend fun getCallsPage(
        filter: CallLogFilter,
        limit: Int,
        offset: Int,
    ): List<DialerCallEntity> = withContext(Dispatchers.IO) {
        CallsData.getPageCursor(
            contentResolver = app.contentResolver,
            uri = CallsData.getUri(app),
            filter = filter,
            limit = limit,
            offset = offset,
        )?.use { cursor ->
            CallsData.getData(
                cursor = cursor,
                voicemailNumbers = voicemailNumberProvider.getNumbers(),
                contactPhoneTypes = getContactPhoneTypes(app.contentResolver),
            )
        }.orEmpty()
    }

    override suspend fun getCallIdsByNumber(number: String): List<Int> =
        withContext(Dispatchers.IO) {
            if (number.isBlank()) {
                emptyList()
            } else {
                CallsData.getCallIdsByNumber(app, CallsData.getUri(app), number)
            }
        }

    override suspend fun getLastOutgoingNumber(): String? =
        withContext(Dispatchers.IO) {
            CallsData.getLastOutgoingNumber(app.contentResolver, CallsData.getUri(app))
        }

    override suspend fun getCallByIds(
        ids: List<Int>
    ): Either<Failure, List<DialerCallEntity>> = getCallDataByIds(ids)

    fun observeCallByIds(ids: List<Int>): Flow<Either<Failure, List<DialerCallEntity>>> =
        callbackFlow {
            fun emitCallData() {
                trySend(getCallDataByIds(ids))
            }

            val observer = object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) {
                    emitCallData()
                }
            }

            app.contentResolver.registerContentObserver(CallsData.getUri(app), true, observer)
            emitCallData()

            awaitClose {
                app.contentResolver.unregisterContentObserver(observer)
            }
        }

    private fun getCallDataByIds(ids: List<Int>): Either<Failure, List<DialerCallEntity>> {
        val selectedCalls = CallDetailData.getCursor(app.contentResolver, ids)?.use { cursor ->
            CallDetailData.getData(
                cursor = cursor,
                voicemailNumbers = voicemailNumberProvider.getNumbers(),
                contactPhoneTypes = getContactPhoneTypes(app.contentResolver),
            )
        } ?: return Either.Left(Failure.NoData)

        val numbers = selectedCalls.mapNotNull { it.number }.distinct()
        val data = CallDetailData.getCursorForNumbers(app.contentResolver, numbers)?.use { cursor ->
            CallDetailData.getData(
                cursor = cursor,
                voicemailNumbers = voicemailNumberProvider.getNumbers(),
                contactPhoneTypes = getContactPhoneTypes(app.contentResolver),
            )
        } ?: selectedCalls

        return if (data.isEmpty()) {
            Either.Left(Failure.NoData)
        } else {
            Either.Right(data)
        }
    }

    override suspend fun getDetailOptions(call: DialerCall): Either<Failure, List<CallOption>> {
        return with(app) {
            val options = mutableListOf<CallOption>()

            if (!call.isAnonymous()) {
                options.addAll(
                    listOf(
                        CallOption(CallOption.ID_COPY_NUMBER, 0),
                        CallOption(
                            CallOption.ID_EDIT_BEFORE_CALL,
                            0
                        )
                    )
                )
            }

            options.add(
                CallOption(
                    CallOption.ID_DELETE,
                    0
                )
            )

            if (!call.isAnonymous()) {
                // Local screening works without the system blocked-number privileges, so the
                // option is always offered. The system list is only consulted when readable.
                val canUserBlockNumbers = BlockedNumberContract.canCurrentUserBlockNumbers(this)
                val isBlocked = call.contactInfo.number?.let { number ->
                    callScreeningPreferences.isBlocked(number) ||
                            (canUserBlockNumbers && runCatching {
                                BlockedNumbersData.isBlocked(this, number)
                            }.getOrDefault(false))
                } == true
                val blockOption = CallOption(
                    if (isBlocked) CallOption.ID_UNBLOCK_CALLER else CallOption.ID_BLOCK_CALLER,
                    0
                )
                options.add(blockOption)
            }

            Either.Right(options)
        }
    }

    override suspend fun deleteCalls(calls: List<DetailCall>): Either<Failure, Unit> {
        if (!PermissionUtils.hasRecentsPermission(app)) {
            return Either.Left(Failure.NotPermitted)
        }

        var deleted = 0
        calls.forEach {
            deleted += CallsData.delete(app.contentResolver, it.id)
        }

        return if (deleted > 0) Either.Right(Unit) else Either.Left(Failure.LocalFailure)
    }

    override suspend fun blockCaller(number: String): Either<Failure, Unit> =
        withContext(Dispatchers.IO) {
            // The local block list drives CallScreeningService, so keep it even when the
            // system blocked-number provider refuses the write on this device.
            callScreeningPreferences.addBlocked(number)
            if (BlockedNumberContract.canCurrentUserBlockNumbers(app)) {
                runCatching { BlockedNumbersData.insert(app.contentResolver, number) }
            }
            Either.Right(Unit)
        }

    override suspend fun unblockCaller(number: String): Either<Failure, Unit> =
        withContext(Dispatchers.IO) {
            val removedLocally = callScreeningPreferences.removeBlocked(number)
            val removedFromSystem = BlockedNumberContract.canCurrentUserBlockNumbers(app) &&
                    runCatching { BlockedNumbersData.unblock(app, number) }.getOrDefault(0) > 0
            if (removedLocally || removedFromSystem) {
                Either.Right(Unit)
            } else {
                Either.Left(Failure.LocalFailure)
            }
        }

    private companion object {
        const val CALL_LOG_CHANGE_DEBOUNCE_MILLIS = 300L
    }
}
