# Shop guide: taking Zcash in tenge

One page for a shop owner, in Kazakh, Russian and English. The three parts say the same thing.
Button names are the app's own words from its translation files. The English part names the
tests that check each rule; details are in [CASHIER.md](CASHIER.md).

**Testnet build.** The APK of this fork pays and receives testnet coins (TAZ), which have no
value. It was checked on an Android emulator, not on a phone. Using it with real money (mainnet)
is the owner's own decision and was not tested.

## Қазақша

**Не керек**
- Android телефон және осы қолданбаның APK файлы ([README](../README.md#check-it-in-5-minutes-no-phone-needed)).
- Дүкен әмиянының қарау кілті (UFVK). Кассадағы телефонға құпия сөздерді (seed) ешқашан енгізбеңіз:
  касса тек кілтпен жұмыс істейді, ақшаны жібере алмайды.
- Кассаға тек төлем қабылдауға арналған бөлек шотты беріңіз. Қарау кілті сол шоттың барлық
  кіріс-шығысын көрсетеді, сондықтан оны құпия ұстаңыз.

**Баптау**
1. «Әмияндарды басқару» > «Бақыланатын әмиян», UFVK-ны қойыңыз.
2. «Баланс» > ZEC > «Касса».
3. «Дүкен атауы»: латын әріптері, сандар, сызықша (мысалы `dukeni-almaty`). Ол әр шоттың мемосына түседі.
4. Қаласаңыз «Ең аз шот (міндетті емес)».
5. «Төлемдерді дауыстап хабарлау» әдепкі бойынша қосулы; «Үнсіз белгі» (діріл мен жасыл жарқыл) әдепкі бойынша өшірулі.
6. Жоғарыдағы «Ауысым алдындағы тексеру» жолдарын қараңыз: сағат, ₸ бағамы, ZEC бағасы, дауыс, синхрондау.

**Сату**
1. «Теңгедегі сома» жазыңыз (не «Тауарлар» тізімінен тауарды таңдаңыз).
2. «№… тапсырысқа шот шығару», содан кейін «Сатып алушыға көрсету».
3. Сатып алушы QR-ды өз әмиянымен сканерлейді.
4. Тауарды тек «Төленді ✓» шыққанда беріңіз. Ол ақша осы әмиянға түсіп, блокқа жазылғанда ғана шығады;
   оған дейін «Растауды күтуде». Аударымның скриншотын қабылдамаңыз.
5. Шот 12 блоктан кейін (шамамен 15 минут) «Мерзімі өтті» болады.

**Күн соңында**
- «Z-есеп (CSV)»: күннің тапсырыстары, ZEC пен теңге, txid және файлдың SHA-256 хэші.
- «Ауысым есебінің QR-коды»: бухгалтерге арналған сандар мен хэш, мекенжайсыз, мемосыз, txid-сыз.

**Не істеу керек, егер**
- **«Кем төленді»**: экранда «X жетпейді (≈ Y). Тауарды әзірге бермеңіз.» шығады. «Қалған сомаға QR» көрсетіңіз;
  екі төлем бірге толық сомаға жетсе, тапсырыс төленеді. Тестнетте №12 тапсырыста осылай көрінді.
- **«Артық төленді»**: тапсырыс төленген. Артық сома көрсетіледі («Соманы көшіру»). Бұл телефон ақша жібере
  алмайды: артығын дүкеннің негізгі әмиянынан сатып алушы берген мекенжайға қайтарыңыз.
- **«Мерзімнен кейін төленді»**: ақша түсті, бірақ шоттың мерзімі өткен соң. Сома шот шыққан кездегі бағаммен
  есептеледі; тауарды беру-бермеуді өзіңіз шешесіз.
- **Бөтен адам сілтеме жіберді**: «Төлем сілтемесін тексеру» ішіне қойыңыз. Сілтеме басқа мекенжайға төлесе,
  сомасы не мемосы өзгерсе, қызыл ескерту шығады: оны қолданбаңыз. Тапсырысқа сәйкес келмейтін төлемдер
  «Тапсырыссыз төлемдер» тізімінде себебімен тұрады.

**Күнді бухгалтермен жабу**
1. «Жиынды жасыру» өшірулі болсын: жиын жасырулы тұрғанда «Ауысым есебінің QR-коды» көрсетілмейді.
2. «Z-есеп (CSV)» басып, файлды мәтінімен бірге жіберіңіз. Мәтіннің бірінші жолы:
   `<sha256>  z-report-<дүкен>-<күн>.csv`, екіншісі: `records: N (orders: N, unmatched: N)`, ал ₸
   бағамы бір тәуліктен ескі болса, үшінші жол: `rate_from: кк.АА`.
3. Бухгалтер мәтінді CSV жанына файл етіп сақтап, `shasum -a 256 -c <сол файл>` (немесе
   `sha256sum -c`) іске қосады: CSV үшін `OK` шығады; `records` пен `rate_from` жолдары дұрыс
   пішімделмеген деп көрсетіледі, бірақ шығу коды бәрібір 0. `records` санынан файлдың толық жеткені
   көрінеді.
4. «Ауысым есебінің QR-коды» астында «QR көрсету» басыңыз, бухгалтер оны сканерлейді. Жолдары: `orders`,
   `paid`, `paid_by` (тек тапсырыс бөліп немесе басқалармен бірге төленсе: `one`, `parts`, `together`),
   `first_order` және `last_order`, `total_kzt`, `total_zec`, `csv_sha256`, ал бағам ескі болса
   `rate_from`. `csv_sha256` QR құрылған сәттегі Z-есептің хэші: файлдың хэшімен сәйкес келмесе,
   арасында күн өзгерген (мысалы, төлем блокқа енген); екеуін де қайта экспорттаңыз.
5. CSV ішінде алдымен әр тапсырысқа бір жол, содан кейін тапсырыссыз әр төлемге бір жол:
   - `status`: `waiting`, `expired`, `paid`, `underpaid`, `overpaid`; тапсырыссыз төлемде себебі:
     `unknown_order`, `wrong_shop`, `no_order_memo` немесе `shop_not_set`.
   - `amount_kzt`, `rate_kzt_per_zec`, `expected_zec`: шот және ол шыққан кездегі бағам; `tip_kzt`:
     `amount_kzt` ішіндегі шайпұл.
   - `paid_zec`: тапсырыстың барлық төлемі, блокқа енсе де, енбесе де; `paid_kzt_at_issue_rate`: сол
     ZEC шот шыққан кездегі бағаммен.
   - `mined_zec`: `paid_zec` ішінен блокқа енген бөлігі. Тапсырыс жолдарының `mined_zec` қосындысы
     QR-есептегі `total_zec`-ке тең. Есепке `mined_zec` бойынша алыңыз; `paid_zec`-пен айырмасы әлі
     блокқа енбеген ақша.
   - `confirmed`, `txids`, `product`: толық кесте [CASHIER.md](CASHIER.md#z-report) ішінде (ағылшынша).
6. «Басқа тапсырыстармен бірге төленді: N. Бөлінуін қолмен тексеріңіз.» Бір транзакция бірнеше
   тапсырысты атаған, ал қолданба оның олардың арасында қалай бөлінетінін білмейді. Оның txid-ін
   `txids` бағанынан тауып, сатып алушыдан төлем қай тапсырыстар үшін болғанын сұраңыз да, соманы
   қолмен бөліңіз. Мұндай тапсырыстар `paid_by` жолындағы `together` санына кіреді.
7. «Тапсырыссыз төлемдер»: ақша келген, бірақ ешбір тапсырысты төлемейді, мысалы дүкен сілтемесі
   арқылы (`no_order_memo`). Олардың жолдары CSV соңында себебімен, `paid_zec` және txid-імен, теңгесіз
   тұрады және `total_kzt` пен `total_zec`-ке кірмейді. Бухгалтер әрқайсысын өзі шешеді: шотсыз
   сатылым ретінде қолмен тіркеу немесе дүкеннің негізгі әмиянынан қайтару (бұл телефон ақша жібере
   алмайды).
8. Ай соңы: «Мемо журналы» > «Айлық есеп», айды таңдап, «Айлық есепті экспорттау» басыңыз және
   дәл солай `shasum -a 256 -c` арқылы тексеріңіз. Дүкен әмиянында тағы екі баған бар: `amount_kzt`,
   кіріс транзакцияның ZEC сомасы оның мемосы атаған жалғыз шоттың бағамымен, және `kzt_per_zec`, сол
   бағам. Кітаптағы шотты атамаған немесе бірнеше шотты атаған транзакцияда және әр шығыс транзакцияда
   `no rate` тұрады; соңғы `total_in_with_rate` жазбасы тек бағамы бар жолдарды қосады. Тапсырыстар 35
   күн сақталады, сондықтан ескірек айда жолдардың көбі `no rate`: сол айдың Z-есептерін алыңыз.

## Русский

**Что нужно**
- Телефон на Android и APK этого приложения ([README](../README.md#check-it-in-5-minutes-no-phone-needed)).
- Ключ просмотра (UFVK) кошелька магазина. Никогда не вводите секретную фразу (seed) на телефоне кассы:
  касса работает только с ключом просмотра и не может отправлять деньги.
- Дайте кассе отдельный счёт только для приёма оплат. Ключ просмотра показывает все входящие и исходящие
  платежи этого счёта, поэтому храните его как конфиденциальный.

**Настройка**
1. «Кошельки» > «Смотреть кошелек», вставьте UFVK.
2. «Баланс» > ZEC > «Касса».
3. «Название магазина»: латиница, цифры, дефис (например `dukeni-almaty`). Оно попадает в мемо каждого счёта.
4. По желанию «Минимальный счёт (необязательно)».
5. «Озвучивать платежи» включено по умолчанию; «Тихий сигнал» (вибрация и зелёная вспышка) выключен по умолчанию.
6. Посмотрите строки «Проверка перед сменой» вверху: часы, курс ₸, цена ZEC, голос, синхронизация.

**Продажа**
1. Введите «Сумма в тенге» (или выберите товар в списке «Товары»).
2. «Выставить счёт №…», затем «Показать покупателю».
3. Покупатель сканирует QR своим кошельком.
4. Отдавайте товар только при «Оплачен ✓». Он появляется, только когда деньги пришли на этот кошелёк и
   записаны в блок; до этого «Ожидает подтверждения». Не принимайте скриншот перевода.
5. Через 12 блоков (около 15 минут) счёт становится «Истёк».

**Конец дня**
- «Z-отчёт (CSV)»: заказы за день, ZEC и тенге, txid и SHA-256 файла.
- «QR-отчёт за смену»: цифры и хэш для бухгалтера, без адресов, мемо и txid.

**Что делать, если**
- **«Недоплата»**: на экране «Не хватает X (≈ Y). Пока не отдавайте товар.» Покажите «QR на остаток»; если два
  платежа вместе дают полную сумму, заказ оплачен. Так было в testnet с заказом №12.
- **«Переплата»**: заказ оплачен. Показана лишняя сумма («Скопировать сумму»). Этот телефон не может
  отправлять: верните лишнее из основного кошелька магазина на адрес, который даст покупатель.
- **«Оплачен после срока»**: деньги пришли, но после истечения счёта. Сумма считается по курсу на момент
  выставления; отдавать ли товар, решаете вы.
- **Ссылку прислал посторонний**: вставьте её в «Проверить ссылку на оплату». Если она платит на другой адрес
  или у неё другая сумма или мемо, будет красное предупреждение: не используйте её. Платежи, не совпавшие
  ни с одним заказом, видны в «Платежи без заказа» с причиной.

**Закрытие дня с бухгалтером**
1. Выключите «Скрыть итоги»: пока итоги скрыты, «QR-отчёт за смену» не показывается.
2. Нажмите «Z-отчёт (CSV)» и отправьте файл вместе с текстом. Первая строка текста:
   `<sha256>  z-report-<магазин>-<дата>.csv`, вторая: `records: N (orders: N, unmatched: N)`, а если
   курсу ₸ больше суток, третья: `rate_from: дд.ММ`.
3. Бухгалтер сохраняет текст в файл рядом с CSV и запускает `shasum -a 256 -c <этот файл>`
   (или `sha256sum -c`): для CSV будет `OK`; строки `records` и `rate_from` будут названы неверно
   оформленными, но код выхода всё равно 0. По `records` видно, дошёл ли файл целиком.
4. В «QR-отчёт за смену» нажмите «Показать QR», бухгалтер его сканирует. Строки: `orders`, `paid`,
   `paid_by` (только если заказ оплачен частями или вместе с другими: `one`, `parts`, `together`),
   `first_order` и `last_order`, `total_kzt`, `total_zec`, `csv_sha256`, а при старом курсе
   `rate_from`. `csv_sha256` это хэш Z-отчёта на момент построения QR: если он не совпадает с хэшем
   файла, между ними день изменился (например, платёж попал в блок); выгрузите оба заново.
5. В CSV сначала по строке на заказ, затем по строке на платёж без заказа:
   - `status`: `waiting`, `expired`, `paid`, `underpaid`, `overpaid`; у платежа без заказа причина:
     `unknown_order`, `wrong_shop`, `no_order_memo` или `shop_not_set`.
   - `amount_kzt`, `rate_kzt_per_zec`, `expected_zec`: счёт и курс на момент выставления; `tip_kzt`:
     чаевые внутри `amount_kzt`.
   - `paid_zec`: все платежи заказа, в блоке или нет; `paid_kzt_at_issue_rate`: эти ZEC по курсу
     выставления.
   - `mined_zec`: часть `paid_zec`, уже записанная в блок. Сумма `mined_zec` по заказам равна
     `total_zec` в QR-отчёте. Проводите по `mined_zec`; разница с `paid_zec` это деньги, ещё не
     попавшие в блок.
   - `confirmed`, `txids`, `product`: полная таблица в [CASHIER.md](CASHIER.md#z-report) (на английском).
6. «Оплачено вместе с другими заказами: N. Проверьте разбивку вручную.» Одна транзакция назвала
   несколько заказов, и приложение не знает, как она между ними делится. Найдите её txid в столбце
   `txids`, уточните у покупателя, за какие заказы был платёж, и разнесите сумму вручную. Такие заказы
   считаются в `together` строки `paid_by`.
7. «Платежи без заказа»: деньги пришли, но не оплачивают ни один заказ, например через ссылку магазина
   (`no_order_memo`). Их строки в конце CSV с причиной, `paid_zec` и txid, без тенге; в `total_kzt` и
   `total_zec` они не входят. Бухгалтер решает по каждой: продажа без счёта, проведённая вручную, или
   возврат из основного кошелька магазина (этот телефон отправлять не может).
8. Конец месяца: «Журнал мемо» > «Отчёт за месяц», выберите месяц, «Экспортировать отчёт за месяц» и
   проверьте так же, `shasum -a 256 -c`. У кошелька магазина два дополнительных столбца: `amount_kzt`,
   ZEC входящей транзакции по курсу выставления единственного счёта, который называет её мемо, и
   `kzt_per_zec`, этот курс. У транзакции, которая не называет счёт из книги или называет несколько, и у
   каждой исходящей стоит `no rate`; последняя запись `total_in_with_rate` складывает только строки с
   курсом. Заказы хранятся 35 дней, поэтому в более старом месяце почти везде `no rate`: берите
   Z-отчёты тех дней.

## English

**What you need**
- An Android phone and this app's APK ([README](../README.md#check-it-in-5-minutes-no-phone-needed)).
- The viewing key (UFVK) of the shop's wallet. Never enter the recovery phrase (seed) on the cashier
  phone: the cashier exists only in a viewing-key wallet and cannot send
  (`CashierCannotSpendTest.onlyAViewingKeyWalletHasTheCashier`).
- Give the cashier an account used only to receive shop payments. The viewing key shows every
  incoming and outgoing payment of that account, so keep it confidential.

**Setup**
1. *Manage Wallets* > *Watch Wallet*, paste the UFVK.
2. *Balance* > ZEC > *Cashier*.
3. *Shop name*: Latin letters, digits and dashes (e.g. `dukeni-almaty`). It goes into every invoice memo.
4. Optionally *Minimum invoice (optional)*; no invoice below it is issued
   (`CashierShareTest.noInvoiceBelowTheShopsMinimumIsIssued`).
5. *Announce payments aloud* is on by default; *Quiet signal* (vibration and a green flash) is off by
   default and works without the voice (`CashierAlertsTest.theQuietSignalIsOffUntilTurnedOnAndApartFromTheVoice`).
6. Read the *Shift check* lines at the top: clock, ₸ rate, ZEC price, voice, synced (`CashierShiftCheckTest`).
   They inform and block nothing by themselves.

**A sale**
1. Type the *Amount in tenge* (or tap a product under *Products*).
2. *Issue order #…*, then *Show to customer*.
3. The customer scans the QR with their own wallet.
4. Hand over the goods only on *Paid ✓*. It appears only when the money reached this wallet and is
   mined (`CashierPaidOnlyByNotesTest.withoutAReceivedNoteForItTheOrderIsNeverPaid`); before that the
   order shows *Waiting for confirmation* (`CashierMatchTest.anUnminedPaymentIsPaidButNotConfirmed`).
   Do not accept a screenshot of a transfer.
5. After 12 blocks (about 15 minutes) the invoice turns *Expired*, counted in blocks, not by the phone
   clock (`CashierBlockExpiryTest.movingThePhoneClockForwardDoesNotExpireAnOrder`).

**End of day**
- *Z-report (CSV)*: the day's orders, ZEC and tenge, txids, and the file's SHA-256
  (`CashierZReportTest.theSameDayGivesTheSameBytesAndHash`).
- *Shift report QR*: figures and that hash for the accountant, with no address, memo, code or txid
  (`CashierShareTest.theShiftQrHasTheDaysFiguresAndTheReportsHashButNoAddressMemoCodeOrTxid`).

**What to do if**
- **Underpaid**: the screen says *Short by X (≈ Y). Do not hand over the goods yet.* Show *QR for the
  remainder*; two payments that add up to the invoice make it paid
  (`CashierRemainderTest.twoPartialPaymentsAddUpToPaid`,
  `CashierRemainderTest.theRemainderLinkAsksExactlyTheMissingAmountWithTheOrdersMemo`).
  Seen live in order #12 on testnet ([HOW_WE_TESTED](HOW_WE_TESTED.md#live-testnet-payments-emulator-19-dec-2026)).
- **Overpaid**: the order is paid. The extra amount is shown, with *Copy amount*
  (`CashierRefundTest.theExtraIsWhatCameInAboveTheInvoice`). This phone cannot send: refund the extra
  from the shop's spending wallet to an address the buyer gives.
- **Paid after expiry**: the money arrived, but after the invoice expired. It still pays the order at
  the rate of issue and is marked late
  (`CashierBlockExpiryTest.aPaymentMinedAfterTheExpiryHeightStillPaysButIsLateWhateverItsTimestamp`);
  whether to hand over the goods is your call.
- **A stranger sends a link**: paste it into *Check a payment link*. A link to another address, or with
  another amount or memo, gets a red warning: do not use it
  (`CashierLinkCheckTest.aLinkToAnotherAddressIsRefusedEvenWithTheOrdersAmountAndMemo`,
  `CashierLinkCheckTest.aLinkWithTheOrdersMemoButAnotherAmountIsChanged`). Payments that match no
  order are listed under *Payments without an order* with the reason
  (`CashierMatchTest.aCodeOfThisWalletUnderAnotherShopIsTheWrongShop`).

**Closing the day with your accountant**
1. Turn *Hide totals* off: the *Shift report QR* is not offered while the totals are hidden.
2. Tap *Z-report (CSV)* and send the file with its share text. The first line of the text is
   `<sha256>  z-report-<shop>-<date>.csv`, the second `records: N (orders: N, unmatched: N)`, and while
   the ₸ rate is more than a day old a third, `rate_from: dd.MM`
   (`CashierZReportShareTextTest.theShareTextIsTheChecksumLineThenTheRecordCount`,
   `CashierRateAgeTest.theShiftQrAndTheShareTextNameTheDayOfAnOldRateOnALastLine`).
3. The accountant saves the text as a file next to the CSV and runs `shasum -a 256 -c <that file>`
   (or `sha256sum -c`): the CSV is `OK`; the `records` and `rate_from` lines are reported as
   improperly formatted and the exit status is still 0 (run by hand with macOS `shasum` and
   `sha256sum`). The `records` count shows whether the whole file arrived.
4. Under *Shift report QR*, *Show QR*; the accountant scans it. Lines: `orders`, `paid`, `paid_by`
   (only when an order came in parts or together with others: `one`, `parts`, `together`),
   `first_order` and `last_order`, `total_kzt`, `total_zec`, `csv_sha256`, and with an old rate
   `rate_from` (`CashierShareTest.theShiftQrHasTheDaysFiguresAndTheReportsHashButNoAddressMemoCodeOrTxid`,
   `CashierMixLineTest.theShiftQrCarriesTheLineRightAfterThePaidCount`). `csv_sha256` is the hash of
   the Z-report as it is when the QR is built: if it differs from the file's, the day changed in
   between (for example a payment was mined); export both again.
5. The CSV has one row per order, then one per payment without an order
   (`CashierZReportTest.theReportListsOrdersThenUnmatchedPayments`):
   - `status`: `waiting`, `expired`, `paid`, `underpaid`, `overpaid`; for a payment without an order
     the reason, `unknown_order`, `wrong_shop`, `no_order_memo` or `shop_not_set`.
   - `amount_kzt`, `rate_kzt_per_zec`, `expected_zec`: the invoice and its rate of issue; `tip_kzt`:
     the tip inside `amount_kzt`.
   - `paid_zec`: every payment of the order, mined or not; `paid_kzt_at_issue_rate`: that ZEC at the
     rate of issue.
   - `mined_zec`: the mined part of `paid_zec`. The order rows' `mined_zec` add up to the shift QR's
     `total_zec` (`CashierZReportMinedTest.minedZecHoldsTheMinedPaymentsAndAddsUpToTheDaysTotal`).
     Book from `mined_zec`; the difference from `paid_zec` is money not mined yet.
   - `confirmed`, `txids`, `product`: see the full table in [CASHIER.md](CASHIER.md#z-report).
6. *Paid together with other orders: N. Check the split by hand.* One transaction named several
   orders and the app does not know how it splits among them. Find its txid in the `txids` column,
   ask the customer which orders it was for, and split it in the books by hand. These orders are the
   `together` count of `paid_by`
   (`CashierMixLineTest.theQrLineCountsAllThreeAndIsLeftOutWhenEveryOrderCameInOnePayment`).
7. *Payments without an order*: money that came in but pays no order, for example through the shop
   link (`no_order_memo`). Their rows are at the end of the CSV with the reason, `paid_zec` and the
   txid, without tenge, and they are not in `total_kzt` or `total_zec`
   (`CashierReconcileTest.aPaymentWithoutAnOrderIsCountedApartByItsAmount`). The accountant decides
   each one: a sale without an invoice, booked by hand, or a refund from the shop's spending wallet
   (this phone cannot send).
8. End of month: *Memo journal* > *Monthly report*, pick the month, *Export the monthly report*, and
   check it the same way with `shasum -a 256 -c` (`MonthExportHashTest`). A shop wallet gets two more
   columns: `amount_kzt`, the incoming transaction's ZEC at the rate of issue of the one invoice its
   memo names, and `kzt_per_zec`, that rate. A transaction naming no invoice of the book, or several,
   and every outgoing one says `no rate`; a last record, `total_in_with_rate`, adds up only the rows
   with a rate (`MemoJournalMonthKztTest`). Orders are kept for 35 days, so in an older month most rows
   say `no rate`: use that month's Z-reports.
