package com.example.verdantacre.model

data class Silo(
    val level: Int = 1,
    val maxCapacity: Int = 50,
    val storage: Map<String, Int> = emptyMap() // ItemId -> Quantity
) {
    val totalItems: Int get() = storage.values.sum()
    val remainingCapacity: Int get() = (maxCapacity - totalItems).coerceAtLeast(0)
    val isFull: Boolean get() = remainingCapacity == 0

    val upgradeCost: Long get() = level * 350L
    val nextCapacity: Int get() = maxCapacity + 50

    fun canStore(count: Int = 1): Boolean = totalItems + count <= maxCapacity

    fun addItem(itemId: String, count: Int = 1): Silo {
        val storable = count.coerceAtMost(remainingCapacity)
        if (storable <= 0) return this
        val current = storage[itemId] ?: 0
        return copy(storage = storage + (itemId to (current + storable)))
    }

    fun removeItem(itemId: String, count: Int = 1): Silo {
        val current = storage[itemId] ?: 0
        if (current <= count) {
            return copy(storage = storage - itemId)
        }
        return copy(storage = storage + (itemId to (current - count)))
    }

    fun clearAll(): Silo {
        return copy(storage = emptyMap())
    }

    fun upgrade(): Silo {
        return copy(level = level + 1, maxCapacity = nextCapacity)
    }
}
