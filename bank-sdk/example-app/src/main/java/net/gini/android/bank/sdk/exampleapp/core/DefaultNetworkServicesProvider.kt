package net.gini.android.bank.sdk.exampleapp.core

import android.content.Context
import android.text.TextUtils
import net.gini.android.bank.api.GiniBankAPI
import net.gini.android.bank.api.GiniBankAPIBuilder
import net.gini.android.bank.sdk.exampleapp.R
import net.gini.android.capture.network.GiniCaptureDefaultNetworkService
import net.gini.android.core.api.DocumentMetadata

class DefaultNetworkServicesProvider (internal val context: Context, internal val logger: org.slf4j.Logger) {

    private var clientSecret: String? = null
    private var clientId: String? = null

    /**
     * One shared client provider for every network service created here, so the
     * capture network services and [giniBankAPI] use the same OkHttp configuration.
     * `null` when the custom HTTP client is disabled.
     */
    private var customHttpClientProvider: CustomHttpClientProvider? = null
    
    var giniBankAPI: GiniBankAPI = bindGiniBankAPI(context, logger)
    var defaultNetworkServiceDebugEnabled: GiniCaptureDefaultNetworkService
    = bindGiniCaptureNetworkServiceDebugEnabled(context, logger)
    var defaultNetworkServiceDebugDisabled: GiniCaptureDefaultNetworkService
    = bindGiniCaptureNetworkServiceDebugDisabled(context, logger)

    fun reinitNetworkServices(
        clientId: String, 
        clientSecret: String,
        enableCustomHttpClient: Boolean = false
    ) {
        this.clientId = clientId
        this.clientSecret = clientSecret
        this.customHttpClientProvider = if (enableCustomHttpClient) {
            CustomHttpClientProvider(
                enableDetailedLogging = true,
                usePostQuantumTls = true
            )
        } else {
            null
        }
        
        logger.info("Reinitializing network services with custom HTTP client: $enableCustomHttpClient")
        
        defaultNetworkServiceDebugEnabled = bindGiniCaptureNetworkServiceDebugEnabled(context, logger)
        defaultNetworkServiceDebugDisabled = bindGiniCaptureNetworkServiceDebugDisabled(context, logger)
        giniBankAPI = bindGiniBankAPI(context, logger)
    }

    fun bindGiniCaptureNetworkServiceDebugDisabled(
        context: Context, logger: org.slf4j.Logger
    ): GiniCaptureDefaultNetworkService {
        return createGiniCaptureNetworkServiceBuilder(context, logger)
            .build()
    }

    private fun bindGiniCaptureNetworkServiceDebugEnabled(
        context: Context,
        logger: org.slf4j.Logger,
    ): GiniCaptureDefaultNetworkService {
        return createGiniCaptureNetworkServiceBuilder(context, logger)
            .setDebuggingEnabled(true)
            .build()
    }
    private fun bindGiniBankAPI(
        context: Context, logger: org.slf4j.Logger
    ): GiniBankAPI {
        val clientIdAndSecret = getClientIdAndClientSecret(context, logger)
        return GiniBankAPIBuilder(
            context,
            clientId ?: clientIdAndSecret.first,
            clientSecret ?: clientIdAndSecret.second,
            "emailDomain"
        )
            .apply { customHttpClientProvider?.let { setHttpClientProvider(it) } }
            .build()
    }
    private fun createGiniCaptureNetworkServiceBuilder(
        context: Context,
        logger: org.slf4j.Logger,
    ): GiniCaptureDefaultNetworkService.Builder {
        val clientIdAndSecret = getClientIdAndClientSecret(context, logger)
        val builder = GiniCaptureDefaultNetworkService
            .builder(context)
            .setClientCredentials(
                clientId ?: clientIdAndSecret.first,
                clientSecret ?: clientIdAndSecret.second,
                "example.com"
            )
            .setDocumentMetadata(getDocumentMetaData())
        
        // Check if custom HTTP client should be used
        val provider = customHttpClientProvider
        if (provider != null) {
            logger.info("Using CustomHttpClientProvider with trackable header")
            builder.setHttpClientProvider(provider)
        } else {
            logger.info("Using default HTTP client")
        }
        
        return builder
    }

    private fun getClientIdAndClientSecret(
        context: Context,
        logger: org.slf4j.Logger,
    ): Pair<String, String> {
        val clientId = context.getString(R.string.gini_api_client_id)
        val clientSecret = context.getString(R.string.gini_api_client_secret)
        if (TextUtils.isEmpty(clientId) || TextUtils.isEmpty(clientSecret)) {
            logger.warn(
                "Missing Gini API client credentials. Either create a local.properties file "
                        + "with clientId and clientSecret properties or pass them in as gradle "
                        + "parameters with -PclientId and -PclientSecret."
            )
        }
        return Pair(clientId, clientSecret)
    }

    private fun getDocumentMetaData(): DocumentMetadata {
        val documentMetadata = DocumentMetadata()
        documentMetadata.setBranchId("GCSExampleAndroid")
        documentMetadata.add("AppFlow", "ScreenAPI")

        return documentMetadata
    }
}
