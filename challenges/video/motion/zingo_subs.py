"""Writes en/ru/kk subtitles for the Zingo video, timed to the narration lines."""
LINES = [(1.0, 8.20), (10.0, 8.12), (19.0, 8.52), (28.5, 5.72), (34.8, 4.05), (39.4, 7.16), (47.2, 3.79), (52.0, 5.41), (58.4, 4.99)]
T = {
'en': [["Zingo pays ZNS names, like alice.zcash.", "This fork adds one check before the money goes out."],
 ["A name is not a person. Zcash.me is a second registry of names,", "and the same name can belong to someone else."],
 ["So on mainnet, Zingo asks Zcash.me for the profile with that name,", "and compares its address with the address you are paying."],
 ["Same address, verified: the review screen says so, with the profile's links."],
 ["Same address, not verified yet: it says that too."],
 ["Another address: a warning.", "Two registries, maybe two people. Ask before you pay."],
 ["No answer in five seconds: a quiet caption."],
 ["Only the bare name leaves the phone.", "Never the address, the amount or the memo."],
 ["2,412 tests pass, 17 of them new."]],
'ru': [["Zingo платит на имена ZNS, например alice.zcash.", "Этот форк добавляет одну проверку перед отправкой денег."],
 ["Имя — ещё не человек. Zcash.me — второй реестр имён,", "и то же имя может принадлежать другому человеку."],
 ["Поэтому в mainnet Zingo спрашивает у Zcash.me профиль с этим именем", "и сравнивает его адрес с адресом, на который вы платите."],
 ["Адрес тот же и подтверждён: экран проверки так и пишет, со ссылками профиля."],
 ["Адрес тот же, но ещё не подтверждён: об этом тоже сказано."],
 ["Другой адрес: предупреждение.", "Два реестра, возможно, два человека. Спросите, прежде чем платить."],
 ["Нет ответа за пять секунд: тихая подпись."],
 ["Телефон покидает только само имя.", "Никогда — адрес, сумма или memo."],
 ["2412 тестов проходят, 17 из них новые."]],
'kk': [["Zingo ZNS аттарына төлейді, мысалы alice.zcash.", "Бұл форк ақша кетпес бұрын бір тексеру қосады."],
 ["Ат — әлі адам емес. Zcash.me — аттардың екінші тізілімі,", "және сол ат басқа адамға тиесілі болуы мүмкін."],
 ["Сондықтан mainnet-те Zingo Zcash.me-ден осы аттағы профильді сұрайды", "және оның мекенжайын сіз төлейтін мекенжаймен салыстырады."],
 ["Мекенжай сол, расталған: тексеру экраны соны профиль сілтемелерімен көрсетеді."],
 ["Мекенжай сол, бірақ әлі расталмаған: бұл да айтылады."],
 ["Басқа мекенжай: ескерту.", "Екі тізілім, мүмкін екі адам. Төлемес бұрын сұраңыз."],
 ["Бес секундта жауап жоқ: тыныш жазба."],
 ["Телефоннан тек аттың өзі ғана шығады.", "Ешқашан мекенжай, сома немесе memo емес."],
 ["2412 тест өтеді, оның 17-сі жаңа."]]}
def ts(x):
    m, s = divmod(int(x), 60)
    return f"00:{m:02}:{s:02},{int(round((x % 1) * 1000)) % 1000:03}"
for lang, lines in T.items():
    out, n = [], 1
    for (at, dur), parts in zip(LINES, lines):
        start = at; total = sum(len(p) for p in parts)
        for p in parts:
            d = dur * len(p) / total
            out.append(f"{n}\n{ts(start)} --> {ts(start + d - .05)}\n{p}\n"); n += 1; start += d
    open(f'zingo.{lang}.srt', 'w').write('\n'.join(out))
print('ok')
