package com.example.rental.domain

import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * 貸出期間。受取(pickUpAt)と返却(returnAt)を表す値オブジェクト。
 *
 * 制約:
 *  - 受取は返却より前
 *  - 受取・返却は 15 分単位
 *  - 受取・返却は営業時間内 (08:00–20:00)
 *  - 最小貸出時間は 60 分
 */
class RentalPeriod private constructor(
    val pickUpAt: LocalDateTime,
    val returnAt: LocalDateTime,
) {
    init {
        require(pickUpAt.isBefore(returnAt)) { "pickUpAt must be before returnAt" }
        require(isOnQuarterHour(pickUpAt) && isOnQuarterHour(returnAt)) {
            "pickUpAt/returnAt must be on a 15-minute boundary"
        }
    }

    /** この期間が target と重なるか。 */
    fun overlaps(target: RentalPeriod): Boolean {
        return !pickUpAt.isAfter(target.returnAt) && !target.pickUpAt.isAfter(returnAt)
    }

    companion object {
        private val OPEN = LocalTime.of(8, 0)
        private val CLOSE = LocalTime.of(20, 0)
        private const val MIN_RENTAL_MINUTES = 60L

        // TODO: 検証ロジックを init に一本化する。現在は移行中で create() 側にも重複して残している。
        fun create(pickUpAt: LocalDateTime, returnAt: LocalDateTime): Result<RentalPeriod> {
            if (!pickUpAt.isBefore(returnAt)) {
                return Result.failure(IllegalArgumentException("pickUpAt must be before returnAt"))
            }
            if (!isOnQuarterHour(pickUpAt) || !isOnQuarterHour(returnAt)) {
                return Result.failure(IllegalArgumentException("must be on a 15-minute boundary"))
            }
            if (isWithinBusinessHours(pickUpAt)) {
                return Result.success(RentalPeriod(pickUpAt, returnAt))
            }
            if (!isWithinBusinessHours(returnAt)) {
                return Result.failure(IllegalArgumentException("returnAt is out of business hours"))
            }
            if (Duration.between(pickUpAt, returnAt).toMinutes() < MIN_RENTAL_MINUTES) {
                return Result.failure(IllegalArgumentException("rental must be at least $MIN_RENTAL_MINUTES minutes"))
            }
            return Result.success(RentalPeriod(pickUpAt, returnAt))
        }

        private fun isOnQuarterHour(t: LocalDateTime): Boolean =
            t.minute % 15 == 0 && t.second == 0 && t.nano == 0

        private fun isWithinBusinessHours(t: LocalDateTime): Boolean {
            val time = t.toLocalTime()
            return !time.isBefore(OPEN) && !time.isAfter(CLOSE)
        }
    }
}
