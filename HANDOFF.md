# Передача проекта на Windows-ПК

Форк Unstoppable с кассой Zcash в тенге. Состояние на 20.12.2026. Здесь только проверенные
факты; где не проверено, так и написано.

## 1. Ветки и хэши

| Ветка | Хэш | Что это |
|---|---|---|
| `kazakhstan-edition` | `0fc553380` | основная, всё готовое |
| `status` | `8804b95ed` | статус-заметки ноутбука |
| `ideas` | `e6dffa8cd` | только чтение, ничего оттуда не вливать |
| `night/cat1b` | см. `git log` | рабочая ветка этого документа, вливается в `kazakhstan-edition` |
| `handoff/wip` | `4846154fa` | незаконченные края парсера ZIP-321; не влиты, не проверены |
| `handoff/video` | `a3dfcb5` | набор видео для обоих роликов, README внутри; ветка с тем же именем есть в форке Zingo |

Открытые PR в апстрим `horizontalsystems/unstoppable-wallet-android` (открыты раньше, не трогать):
#10080 `zip321-memo` и #10081 `zcash-remove-dead-memo-decoder`, оба OPEN.

## 2. Что сделано

| Функция | Где код | Документ |
|---|---|---|
| Касса в тенге по ключу просмотра: счёт ZIP-321 по курсу, QR, *Оплачено ✓* только после майнинга, недоплата/переплата/оплата частями, Z-отчёт CSV + SHA-256, QR смены, озвучка | `walletkit-chain-zcash/.../modules/zcashcashier/` | `docs/CASHIER.md`, `docs/CASHIER_SCREEN.md`, `docs/SHOP_GUIDE.md` |
| Курс тенге: резервный курс Нацбанка РК (RSS), кэш 12 ч, не старше 3 дней | `walletkit/.../core/managers/FallbackFiatRates.kt` | `README.md` |
| Строгий разбор и сборка ZIP-321 (вставленная ссылка заполняет сумму и memo) | `walletkit/.../core/utils/Zip321Parser.kt`, `ZcashRequestUri.kt` | `docs/ZIP321_MUST.md` |
| Журнал memo (пожертвования фонда, коды доноров, голоса, месячный CSV) | `modules/zcashmemojournal/` | `docs/AQ1.md`, `docs/ACCOUNTABLE_PRIVACY.md` |
| Казахский (`values-kk`) и ещё 9 языков | `walletkit/src/main/res/values-*/` | `KK_REVIEW.md` |
| Подарочные ссылки (ZIP 324 draft): создать, пополнить, открыть, забрать | `modules/zcashclaim/` | `docs/CLAIM_LINKS.md` |
| Книга возвратов (подключена к экрану кассы) и месячные счета для 1С/Excel (только логика) | `CashierRefundBook.kt`, `CashierMonthAccounts.kt` | `docs/CASHIER.md` |
| `verifyPayments` — сверка журнала кассы с цепочкой | `VerifyPayments.kt`, `scripts/verify-payments.sh` | `docs/VERIFY_PAYMENTS.md` |
| Голосование держателей монет по memo, payroll — только логика | `modules/zcashvote/`, `modules/zcashpayroll/` | `docs/COINHOLDER_VOTING.md` |

## 3. Проверки

```bat
gradlew.bat detekt :architecture-tests:test :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
bash scripts/check-scenarios.sh
python .github/scripts/check_translations.py
```

- Полный прогон на `ddd42ac5e`: walletkit 855 + walletkit-chain-zcash 936 + architecture-tests 34 =
  **1825, все зелёные**; detekt чистый; переводы полные.
- `check-scenarios.sh`: **52/52** на `78c42c43e`.
- `check_translations.py` сейчас проверяет **1989 строк** (на `b83652e63` было 1988):
  «All strings are translated.»
- На Windows `.sh` запускать через Git Bash или WSL — не проверено.

## 4. APK

- **Последние APK — пре-релиз rc5** (из `3e70e99ca`, debug-подпись): https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc5
  - testnet: `unstoppable-kazakhstan-rc5-testnet.apk`, SHA-256 `489b58925d59563c3d97c465512d9233ed1bbb35c2dfd97518916ff3b1497ccb`
  - mainnet: `unstoppable-kazakhstan-rc5-mainnet.apk`, SHA-256 `34387f102bb4b37827d3ec7d3bd049b6d2d8ec4042c910f30a36bbca9d4c9e1b`
  - testnet-сборка установлена на эмулятор; на телефоне (Redmi Note 12 Pro) ПК проверял сборку из `pc/verify-gift`, не rc5.

- rc4 (testnet, debug-подпись): https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc4,
  файл `unstoppable-kazakhstan-debug-testnet.apk`, из `5693d9d41`, SHA-256
  `ac8711fce42561599ca0e921740899a99346315dfc94f722f96c28998ee472c1`. Подарочных ссылок, возвратов и
  `verifyPayments` в rc4 нет.
