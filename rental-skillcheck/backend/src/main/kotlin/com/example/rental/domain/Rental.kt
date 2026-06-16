package com.example.rental.domain

import java.time.LocalDateTime

/**
 * 貸出の状態機械。
 *
 *   Reserved ──pickUp──▶ PickedUp ──returnItem──▶ Returned
 *      │                    │
 *      │ cancel             │ autoReturn (返却期限超過)
 *      ▼                    ▼
 *   Cancelled            Returned
 *      │
 *      │ autoCancel (no-show)
 *      ▼
 *   AutoCancelled
 */
sealed interface Rental {
    val id: String
    val itemId: String
    val period: RentalPeriod

    data class Reserved(
        override val id: String,
        override val itemId: String,
        override val period: RentalPeriod,
    ) : Rental {
        fun pickUp(at: LocalDateTime): PickedUp {
            if (at.isBefore(period.pickUpAt)) {
                throw IllegalStateException("cannot pick up before ${period.pickUpAt}")
            }
            return PickedUp(id, itemId, period, pickedUpAt = at)
        }

        fun cancel(): Cancelled = Cancelled(id, itemId, period)

        fun autoCancel(at: LocalDateTime): AutoCancelled = AutoCancelled(id, itemId, period, cancelledAt = at)
    }

    data class PickedUp(
        override val id: String,
        override val itemId: String,
        override val period: RentalPeriod,
        val pickedUpAt: LocalDateTime,
    ) : Rental {
        fun returnItem(at: LocalDateTime): Returned = Returned(id, itemId, period, returnedAt = at)

        /** 返却期限を過ぎた貸出を自動的に返却扱いにする。 */
        fun autoReturn(at: LocalDateTime): Result<Returned> {
            if (at.isBefore(period.returnAt)) {
                return Result.failure(IllegalStateException("rental is not overdue yet"))
            }
            return Result.success(Returned(id, itemId, period, returnedAt = at))
        }
    }

    data class Returned(
        override val id: String,
        override val itemId: String,
        override val period: RentalPeriod,
        val returnedAt: LocalDateTime,
    ) : Rental

    data class Cancelled(
        override val id: String,
        override val itemId: String,
        override val period: RentalPeriod,
    ) : Rental

    data class AutoCancelled(
        override val id: String,
        override val itemId: String,
        override val period: RentalPeriod,
        val cancelledAt: LocalDateTime,
    ) : Rental
}

fun Rental.statusName(): String = when (this) {
    is Rental.Reserved -> "RESERVED"
    is Rental.PickedUp -> "PICKED_UP"
    is Rental.Returned -> "RETURNED"
    is Rental.Cancelled -> "CANCELLED"
    is Rental.AutoCancelled -> "AUTO_CANCELLED"
}
