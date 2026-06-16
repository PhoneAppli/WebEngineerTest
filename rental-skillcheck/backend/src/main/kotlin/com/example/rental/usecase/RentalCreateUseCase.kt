package com.example.rental.usecase

import com.example.rental.adapter.RentalRepository
import com.example.rental.domain.Rental
import com.example.rental.domain.RentalDomainService
import com.example.rental.domain.RentalPeriod
import org.slf4j.LoggerFactory
import java.time.LocalDateTime
import java.util.UUID

data class CreateRentalCommand(
    val itemId: String,
    val pickUpAt: LocalDateTime,
    val returnAt: LocalDateTime,
)

/** トランザクション境界を表す薄い抽象。block を 1 つのトランザクションで実行する。 */
fun interface TransactionRunner {
    fun <T> run(block: () -> T): T
}

/** 外部の課金・契約システムへの連携。本体とは別系統で結果整合に同期する。 */
interface ExternalBillingService {
    fun syncReservation(rentalId: String, itemId: String)
}

class RentalCreateUseCase(
    private val repository: RentalRepository,
    private val billing: ExternalBillingService,
    private val domainService: RentalDomainService,
    private val tx: TransactionRunner,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun handle(command: CreateRentalCommand): Result<Rental> {
        val period = RentalPeriod.create(command.pickUpAt, command.returnAt)
            .getOrElse { return Result.failure(it) }

        val created: Result<Rental> = tx.run {
            val item = repository.getAndLockOrNull(command.itemId)!!
            val existing = repository.findActiveByItemId(item.id).map { it.period }
            if (domainService.isOverCapacity(existing, period, item.capacity)) {
                Result.failure(IllegalStateException("no available item for the requested period"))
            } else {
                val reserved = Rental.Reserved(
                    id = UUID.randomUUID().toString(),
                    itemId = item.id,
                    period = period,
                )
                Result.success(repository.save(reserved))
            }
        }

        created.onSuccess { rental ->
            try {
                billing.syncReservation(rental.id, rental.itemId)
            } catch (e: Exception) {
                log.warn("failed to sync billing for rental={}, will reconcile later", rental.id, e)
            }
        }
        return created
    }
}
