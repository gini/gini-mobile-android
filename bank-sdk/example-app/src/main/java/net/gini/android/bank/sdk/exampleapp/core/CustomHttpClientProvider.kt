package net.gini.android.bank.sdk.exampleapp.core

import android.util.Log
import net.gini.android.core.api.http.GiniHttpClientProvider
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.TlsVersion
import org.conscrypt.Conscrypt
import java.io.IOException
import java.net.Proxy
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Example implementation of [GiniHttpClientProvider] demonstrating how to customize
 * the HTTP client configuration for advanced use cases.
 *
 * This example shows how to configure:
 * - Custom logging with specific log levels
 * - Proxy settings
 * - Extended timeouts
 * - Custom interceptors
 * - Post-quantum TLS (optional, see [usePostQuantumTls])
 *
 * **Important**: The SDK will use your client as a base and add its own required
 * configuration on top (such as User-Agent header). Your configuration will be preserved,
 * and the SDK will only add what's missing.
 *
 * This is useful when integrators need full control over HTTP behavior without
 * having to implement the entire [net.gini.android.capture.network.GiniCaptureNetworkService].
 *
 * ## Post-quantum TLS
 *
 * Android's built-in TLS stack does not yet offer the hybrid post-quantum key exchange
 * `X25519MLKEM768`. With [usePostQuantumTls] enabled, this client runs TLS on a bundled
 * Conscrypt (`org.conscrypt:conscrypt-android`), which offers `X25519MLKEM768` first and
 * falls back to the classic `X25519`, `P-256` and `P-384` groups for servers without
 * post-quantum support. No change to the Gini SDK is needed: the SDK keeps the TLS
 * configuration of the client you provide.
 *
 * Bundling Conscrypt adds about 2.8 MB of native code per ABI to your app.
 *
 * @param proxy optional proxy for all requests
 * @param enableDetailedLogging logs every request and, with [usePostQuantumTls], the TLS
 * version and key exchange group of each connection (logcat tag `PqcTls`)
 * @param customTimeoutSeconds connect, read and write timeout
 * @param usePostQuantumTls run TLS on a bundled Conscrypt to offer `X25519MLKEM768`
 * @param restrictToTls13 allow TLS 1.3 only, so a server or proxy that only supports
 * TLS 1.2 fails the handshake instead of downgrading. Only use it if every server
 * this client talks to supports TLS 1.3.
 */
class CustomHttpClientProvider(
    private val proxy: Proxy? = null,
    private val enableDetailedLogging: Boolean = false,
    private val customTimeoutSeconds: Long = 60,
    private val usePostQuantumTls: Boolean = false,
    private val restrictToTls13: Boolean = false
) : GiniHttpClientProvider {

    private val client: OkHttpClient by lazy {
        createOkHttpClient()
    }

    override fun provideOkHttpClient(): OkHttpClient {
        return client
    }

    private fun createOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .apply {
                // Custom timeout configuration
                connectTimeout(customTimeoutSeconds, TimeUnit.SECONDS)
                readTimeout(customTimeoutSeconds, TimeUnit.SECONDS)
                writeTimeout(customTimeoutSeconds, TimeUnit.SECONDS)

                if (usePostQuantumTls) {
                    // Use Conscrypt for this client's SSLContext only. Don't call
                    // Security.insertProviderAt(): that would replace the TLS provider
                    // for every connection in the app.
                    val trustManager = platformTrustManager()
                    val sslContext = SSLContext.getInstance("TLS", Conscrypt.newProvider())
                    sslContext.init(null, arrayOf(trustManager), null)
                    sslSocketFactory(sslContext.socketFactory, trustManager)

                    if (enableDetailedLogging) {
                        addNetworkInterceptor(TlsGroupLoggingInterceptor())
                    }
                }

                if (restrictToTls13) {
                    connectionSpecs(
                        listOf(
                            ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                                .tlsVersions(TlsVersion.TLS_1_3)
                                .build()
                        )
                    )
                }

                // Proxy configuration (if provided)
                proxy?.let { proxy(it) }

                // Custom logging configuration
                if (enableDetailedLogging) {
                    addInterceptor(LoggingInterceptor())
                }

                // Example: Add custom header to all requests
                addInterceptor { chain ->
                    val originalRequest = chain.request()
                    val requestWithHeaders = originalRequest.newBuilder()
                        // Add trackable headers for Charles Proxy verification
                        .addHeader("X-Custom-HTTP-Client", "Enabled")
                        .addHeader("X-Custom-Timeout", customTimeoutSeconds.toString())
                        .build()
                    chain.proceed(requestWithHeaders)
                }

                // Additional custom configurations can be added here:
                // - TLS/SSL configuration: sslSocketFactory(...), hostnameVerifier(...)
                // - Certificate pinning: certificatePinner(...)
                // - Connection pooling: connectionPool(...)
                // - Cache: cache(...)
                // - Event listeners: eventListener(...)
            }
            .build()
    }

    /**
     * The platform's default trust manager. Certificates are still validated by Android,
     * including the app's network security config; only the TLS handshake moves to Conscrypt.
     */
    private fun platformTrustManager(): X509TrustManager {
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        factory.init(null as KeyStore?)
        return factory.trustManagers.filterIsInstance<X509TrustManager>().first()
    }

    /**
     * Logs the TLS version and key exchange group of each connection, for example
     * `TLS TLSv1.3 group=X25519MLKEM768 host=pay-api.gini.net`, to verify that the
     * post-quantum key exchange is used. Filter logcat by the tag `PqcTls`.
     */
    private class TlsGroupLoggingInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val socket = chain.connection()?.socket()
            if (socket is SSLSocket && Conscrypt.isConscrypt(socket)) {
                val protocol = socket.session.protocol
                val group = Conscrypt.getGroupName(socket)
                Log.i(TAG, "TLS $protocol group=$group host=${chain.request().url.host}")
            } else {
                Log.i(TAG, "Not a Conscrypt socket: ${socket?.javaClass?.name}")
            }
            return chain.proceed(chain.request())
        }

        companion object {
            private const val TAG = "PqcTls"
        }
    }

    /**
     * Simple logging interceptor that logs HTTP requests and responses.
     * For production use with more features, add the okhttp-logging-interceptor dependency
     * and use okhttp3.logging.HttpLoggingInterceptor instead.
     */
    private class LoggingInterceptor : Interceptor {
        @Throws(IOException::class)
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            
            val t1 = System.nanoTime()
            Log.d(TAG, "Sending request ${request.url} ${request.method}")
            
            val response = chain.proceed(request)
            
            val t2 = System.nanoTime()
            Log.d(TAG, "Received response for ${response.request.url} in ${(t2 - t1) / 1e6}ms")
            Log.d(TAG, "Response code: ${response.code}")
            
            return response
        }
        
        companion object {
            private const val TAG = "CustomHttpClient"
        }
    }
}
