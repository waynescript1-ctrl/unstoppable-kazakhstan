"""Writes en/ru/kk subtitles timed to the narration lines (split by sentence, proportional to length)."""
COLD = 3.5
LINES = [(0.6, 4.60), (6.0, 11.65), (18.4, 3.87), (22.5, 7.47), (30.3, 10.68), (41.3, 4.95), (56.2, 7.89), (71.2, 7.3), (82.9, 5.64)]
T = {
'en': [
 ["A Zcash wallet for a shop in Pavlodar,", "and for a public fund."],
 ["First, tenge. KZT is now a base currency.", "If the rate server has no tenge, the wallet falls back to the National Bank of Kazakhstan rate,", "for display only."],
 ["Before, the Receive screen gave you an address and an amount."],
 ["Now the shop adds a memo with the order number, and a label.", "The counter keeps the memo under 512 bytes."],
 ["It all goes into one ZIP-321 link and one QR code.", "The payment stays shielded, and the memo arrives with it,", "so the shop knows which order was paid."],
 ["The whole wallet also speaks Kazakh.", "578 strings."],
 ["And the lazy auditor: anyone with the fund's viewing key", "can see every gift and its memo, without asking anyone."],
 ["907 tests pass, detekt is clean,", "and ten branches are ready for upstream pull requests."],
 ["Abai wrote: the foremost of humanity", "is love, justice, feeling."],
],
'ru': [
 ["Кошелёк Zcash для магазина в Павлодаре", "и для общественного фонда."],
 ["Сначала тенге. KZT теперь базовая валюта.", "Если на сервере курсов нет тенге, кошелёк берёт курс Национального банка Казахстана,", "только для отображения."],
 ["Раньше экран «Получить» давал адрес и сумму."],
 ["Теперь магазин добавляет memo с номером заказа и подпись.", "Счётчик держит memo в пределах 512 байт."],
 ["Всё это — одна ссылка ZIP-321 и один QR-код.", "Платёж остаётся скрытым, а memo приходит вместе с ним,", "и магазин знает, какой заказ оплачен."],
 ["Весь кошелёк теперь говорит по-казахски.", "578 строк."],
 ["И ленивый аудитор: любой, у кого есть ключ просмотра фонда,", "видит каждое пожертвование и его memo, ни у кого не спрашивая."],
 ["907 тестов проходят, detekt чистый,", "десять веток готовы к pull request в основной проект."],
 ["Абай писал: «Адамшылықтың алды —", "махаббат, ғадаләт, сезім»."],
],
'kk': [
 ["Павлодардағы дүкенге арналған Zcash әмияны", "және қоғамдық қорға."],
 ["Алдымен теңге. KZT енді негізгі валюта.", "Бағам серверінде теңге болмаса, әмиян Қазақстан Ұлттық Банкінің бағамын алады,", "тек көрсету үшін."],
 ["Бұрын «Қабылдау» экраны мекенжай мен соманы ғана беретін."],
 ["Енді дүкен тапсырыс нөмірі бар memo мен белгі қосады.", "Есептегіш memo-ны 512 байттан асырмайды."],
 ["Бәрі бір ZIP-321 сілтемесі мен бір QR-кодқа сыяды.", "Төлем жасырын қалады, memo онымен бірге келеді,", "сондықтан дүкен қай тапсырыс төленгенін біледі."],
 ["Бүкіл әмиян қазақша да сөйлейді.", "578 жол."],
 ["Ал жалқау аудитор: қордың қарау кілті бар кез келген адам", "әр сыйды және оның memo-сын ешкімнен сұрамай көре алады."],
 ["907 тест өтеді, detekt таза,", "он тармақ негізгі жобаға pull request-ке дайын."],
 ["Абай жазған: «Адамшылықтың алды —", "махаббат, ғадаләт, сезім»."],
]}
def ts(x):
    h, m = divmod(int(x), 3600); m, s = divmod(m, 60)
    return f"{h:02}:{m:02}:{s:02},{int(round((x % 1) * 1000)) % 1000:03}"
for lang, lines in T.items():
    out, n = [], 1
    for (at, dur), parts in zip(LINES, lines):
        start = COLD + at; total = sum(len(p) for p in parts)
        for p in parts:
            d = dur * len(p) / total
            out.append(f"{n}\n{ts(start)} --> {ts(start + d - .05)}\n{p}\n"); n += 1; start += d
    open(f'unstoppable.{lang}.srt', 'w').write('\n'.join(out))
print('ok')
