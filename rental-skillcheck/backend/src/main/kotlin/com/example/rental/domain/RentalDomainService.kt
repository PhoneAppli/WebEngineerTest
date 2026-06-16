package com.example.rental.domain

import java.time.LocalDateTime

/**
 * 貸出に関するドメインサービス。
 * 容量（同型在庫数）に対する重なり判定や、時間に依存する自動遷移を担う。
 *
 * 時刻は now ラムダ経由で取得する。
 */
class RentalDomainService(
    private val now: () -> LocalDateTime = { LocalDateTime.now() },
) {
    /**
     * 要求された期間 [requested] を、同一品目の既存貸出期間 [existing] と容量 [capacity] のもとで
     * 受け付けられない（容量超過）かどうかを判定する。
     */
    fun isOverCapacity(
        existing: List<RentalPeriod>,
        requested: RentalPeriod,
        capacity: Int,
    ): Boolean {
        val overlapping = existing.count { it.overlaps(requested) }
        return overlapping > capacity
    }

    /**
     * 受取期限を過ぎても受け取られていない予約を自動キャンセルする（no-show）。
     */
    fun autoCancelNoShows(
        reserved: List<Rental.Reserved>,
        graceMinutes: Long,
    ): List<Rental.AutoCancelled> {
        val deadline = now().minusMinutes(graceMinutes)
        return reserved
            .filter { it.period.pickUpAt.isBefore(deadline) }
            .map { it.autoCancel(now()) }
    }
}
