# Передача проекта на Windows-ПК

Ветка `kazakhstan-edition`. Состояние на 20.12.2026: последний полный прогон тестов был на
`025581fce` (слияние веток с ПК), после него добавлены только переводы (8 коммитов, до `b83652e63`).
Здесь только проверенные факты; где не проверено, так и написано.

## 1. Что сделано

| Функция | Где код | Документ |
|---|---|---|
| Касса в тенге по ключу просмотра: счёт ZIP-321 по курсу, QR, *Оплачено ✓* только после майнинга, недоплата/переплата/оплата по частям, Z-отчёт CSV + SHA-256, QR смены, озвучка заказа | `walletkit-chain-zcash/.../modules/zcashcashier/` | `docs/CASHIER.md`, `docs/CASHIER_SCREEN.md`, `docs/SHOP_GUIDE.md` |
| Курс тенге: резервный курс Нацбанка РК (RSS), кэш 12 ч, не старше 3 дней | `walletkit/.../core/managers/FallbackFiatRates.kt` | `README.md` |
| Строгий разбор и сборка ZIP-321 (вставленная ссылка в Send заполняет сумму и memo) | `walletkit/.../core/utils/Zip321Parser.kt`, `ZcashRequestUri.kt` | `docs/ZIP321_MUST.md` |
| Журнал memo (пожертвования фонда, коды доноров, голоса, месячный отчёт CSV) | `walletkit-chain-zcash/.../modules/zcashmemojournal/` | `docs/AQ1.md`, `docs/ACCOUNTABLE_PRIVACY.md` |
| Казахская локализация (`values-kk`), плюс 9 других языков | `walletkit/src/main/res/values-*/` | `KK_REVIEW.md` |
| С ПК: подарочные ссылки (ZIP 324 draft) — создать, пополнить, открыть, забрать | `modules/zcashclaim/` (`GiftLink.kt`, `ClaimLink.kt`, `ZcashGiftCell.kt`) | `docs/CLAIM_LINKS.md` |
| С ПК: голосование держателей монет по memo, payroll/подписки — только логика | `modules/zcashvote/`, `modules/zcashpayroll/` | `docs/COINHOLDER_VOTING.md` |
| С ПК: книга возвратов (подключена к экрану кассы, не проверена на устройстве) и месячные счета для 1С/Excel (только логика) | `CashierRefundBook.kt`, `CashierMonthAccounts.kt` | `docs/CASHIER.md` (разделы *Refund by receipt*, *Monthly accounts*) |
| С ПК: `verifyPayments` — сверка журнала кассы с цепочкой | `VerifyPayments.kt`, `tools/VerifyPaymentsMain.kt`, `scripts/verify-payments.sh` | `docs/VERIFY_PAYMENTS.md` |

Ключевые коммиты: `5693d9d41` (сборка rc4), `025581fce` / `1c4abe4d0` / `82950c735`
(слияния pc/verify-gift, pc/refund-accounting, pc/claim-vote), `aac951540` и `b6f67441c`
(исправление: TEX-адрес заглавными буквами считается прозрачным), `4539cbefe`…`b83652e63` (переводы подарочных ссылок).

Живые транзакции — все **testnet**, эмулятор ARM64, 19.12.2026. Записаны в
`docs/HOW_WE_TESTED.md` (раздел *Live testnet payments*), `README.md` и `docs/CASHIER.md` (*Not covered*):

| Что | txid |
|---|---|
| Тестовые средства → Unstoppable | `e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210` |
| Тестовые средства → Zingo | `0010d1b021bd164abd3dffcae27df675d097344ec60773e576e176402eb746a0` |
| Заказ #7 (Unstoppable), блок 4763011 | `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137` |
| Заказ #8 (Zingo, после истечения) | `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7` |
| Заказ #9 (вставка ссылки), блок 4763123 | `9ae84df89438e56f15cee40a15fca55802a8aa518ead7cecf43548aedfa0a053` |
| Заказ #10 (видео `docs/video/cashier-e2e.mp4`) | `370056eb6f69982de8c9bcd8a1bc68fa9a04a678ace6eabbf1c423064464b370` |
| Заказ #11 на казахском, блок 4763232 | `7e40ad375106d1f64288eda489c223b5837c988e41b24256fe937d9da06e979f` |
| Заказ #12 на казахском, половина / остаток | `3bcf4a341225da58f17267e5cbf624db7d2a0e157583c0ff0a3c1c012d6f94a7`, `785b650a393a7e7606a20d42115457f0bdd93644dbe20998d6ad0306fc26e5ff` |
| Пожертвование фонду Ashyq Qor (шаг 2 пути) | `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019` |

