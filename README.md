# Видео: набор для ПК

Два ролика по ~3:00, 1920×1080, 60 fps, голос ElevenLabs «George» через vidIQ.

## Готовые ролики
- `challenges/video/v2/unstoppable_v2_voice.mp4` — касса Unstoppable (мастер, CRF 17), `..._voice_share.mp4` — ~20 МБ.
- `challenges/video/v2/zingo_v2_voice.mp4` — Zingo × ZNS (мастер, CRF 16), `..._voice_share.mp4` — ~23 МБ.
- `challenges/video/stills_final/` — по 6 контрольных кадров.

## Что внутри
- `challenges/video/motion/` — движок: `unstoppable_v2.html`, `zingo_v2.html`, `v2.js`, `v2.css`, `facts.*.json` (цифры на карточках), `render.js`, `v2_assets.sh`, `v2_sound.py`, `v2_finish.sh`, `v2_voice_mix.py`.
- `challenges/video/narration.*.json` — текст голоса по строкам; `v2/voice_*/lineNN.mp3` — озвучка (строка 13 кассы уже с 1,819 / 537).
- `challenges/video/v2/timing.*.json` — тайминги кадров; **заблокированы**, голос подогнан под них.
- `challenges/video/v2/*_v2_music.wav` — музыка (пересоздаётся `v2_sound.py`).
- `challenges/video/PLAN_V2.md` — раскадровка: что на экране и что говорит голос.
- `kadry/` — настоящие записи и скриншоты с эмулятора (testnet): `живые-оплаты/` (касса), `zingo/` (`rec_Z1.mp4` — ввод имени и поиск через Nym, `rec_Z2_raw.mp4` — оплата 0.0001 TAZ на `zingopaytest.zec` через Nym), `unstoppable/` (подарочная ссылка).

## Как пересобрать
Раскладка папок такая же, как на ноутбуке: рядом с `challenges/video` должны лежать клоны `challenges/unstoppable-kazakhstan` (ветка `kazakhstan-edition`, оттуда скриншоты `docs/kazakhstan-edition`) и `challenges/zingo-mobile` (после `yarn install`, `render.js` берёт оттуда playwright).
1. Скопировать `kadry/` в `~/Desktop/видео-кадры/` (или поправить `K=` в `motion/v2_assets.sh`), затем `sh motion/v2_assets.sh`.
2. `cd challenges/video/motion && node render.js unstoppable_v2.html ../v2/unstoppable_v2_silent.mp4 60` (так же для `zingo_v2.html`).
3. `python3 v2_sound.py unstoppable` → `sh v2_finish.sh unstoppable` → `python3 v2_voice_mix.py unstoppable ../v2/voice_unstoppable`.
   У Zingo строка 14 длиннее слота: `EARLY="14:1.05" python3 v2_voice_mix.py zingo ../v2/voice_zingo`.
Нужны node 22, python3, ffmpeg. Точность команд шагов 2–3 сверена по коду скриптов, целиком на ПК не запускалась.

## Правила
Нет узла/волокон (это другой проект), не «яичный» жёлтый, не «ИИ-шный» вид. Цифры только из README форков. В конце ролика: «Voice: ElevenLabs via vidIQ. Code: with Claude.» — проверить, что надпись есть.
