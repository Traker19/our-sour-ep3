package com.example.myapplication.data.remote

data class OrderLine(val productoId: Long, val cantidad: Int)
data class OrderRequest(val productos: List<OrderLine>, val direccion: String, val metodoPago: String, val pagoExitoso: Boolean)
data class OrderDetail(val productoId: Long, val nombreProducto: String?, val cantidad: Int, val precioUnitario: Double, val subtotal: Double)
data class OrderDto(val pedidoId: Long, val usuarioId: Long, val fecha: String, val estado: String,
    val subtotal: Double, val costoDespacho: Double, val total: Double, val direccion: String,
    val detalles: List<OrderDetail>)
