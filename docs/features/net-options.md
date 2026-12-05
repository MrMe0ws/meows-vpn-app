# Сетевые опции ядра: ipPref, fragment, appsMode, killSwitch, guard, tunclean

Опции приходят от приложений JSON-строкой `opts` (`parseOpts` → `xkOpts`, `core/routing.go`). Общий путь для Android и Windows:
`addRouting` = `addRoutingRules` (правила) + `applyNetOptions` (`core/netopts.go`). Windows TUN дополнительно — `buildWinTunConfig(obj, opts)` (`core/conf.go`).

## Опции

| Поле | По умолчанию | Что делает |
|---|---|---|
| `ipPref` | `"v4"` (пусто/неизвестное = v4) | Какие адреса предпочитать, см. ниже |
| `fragment` | `false` | Дробит TLS ClientHello к серверу VPN (обход DPI) |
| `appsMode` | `"bypass"` | `bypass` — `apps` идут мимо VPN; `only` — через VPN только `apps` |
| `apps` | — | Имена процессов (Windows) |
| `killSwitch` | `false` | Windows TUN: блок всего вне туннеля, кроме локальной сети |
| `traffic` | `false` | Android: включает журнал доступа Xray (`withAccessLog`: `log.access=""`, `loglevel=info`) для вкладки «Трафик»; Windows включает его всегда. Приложение шлёт `true` по умолчанию (настройка «Журнал трафика», `docs/features/logs.md`) |

### ipPref

| Режим | `dns.queryStrategy` | `freedom` (прямые выходы) | Windows TUN |
|---|---|---|---|
| `v4` | `UseIPv4` | `UseIPv4` | маршрут `0.0.0.0/0`, в `autoSystemWfpBlockLeak` добавлен `misconfigtun` (IPv6 вне туннеля заблокирован — утечки по IPv6 нет) |
| `v6` | `UseIP` | `UseIPv6v4` (IPv6, при неудаче IPv4) | + маршрут `::/0`, адрес `fd66:f83a:c650::1/126`, IPv6 DNS; без `misconfigtun` |
| `auto` | `UseIP` | `UseIP` | как `v6` |

- У `dns.queryStrategy` в Xray есть только `UseIP`/`UseIPv4`/`UseIPv6` — «предпочесть с запасным» там нет, поэтому для `v6`/`auto` DNS отдаёт оба семейства, а предпочтение выражено на прямых выходах.
- `domainStrategy` пишется в `streamSettings.sockopt.domainStrategy` freedom-выходов (внутри freedom он устарел).
- Если `ipPref` в opts **не пришёл** (старое приложение), значения подписки сохраняются, а недостающие ставятся как `v4`. Если пришёл (в т.ч. мусорное значение = `v4`) — перекрывает подписку, включая `queryStrategy` отдельных DNS-серверов.
- Адреса серверов VPN (proxy-выходы) не трогаются: их резолв через Xray DNS мог бы зациклиться.
- Windows: если IPv6 выключен в системе (`HKLM\SYSTEM\CurrentControlSet\Services\Tcpip6\Parameters\DisabledComponents`, бит `0x10` или `0xFF`), Xray не стартует с `::/0` — тогда `v6`/`auto` ведут себя как `v4` (`ipv6_windows.go`).

### fragment

На прокси-выходы добавляется `streamSettings.finalmask.tcp = [{type:"fragment", settings:{packets:"tlshello", length:"100-200", delay:"10-20"}}]`
(размер куска 100–200 байт, задержка 10–20 мс). Это штатный способ на закреплённом коммите Xray; `fragment` внутри `freedom` помечен там устаревшим,
поэтому вместо отдельного выхода `xk-fragment` + `dialerProxy` использована маска (так же без лишнего выхода и без риска петли).
Работает и в Android (общий `addRouting`), и в Windows, в том числе в режиме «весь трафик через VPN».
Пропускаются: freedom/blackhole/dns/loopback/hysteria; транспорты не по TCP (kcp, quic…); security не `tls`/`reality`; xhttp с alpn `h3`;
выходы с `sockopt.dialerProxy`; выходы, где подписка уже задала свои `finalmask.tcp`. Пинг серверов (`measure`) фрагментацию не применяет.

### appsMode

- `bypass`: правило `process → direct` (как раньше).
- `only`: после правил «всегда напрямую» (VkusVill, 77.88.8.8): блок рекламы (если включён) → `process` из `apps` → VPN (балансировщик подписки или первый прокси) → «всё остальное напрямую». Остальные надстройки (свои сайты, категории, «Россия напрямую») недостижимы и не добавляются; правила подписки тоже остаются ниже «всё → напрямую». DNS-правило TUN (порт 53) стоит выше всего.
- `only` при пустом `apps` или без прокси в конфиге = обычная маршрутизация (VPN не превращается в «ничего»).
- Режим «Весь трафик через VPN» (`allVpn`) главнее: `apps` в нём игнорируются в обоих режимах (как и прочие личные исключения, `allvpn.go`). `ipPref`/`fragment` там работают.

