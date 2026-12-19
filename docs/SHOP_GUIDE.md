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
- **«Оплачено после срока»**: деньги пришли, но после истечения счёта. Сумма считается по курсу на момент
  выставления; отдавать ли товар, решаете вы.
- **Ссылку прислал посторонний**: вставьте её в «Проверить ссылку на оплату». Если она платит на другой адрес
  или у неё другая сумма или мемо, будет красное предупреждение: не используйте её. Платежи, не совпавшие
  ни с одним заказом, видны в «Платежи без заказа» с причиной.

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
