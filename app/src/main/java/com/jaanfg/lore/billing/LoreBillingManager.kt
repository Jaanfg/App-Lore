package com.jaanfg.lore.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.jaanfg.lore.model.PlanLorePro

sealed class EventoBillingLore {
    data class ConexionLista(val conectado: Boolean) : EventoBillingLore()
    data class ProductosCargados(val preciosPorProductId: Map<String, String>) : EventoBillingLore()
    data class SuscripcionActivaDetectada(
        val productId: String,
        val purchaseToken: String,
        val nuevaCompra: Boolean
    ) : EventoBillingLore()
    data object SinSuscripcionesActivas : EventoBillingLore()
    data object CompraCancelada : EventoBillingLore()
    data object CompraPendiente : EventoBillingLore()
    data class Error(val mensaje: String) : EventoBillingLore()
}

class LoreBillingManager(
    context: Context,
    private val onEvento: (EventoBillingLore) -> Unit
) {

    private val appContext = context.applicationContext
    private val detallesPorId = mutableMapOf<String, ProductDetails>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    procesarCompras(purchases, esCompraNueva = true)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                onEvento(EventoBillingLore.CompraCancelada)
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                consultarSuscripcionesActivas(notificarSiVacio = false)
            }
            else -> {
                val detalle = billingResult.debugMessage.ifBlank { "Código ${billingResult.responseCode}" }
                onEvento(EventoBillingLore.Error("No se pudo completar la compra en Google Play ($detalle)."))
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun conectarYConsultar() {
        if (billingClient.isReady) {
            onEvento(EventoBillingLore.ConexionLista(true))
            consultarProductos()
            consultarSuscripcionesActivas(notificarSiVacio = false)
            return
        }

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    onEvento(EventoBillingLore.ConexionLista(true))
                    consultarProductos()
                    consultarSuscripcionesActivas(notificarSiVacio = false)
                } else {
                    onEvento(EventoBillingLore.ConexionLista(false))
                }
            }

            override fun onBillingServiceDisconnected() {
                onEvento(EventoBillingLore.ConexionLista(false))
            }
        })
    }

    fun consultarProductos() {
        if (!billingClient.isReady) return

        val listaProductos = PlanLorePro.todosLosProductIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listaProductos)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                onEvento(EventoBillingLore.ProductosCargados(emptyMap()))
                return@queryProductDetailsAsync
            }

            val precios = mutableMapOf<String, String>()
            detallesPorId.clear()

            productDetailsList.forEach { detalle ->
                detallesPorId[detalle.productId] = detalle
                val fasePrecio = detalle.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                if (fasePrecio != null && fasePrecio.formattedPrice.isNotBlank()) {
                    precios[detalle.productId] = fasePrecio.formattedPrice
                }
            }

            onEvento(EventoBillingLore.ProductosCargados(precios))
        }
    }

    fun consultarSuscripcionesActivas(notificarSiVacio: Boolean) {
        if (!billingClient.isReady) {
            if (notificarSiVacio) {
                onEvento(EventoBillingLore.Error("Google Play no está disponible en este momento."))
            }
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchasesList ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                if (notificarSiVacio) {
                    onEvento(EventoBillingLore.Error("No se pudieron consultar tus suscripciones en Google Play."))
                }
                return@queryPurchasesAsync
            }

            val activas = purchasesList.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            if (activas.isNotEmpty()) {
                procesarCompras(activas, esCompraNueva = false)
            } else if (notificarSiVacio) {
                onEvento(EventoBillingLore.SinSuscripcionesActivas)
            }
        }
    }

    fun iniciarFlujoSuscripcion(activity: Activity, plan: PlanLorePro): Boolean {
        if (!billingClient.isReady) {
            onEvento(EventoBillingLore.Error("Google Play Billing aún no está conectado. Intenta nuevamente."))
            conectarYConsultar()
            return false
        }

        val detalle = detallesPorId[plan.productId]
        if (detalle == null) {
            onEvento(
                EventoBillingLore.Error(
                    "El plan \"${plan.productId}\" aún no está publicado en Google Play Console. Si estás probando, activa el simulador Debug."
                )
            )
            return false
        }

        val offerToken = detalle.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (offerToken.isNullOrBlank()) {
            onEvento(EventoBillingLore.Error("No se encontró una oferta activa para ${plan.tituloEs}."))
            return false
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(detalle)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val resultado = billingClient.launchBillingFlow(activity, flowParams)
        if (resultado.responseCode != BillingClient.BillingResponseCode.OK) {
            onEvento(EventoBillingLore.Error("No se pudo abrir la ventana de pago de Google Play."))
            return false
        }
        return true
    }

    private fun procesarCompras(purchases: List<Purchase>, esCompraNueva: Boolean) {
        purchases.forEach { purchase ->
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PENDING -> {
                    onEvento(EventoBillingLore.CompraPendiente)
                }

                Purchase.PurchaseState.PURCHASED -> {
                    val productId = purchase.products.firstOrNull().orEmpty()
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.acknowledgePurchase(ackParams) { ackResult ->
                            if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                                onEvento(
                                    EventoBillingLore.SuscripcionActivaDetectada(
                                        productId = productId,
                                        purchaseToken = purchase.purchaseToken,
                                        nuevaCompra = esCompraNueva
                                    )
                                )
                            } else {
                                onEvento(EventoBillingLore.Error("Error al confirmar la compra con Google Play."))
                            }
                        }
                    } else {
                        onEvento(
                            EventoBillingLore.SuscripcionActivaDetectada(
                                productId = productId,
                                purchaseToken = purchase.purchaseToken,
                                nuevaCompra = esCompraNueva
                            )
                        )
                    }
                }
            }
        }
    }

    fun desconectar() {
        runCatching {
            if (billingClient.isReady) {
                billingClient.endConnection()
            }
        }
    }
}