package com.ilukezippo.wainah.core.search

import java.math.BigDecimal

enum class StockStatus { IN_STOCK, OUT_OF_STOCK, UNKNOWN }

data class ProductResult(
    val storeId: String,
    val name: String,
    val price: BigDecimal?,
    val oldPrice: BigDecimal?,
    val currency: String,
    val imageUrl: String?,
    val url: String,
    val stock: StockStatus,
)
