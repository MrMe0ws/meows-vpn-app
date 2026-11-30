package app.meows.desktop.data

import java.security.KeyFactory
import java.security.interfaces.RSAPrivateCrtKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CryptLinkTest {
    /** Так же шифрует кабинет: открытый ключ (из пары) + RSA-OAEP SHA-256. */
    private fun encrypt(url: String): String {
        val priv = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(Base64.getMimeDecoder().decode(CryptKey.PRIVATE_PKCS8))) as RSAPrivateCrtKey
        val pub = KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(priv.modulus, priv.publicExponent))
        val c = Cipher.getInstance("RSA/ECB/OAEPPadding")
        c.init(Cipher.ENCRYPT_MODE, pub, OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT))
        return "meows://crypt/" + Base64.getUrlEncoder().withoutPadding().encodeToString(c.doFinal(url.toByteArray()))
    }

    @Test fun roundTrip() {
        if (CryptKey.PRIVATE_PKCS8.isEmpty()) return   // нет локального ключа (C:\MeowsTools\meows-crypt.key) — нечего проверять
        val url = "https://sub.example.com/api/sub/AbCdEf123456"
        val link = encrypt(url)
        assertTrue(CryptLink.isCrypt(link))
        assertEquals(url, CryptLink.decrypt(link))
        assertEquals(url, CryptLink.decrypt("  \"" + link.uppercase().take(13) + link.drop(13) + "/\" "))   // регистр схемы, кавычки, лишний «/»
    }

    @Test fun garbageIsNull() {
        assertNull(CryptLink.decrypt("meows://crypt/AAAA"))
        assertTrue(!CryptLink.isCrypt("meows://add/https://x"))
    }
}
