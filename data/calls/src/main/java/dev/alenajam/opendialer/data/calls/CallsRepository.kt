package dev.alenajam.opendialer.data.calls

import dev.alenajam.opendialer.core.common.exception.Failure
import dev.alenajam.opendialer.core.common.functional.Either
import kotlinx.coroutines.flow.Flow

interface CallsRepository {
    /** Emits when the call log changes, debounced so bursts of writes cause one reload. */
    fun observeCallLogChanges(): Flow<Unit>

    suspend fun getCallsPage(
        filter: CallLogFilter,
        limit: Int,
        offset: Int,
    ): List<DialerCallEntity>

    suspend fun getCallIdsByNumber(number: String): List<Int>

    suspend fun getLastOutgoingNumber(): String?

    suspend fun getCallByIds(
        ids: List<Int>
    ): Either<Failure, List<DialerCallEntity>>

    suspend fun getDetailOptions(call: DialerCall): Either<Failure, List<CallOption>>
    suspend fun deleteCalls(calls: List<DetailCall>): Either<Failure, Unit>
    suspend fun blockCaller(number: String): Either<Failure, Unit>
    suspend fun unblockCaller(number: String): Either<Failure, Unit>
}
