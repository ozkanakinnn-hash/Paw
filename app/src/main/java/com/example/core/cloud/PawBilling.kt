package com.example.core.cloud

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BillingUi(val price:String?=null,val ready:Boolean=false,val active:Boolean=false,val message:String="")

/** No local paid flag: a verified backend lease is the only source of Pro access. */
class PawBilling(context:Context,private val cloud:PawCloud,private val scope:CoroutineScope,private val session:CloudSession) {
    private val state=MutableStateFlow(BillingUi())
    val ui=state.asStateFlow()
    private var details:ProductDetails?=null
    private var offer:ProductDetails.SubscriptionOfferDetails?=null
    private val client=BillingClient.newBuilder(context.applicationContext)
        .setListener{result,purchases->
            if(result.responseCode==BillingClient.BillingResponseCode.OK && purchases!=null)verify(purchases)
            else state.value=state.value.copy(message=if(result.responseCode==BillingClient.BillingResponseCode.USER_CANCELED)"cancelled" else "unavailable")
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection().build()
    fun connect(){
        if(!cloud.configured)return
        client.startConnection(object:BillingClientStateListener{
            override fun onBillingSetupFinished(result:BillingResult){
                if(result.responseCode!=BillingClient.BillingResponseCode.OK){state.value=state.value.copy(message="unavailable");return}
                val product=QueryProductDetailsParams.Product.newBuilder().setProductId("pawlife_pro").setProductType(BillingClient.ProductType.SUBS).build()
                client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()){r,products->
                    if(r.responseCode==BillingClient.BillingResponseCode.OK){
                        details=products.productDetailsList.firstOrNull()
                        // Base plan only, no ambiguous introductory offers. Price and period are from Play.
                        offer=details?.subscriptionOfferDetails?.firstOrNull{it.offerId==null}
                        val phase=offer?.pricingPhases?.pricingPhaseList?.singleOrNull()
                        state.value=state.value.copy(price=phase?.let{"${it.formattedPrice} / ${it.billingPeriod}"},ready=phase!=null,message=if(phase==null)"unavailable" else "")
                    }else state.value=state.value.copy(message="unavailable")
                }
                restore()
            }
            override fun onBillingServiceDisconnected(){state.value=state.value.copy(ready=false,message="unavailable")}
        })
    }
    fun launch(activity:Activity){
        val d=details?:return;val o=offer?:return
        if(!state.value.ready)return
        val item=BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).setOfferToken(o.offerToken).build()
        val result=client.launchBillingFlow(activity,BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item)).setObfuscatedAccountId(PawCloud.accountHash(session.userId)).build())
        if(result.responseCode!=BillingClient.BillingResponseCode.OK)state.value=state.value.copy(message="unavailable")
    }
    fun restore(){
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()){r,purchases->
            if(r.responseCode==BillingClient.BillingResponseCode.OK)verify(purchases) else state.value=state.value.copy(message="unavailable")
        }
    }
    private fun verify(purchases:List<Purchase>){
        scope.launch {
            val purchased=purchases.filter{it.purchaseState==Purchase.PurchaseState.PURCHASED && "pawlife_pro" in it.products}
            val pending=purchases.any{it.purchaseState==Purchase.PurchaseState.PENDING}
            try {
                val active=purchased.any{cloud.verifyPurchase(session,it.purchaseToken)}
                state.value=state.value.copy(active=active,message=if(active)"verified" else if(pending)"pending" else if(purchased.isNotEmpty())"unavailable" else "")
            }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){state.value=state.value.copy(message="unavailable")}
        }
    }
    fun close(){client.endConnection()}
}
