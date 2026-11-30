package app.meows.vpn

import android.util.Base64
import java.security.KeyFactory
import java.security.spec.MGF1ParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/**
 * Зашифрованная ссылка подписки: `meows://crypt/<base64url>`. Внутри — RSA-OAEP (SHA-256) от обычной ссылки `https://…`.
 * Такая подписка «скрытая»: ссылку и конфигурации серверов в приложении не показываем (`XKStore.isHidden`).
 * Логика та же, что в Windows-версии (`windows/.../data/CryptLink.kt`) — менять в обоих местах.
 */
object CryptLink {
    private val prefix = Regex("^meows:(?://)?crypt/", RegexOption.IGNORE_CASE)

    @JvmStatic fun isCrypt(raw: String?): Boolean = raw != null && prefix.containsMatchIn(raw.trim().trim('"', '\'', '`'))

    /** Обычная ссылка `https://…` из зашифрованной или null, если ссылка повреждена или зашифрована не нашим ключом. */
    @JvmStatic fun decrypt(raw: String): String? = runCatching {
        val payload = prefix.replace(raw.trim().trim('"', '\'', '`'), "").trimEnd('/')
        val key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(Base64.decode(BuildConfig.CRYPT_KEY, Base64.DEFAULT)))
        val c = Cipher.getInstance("RSA/ECB/OAEPPadding")
        c.init(Cipher.DECRYPT_MODE, key, OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT))
        String(c.doFinal(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)), Charsets.UTF_8)
    }.getOrNull()
}