- Testnet debug APK из `21e33dd84` (только на ноутбуке, не выложен), SHA-256
  `c88f2686d1c488fd56c1b03fe1b4c7b27b633ff7cb43eb5b4a71e1f7466f547d`; на нём прошли подарочные ссылки
  (`docs/runs/README.md`).
- Mainnet-сборки с кассой ещё не выложено (rc1 mainnet — без кассы).

## 5. Живые транзакции (все testnet, эмулятор ARM64)

Записаны в `docs/HOW_WE_TESTED.md`, `docs/runs/README.md`, `README.md`.

| Что | txid |
|---|---|
| Тестовые средства → Unstoppable | `e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210` |
| Тестовые средства → Zingo | `0010d1b021bd164abd3dffcae27df675d097344ec60773e576e176402eb746a0` |
| Заказ #7, блок 4763011 | `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137` |
| Заказ #8 (Zingo, после истечения) | `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7` |
| Заказ #9 (вставка ссылки), блок 4763123 | `9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053` |
| Заказ #10 (видео `docs/video/cashier-e2e.mp4`) | `370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370` |
| Заказ #11 на казахском, блок 4763232 | `7e40ad375106d1f64288eda489c223b5837c988e41b24256fe937d9da06e979f` |
| Заказ #12 на казахском, половина / остаток | `3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7`, `785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff` |
| Пожертвование фонду Ashyq Qor | `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019` |
| Подарочная ссылка: пополнение (20.12) | `90f9e6…b3411c` (полный txid не записан, так показывает приложение) |
| Подарочная ссылка: получение (20.12) | `291c6f2fe9994747677afd128128fe91a06d3d3483bd787fedad891891b558c2` |

`verifyPayments` на заказах #7–#12: **PASS 6/6**, на подделанном журнале FAIL 3/6 (`docs/runs/verify/`).
**Mainnet-txid в репозитории нет.**

## 6. Что работает только в тестах

- Голосование держателей монет: экрана нет, живого голоса не было.
- Подарочные ссылки: шаги 1–7 пройдены вживую; шаги 8–10 (повторное открытие, другая сеть,
  возврат себе) — только JVM-тесты (`docs/runs/README.md`, *Gift links*).
- Возврат: после записи заказ показывает «Возврат запрошен» (*Refund requested*); *Refunded* —
  только когда все возвраты заказа подтверждены в блоке. Отметить подтверждение с экрана пока
  нельзя, поэтому сегодня *Refunded* на экране не появляется. На устройстве не запускалось.
- Месячные счета, payroll: экрана нет. Озвучка не слышалась на устройстве. Экспорт = хеш (UW 11)
  на устройстве не запускался. Реальный телефон и mainnet — не проверено.

## 7. Сборка на Windows

Gradle wrapper 9.6.0, AGP 9.4.1, Kotlin 2.3.21, compileSdk/targetSdk 37, minSdk 28, Java target 17;
на ноутбуке JDK 21. ABI `armeabi-v7a`, `arm64-v8a`. Rust нужен только для `zcash-devtool`. На Windows
ничего не проверено.

```bat
set JAVA_HOME=C:\Program Files\Java\jdk-21
set ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk
gradlew.bat :app:assembleBaseDebug -PzcashTestnet=true   :: testnet
gradlew.bat :app:assembleBaseDebug                        :: mainnet
```

Флаг testnet работает только в debug. Release не имеет `signingConfig` → нужен свой ключ.
Касса: Manage Wallets > Watch Wallet → Balance > ZEC > Cashier. lightwalletd testnet —
`testnet.zec.rocks:443`.

## 8. Секреты — только по именам

- `BUILD_NUMBER` — versionCode флейвора `ci`, необязательна.
- `ZCASH_DEVTOOL` — путь к `zcash-devtool` для `scripts/verify-payments.sh`, необязательна.
- Ключа подписи release нет ни в репозитории, ни в gradle.
- `app/test.keystore` — тестовый ключ апстрима, не секрет. Сид-фразы тестовых кошельков — только в
  AVD на ноутбуке, в git их нет.

## 9. Что осталось владельцу (только по его слову в 22:00)

- Открыть репозиторий, отправить upstream PR, заполнить форму.
- Удалить мусорные ветки — список ниже, только по слову владельца.
- Видео — на ПК (материалы в `handoff/video`).

## 10. Известные расхождения

- В метаданных части старых коммитов другой адрес автора; история не переписывалась.
- В сообщении старого коммита `23f7fe575` есть слово, которое нигде больше не используется
  («слово в сообщении старого коммита»); история не переписывалась.
- Риски кассы (смена часового пояса, два телефона одной кассы) — в `docs/CASHIER.md`. Казахское
  «1100» озвучивается как «бір мың жүз»; носителем языка не проверено.

