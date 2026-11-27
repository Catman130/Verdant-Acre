package com.example.verdantacre.model

object SiloConfig {
    const val MAX_LEVEL = 3
    const val BASE_BUILD_COST = 400L

    fun capacityForLevel(level: Int): Int = when (level.coerceIn(1, MAX_LEVEL)) {
        1 -> 50
        2 -> 100
        else -> 150
    }

    fun upgradeCostFromLevel(currentLevel: Int): Long? = when (currentLevel) {
        1 -> 350L
        2 -> 700L
        else -> null
    }

    fun totalInvestedCost(level: Int): Long {
        var total = BASE_BUILD_COST
        for (lvl in 1 until level.coerceIn(1, MAX_LEVEL)) {
            total += upgradeCostFromLevel(lvl) ?: 0L
        }
        return total
    }
}

data class Silo(
    val maxCapacity: Int = 0,
    val storage: Map<String, Int> = emptyMap() // ItemId -> Quantity
) {
    val totalItems: Int get() = storage.values.sum()
    val remainingCapacity: Int get() = (maxCapacity - totalItems).coerceAtLeast(0)
    val isFull: Boolean get() = maxCapacity <= 0 || remainingCapacity == 0

    fun canStore(count: Int = 1): Boolean = maxCapacity > 0 && totalItems + count <= maxCapacity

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

    fun withCapacity(newCapacity: Int): Silo {
        return copy(maxCapacity = newCapacity.coerceAtLeast(0))
    }
}