`verifyPayments` на заказах #7–#12: **PASS 6/6**, на подделанном журнале FAIL 3/6
(`docs/runs/verify/`). **Mainnet-транзакций в этом репозитории не записано.**

## 2. Что не доделано (и следующий шаг)

- Подарочные ссылки: шаги 1–7 пройдены на эмуляторе в testnet 20.12 (пополнение `90f9e6…b3411c`,
  получение `291c6f2fe9994747677afd128128fe91a06d3d3483bd787fedad891891b558c2`); шаги 8–10 (повторное открытие, другая сеть, возврат себе) → пройти
  по `docs/runs/README.md`, раздел *Gift links: create, fund, open, take*.
- UW 11 (файл экспорта совпадает с хешем на экране) не запускался на устройстве → `tools/verify-exports.sh`
  по `docs/runs/README.md`.
- Книга возвратов и месячные счета не подключены к экрану кассы → подключить в
  `ZcashCashierViewModel` / экране; до этого это только логика и тесты.
- Голосование и payroll: нет экрана → только логика.
- Озвучка кассы не слышалась на устройстве (`TextToSpeech` не тестирован).
- Строки Z-отчёта живых заказов #7–#12 не сохранены на эмуляторе.
- Mainnet-сборки с кассой в релизе нет (rc1 mainnet без кассы) → собрать (п. 3) и выложить.
- Ничего не проверено на реальном телефоне — только эмулятор.

## 3. Сборка с нуля на Windows

Версии из gradle-файлов: Gradle wrapper **9.6.0**, AGP 9.4.1, Kotlin 2.3.21, compileSdk/targetSdk 37,
minSdk 28, Java target 17. На ноутбуке собирали **JDK 21**. NDK и build-tools в gradle не
закреплены (на ноутбуке стоят NDK 28.2.13676358, build-tools 33–36; нужен ли NDK для сборки — не
проверено). ABI: `armeabi-v7a`, `arm64-v8a` → нужен ARM-эмулятор или телефон (Android 9+).
**Rust не нужен** для приложения: Zcash SDK приходит готовой зависимостью
(`com.github.horizontalsystems.zodl-android-wallet-sdk`, коммит `c611f90700`). Rust нужен только для
`zcash-devtool` в `scripts/verify-payments.sh`. На Windows ничего из этого не проверено.

```bat
set JAVA_HOME=C:\Program Files\Java\jdk-21
set ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk
gradlew.bat :app:assembleBaseDebug -PzcashTestnet=true   :: testnet, как rc4
gradlew.bat :app:assembleBaseDebug                        :: тот же debug, mainnet
gradlew.bat :app:assembleCiE2e                            :: e2e-сборка для Maestro
adb install -r app\build\outputs\apk\base\debug\<файл>.apk
adb install -r app\build\outputs\apk\ci\e2e\app-ci-e2e.apk
adb shell monkey -p io.horizontalsystems.bankwallet.appcenter.e2e -c android.intent.category.LAUNCHER 1
```

- Флаг testnet работает только в debug; release его игнорирует (`ZcashNetworkSelector`).
- Пакеты: debug `io.horizontalsystems.bankwallet.dev`, e2e `io.horizontalsystems.bankwallet.appcenter.e2e`
  (в лаунчере «UW E2E»; иконка — через `activity-alias`, поэтому запуск через LAUNCHER, а не по имени активити).
- Release (`assembleBaseRelease`) не имеет `signingConfig` в `app/build.gradle.kts` → нужен свой
  ключ; сборка release не проверялась.
- Касса: Manage Wallets > Watch Wallet (ключ просмотра) → Balance > ZEC > Cashier.

## 4. Тесты

```bat
gradlew.bat detekt :architecture-tests:test :walletkit:testDebugUnitTest :walletkit-chain-zcash:testDebugUnitTest
bash scripts/check-scenarios.sh
python .github/scripts/check_translations.py
```

Последний полный прогон на `025581fce`: walletkit 855 + walletkit-chain-zcash 918 +
architecture-tests 34 = **1807, все зелёные**. `check-scenarios.sh`: **52/52** на `78c42c43e`.
`check_translations.py` на `b83652e63`: «All strings are translated.». На Windows `.sh`-скрипты нужно
запускать через Git Bash или WSL — не проверено.

## 5. Testnet

