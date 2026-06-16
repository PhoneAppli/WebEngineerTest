package com.example.rental.domain

/**
 * ドメイン層で発生しうるエラー。例外ではなく Result の失敗値として扱う方針。
 */
sealed class RentalError(val message: String) {
    data class InvalidPeriod(val reason: String) : RentalError("invalid rental period: $reason")
    object OverCapacity : RentalError("no available item for the requested period")
    data class ItemNotFound(val itemId: String) : RentalError("rental item not found: $itemId")
    data class IllegalTransition(val from: String, val to: String) :
        RentalError("illegal state transition: $from -> $to")
}