### killSwitch (Windows TUN)

Блок всего вне туннеля, кроме локальной сети, держит только страж — режим `guard` (приложение запускает его до ядра и без него не подключается). В конфиг Xray опция не попадает: раньше в `autoSystemWfpBlockLeak` добавлялся `allexceptlan`, но фильтр Xray разрешает TUN только при известном следующем интерфейсе и на повторной проверке соединений рвал открытые соединения в TUN (см. ниже про reauthorization). `dns` и `misconfigtun` у Xray остаются.

## CLI (Windows, `desktop_main.go`)

- `meows-core.exe guard` (`guard_windows.go`, `wfp_windows.go`) — страж. Динамическая сессия WFP, свой подслой: блок всего (connect + recv/accept, v4 и v6), кроме: самого `meows-core.exe` (app id; ядро и `measure`), loopback, DHCP, обнаружения соседей IPv6, локальной сети (те же диапазоны, что у `allexceptlan`) и любого трафика через адаптер `MeowsTun` (LUID опрашивается каждые 300 мс, разрешение заменяется/убирается вместе с адаптером). Печатает `XKOK` после фиксации фильтров или `XKERR <текст>` (код 1; нужны права администратора). Работает, пока открыт stdin; EOF или смерть процесса — фильтры исчезают (отказ «в открытую»: упавшее приложение не оставляет ПК без сети). Побочный эффект: системные проверки сети (NCSI) вне туннеля блокируются.
  - **Повторная проверка (reauthorization).** Разрешение TUN двойное: «локальный интерфейс = TUN и следующий/входной = TUN» плюс «локальный интерфейс = TUN и флаг `FWP_CONDITION_FLAG_IS_REAUTHORIZE`». Без второго страж рвал открытые соединения при каждой смене сети: брандмауэр перестраивает свои фильтры WFP (Teredo получил/потерял адрес, Wi-Fi и т. п.), Windows перепроверяет все открытые соединения на первом пакете, и если его запускает входящий пакет, следующий интерфейс неизвестен — срабатывал «блок всего». Соединение умирает молча (входящие пакеты отбрасываются «защитой от сканирования портов», RST нет), внешняя половина в ядре висит ~4 мин до тайм-аута TCP-стека Xray. Симптом: War Thunder «Вы не в сети», обрывы Discord/чатов. Найдено 05.12.2026 по аудиту WFP (событие 5157, фильтр `Meows guard: block all`, слой ALE Connect) и pktmon. После исправления стража тот же тест показал ту же ошибку у `Xray TUN: block allexceptlan` (136 блокировок соединений с адреса TUN, включая mgate и UDP боевого сервера) — поэтому `allexceptlan` больше не передаётся в Xray.
- `meows-core.exe tunclean` (`tunclean_windows.go`) — удаляет зависший адаптер `MeowsTun` (после `Timed out waiting for device query` следующий запуск падает с `Cannot create a file when that file already exists`). `WintunCloseAdapter` чужой адаптер не удаляет, поэтому используется SetupAPI (`DIF_REMOVE`) для устройств класса Net с аппаратным ID `wintun`, у которых `NetCfgInstanceId` равен GUID Xray (md5 от имени) или имя соединения `MeowsTun`. `wintun.dll` не нужен. Нечего чистить — код 0 («чистить нечего»); не удалось (нет прав) — `XKERR`, код 1.

## Проверено / не проверено

Проверено:
- Тесты `core/netopts_test.go` + `core/xk_test.go` (конфиги прогоняются через `core.LoadConfig` Xray): ipPref, fragment (включая пропуски), appsMode, killSwitch, откат IPv6, разбор opts. Запуск: скопировать `core/*.go` в папку внутри `C:\MeowsBuild\xray-core` (напр. `libxk_test`) и
  `GOFLAGS=-mod=mod CGO_ENABLED=0 GOOS=windows XRAY_LOCATION_ASSET=<android/app/src/main/assets> go test ./libxk_test`.
- `go vet` (GOOS=windows), `core\build-windows.ps1` → `ok`; `GOOS=android GOARCH=arm64 CGO_ENABLED=0 go build` проходит (cgo-ABI и NDK на машине недоступны).
- Исправлен устаревший тест `TestUserRouting` (категория `banks` давно удалена).

НЕ проверено (нет запусков на устройстве/в системе): реальная работа TUN с `::/0`, WFP-фильтры `guard` и `allexceptlan`, `tunclean` на настоящем зависшем адаптере, фрагментация ClientHello против реального DPI, режим `appsMode=only` на живом трафике, Android с новыми опциями.