- lightwalletd в коде: testnet `testnet.zec.rocks:443` (TLS, `ZcashNetworkSelector`); mainnet —
  `zec.rocks`, `na./sa./eu./ap.zec.rocks`, порт 443 (`ZcashLightWalletEndpointManager`).
- TAZ: в документах проекта кран не назван; 0.01 TAZ на каждый кошелёк было отправлено с другого
  кошелька (txid в п. 1). Откуда брать TAZ на ПК — не записано.

## 6. Переменные окружения (только имена)

- `BUILD_NUMBER` — versionCode флейвора `ci` (`app/build.gradle.kts`), необязательна.
- `ZCASH_DEVTOOL` — путь к `zcash-devtool` (`scripts/verify-payments.sh`), необязательна.
- `JAVA_HOME`, `ANDROID_HOME` — стандартные для сборки.
Других `System.getenv` в gradle-файлах нет.

## 7. APK

- Релиз rc4 (testnet, debug-подпись): https://github.com/waynescript1-ctrl/unstoppable-kazakhstan/releases/tag/build-weekend-2026-rc4,
  файл `unstoppable-kazakhstan-debug-testnet.apk`, собран из `5693d9d41`, SHA-256
  `ac8711fce42561599ca0e921740899a99346315dfc94f722f96c28998ee472c1`. Всё после `5693d9d41`
  (в т.ч. подарочные ссылки) в rc4 нет.
- Пересобрать: п. 3; `scripts/verify-from-clone.sh` клонирует, гоняет тесты и собирает testnet-APK.
  Хеш локальной сборки отличается от rc4.
- Финальные APK будут перечислены отдельно.

## 8. Для README и видео

- В README пока описан rc4; подарочные ссылки, возвраты, месячные счета, голосование и
  `verifyPayments` в rc4 не входят — это надо сказать прямо или выпустить новый APK.
- Видео: `docs/video/cashier-e2e.mp4` (30 с), `cashier-e2e-kk.mp4` (25 с, часть — стоп-кадры), GIF в README.
- Не проверено на устройстве: подарочные ссылки, экспорт = хеш (UW 11), озвучка, возвраты и
  месячные счета (нет экрана), голосование, любые запуски на реальном телефоне, mainnet.

## 9. Риски и известные баги

- Повторный возврат на экране кассы: книга возвратов (`CashierRefundBook`) подключена к экрану.
  Под переплатой кассир вводит адрес покупателя, касса записывает возврат и копирует ZIP-321 запрос;
  после этого заказ показан *Refund requested* (на всех языках приложения), а не *Overpaid*, и
  второй возврат той же переплаты не предлагается (`CashierRefundTest`, `CashierRefundBookStoreTest`).
  *Refunded* — только когда все возвраты заказа подтверждены в блоке; отметить возврат
  отправленным или подтверждённым с экрана пока нельзя, поэтому сегодня экран *Refunded* не
  показывает. Если книгу не удалось сохранить или прочитать, возврат не записывается и касса
  пишет общую ошибку (не «Invalid Address»). Проверено только JVM-тестами, на устройстве не
  запускалось.
- Смена часового пояса посреди смены: заказы до полуночи нового пояса уходят в предыдущий день
  Z-отчёта (ничего не теряется, вернуть пояс — тот же отчёт; `docs/CASHIER.md`).
- Казахское «1100» озвучивается как «бір мың жүз»; носителем языка не проверено, тестом не закреплено.
- Два телефона одной кассы нумеруют заказы независимо (у каждого свой #1); описано в `docs/CASHIER.md`.
- Касса с одним ключом просмотра не может отправить возврат — только подготовить запрос.

## 10. Секреты (только где лежат, без значений)

- Ключа подписи release нет ни в репозитории, ни в `app/build.gradle.kts`.
- `app/test.keystore` — тестовый ключ апстрима, пароль в `app/build.gradle.kts`; им подписаны debug/rc4. Не секрет.
- `~/.android/debug.keystore` на ноутбуке — стандартный debug-ключ Android.
- `local.properties` (`sdk.dir`) — не секрет, в git не входит.
- Сид-фразы тестовых кошельков эмулятора — только внутри AVD `wl_demo` на ноутбуке; в репозитории
  и в документах их нет. Не переносить в git.
- Ключи API в `debug`-блоке `app/build.gradle.kts` — из апстрима Unstoppable, не наши.
- Ключ просмотра фонда Ashyq Qor опубликован намеренно (в репозитории Ashyq Qor).
