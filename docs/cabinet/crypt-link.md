# Зашифрованные ссылки подписки `meows://crypt/…` (для кабинета и бота)

Зачем: клиент не видит свою ссылку подписки и не может открыть JSON-конфигурации серверов. Работает в Meows для Android и Windows. Не защищает от человека, который разбирает приложение или перехватывает трафик.

## Формат
```
meows://crypt/<base64url(RSA-OAEP(ссылка подписки))>
```
- Ключ: `docs/cabinet/crypt-public.pem` (RSA-4096, открытый). Закрытый ключ — только в приложении.
- Алгоритм: RSA-OAEP, хэш **SHA-256**, MGF1 тоже **SHA-256**, метка пустая.
- Открытый текст: полная ссылка `https://…` в UTF-8, до 446 байт.
- base64 — URL-вариант (`-` и `_`), без `=`.

## Пример (Node.js)
Готовый скрипт: `docs/cabinet/crypt-link.mjs`.
```js
import { publicEncrypt, constants } from 'node:crypto'
const enc = publicEncrypt({ key: PEM, padding: constants.RSA_PKCS1_OAEP_PADDING, oaepHash: 'sha256' }, Buffer.from(url, 'utf8'))
const link = 'meows://crypt/' + enc.toString('base64url')
```
Python (`cryptography`): `public_key.encrypt(url.encode(), padding.OAEP(mgf=padding.MGF1(hashes.SHA256()), algorithm=hashes.SHA256(), label=None))`, затем `base64.urlsafe_b64encode(...).rstrip(b'=')`.

## Что поменять в кабинете и боте
1. Кнопка «Открыть в приложении» на странице кабинета (`open-in-app.html`): вместо `meows://add/<url>` подставлять `meows://crypt/<…>`. Шифровать нужно на сервере, а не в браузере, чтобы открытый URL не светился на странице.
2. В боте — то же для кнопки «Подключить»: ссылка-кнопка с `meows://crypt/…`. Telegram не делает кастомные схемы кликабельными в тексте; работает через страницу-посредник (как сейчас для `meows://add/`).
3. Показывать клиенту голую ссылку подписки (текстом, QR) не нужно, иначе шифрование бессмысленно. Для клиентов без Meows оставить обычную ссылку по запросу.
4. Результат шифрования разный при каждом вызове (случайный padding) — это нормально; кэшировать можно.

## Проверка
`adb shell am start -d "meows://crypt/<…>"` (Android) или `start "" "meows://crypt/<…>"` (Windows). Подписка появится с обычным названием, но без пунктов «Скопировать/Заменить ссылку» и без JSON сервера.
