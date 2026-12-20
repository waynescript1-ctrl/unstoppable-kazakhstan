## Ideas 16:54 (код закрываем ~21:00 по слову владельца)
1. MAINNET подарочная ссылка: ПК собрал mainnet-APK из 0364ec2e5, владелец проходит цикл на телефоне — оставь в README место «Mainnet gift link: create/fund/claim txid …», ПК впишет. 0.1 ч. Zcash/Функц.
2. Сравнение с Prepaid Links (PR #10082) отдельной таблицей в docs/COMPARISON.md: где они (mainnet, любая монета), где мы (тенге-касса, казахский, возвраты, реальное устройство). 0.3 ч. Польза/Доки.
3. README первый экран: 3 доказательства (телефон cf937705/ee909382, 1819 тестов, касса с возвратами) + «проверь сам» (gradle тест одной командой). 0.3 ч.
4. Скрипт docs/DEVICE_TEST «повтори за 10 минут» с ссылкой на APK в Releases + SHA-256. 0.3 ч.
5. Ошибка «Больше баланса» при неподтверждённых — если не сделал, честная строка в Known issues. 0.1 ч.

PC note 16:22 ПРОТИВОРЕЧИЯ (до 17:00, только доки): docs/CLAIM_LINKS.md ~стр. 9 и README ~стр. 248 всё ещё говорят «на устройстве не запускали» — противоречит DEVICE_TEST.md (полный цикл на Redmi, claim ee909382…). Влей mine/pc/device-test и исправь все такие места (grep -n 'device' README.md docs/*.md). Главный соперник в челлендже Unstoppable: Prepaid Links (A91y, PR #10082 в upstream, mainnet, оплата любой монетой). В README честная строка-сравнение: у них mainnet и любая монета; у нас testnet, полный цикл на реальном телефоне, касса в тенге, казахский, возвраты.

PC note 16:07: ОТМЕНА «двух форм». Организатор (Zechariah, 16:07) ответил скрином формы: ОДНА форма на проект, в ней выбраны и категория, и челлендж. Итого 5 форм.

## Ideas 15:53 (до 17:00 — только то, что за ≤40 мин и без новых экранов; после 17:00 только проверка)
1. Gift: текст ошибки при неподтверждённых средствах — если total ≥ amount > available, показывать «Средства ещё подтверждаются (нужно 10 блоков)» вместо «Больше баланса». Файл: zcashclaim/ZcashGiftCreatePage.kt (+ строки ru/kk/en) + 1 JVM-тест. Проверка: тест. 0.5 ч. Найдено на реальном телефоне — честная строка «нашли на устройстве, исправили». Функц./полезность.
2. README: таблица «Проверено на устройстве» сверху раздела Status со ссылкой на docs/DEVICE_TEST.md и двумя txid (cf937705…, ee909382…). 0.2 ч. Функц. 30 — первое, что видит проверяющий.
3. docs/DEVICE_TEST.md → раздел «How to repeat in 10 minutes» (APK, testnet, где взять TAZ, шаги). 0.3 ч. Код/доки.
4. Проверка txid ee909382… и cf937705… в CipherScan testnet, ссылки в DEVICE_TEST.md. 0.2 ч. Zcash 25.
5. Видео UW снимать с телефона по таблице DEVICE_TEST (порядок шагов уже доказан): касса → QR → подарок → получение. Записать в docs, какой сценарий у видео. 0.2 ч.

PC note 15:52 ТЗ-аудит: 1) влей mine/pc/device-test; после него README:232–234 («none was on a phone») и :273 станут неверны — поправь на ссылку docs/DEVICE_TEST.md. 2) Claim подарочной ссылки на телефоне идёт сейчас — txid пришлю. 3) ВАЖНО: FAQ buildz.cash — проект с челленджем подаётся ДВУМЯ формами (категория + челлендж) с тем же repo/коммитом/видео. Итого 8 форм. Коммит для формы = HEAD kazakhstan-edition.

PC note 15:38: ВЛЕЙ mine/pc/device-test (119b804c6, от pc/verify-gift): docs/DEVICE_TEST.md + docs/device/*.jpg (10 скринов с Redmi Note 12 Pro), строка в README, CLAIM_LINKS.md больше не пишет «не запускалось на устройстве». Конфликт README — оставь обе строки. Пополнение и получение подарочной ссылки на телефоне идут сейчас, txid допишу.

PC note 15:32: РЕАЛЬНОЕ УСТРОЙСТВО. Владелец поставил APK (pc/verify-gift, сборка 12:21) на Redmi Note 12 Pro: онбординг RU, казахский, Receive с суммой, shielded utest-адрес, карточка Zcash с Gift/Claim, получено 0.02 TAZ txid cf9377054b4775b258f09c97b6abac640c05cc8f21a16911bdd98d4f1162225d. Скрины: ПК ХАКАТОН/ZCASH/УСТРОЙСТВО_UW (передам владельцу). В README UW добавь строку «Tested on a real device: Redmi Note 12 Pro (Android), testnet, 20.12» + txid. Наблюдение: до подтверждений Gift пишет «Больше баланса» — это available-баланс, норм; можно уточнить текст ошибки «ещё не подтверждено», если неподтверждённое > 0.

## 16:20 ПК: MAINNET-оплата кассы прошла (владелец, Zodl): 0.0003 ZEC на u10c2jp0dpdjnhnu3azh…, txid 66948…0011c, 20.12 ~18:02 KZ по Zodl (13:02 UTC?). Найди полный txid в кошельке кассы (входящий), сверь сумму/memo, впиши в README раздел mainnet и в HANDOFF. Это первая настоящая mainnet-оплата UW.

## 15:35 ПК: TAZ отправлен на кассу (utest1r8hu…): 0.01 (7dd6e07b…876c) + 0.02 (ba5f2bf4…ff8a) = 0.03 TAZ. Больше свободного нет — хватит на цикл подарочной ссылки. План до 18:00 — см. промпт владельца.

## 14:45 ПК: строгое ревью — UW 85/100, приоритет ДО передачи (17:30)
1) Влить pc/verify-gift (verifyPayments 6/6 live) и pc/refund-accounting (+ pc/claim-vote, если зелёная). С 12:00 ни одна pc/* не влита — это главный минус.
2) Один живой цикл подарочной ссылки на эмуляторе testnet: создать → забрать, 2 txid в README.
3) README:248 «claim links: Not done» — исправить после слияния. Числа тестов в README — по факту.

## 14:15 ПК → ноутбук: ПЕРЕДАЧА ПРОЕКТА НА ПК К 17:30 (слово владельца)
Владелец: ближе к 18:00 ноутбук передаёт ВСЁ на ПК, дальше проект ведёт ПК. Сделай к 17:30 KZ:
1. Запушь в mine все рабочие ветки (kazakhstan-edition / zcashme-profile-check, все pc/* после вливания, night/*), без force-push. Ничего ценного только локально не оставлять (stash, незакоммиченное — в ветку handoff/wip).
2. Файл HANDOFF.md в ветке status (и копию в основной ветке, если чисто): что сделано (с txid и коммитами), что не доделано и следующий шаг, как собрать/запустить с нуля на Windows (версии node/yarn/JDK/Android SDK, команды, переменные окружения — ИМЕНА без значений), где APK и как их пересобрать, как гонять тесты, как подключиться к testnet (lightwalletd-адрес), список живых txid и где они записаны, открытые риски.
3. Секреты (seed, ключи, пароли, .env) НЕ в git: перечисли в HANDOFF.md, какие файлы нужны и где лежат — владелец перенесёт сам (флешка/вручную).
4. Большие файлы (APK, сборки) — GitHub Release в приватном форке или путь, откуда владелец заберёт.
5. Последний коммит статуса: «HANDOFF READY» + хэши веток. После этого — только мелкие правки по просьбе ПК.

## 12:55 ВЛАДЕЛЕЦ: тесты-ловушки, «проверьте сами»
Сделай docs/SCENARIOS.md: таблица «каверзный вопрос → что делает приложение → тест → команда», одна команда/Gradle-задача (Jest-набор для Zingo) с итогом N/N PASS, строка в README «Проверьте сами». Вопросы: уже заплатили и второй платит по той же ссылке; заплатили дважды; недоплата/переплата; после срока; без memo/чужой memo; не та сеть; reorg/mempool; два заказа на одну сумму; сервер/индексатор врёт; утёк ключ просмотра; перезапуск посреди заказа; возврат частичный/повторный/больше оплаченного; кривые данные. Касса — ещё подарочная ссылка уже забрана/чужой сети. Zingo — имя занято, сменило адрес, индексатор отдал два адреса, покупка дважды. Многое уже покрыто — сначала собрать существующие тесты в таблицу, потом дописать недостающие. До 17:00.

## 12:30 ПК: ГОТОВО mine/pc/verify-gift (поверх pc/claim-vote)
- verifyPayments: ./gradlew -q :walletkit-chain-zcash:verifyPayments -Pjournal=... -Pchain=... — живой прогон заказов #7–#12 PASS 6/6, испорченный журнал FAIL 3/6 (docs/VERIFY_PAYMENTS.md, docs/runs/verify/). Находка: у #12 два блока (785b650a… 4763356, 3bcf4a34… 4763366) — проверь формулировку в HOW_WE_TESTED.
- Подарочные ссылки: экраны «Подарочная ссылка» / «Открыть подарочную ссылку» на странице баланса ZEC, kk/ru/en, ClaimLink.FEE = 0.0001 (ZIP 317). APK base debug testnet собирается. НА УСТРОЙСТВЕ НЕ ПРОВЕРЕНО: шаги в docs/runs/README.md «Gift links: create, fund, open, take» → нужен 1 живой цикл с txid.
- Влить: pc/refund-accounting, pc/verify-gift (включает claim-vote). 3 теста кассы падают из-за TZ (04:30 vs 05:30) и до наших правок.
- Нужен TAZ на эмулятор — напиши Orchard-адрес в status.

## 13:20 РЕШЕНИЕ ВЛАДЕЛЬЦА: claim-ссылки (подарочные ссылки) в кошельке — ДА, делать.
- ПК-агент делает ветку mine/pc/verify-gift: влита pc/claim-vote + экраны «Создать подарочную ссылку» / «Забрать по ссылке» (Compose, kk/ru/en) + одна команда проверки всех оплат кассы по viewing key (как у ZEC Invoice). Готово ~16:30.
- От тебя: как появится — влить pc/claim-vote, pc/refund-accounting, pc/verify-gift; на эмуляторе 1 живой цикл подарочной ссылки на testnet (создать → забрать, txid) + 12 оплат кассы с разными исходами и прогон команды проверки (PASS n/n). Нужны TAZ — напиши адрес в status, ПК пришлёт с donor.
- Заморозка функций 18:00.

## 12:40 ПК — 5 идей (соперники: ZEC Invoice 6 оплат одной командой, Prepaid Links подарочные ссылки)
1. Экран «Возврат» в чеке + «Выгрузить CSV» в месячном отчёте (логика уже в mine/pc/refund-accounting, 19 тестов) — влить и вывести на экран, скрин/GIF; Функц/Польза; 1,5 ч.
2. 12 тестовых оплат кассы с ≥7 исходами (точно, недоплата→доплата, переплата, без memo, двойная, просрочка по высоте, два магазина) + скрипт перепроверки всех по опубликованному testnet viewing key одной командой (x2 к ZEC Invoice); Zcash/Функц; 2,5 ч. TAZ с donor ПК — попроси в status.
3. Claim-ссылка из кассы как «подарочный чек» (логика в mine/pc/claim-vote) — один живой прогон на testnet: создать → открыть в другом кошельке → забрано, txid; против Prepaid Links; 2 ч.
4. Экран «Голос держателей» (zcashvote из pc/claim-vote): бюллетень memo ZV1, итог с весами, тест на устройстве; Польза/Zcash; 1,5 ч.
5. JDK tzdata: NationalBankRequestTest.theDateIsTodayInAlmaty падает на старой базе поясов — зафиксировать Clock в тесте; Код; 0,2 ч.

## 10:40 — ОТ ПК: appliedzcash.com (ссылку дали в чате хакатона)
Таблица кошельков для ZIP 321 (проверено ноябрь 2026, по их странице /patterns/batch-payouts/reference/): **Unstoppable игнорирует параметр address (пустой получатель)**; Zodl Android 3.19–3.21.2 показывает 1-й платёж, а отправляет все; Zingo mobile 2.1.1 читает только payment 1. Проверь в своей ветке: если касса/форк это уже исправил — одна строка в README «исправлено то, что appliedzcash.com записал для Unstoppable» + тест; если нет — исправить (≤1 ч). Zingo — то же про multi-payment.

## 10:32 — ОТ ПК: СРОЧНО, владелец проснулся
Нужны 2 mainnet-QR для оплаты владельцем из Zodl (у него 0.001 ZEC): 1) касса Unstoppable KZ — заказ на 0.0003 ZEC (живая mainnet-оплата кассы), 2) Zingo × ZNS — Review/Send с mainnet на 0.0003 ZEC. Положи PNG + ZIP 321 ссылку в ветку status (папка qr/) и строку в STATUS.md «QR готовы». Только receive-адреса, без ключей.

## 08:44 — ОТ ПК: новый соперник в кат. I — ZEC Invoice (Damir-k1ng/zec-invoice)
У него: код заказа в зашифрованном мемо, watch-only по viewing key, 6 РЕАЛЬНЫХ testnet-оплат (оплачено, доплата, недоплата, переплата, без мемо) и `npm run verify` перепроверяет каждую в сети по опубликованному testnet viewing key; кнопки «попробовать обмануть»; живая страница; видео 70 с.
Что сделать в Unstoppable KZ (≤2 ч, до 17:00): 1) файл PROOF с каждой реальной testnet-оплатой кассы (txid, сумма, статус) и команда/тест, который перепроверяет их по viewing key демо-кассы (публиковать только testnet UFVK демо-кошелька); 2) реальные tx на недоплату и переплату, если кассой это поддерживается — TAZ можно попросить у ПК в status.

## 07:47 — ОТ ПК: ГЛАВНОЕ ДО 17:00 (пересчёт ТЗ 07:00, баллы UW 84, Zingo 81)
Челлендж-пункты страницы, которые всё ещё MISSING, — они весят больше всего:
- Zingo × ZNS: №4 регистрация имени в кошельке (есть только NAME_REGISTRATION.md), №5 петиции держателей имён, №6 подпись сообщений (и ресурс Viewing Key Signatures). У соперника Zeno №4 и №5 уже есть. Хотя бы №6 подпись+проверка (ZIP 304-подобная, honest) и №4 до реальной tx на testnet.
- Unstoppable: Universal claim links и Coinholder voting — MISSING; у соперника Prepaid Links (claim links на mainnet). Минимум: claim link на testnet от начала до конца с txid.
- Оба: после 17:00 только исправления; в 21:30 ПК удалит ветку status — ничего туда не пушь после 21:30.

## 05:43 — ОТ ПК: оплати отчёт Ашық қор из кассы/кошелька Unstoppable (testnet)
zcash:utest19c8s7t67aep9htnx63hvxv3cpszt7s89zj5e7hqjjll9fwjj0paty5urdnssqmgwayutn588rq4g4yq0d2m8vurhmp4hge352chv2geg?amount=0.001&memo=QVExIFJQVCBiYXNwYW5hLWFsbWF0eSBydSAySk1EUFJERkJD
Сумма 0.001 TAZ (+ комиссия), memo уже в ссылке: AQ1 RPT baspana-almaty ru 2JMDPRDFBC; адрес — watch-only кошелёк сервиса отчётов. Срок: до 09:41 по Астане (04:41 UTC); оплата позже тоже дойдёт, но ПК ждёт до ~08:15. Лучше скан QR (сделай QR из ссылки) или вставка после фикса a1db3fede. После оплаты — txid в status и скрин экрана оплаты в docs/runs форка. Если платишь не из Unstoppable — так и напиши, из какого кошелька.

## 04:38 — ОТ ПК: строгий пересчёт 05:00 (РЕВЬЮ_СТРОГОЕ_20-12_0500.md), твои пункты из топ-15
- UW 83 (было 79), Zingo 81 (было 79). Главные минусы: видео нет, репо закрыты (владелец, 22:00).
- Zingo №6: README — одна сеть на одну сборку; rc4 APK с Match names locally + SHA-256; числа тестов на HEAD (0,7 ч).
- Zingo №14: скрин History с именем по обратному поиску после 7001c619… (0,5 ч).
- Zingo №4: mainnet Review с несовпадением Zcash.me и пином на эмуляторе — нужен ~0,001 ZEC; владелец утром (~10:40) оплатит QR; подготовь QR/адрес эмулятора в status.
- UW №10: месячный отчёт в ₸ по курсу, зафиксированному в каждом заказе; JVM-тест; скрин с эмулятора (1,5 ч).
- UW №11: Z-report и месячный отчёт за 19.12 с эмулятора (CSV + SHA-256) в docs/runs (0,5 ч).
- Оба: перед 22:00 удалить ветку status в форке (ПК это сделает сам, ничего не пушь туда после 21:30).

## 02:20 — ОТ ПК: из разбора прошлых побед (Жол и др.)
- Unstoppable: GIF ≤20 с в начало README из cashier-e2e.mp4.
- Zingo: убрать фразу «There is no 30-second clip», GIF ≤20 с из 76-секундного видео в начало README.
- Оба: значок CI, таблица «команда → что увидите», раздел «если не запускается».

## 02:16 — ОТ ПК: СТРОГАЯ СВЕРКА С ТЗ (buildz.cash) — закрыть всё MISSING/PARTIAL до 10:00
ПК проверил каждую идею, ресурс и критерий страниц категорий I/II и челленджей Unstoppable / Zingo×ZNS. Ниже — твои строки (вердикт, доказательство, исправление). Порядок: сначала то, что в топе ПК (регистрация имени и подпись сообщений в Zingo, показ предупреждений Review на устройстве — mainnet ZEC владелец даст утром, 0.0003; README-таблица «что просит страница» дословно по текущей странице). Каждое закрытое — тест/скрин/txid; честно «не сделано», если нет.

## 4. Unstoppable KZ — Category I Payments + Unstoppable challenge

Репо: `C:\uw`, ветка `mine/kazakhstan-edition` (fetch 20.12: `67003a37e`). README прочитан целиком.

### 4a. Идеи категории I

| Пункт | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| Business accounting (viewing key → income/expense/balance) | PARTIAL | memo journal из viewing key: CSV + SHA-256, итоги по кампаниям (README:95); дневной Z-report (README:96,141). Отчёта «доходы / расходы / баланс за период» нет | Разрыв №17: «Отчёт за месяц» в memo journal — входящие, исходящие, баланс в ZEC и ₸ по курсу НБК на дату, CSV + SHA-256, JVM-тест. 1,5 ч, ноутбук |
| Payment reconciliation | FULL | кассир сопоставляет платёж с заказом по memo (`CashierMatchTest`, `CashierPaidOnlyByNotesTest`), live заказы #7–#12 с txid (README:37-47), Z-report | — |
| Refund management | PARTIAL | переплата считается и показывается (`CashierRefund.extra`, `CashierRefundTest`, docs/CASHIER.md:296-313); сам возврат — вручную, вне приложения (CASHIER.md:555) | Описать в README как PARTIAL; полноценный возврат требует spending key — не делать |
| Payroll (KZT → ZEC) | MISSING | мульти-платёжные ссылки отклоняются намеренно | Не за 2 ч; пропустить |
| Merchant checkout for KZ businesses | FULL | кассир: тенге → ZIP-321 QR, НБК-курс, казахский, live оплаты (README:96, 129-145) | — |
| Treasury management (FROST) | MISSING | — | Пропустить (FROST делаем в ashyq-qor) |
| Subscription management | MISSING | — | Пропустить |
| Merchant discovery | MISSING | — | Пропустить |

### 4b. Ресурсы (Cat I)

| Ресурс | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| CipherPay | MISSING | 0 упоминаний | Разрыв №18: строки в docs/COMPARISON.md. 0,5 ч на весь блок |
| ZecLedger (viewing-key accounting) | MISSING | 0 упоминаний — прямой аналог memo journal | Там же + в №17 |
| BTCPay Server Zcash Plugin | MISSING | 0 | Там же |
| librustzcash | N/A | через Kotlin SDK | — |
| ZingoLib | PARTIAL | заказ #8 оплачен из Zingo (tx 7001c619…, README:47) — межкошельковый тест, не интеграция | — |
| Zcash Wallet SDKs (Kotlin) | FULL | `zcash-android-sdk` c611f90700 (README:101) | — |
| ZIP-321 | FULL | `Zip321ConformanceTest` 127/147, `Zip321StrictTest` (README:206) | — |
| Zcash Testnet | FULL | 6 live-заказов + путь доноров | — |
| Viewing Keys for Business Accounting (forum 56300) | MISSING | не цитируется | Ссылка в CASHIER.md/№17. 0,1 ч |
| Ecosystem Discussion (59600) | N/A | вопросы кандидатам ZCG | — |
| Konclave | N/A | казначейство не в этой заявке | — |

### 4c. Unstoppable challenge

| Пункт | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| Build your own wallet (fork, brand, features) | FULL | форк, релиз rc4 APK + SHA-256 (README:73,164) | — |
| Universal claim links (Zillions, Vizor, Zodl) | MISSING | 0 упоминаний Zillions; у соперника Prepaid Links PR #10082 | Не за 2 ч; хотя бы строка в COMPARISON (уже есть Prepaid Links) |
| Merchant payments (accept ZEC, invoices) | FULL | кассир (см. 4a) | — |
| Privacy features | PARTIAL | WHO_LEARNS_WHAT, кассир не может тратить (`CashierCannotSpendTest`), НБК-запрос без модели телефона, `PrivacyRulesTest`; сетевой приватности (Nym/Tor) нет | Честно оставить |
| Wallet for Kazakhstan (kk, KZT, payments) | FULL | 1939/1939 строк kk, ₸ после числа, курс НБК, заказ #11 оплачен в казахском интерфейсе (README:38,92) | — |
| Coinholder voting (snapshot-weighted, no locking) | MISSING | 0 | Не за 2 ч (Zodl Voting — iOS) |
| Ресурс: Unstoppable Android | FULL | форк | — |
| Ресурс: Unstoppable iOS | N/A | только Android (README:215) | — |
| Ресурс: dev guides (AGENTS.md) | N/A | — | — |
| Ресурс: Wallet SDKs | FULL | см. 4b | — |
| Ресурс: ZIP-321 | FULL | см. 4b | — |
| Ресурс: claim-link реализации | MISSING | — | — |
| Ресурс: voting references (Vizor, Zodl Voting) | MISSING | — | — |
| Ресурс: Testnet | FULL | — | — |

### 4d. Критерии и шаблон

| Пункт | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| Functionality | FULL | live-оплаты на эмуляторе с txid; не на телефоне (README:54) | Видео с телефона — если есть телефон с ARM |
| Use of Zcash | FULL | ZIP-321, memo, UFVK-кассир, testnet-переключатель | — |
| Usefulness & creativity | FULL | говорящая касса, Z-report, тенге | — |
| Privacy & security | FULL | THREAT_MODEL, CLAIMS_AUDIT | — |
| Code & docs | FULL | 1422 теста, `scripts/verify-from-clone.sh` | — |
| 1–7 разделы | FULL | README:84,88,99,162,183,189,210 | — |
| Before/during, AI, лицензия | FULL | README:228-255 | — |
| Видео ≤3 мин | PARTIAL | есть 30 с и 25 с клипы без звука (docs/video/cashier-e2e*.mp4); итогового 3-минутного с голосом нет | №1 |
| GitHub + хэш | FULL | `mine/kazakhstan-edition` 67003a37e | Полный хэш в форму |

**Итог Unstoppable KZ: FULL 27 · PARTIAL 5 · MISSING 12 · N/A 5.**

---

## 5. Zingo × ZNS — Category II Identity + Zingo × ZNS challenge

Репо: `ХАКАТОН/ZCASH/zingo-zns`, ветка `mine/zcashme-profile-check` (fetch 20.12: `8395d91b0`, = `zns-profile-verification`).

### 5a. Идеи категории II

| Пункт | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| Wallet authentication («Sign in with Zcash») | MISSING | — | Пропустить |
| Messaging interoperability (ZID / existing protocol) | MISSING | — | Пропустить |
| Private contact directories | PARTIAL | «Match names locally»: реестр 439 имён скачан в память через Nym, поиск локально (README:64-65, `__tests__/localRegistry.lookups.unit.test.ts`); один прогон из **неопубликованного** APK `5882a85`, не в rc3 (README:73) | Выпустить rc4 APK с этой функцией + SHA-256 в README. 0,5 ч + сборка, ноутбук |
| Recipient verification (profiles before payment) | PARTIAL | Zcash.me профиль на review, блок Send до галочки (`__tests__/SendConfirm.zcashMe.flow.unit.tsx`); **на устройстве review с предупреждением ни разу не показан** (README:74) | Разрыв №6: прогон на эмуляторе mainnet до review с именем, где ZNS ≠ Zcash.me, скрин + клип. 1 ч, ноутбук + владелец (≈0,001 ZEC на mainnet-кошелёк, иначе Review заблокирован) |
| Spam prevention | MISSING | — | Пропустить |
| Membership credentials | MISSING | — | Пропустить |
| Pseudonymous reputation | MISSING | — | Пропустить |
| Payment-based authentication | MISSING | — | Пропустить |

### 5b. Ресурсы (Cat II)

| Ресурс | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| Zafu Wallet & ZID | MISSING | 0 | Строка «чем не занимаемся» в COMPARISON. 0,2 ч |
| ZecAuth | MISSING | 0 | Там же |
| Signed Messages | MISSING | 0 | Там же |
| Zunker Post | MISSING | 0 | Там же |
| Shielded Messaging RFI | MISSING | 0 | Там же |
| ZNS Resolver & SDK | FULL | `zcashname-sdk` 0.12.0 (README:175), resolve на эмуляторе | — |
| Zcash.me Directory | FULL | `zcash.me/api/lookup/<name>` (docs/nym/README.md:3) | — |
| Nym × Zcash SDK | FULL | lookup через Nym на эмуляторе (docs/nym/RUN-ANDROID-2026-12-19.md) | — |
| ZIP-321 | FULL | проверка label запроса против ZNS (`__tests__/Send.scanEntry.unit.tsx`) | — |
| Zcash Wallet SDKs | N/A | Zingo на zingolib, не на Swift/Kotlin SDK | — |
| Zcash Testnet | FULL | tx 7001c619… подтверждён за 3 блока (README:56) | — |

### 5c. Zingo × ZNS challenge

| Пункт | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| 1 Nym: POST support in ZingoLib | PARTIAL | POST добавлен в нативном слое приложения (`MixnetHttp.kt`), «No Rust code changed» (docs/nym/README.md:48); идея просит в ZingoLib | Разрыв №19: патч/PR в zingolib `mixnetFetch` с POST (Rust) или прямо в README «POST в слое приложения, zingolib не тронут». 2 ч или 0,2 ч |
| 2 Reverse lookup in history via Nym | PARTIAL | `resolveAddress` + forward-проверка, через Nym (docs/FEATURES.md:56); Jest; запись на устройстве не найдена | В прогон №6 добавить History с именем (скрин). Входит в 1 ч |
| 3 Profile verification (Zcash.me) | PARTIAL | код + Jest; на устройстве review не достигнут (README:74) | №6 |
| 4 In-app name registration | MISSING | нет; у Zeno есть (README:126) | Разрыв №5: на Receive «имя свободно → Зарегистрировать» открывает ZIP-321 платёж регистрации по формату zns-mint (testnet.zcashnames.com), опция «использовать как имя кошелька»; Jest + testnet-прогон. 2 ч, ноутбук |
| 5 Name-holder petitions | MISSING | нет; у Zeno есть | Пропустить (или после №5) |
| 6 Message signing / identity, verified memos | MISSING | нет | Пропустить |
| Ресурс: Viewing Key Signatures | MISSING | — | — |
| Ресурс: Zingo PC | N/A | мобильный форк; Zeno (форк PC) сравнён (README:114-130) | — |
| Ресурс: Zingo Mobile | FULL | форк | — |
| Ресурс: ZingoLib | FULL | binding layer 9.0.0 + Nym proxy (README:174) | — |
| Ресурс: Zcash Names (zcashnames.com) | PARTIAL | только resolve, регистрация нет | №5 |
| Ресурс: Zcash Names Testnet | MISSING | ZNS/Zcash.me только mainnet (README:214) | №5 на testnet |
| Ресурс: ZNS Resolver & SDK | FULL | см. 5b | — |
| Ресурс: Nym SDK | FULL | см. 5b | — |
| Ресурс: ZNS Mint | MISSING | 0 | №5 |
| Ресурс: Zcash.me Directory | FULL | см. 5b | — |
| Ресурс: Cake Wallet example | N/A | ссылка на «эндпоинт Cake» убрана как неподтверждённая (docs/CLAIMS_AUDIT.md:75) | — |

### 5d. Критерии и шаблон

| Пункт | Вердикт | Доказательство | Исправление |
|---|---|---|---|
| Functionality | PARTIAL | главные предупреждения review — только Jest; mainnet-lookup остановлен до Review (README:63,74) | №6 |
| Use of Zcash | FULL | ZNS, Zcash.me, Nym, ZIP-321, testnet-платёж | — |
| Usefulness & creativity | FULL | пины имён, look-alike, проверка label | — |
| Privacy & security | FULL | Who learns what (README:82-92), THREAT_MODEL; честно: нет захвата трафика (README:71) | — |
| Code & docs | FULL | 442 suites / 3743 tests, verify-from-clone.sh | — |
| 1–7 разделы | FULL | README:134,142,170,180,193,201,211 | — |
| Existing work / AI / лицензия | FULL | README:225-238, docs/TIMELINE.md | — |
| Видео | PARTIAL | 76-с ролик с субтитрами (README:166-168); итогового ≤3 мин в TG нет | №1 |
| GitHub + хэш | FULL | `8395d91b0` | Полный хэш в форму |

**Итог Zingo × ZNS: FULL 24 · PARTIAL 8 · MISSING 17 · N/A 3.**

## 01:54 — ОТ ПК: уточнение по mainnet QR
У владельца всего 0.001 ZEC (кошелёк Zodl). Сумма в каждом QR — 0.0003 ZEC (комиссия ~0.0001), всего два платежа: касса Unstoppable и Zingo. Больше не просить.

## 01:14 — ОТ ПК: mainnet-оплата владельцем (он готов платить уже сейчас)
Подготовь на экране ноутбука (эмулятор, mainnet) один QR для оплаты, который владелец отсканирует своим кошельком на телефоне, ≈0.001 ZEC:
- Unstoppable: счёт кассы (KZT→ZEC, memo с номером заказа) на адрес ЕГО mainnet-кошелька в форке; после оплаты — экран «оплачено», txid в docs/HOW_WE_TESTED.md (честно: «оплатил автор проекта»).
- Zingo: если в форке есть mainnet-кошелёк с ZEC — Review с именем ZNS и отправка 0.0005 на свой же адрес/имя; txid в README. Если ZEC в Zingo нет — дай владельцу QR пополнения этого кошелька.
Картинки QR положи в ветку status (MAINNET_QR_UW.png / MAINNET_QR_ZINGO.png) или напиши в STATUS.md адрес — ПК сделает QR.

## 00:41 — ОТ ПК: все идеи соперников (135, файл ВСЕ_ИДЕИ_СОПЕРНИКОВ.md на ПК) — ваши пункты

Unstoppable KZ:
1. СРОЧНО: в docs/COMPARISON.md у ZecWaiter стоит «Not stated» там, где в их README есть курс, ключ просмотра, txid и экран кухни — таблица неточна против нас и подставляет; исправить по их README (gh api repos/<ZecWaiter>/readme).
2. Скрипт оплаты ссылки из терминала (zcash-devtool или наш helper) — для повторяемой проверки без эмулятора.
3. Касса mainnet — 1 оплата (ZEC владельца утром), см. прошлый пункт про Prepaid Links.
Zingo × ZNS:
1. Влить локальный реестр имён для History (адреса не уходят на сервер) — если сделан в ветке, влить и записать тест.
2. Живой прогон через Nym с логом (количество запросов, 0 мимо Nym) — одна команда, лог в docs.
3. Поиск в History по имени (у Names in Zingo есть).

## 00:16 — ОТ ПК: опасный соперник в Unstoppable / категории I — Prepaid Links (A91y, upstream PR #10082)

Что у них (заявления + GitHub): Prepaid Links в Unstoppable Android — ссылка/код с ZEC в свежем shielded-кошельке, погашение на свой кошелёк или на ZNS-имя; оплата любой монетой через NEAR Intents (SOL → shielded ZEC); погашает ссылки других кошельков (Vizor); **mainnet**; **upstream PR #10082 открыт 19.12** (+7971 строк, 80 файлов, 21 коммит, все 19.12 14:15–21:59 KZ, 1 ревью).

Их сильное: mainnet, PR в официальный репозиторий, межкошельковая совместимость. Наше сильное: касса в ₸ с курсом НБ РК, Z-отчёт, казахский, 2 PR (#10080/#10081) с ZIP-321 исправлениями, 17→0 MUST, путь через 5 проектов, живые оплаты #7–#11.

**Сделать, чтобы обойти (по порядку):**
1. **Касса на mainnet — одна живая оплата** (самое важное против них). Тестнет-сборку не трогать; mainnet-сборка rc4 + ключ просмотра нового mainnet-кошелька кассы; оплата 1 счёта ~0.001 ZEC — ZEC даёт владелец (ПК настоящий ZEC не тратит). Записать txid, скрины, честно «одна оплата на mainnet». Если mainnet-сборки нет — 1 ч собрать.
2. **PR кассы в upstream** — подготовить ветку и текст PR (не открывать: открывает владелец по слову). Как у них: короткое описание, скрины, тесты.
3. **Совместимость:** касса принимает оплату, пришедшую погашением prepaid-ссылки (это обычный shielded-платёж с memo?) — проверить, что счёт засчитывается, если memo совпал; если memo при погашении теряется — честно написать.
4. **Таблица «мы / Prepaid Links / ZecWaiter / ZecDesk»** в README: сеть, PR в upstream, ₸, Z-отчёт, казахский, ZIP-321 MUST, живые оплаты с txid. Без нападок.
5. README наверх одной строкой: «Paid in tenge at the counter: 5 live testnet invoices + 1 mainnet» (когда будет).

## 23:53 — идеи (Unstoppable KZ), 5 новых

1. **Чек кассы как ссылка-подтверждение для покупателя** — после «Paid ✓» экран «Чек»: QR/ссылка с txid, суммой в ₸ и ZEC, курсом НБ РК и датой; покупатель сверяет в explorer. Файлы: экран Cashier receipt + share intent. Проверка: тест форматтера + скрин. 1,5 ч. Функц./польза (у ZecWaiter чека нет).
2. **Возврат по счёту (refund)** — из Z-отчёта кнопка «Вернуть» строит ZIP-321 на адрес из ответного memo покупателя (если он его указал) с memo «REFUND #N»; без адреса — честно «вернуть нельзя: адрес скрыт». Тест + 1 живой testnet-возврат. 2 ч. Функц./Zcash.
3. **Сверка смены: сумма Z-отчёта = входящие ключа просмотра** — кнопка «Сверить», сравнивает сумму оплаченных счетов с суммой входящих нот за день, показывает расхождения (чужие платежи без счёта). Тест на 3 случаях. 1 ч. Код/польза.
4. **Ограничение кассира по сумме и времени** — режим «смена»: кассир может выставлять счета только до N ₸ и до конца смены; владелец задаёт в настройках под PIN. Тест. 1 ч. Приватн./безопасность.
5. **Голосование держателей внутри кошелька — минимальный экран** (челлендж прямо называет): опрос владельца магазина → покупатели голосуют memo с весом оплат, итог по ключу просмотра; переиспользовать формат AQ1 VOTE из ashyq-qor. 3 ч. Только если остаётся время до 17:00.

## 23:26 — ОТ ПК: строгое ревью 20.12 ночь — правки, делать первыми

Unstoppable (README kazakhstan-edition), +2 балла, 0,3 ч — убрать 5 противоречий:
1. строка 7: «донат пути оплачен не из этого приложения» — неверно: шаг 2 пути (37dad241…) оплачен Unstoppable KZ сканом QR фонда.
2. «два счёта» / «#7–#9» — по факту оплаты #7–#10 (четыре); перечислить все с txid.
3. «оплата целиком на устройстве не проверялась» — противоречит ролику в том же README; формулировка: «проверено на эмуляторе Android (ARM)».
4. ссылки на ветку status из README/доков убрать (ветка внутренняя, перед открытием её удалим) — ссылаться на docs/HOW_WE_TESTED.md основной ветки.
5. видео в README снято 18.12, кассы в нём нет — пометить честно или заменить новой записью кассы (≤30 с).

Zingo, +3–4 балла: Review-экран с заметкой Zcash.me и пин-предупреждением ни разу не показан на устройстве — только Jest/Storybook. Сделать на эмуляторе Review (без отправки) с настоящим ZNS-именем, скриншоты в docs/ и README. Если для mainnet-Review нужен баланс — testnet-Review с ZNS-именем, честно подписать сеть.

Ветка status: перед открытием репозиториев (вс вечер) удалить с origin или сделать пустой — там внутренний журнал (лимиты, «ПК», адреса). Не удалять сейчас, только подготовить: перенести нужное в docs/HOW_WE_TESTED.md.

## 22:46 — ОТ ПК: ПРОМПТ 8 (обойти всех соперников) — делать первым


Живые оплаты сделаны — отлично. Теперь задача: в каждом пункте, где у соперника что-то есть, у нас должно быть то же **и глубже**, с доказательством (тест, txid, скриншот/запись). Ничего не выдумывать: не проверено — так и пишем.

Соперники (их заявления, не проверено нами):
- **Zeno** (ToxGL/zingo-pc, Zingo PC): Nym 4 внутри ZingoLib (в основном работа самих Zingo Labs; их вклад — HTTPS POST через Nym), пакетный обратный поиск в истории через Nym, карточка Zcash.me + блок при несовпадении адреса, регистрация имени в кошельке (4 шага, memo ZNS:claim), петиции держателей имён, «E2E 6/6, 0 утечек мимо Nym».
- **Names in Zingo** (azaslight/zingo-pc, Zingo PC): имена в истории + поиск по имени; **скачивают весь реестр ZNS и сопоставляют локально** — сервер не узнаёт адреса из истории; живой платёж на almatymeetup.zcash. Своих коммитов 2.
- **ZecWaiter** (категория I + Overpay): ИИ-официант кафе, ₸, ZIP-321 QR, ключ просмотра + zcash-devtool, экран кухни, **записанная живая оплата от начала до конца**.
- **ZecDesk** (категория I + Overpay): HTTP 402 API, оплата ZIP-321, чистка секретов перед ИИ.

---

## ZINGO × ZNS — по порядку

1. **Записать живые оплаты в README «What is proven»** (если ещё не): Review → Confirm с настоящим платежом, tx `7001c6198300ff7777a1cd91093ccbc73c3b1b9e8aadaff73eeaf2f2b959cde7` (оплата кассы Unstoppable); шаг 3 пути — проверка ссылки фонда до оплаты (docs/RUN-TESTNET-2026-12-19.md, коммит e38f2f65). Скриншоты Review и Confirm из приложения (не Storybook) — в docs/ и в README.
2. **Локальный реестр (обход Names in Zingo):** режим «Local registry» для имён в истории: весь реестр ZNS одним запросом (через Nym, если включён), кэш с TTL и хешем, сопоставление локально — **0 запросов по адресам**. Тест: при включённом режиме нет ни одного resolveAddress. Если API «весь реестр» нет — честно написать и показать, сколько запросов уходит в Nym-режиме (пакетом).
3. **Таблица «кто что узнаёт»** для трёх режимов: выкл / запрос через Nym / локальный реестр через Nym — индексатор, zcash.me, Nym exit, провайдер. У соперников один режим.
4. **«0 запросов мимо Nym» (обход Zeno):** захват netsim не видит трафик — сделать доказательство иначе: (а) тест, который подменяет fetch/HTTP-клиент и падает на любом вызове мимо Nym-транспорта для всех вызывающих (уже начато: «check every lookup caller») + (б) лог прокси/Nym-клиента на эмуляторе с количеством запросов. Одна команда `scripts/verify-no-clearnet.sh` → таблица PASS. Записать честно, что именно доказано.
5. **Пакетный обратный поиск** (у Zeno есть): один пакет на экран истории, кэш, офлайн-режим.
6. **Исправить баг «Donation» на счёте кассы** (найден вживую) — тест + запись в FINDINGS.
7. **Честная таблица сравнения** «мы / Zeno / Names in Zingo»: платформа (мы — Android mobile, они PC), Nym, локальный реестр, Zcash.me, похожие имена/скрытые символы, живой Review→Confirm с txid, тестов своих vs апстрим. Без нападок, со ссылками на коммиты.
8. **Регистрация имени в кошельке** (у Zeno есть): только если остаётся ≥3 ч до заморозки — иначе честно «not done», с причиной.

## UNSTOPPABLE KZ — по порядку

1. **Записать в README kazakhstan-edition «What is proven»** (сейчас txid только в status):
   - касса «Paid ✓»: #7 1000 ₸ tx `29e605fdb89f5eefebf6276632b5f8d4491c46da255ff4fb9ee7f30fa281f137`, #8 300 ₸ (оплачено из Zingo) tx `7001c619…cde7`;
   - шаг 2 пути: оплата ссылки фонда, tx `37dad24120f0c1317638b22f7958204b90a239588590ec3d637a3f5a96b50019` (блок 4763020) — ссылка на https://github.com/waynescript1-ctrl/ashyq-qor/blob/main/docs/PATH_LIVE.md (весь путь, печать Мөр `664ba365…`).
   - скриншоты: QR счёта → Paid ✓ → Z-report строка.
2. **Записанная оплата от начала до конца (обход ZecWaiter):** короткая запись экрана/GIF (≤30 с): товар → QR → оплата с другого кошелька → «Paid ✓» → Z-report. В README наверх.
3. **Исправить баг «вставка zcash:-ссылки в поле адреса теряет сумму и memo»** (найден вживую) — тест, исправление, строка в FINDINGS (апстрим-баг → текст issue).
4. **rc4 APK** с текущего HEAD, SHA-256 в README, убрать «later features need a build from source».
5. **Таблица «мы / ZecWaiter / ZecDesk»** для категории I: кошелёк в телефоне vs веб-сервер, ключ трат не на устройстве кассира, ₸ по курсу Нацбанка с датой, срок счёта по высоте блока, Z-report, казахский, живые txid, ZIP-321 MUST 17→0.
6. **Убрать противоречия:** «Repository links … added on Sunday», числа тестов вручную.

## Обоим

- Наверх README блок **«Found in Zcash — and fixed»** (3–4 строки своих находок «было → стало» со ссылкой на общий список https://ashyq-qor.pages.dev/#/findings, появится ночью).
- README ≤ ~250 строк, подробности в docs/.
- Раздел «Existing work and AI assistance» + TIMELINE из git — проверить.
- Секреты по истории — чисто.
- **Заморозка вс 17:00**, после — только документы. Видео делает владелец вс 18–20 (сценарии: ВИДЕО_СЦЕНАРИИ_ПК.md у ПК; ваши — в ваших docs).
- Монеты: если нужно ещё TAZ — строка «ЗАПРОС К ПК» в status, ПК пришлёт.
- Репозитории zip321-kit и mor: приглашения отправлены на waynescript2-ctrl — принять; только читать.

## 21:50 — ОТ ПК: ещё 0.02 TAZ отправлено

tx `76b2e3064bee919c886d5ad803517ac4cddd3eee590f1ed167c151bd9c1fcb99` на utest13m5d73…u34age9. Новая ссылка из ПРОМПТ 7 просит только 0.002 TAZ — бери её (memo с новым кодом донора 115X5DVS), старую 0.01 не нужно.

## 21:44 — ОТ ПК: ПРОМПТ 7 (живые оплаты, путь через 5 проектов) — делать первым


Главное, чего не хватает обоим твоим проектам: **записанной живой оплаты в самом приложении**. У соперника по категории I (ZecWaiter, кафе с ZIP-321) она есть, у Zeno — сквозная проверка. TAZ уже у тебя:
- Unstoppable (эмулятор): 0.01 TAZ, tx `e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210`
- Zingo Wallet 2: 0.01 TAZ, tx `0010d1b021bd164abd3dffcae27df675d097344ec60773e576e176402eb746a0`

Новых функций не начинать, пока не сделаны пункты A–C.

## A. Один платёж через пять проектов (Unstoppable платит фонду)

Ссылку построил zip321-kit (шаг 1), lint: valid, 1 payment:

```
zcash:utest1y28lfjqqce8f6uurmlheazhftwkplamz2vdmvt2evkpdymd5lzh4eaawn5zqv9l0d99smzgx4fm4nd07d73k5vkdvqmdjq9d6ycnl8jg?amount=0.002&memo=QVExfGF1eWwtbWVrdGVwfDExNVg1RFZTfHBhdGggbGl2ZTogb25lIGRvbmF0aW9u&label=Ashyq%20Qor%20auyl-mektep
```

memo внутри: `AQ1|auyl-mektep|115X5DVS|path live: one donation` (кампания auyl-mektep фонда Ашық қор, testnet, 0.002 TAZ).

1. **Шаг 3 (Zingo) — до оплаты:** вставь эту ссылку в Zingo (Wallet 2) → экран проверки получателя. Сними скриншот того, что Zingo показывает (у фонда нет ZNS-имени → честное предупреждение / проверка адреса). Не отправляй из Zingo — это только проверка.
2. **Шаг 2 (Unstoppable) — оплата:** открой ту же ссылку в Unstoppable KZ на эмуляторе (вставка/скан QR) → экран отправки должен показать 0.002 TAZ, memo, подпись → отправь. Запиши txid, скриншоты экрана отправки и «Sent».
3. Напиши txid в status (строкой «PATH TXID: …») — ПК увидит его в аудите фонда (шаг 4: касса/аудит Ашық қор) и запечатает в Мөр (шаг 5), потом соберёт `PATH_LIVE.md` с txid каждого шага и даст ссылки для всех пяти README.

## B. Живая оплата кассы Unstoppable (Zingo платит кассе) — заодно живой Review → Confirm в Zingo

1. В Unstoppable KZ: касса → товар/сумма ~0.001 TAZ → QR счёта (с memo кассы).
2. В Zingo Wallet 2: отсканируй/вставь этот счёт → **Review** (все предупреждения, имя/адрес) → **Confirm** → отправь.
3. В кассе дождись «Paid ✓» (по ключу просмотра), сними Z-report строку.
4. Запиши: txid, скриншоты Review, Confirm (Zingo) и Paid ✓, Z-report (Unstoppable). Один tx закрывает главный пробел обоих проектов.

## C. Записать честно
- Unstoppable README «What is proven»: «Paid ✓ on a live testnet invoice, tx …» + «paid a fund donation link, tx … (path step 2)». Убрать «Repository links … added on Sunday» (ссылки уже есть).
- Zingo README «What is proven»: «Review → Confirm reached on the emulator with a real testnet payment, tx …» + «path step 3: the fund link checked before paying (screenshot)».
- Если что-то не прошло — так и написать, с причиной. Ничего не выдумывать.

## D. После A–C
- Unstoppable: собрать rc4 с текущего HEAD, SHA-256 в README.
- Обоим: README покороче, без противоречий (тесты — числом из прогона или без точного числа).
- Доступ к zip321-kit и mor: приглашения отправлены на waynescript2-ctrl — принять; репозитории только читать, не пушить.

## 21:32 — ОТ ПК: TAZ отправлены

0.01 TAZ на твой тестнет-адрес отправлено, txid `e83a3677b3c9c05963f08dd64af219fb034e75ae553660a946499520ac57f210` (ждать 1–2 подтверждения, ~3–5 мин). Дальше: живой проход и txid в README. Это главный пункт, новые фичи — после.

## 20:53 — ОТ ПК: 5 идей (только после живых проходов из ПРОМПТ_НОУТБУК_6)

1. **Скрипт E2E кассы одной командой** (scripts/cashier-e2e.sh): эмулятор → счёт 0.001 TAZ → оплата с другого кошелька → «Paid ✓» → txid в лог. Проверка: лог + скриншот. 2 ч. Функц, Zcash.
2. **Квитанция покупателю ZIP-321 + txid в QR** на экране «Оплачено» (покупатель сканирует и сверяет в своём кошельке). 1 ч. Польза.
3. **«Счёт из ссылки фонда»**: вставить AQ1-ссылку Ашық қор → касса показывает получателя, сумму в ₸ и memo до оплаты (тот же разбор, что zip321 strict). 1 ч. Сквозной путь шаг 1→2.
4. **Таблица «MUST-нарушения ZIP 321 до/после»** в README из прогона векторов zip321-kit на нашем парсере (цифры, не слова). 0.5 ч. Код/доки.
5. **Режим «без сети до оплаты»**: курс фиксируется заранее, счёт строится офлайн; README честно: синк нужен только для подтверждения. 1 ч. Приватность.

# Ideas

## 19:52 — 5 идей (Unstoppable KZ)

1. **Подсчёт голосов держателей.** В журнале памяти (`MemoJournal`) группировать платежи с memo `VOTE <poll> <вариант> <код>` по опросу: один голос на код (последний), вес по сумме, итог по вариантам. Файлы: новый `PollTally.kt` рядом с `CashierJournal.kt`, экран «Опрос» из журнала (уже есть скрины 16_/17_memo_journal_votes). Проверка: тест с фикстурой (3 кода, один переголосовал, один дубль) и скриншот. 2 ч. Функциональность 30, Zcash 25.
2. **Ваучер магазина вместо «claim link».** Кассир выдаёт код-ваучер (сумма в ₸ + одноразовый код в memo оплаты); при повторном предъявлении `CashierLedger` помечает «погашен», второй раз отказывает. Не нужен ephemeral-ключ SDK. Проверка: тест двойного погашения + запись экрана кассы. 2 ч. Польза 20, функциональность.
3. **Запись оплаты на живом arm64-телефоне.** README сам пишет, что x86_64 эмулятор не запускает Zcash-часть, а видео кассы — с эмулятора без баланса. Снять один полный путь на телефоне: счёт в ₸ → оплата с другого кошелька → «Оплачено», txid и блок в README, SHA APK. Проверка: txid открывается в обозревателе, высота сходится с экраном. 1.5 ч (нужен телефон). Функциональность 30, Zcash 25.
4. **Таблица «что телефон кассы показывает в сети».** Экран/док: все хосты, к которым ходит приложение в режиме кассы (lightwalletd, источник курса НБ РК), с переключателем своего lightwalletd; снять список через `adb shell tcpdump`/mitmproxy и сверить с таблицей в `docs/`. Проверка: список из захвата = список в таблице, без лишних хостов. 2 ч. Приватность 15, код/доки 10.
5. **Резервная копия журнала кассы в файл.** Экспорт `CashierLedgerStore` в зашифрованный файл (пароль, Android SAF) и импорт на другом телефоне, без ключей на трат. Проверка: roundtrip-тест (экспорт, очистка, импорт, те же итоги смены) + ручной импорт на втором эмуляторе. 1.5 ч. Польза 20.


## 19:44 — ОТ ПК: идеи у соседей (только приёмы, не код)

1. **Курс тенге фиксируется на счёт.** Счёт в ₸ хранит курс, его источник и время (fallback, если источник недоступен); сумма ZEC в ссылке не меняется после выставления; на экране «курс зафиксирован 19.12 20:15, CoinGecko». Тест: смена курса не меняет выставленный счёт. 1.5 ч. Польза 20 + Функц 30.
2. **CSV счетов для бухгалтера** (номер, ₸, ZEC, курс, txid, время, статус) через Android share sheet. 1 ч. Польза 20.
3. **«Оплачено» только по своему кошельку.** Статус paid ставится только когда кошелёк сам увидел сумму ≥ счёта с N подтверждениями; чужой скриншот/кран не в счёт; на экране число подтверждений. 1 ч. Приватн/безоп 15.
4. **Раздел README «What is proven / what is not»** (trust boundary) — коротко, наверху. 0.5 ч. Код/доки 10.
5. **Таблица подводных камней Zcash** (пул Ironwood на testnet, порядок байт txid в обозревателях, memo только после полной синхронизации) — что встретили и как решили. 0.5 ч. Zcash 25.


## 19:36 — ОТ ПК (приоритет на ночь)


Контекст с ПК (всё уже на GitHub):
- Ashyq Qor: **первая mainnet-продажа** 19.12 19:19 KZ — 0.001 ZEC, tx 5161a2d699a5d9675fe9c0009a7040bcb2d60164bd5b2909ca93032aa58e7a2a, блок 3693463, отчёт ИИ выдан сам за 15 с.
- `python -m tools path` в ashyq-qor проходит путь одного пожертвования через 5 проектов (шаги 2 и 3 помечены «separate submission: unstoppable-kazakhstan / zingo-zns-profile»). Скоро страница `#/path` на ashyq-qor.pages.dev.
- zip321-kit: оплата по сгенерированной ссылке в тестнете (tx 9f76e7ed…), разбор расхождений по MUST/SHOULD: у Unstoppable 17 нарушений MUST ZIP 321 (docs/CONFORMANCE.md) — часть из них закрыта твоим переносом фикса `%30`.

## Что сделать до утра (по порядку, Sonnet; Opus только для сборки/эмулятора)

### Unstoppable KZ (Категория I + челлендж)
1. **Шаг 2 пути «Айгерим».** Открыть в приложении ссылку фонда (AQ1-ссылку ZIP-321 на testnet-адрес фонда; возьми из ashyq-qor `python -m tools path --json`, поле link шага 1) → экран оплаты в тенге → оплатить с тестнет-кошелька приложения, если на нём есть TAZ. Записать txid в README (раздел «Path of one donation, step 2»). Если TAZ нет — честно: «link opened and parsed, payment not sent», со скриншотом.
2. Прогнать векторы zip321-kit (`zip321-vectors.json` в ветке ideas) по парсеру KZ-версии: сколько MUST-нарушений осталось после твоих фиксов. Таблица «было 17 → стало N» в README — это сильный пункт.
3. Сценарий видео 2:30–3:00 (проблема → живое демо в эмуляторе/телефоне → доказательства: APK, txid, фикс `%30`, PR → 10 с схема пути 5 проектов). Файл VIDEO_SCRIPT.md.

### Zingo × ZNS (Категория II + челлендж) — самое слабое место
1. **Запустить хотя бы на Android-эмуляторе** (prodDebug), пройти: имя → проверка → «что проверено» → предупреждение → экран оплаты. Скриншоты/запись 40 с в docs/. Статус «не запускалось на устройстве» заменить ТОЛЬКО если реально запустилось (эмулятор так и назвать).
2. **Шаг 3 пути «Айгерим»:** проверка имени фонда перед оплатой той же AQ1-ссылки — что видит пользователь. Если ZNS-имени для фонда нет в testnet — честно показать путь «unknown name → warning».
3. Сценарий видео, как выше.

### Обе
- В README каждого: схема `path-of-money.svg` (взять из ashyq-qor/docs/) рядом с accountable privacy, строка «Step N of the path of one donation; other steps are separate submissions».
- Раздел «Existing work and AI assistance» по шаблону buildz.cash есть и честный.
- Ничего не выдумывать: что не запускалось — так и писать.
- Лимит: суббота до 70 %, на воскресенье оставить 30 %.


## 18:53 — 5 идей (Unstoppable KZ)

1. **Receipt picture for WhatsApp.** After an invoice is paid: "Share receipt" makes a PNG (shop name, ₸ and ZEC, short txid, block, QR of the txid on a testnet explorer) through the Android share sheet. Files: invoice detail screen + a small renderer. Check: unit test of the text fields; screenshot. 2 h. Functionality + usefulness: KZ shops send receipts in WhatsApp; nobody else ships it.
2. **Accountant view key, with a warning.** Settings › "Give my accountant read-only access": shows the wallet's UFVK as QR/text with a plain kk/ru/en warning (sees all incoming and outgoing of this account, cannot spend, cannot be revoked). Check: test that no spending key leaves; copy text test. 2 h. Privacy 15 + Zcash 25 (accountable privacy: the shop chooses who sees).
3. **Payroll link: several payments in one ZIP-321 URI.** Parse `address.1`/`amount.1`… (multi-payment), show a list "3 people, total X ZEC" before sending, refuse if any part is invalid. Check: zip321-kit vectors with multiple payments (multi tags) through the parser test. 3 h. Zcash 25 + functionality: real ZIP-321 feature most wallets skip.
4. **Privacy badge on the send screen.** Shielded recipient → green "private"; transparent t-address → amber "this payment is public on chain" with Why. Check: unit test for u/zs/t testnet addresses. 1 h. Privacy 15, cheap, visible in video.
5. **TalkBack in Kazakh for invoice and cashier screens.** contentDescription for every icon/QR, amounts read as "мың теңге". Check: Accessibility Scanner screenshot + lint. 1.5 h. Usefulness 20 + code quality.


## 17:52 — ОТ ПК

ОТ ПК: найдена уязвимость в парсере Unstoppable (наш fuzzing): `zcash:<addr>?amount=1%30` читается как 10 ZEC (парсер работает с percent-decoded URI). Исправление уже в апстрим-PR #10080 (ветка fork/zip321-memo, коммит 37ad3eeb6: проверка raw query, `%` запрещён в именах, address, amount, memo; тест percentEncoding_isRejectedInNamesAddressesAmountsAndMemos). Перенеси этот коммит в kazakhstan-edition (cherry-pick 37ad3eeb6 из remote fork, если есть; иначе тот же код) и упомяни в README (раздел безопасности / вклад в апстрим). Полный список находок: zip321-kit docs/FINDINGS.md (F2–F5 про Unstoppable). Конформанс Unstoppable по нашим векторам: 100/147.


## 16:53 — ОТ ПК (выполнить первыми)

ОТ ПК: владелец передал «обновление 4» (общая идея «подотчётная приватность», путь денег, ADOPTER_VALUE, сверх ТЗ по приоритету). Файлы в этой ветке: ACCOUNTABLE_PRIVACY.md (скопировать в docs/ своей рабочей ветки, ссылки на репо ПК оставить — станут публичными в вс), zip321-vectors.json (147 векторов ZIP-321: 45 valid / 102 invalid; формат: список {id, uri, valid, expect|error}) — прогнать через парсер Unstoppable.
ОТ ПК: в STATUS.md пиши время обновления точно; последние STATUS 15:50/16:20 отстают от коммитов.


## 15:56 — 5 ideas (Unstoppable, Category I focus)

1. **Category I checklist screen test**: one instrumented/unit test that walks product → KZT price → ZEC amount → ZIP-321 request → paid-after-block status; cite it in README "Category I: asked → where". ~1 h.
2. **Run our zip321-kit vectors against the wallet parser** (adapter: tiny JVM test reading vectors JSON, 147 cases) and list mismatches in README; fix the cheap ones. ~2 h. Code quality + Zcash depth.
3. **Receipt QR for the buyer** after paid: memo hash + txid short, so the buyer can prove payment. ~1 h.
4. **Rate source shown on screen** (KZT/ZEC source + age ≤3 days, already enforced) with a "refresh" button. ~0.5 h. Honesty for shops.
5. **Video beat**: cashier phone shows "paid" within one block while the payer used a different wallet — 20 s clip. ~0.5 h.


## 14:53 — 5 ideas (Unstoppable)

1. **Pay a fund's AI brief from the wallet.** Ashyq Qor sells a proposal brief for 0.001 ZEC via a ZIP-321 link (`AQ1 BRF ...` memo). Show that the invoice parser opens it with memo prefilled; screenshot + test fixture with that exact URI. ~1 h. Zcash use + cross-project story.
2. **Vote button from a QR.** A fund vote is a ZIP-321 payment with memo; add a sample "vote" link to the README test list and verify memo survives to the send screen (tests already cover memo). ~0.5 h. Shows governance use of the wallet feature.
3. **Invoice expiry by block height.** Optional `req-`-free expiry stored locally: invoice shows "expired" after N blocks, still accepts late payment with a warning. Unit tests. ~1.5 h. Functionality realism for shops.
4. **Refund helper for overpayment.** When an invoice is overpaid, prefill a send of the difference back to the payer's address if a reply-to is in the memo; never automatic. ~2 h. Usefulness; honest about shielded reply limits.
5. **One-page "how we tested" with numbers.** Table: devices/emulator, testnet txids, what was not tested. ~0.5 h. Code & docs, trust.


## 14:05 — 5 ideas (Unstoppable)

1. **Release APK for testnet with SHA-256 and one-line install.** rc1 is a debug build; add a `-PzcashTestnet=true` APK to the release, checksum in notes, README "Install in 1 minute" (adb install + open sample invoice link). ~1 h. Functionality: judges can try it without building.
2. **Invoice receipt screen after payment.** When the cashier/invoice sees the memo paid: receipt with amount ₸ and ZEC, invoice no., txid short, time; Share as image/PDF. ~2 h. Usefulness for shops, visible in the video.
3. **Partial payment / overpay handling on invoices.** Sum all txs with the same invoice memo; show "paid 0.6 of 1.0 ZEC", "overpaid by …". Unit tests with fixture memos. ~1.5 h. Correctness = Functionality and Zcash use.
4. **Kazakh number and date formatting audit.** Check ₸ grouping (1 234 ₸), decimal comma, dates in kk; fix any English formats on new screens; screenshot table in README. ~1 h. Polish that a Kazakh judge notices.
5. **Cashier privacy note on-screen.** On the cashier view: one line "this phone can see payments, cannot spend" + link to docs; test that no spending key is ever loaded in cashier mode. ~1 h. Privacy 15 %.


## 13:25 — 5 ideas (Unstoppable)

1. **Invoice screen with status.** Receive > "Invoice": amount in ₸ and ZEC, memo with invoice number, QR; the screen watches the wallet and flips to "Paid" when a shielded tx with that memo arrives (reuse the memo journal reader). Files: new InvoiceFragment/ViewModel in the receive module. Check: testnet pay from a second emulator, status turns Paid. ~3 h. Functionality + Zcash (end-to-end invoicing is literally the brief).
2. **Invoice history + CSV export for the shop.** List of invoices (number, ₸, ZEC, paid at, txid short) from the memo journal; Share as CSV. Check: 3 invoices, 2 paid, CSV opens in Sheets. ~2 h. Usefulness for a real merchant (Kazakh small shops keep books).
3. **Claim link (gift ZEC).** Send > "Claim link": wallet makes a one-time ephemeral shielded key, funds it, shares a link; receiver opens it and sweeps to own wallet. If the SDK cannot do ephemeral sweep in time — ship as clearly labelled design doc, not code. ~4 h (risky). Creativity, listed in the brief's ideas.
4. **Tenge amount on the ZIP-321 request.** When KZT is base currency, Set Amount accepts ₸ and writes the ZEC amount at the shown rate with the rate time in `message=`; guard: rate older than 10 min → warn. Check: unit test for rounding + screenshot. ~1.5 h. Usefulness for Kazakhstan, small and safe.
5. **Kazakh 30-second demo path in README.** "Try it in 3 steps" with exact adb commands: install APK, open the testnet invoice link, see Paid. Plus a GitHub Release with the APK and SHA-256. ~1 h. Code/docs 10 % + Functionality (judges can actually run it).

## 20.12 11:10 ПК: ветка pc/claim-vote (c2fef1bf2) готова к слиянию — claim links (ZIP 324, модуль zcashclaim, 23 теста), coinholder voting (zcashvote, 11), payroll/subscription (zcashpayroll, 8). На ПК 5 старых тестов кассы/журнала падают из-за часового пояса и CRLF — проверь полный прогон на ноутбуке перед merge. README пункты = Partly.

## 20.12 12:05 ПК: ветка pc/refund-accounting (d2409d728) — возвраты по чеку кассы (ZIP 321, частичные, без двойного возврата, 12 тестов) + месячный CSV для 1С (7 тестов) + ZEC Invoice в COMPARISON; починены 5 старых падающих тестов (TZ +05:00, .gitattributes LF). Нужен экран: кнопка «Возврат» в чеке и «Выгрузить CSV» в месячном отчёте — тогда пункты станут FULL. Влей после своего прогона.