## Мусорные ветки (удалять только по слову владельца)

Полностью влиты в `kazakhstan-edition` — 45 веток:

- add-kzt-currency, debug-testnet, edition-fixes, edition-fixes-2, kazakh-locale, kzt-fallback-rate, memo-journal, receive-request-memo
- night/a11y, night/a11y-layout, night/campaign-shares, night/cashier, night/cat1b, night/cat1c, night/doc-pass, night/donor-lookup, night/donor-vectors, night/fund-requests, night/journal-direction, night/journal-query, night/journal-tools, night/kazakh-complete, night/kazakh-shots, night/kk-format, night/polish, night/pr2-note, night/pr2-note2, night/pr2-readme, night/readme-pass, night/readme-template, night/review, night/review-4, night/screens-and-docs, night/screens-refresh, night/shared-vectors, night/tenge-input, night/test-gaps, night/threat-model, night/translations, night/ui-tests, night/upstream-bugs, night/vector-parity
- pc/claim-vote, pc/refund-accounting, pc/verify-gift, pc/device-test (влита 20.12 в `kazakhstan-edition`)

Сохранять: kazakhstan-edition, status, ideas, handoff/*, develop, pr/*, pr2/*, zip321-memo, zcash-remove-dead-memo-decoder (открытые PR), night/pr2-all, night/per-output, zcash-uri-amount-strict, zcash-uri-duplicate-params.

## Заметки по утечкам (проверено 20.12)

- Сидов, ключей, паролей, телефонов и личных почт в файлах веток нет. `testKeystore123` в `app/build.gradle.kts` — из upstream.
- В первом коммите `handoff/video` (`19327aa`) были два сгенерированных HTML с локальным путём ноутбука (имя пользователя macOS). В `a3dfcb5` они удалены, но в истории ветки остались. Если это важно — владелец может удалить ветку и выложить заново (это переписывание истории, только по его слову).
- Слово про событие есть в заметках `ideas` (ветку пишет ПК) и в сообщении старого коммита.

## Видео: что обновить на ПК
- Карточка тестов в готовом ролике показывает 1,819 / 537 и прогон на `3e70e99ca` — это неверно. Карточка должна читаться: «1825 unit tests pass, 540 of them for the cashier, in one full run at ddd42ac5e» (855 + 936 + 34, как в README).
- Голос строки 13 (`v2/voice_unstoppable/line13.mp3`) говорит 1,819 / 537 — перезаписать слово в слово по `VIDEO_SCRIPT.md`, часть 4: «1825 unit tests pass, 540 of them for the cashier, in one full run at a named commit.»
- Финальная карточка: «Cashier: testnet, Android emulator only; not run on a phone or on mainnet. Gift link: also run on a real phone, on testnet and mainnet.» и «Recorded with rc4; latest APK rc5.» Ещё четыре голосовые строки (касса в Android-кошельке, Z-report «also exports», проверка «run the 540 cashier tests», memo «travels encrypted by Zcash itself») изменены в `VIDEO_SCRIPT.md` — перезаписать и их. Z-report export: not in this recording.
- В ролик можно добавить проверку на настоящем телефоне (Redmi Note 12 Pro, `docs/DEVICE_TEST.md`, скриншоты в `docs/device/`).

## Подозрения, не исправлены (нужно решение)
- `ClaimLinkMachine`: после reorg `FundingDropped` переводит ссылку из Funded в Created, а повторно намайненный `FundingMined` из Created игнорируется (так зафиксировано в `ClaimLinkMachineTest`, около строк 81–91). Тогда ссылку нельзя забрать назад, а «Cancel» даёт Cancelled — ключ можно забыть, пока на заметке лежат деньги. На testnet не воспроизводилось. Вариант: принимать `FundingMined` из Created/Cancelled.
- `ClaimIndexBook.nextIndex()` теоретически переполняется после `Int.MAX_VALUE`.
- Исправления `b7274323f` и `011b4a824` (поздний результат или прогресс старой проверки не подменяют новую ссылку) влиты 20.12: detekt чистый, `:walletkit-chain-zcash:testDebugUnitTest` — 935 тестов, 0 ошибок. Полный прогон всех модулей и `assembleBaseDebug` после них не запускались.

## Mainnet
- Приём 0,0003 ZEC из Zodl на Wallet 1 mainnet-сборки (эмулятор, пакет `appcenter.e2e`): txid `669486ac3ce4811520bb0dcae9faf82e72fb210e0f7f022aefa409f6d170011c`, блок 3 696 037, «Completed». Txid взят из базы транзакций кошелька (байты развёрнуты), совпадает с Zodl `66948…0011c`. Это обычный приём, не счёт кассы. Скриншот `docs/img/mainnet-receive.png`.
