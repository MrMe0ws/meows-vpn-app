// Шифрует ссылку подписки в meows://crypt/… (RSA-4096, OAEP SHA-256). Запуск: node crypt-link.mjs https://sub.example.com/api/sub/TOKEN
// Нужен только открытый ключ crypt-public.pem рядом со скриптом; закрытый ключ — внутри приложения.
import { publicEncrypt, constants } from 'node:crypto'
import { readFileSync } from 'node:fs'

export function cryptLink(url, pem = readFileSync(new URL('./crypt-public.pem', import.meta.url), 'utf8')) {
  const enc = publicEncrypt({ key: pem, padding: constants.RSA_PKCS1_OAEP_PADDING, oaepHash: 'sha256' }, Buffer.from(url, 'utf8'))
  return 'meows://crypt/' + enc.toString('base64url')
}

if (process.argv[2]) console.log(cryptLink(process.argv[2]))
