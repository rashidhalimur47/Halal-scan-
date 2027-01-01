package com.example.data.repository

import android.text.TextUtils
import android.util.Base64
import android.util.Log
import java.io.IOException
import java.security.InvalidKeyException
import java.security.KeyFactory
import java.security.NoSuchAlgorithmException
import java.security.PublicKey
import java.security.Signature
import java.security.SignatureException
import java.security.spec.InvalidKeySpecException
import java.security.spec.X509EncodedKeySpec

/**
 * Security-related methods to verify Google Play In-App Billing purchase signatures.
 * Protects against spoofing, fake billing frameworks, and unauthorized modifications.
 */
object Security {
    private const val TAG = "IABSecurity"
    private const val KEY_FACTORY_ALGORITHM = "RSA"
    private const val SIGNATURE_ALGORITHM_SHA256 = "SHA256withRSA"
    private const val SIGNATURE_ALGORITHM_SHA1 = "SHA1withRSA"

    /**
     * Verifies that the data was signed with the given signature, and associated
     * with the public key.
     *
     * @param base64PublicKey the base64-encoded public key to use for verifying.
     * @param signedData the signed JSON data string from Google Play Purchase.
     * @param signature the base64-encoded signature of signedData.
     * @return true if the signature is valid, false otherwise.
     */
    fun verifyPurchase(base64PublicKey: String, signedData: String, signature: String?): Boolean {
        if (TextUtils.isEmpty(signedData) || TextUtils.isEmpty(base64PublicKey) || signature.isNullOrEmpty()) {
            Log.e(TAG, "Purchase verification failed: missing data, key, or signature.")
            return false
        }

        return try {
            val key = generatePublicKey(base64PublicKey)
            verify(key, signedData, signature)
        } catch (e: Exception) {
            Log.e(TAG, "Error verifying purchase signature: ${e.message}")
            false
        }
    }

    /**
     * Generates a PublicKey instance from a base64-encoded string.
     */
    @Throws(IOException::class)
    fun generatePublicKey(encodedPublicKey: String): PublicKey {
        return try {
            val decodedKey = Base64.decode(encodedPublicKey, Base64.DEFAULT)
            val keyFactory = KeyFactory.getInstance(KEY_FACTORY_ALGORITHM)
            keyFactory.generatePublic(X509EncodedKeySpec(decodedKey))
        } catch (e: NoSuchAlgorithmException) {
            throw RuntimeException(e)
        } catch (e: InvalidKeySpecException) {
            val msg = "Invalid key specification: $e"
            Log.e(TAG, msg)
            throw IOException(msg)
        }
    }

    /**
     * Verifies that the signature from Google Play matches the signed data using RSA.
     */
    private fun verify(publicKey: PublicKey, signedData: String, signature: String): Boolean {
        val signatureBytes: ByteArray = try {
            Base64.decode(signature, Base64.DEFAULT)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Base64 decoding failed for signature.")
            return false
        }

        try {
            // First attempt verification with SHA256withRSA (modern standard)
            val sig256 = Signature.getInstance(SIGNATURE_ALGORITHM_SHA256)
            sig256.initVerify(publicKey)
            sig256.update(signedData.toByteArray(Charsets.UTF_8))
            if (sig256.verify(signatureBytes)) {
                return true
            }

            // Fallback attempt verification with SHA1withRSA for legacy payloads
            val sig1 = Signature.getInstance(SIGNATURE_ALGORITHM_SHA1)
            sig1.initVerify(publicKey)
            sig1.update(signedData.toByteArray(Charsets.UTF_8))
            return sig1.verify(signatureBytes)
        } catch (e: NoSuchAlgorithmException) {
            Log.e(TAG, "NoSuchAlgorithmException: ${e.message}")
        } catch (e: InvalidKeyException) {
            Log.e(TAG, "InvalidKeyException: ${e.message}")
        } catch (e: SignatureException) {
            Log.e(TAG, "SignatureException: ${e.message}")
        }
        return false
    }
}
