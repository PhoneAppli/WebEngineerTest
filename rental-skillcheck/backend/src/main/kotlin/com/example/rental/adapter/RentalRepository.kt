package com.example.rental.adapter

import com.example.rental.domain.Rental
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock

/** 貸出品目（車両・機材の型）。capacity は同型在庫数。 */
data class RentalItem(
    val id: String,
    val stationId: String,
    val capacity: Int,
)

interface RentalRepository {
    /** 同一品目への同時貸出作成を直列化するため、行ロックを取得して品目を返す（無ければ null）。 */
    fun getAndLockOrNull(itemId: String): RentalItem?

    fun findActiveByItemId(itemId: String): List<Rental>

    fun save(rental: Rental): Rental
}

/**
 * 読解用の簡易インメモリ実装。
 * 実プロダクトでは RDB + 悲観ロック（SELECT ... FOR UPDATE 相当）を用いる。
 */
class InMemoryRentalRepository(
    private val items: Map<String, RentalItem>,
) : RentalRepository {
    private val rentals = ConcurrentHashMap<String, Rental>()
    private val locks = ConcurrentHashMap<String, ReentrantLock>()

    override fun getAndLockOrNull(itemId: String): RentalItem? {
        val item = items[itemId] ?: return null
        locks.computeIfAbsent(itemId) { ReentrantLock() }.lock()
        return item
    }

    override fun findActiveByItemId(itemId: String): List<Rental> =
        rentals.values.filter {
            it.itemId == itemId && (it is Rental.Reserved || it is Rental.PickedUp)
        }

    override fun save(rental: Rental): Rental {
        rentals[rental.id] = rental
        return rental
    }
}
