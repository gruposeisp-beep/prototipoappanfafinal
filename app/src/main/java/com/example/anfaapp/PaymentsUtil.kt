package com.example.anfaapp

import android.app.Activity
import com.google.android.gms.wallet.IsReadyToPayRequest
import com.google.android.gms.wallet.PaymentsClient
import com.google.android.gms.wallet.Wallet
import com.google.android.gms.wallet.WalletConstants
import org.json.JSONArray
import org.json.JSONObject

object PaymentsUtil {

    private val allowedCardNetworks = JSONArray(listOf(
        "AMEX", "DISCOVER", "JCB", "MASTERCARD", "VISA"))

    private val allowedCardAuthMethods = JSONArray(listOf(
        "PAN_ONLY", "CRYPTOGRAM_3DS"))

    private fun baseRequest() = JSONObject().apply {
        put("apiVersion", 2)
        put("apiVersionMinor", 0)
    }

    private fun gatewayTokenizationSpecification(): JSONObject {
        return JSONObject().apply {
            put("type", "PAYMENT_GATEWAY")
            put("parameters", JSONObject(mapOf(
                "gateway" to "example",
                "gatewayMerchantId" to "exampleGatewayMerchantId"
            )))
        }
    }

    private fun directTokenizationSpecification(): JSONObject {
        return JSONObject()
    }

    private fun allowedPaymentMethods(): JSONArray {
        val cardPaymentMethod = JSONObject().apply {
            put("type", "CARD")
            put("parameters", JSONObject().apply {
                put("allowedAuthMethods", allowedCardAuthMethods)
                put("allowedCardNetworks", allowedCardNetworks)
                put("billingAddressRequired", true)
                put("billingAddressParameters", JSONObject().apply {
                    put("format", "FULL")
                })
            })
            put("tokenizationSpecification", gatewayTokenizationSpecification())
        }
        return JSONArray().put(cardPaymentMethod)
    }

    fun getPaymentDataRequest(price: Long): JSONObject {
        val paymentDataRequest = baseRequest().apply {
            put("allowedPaymentMethods", allowedPaymentMethods())
            put("transactionInfo", JSONObject().apply {
                put("totalPriceStatus", "FINAL")
                put("totalPrice", price.toString())
                put("currencyCode", "CLP")
                put("countryCode", "CL")
            })
            put("merchantInfo", JSONObject().apply {
                put("merchantName", "ANFA App")
            })
            put("shippingAddressRequired", false)
        }
        return paymentDataRequest
    }

    fun createPaymentsClient(activity: Activity): PaymentsClient {
        val walletOptions = Wallet.WalletOptions.Builder()
            .setEnvironment(WalletConstants.ENVIRONMENT_TEST)
            .build()
        return Wallet.getPaymentsClient(activity, walletOptions)
    }

    fun isReadyToPayRequest(): IsReadyToPayRequest {
        val isReadyToPayRequest = IsReadyToPayRequest.fromJson(
            baseRequest().apply {
                put("allowedPaymentMethods", allowedPaymentMethods())
            }.toString()
        )
        return isReadyToPayRequest
    }
}

