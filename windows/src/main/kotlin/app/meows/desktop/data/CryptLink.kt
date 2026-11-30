package app.meows.desktop.data

import java.security.KeyFactory
import java.security.spec.MGF1ParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/**
 * Зашифрованная ссылка подписки: `meows://crypt/<base64url>`. Внутри — RSA-OAEP (SHA-256) от обычной ссылки `https://…`.
 * Такая подписка «скрытая»: ссылку и конфигурации серверов в приложении не показываем (`SubEntry.hidden`).
 * Логика та же, что в Android-версии (`android/.../CryptLink.kt`) — менять в обоих местах.
 */
object CryptLink {
    private val prefix = Regex("^meows:(?://)?crypt/", RegexOption.IGNORE_CASE)

    @JvmStatic fun isCrypt(raw: String?): Boolean = raw != null && prefix.containsMatchIn(raw.trim().trim('"', '\'', '`'))

    /** Обычная ссылка `https://…` из зашифрованной или null, если ссылка повреждена или зашифрована не нашим ключом. */
    @JvmStatic fun decrypt(raw: String): String? = runCatching {
        val payload = prefix.replace(raw.trim().trim('"', '\'', '`'), "").trimEnd('/')
        val key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(java.util.Base64.getMimeDecoder().decode(CryptKey.PRIVATE_PKCS8)))
        val c = Cipher.getInstance("RSA/ECB/OAEPPadding")
        c.init(Cipher.DECRYPT_MODE, key, OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT))
        String(c.doFinal(java.util.Base64.getUrlDecoder().decode(payload)), Charsets.UTF_8)
    }.getOrNull()
}
