package ir.freemovie.remote.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.util.Date
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.security.auth.x500.X500Principal

/**
 * Manages a persistent self-signed RSA-2048 client identity in Android KeyStore
 * for Android TV Remote v2 mTLS pairing & control — zero external crypto dependencies.
 */
object AtvCertStore {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "freemovie_atv_remote_v2"

    fun ensureClientIdentity(): RSAPublicKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!ks.containsAlias(KEY_ALIAS)) {
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEYSTORE)
            val now = Date()
            val tenYears = Date(now.time + 3650L * 24L * 3600L * 1000L)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
            )
                .setKeySize(2048)
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                .setCertificateSubject(X500Principal("CN=freemovie-remote, O=FreeMovie"))
                .setCertificateNotBefore(now)
                .setCertificateNotAfter(tenYears)
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair()
        }
        val cert = ks.getCertificate(KEY_ALIAS) as X509Certificate
        return cert.publicKey as RSAPublicKey
    }

    /**
     * Builds an SSLContext using our persistent client certificate.
     * On a LAN pairing/control session, Android TV uses its own self-signed certificate;
     * we capture it via [onServerCert] so pairing verifies the TV's RSA public key via PIN SHA-256.
     */
    fun buildSslContext(onServerCert: ((X509Certificate) -> Unit)? = null): SSLContext {
        ensureClientIdentity()
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        kmf.init(ks, null)

        val trustAll = arrayOf<TrustManager>(
            object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                    chain?.firstOrNull()?.let { onServerCert?.invoke(it) }
                }
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            },
        )
        return SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, trustAll, SecureRandom())
        }
    }
}
