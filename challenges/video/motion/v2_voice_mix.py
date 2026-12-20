"""Puts one narration file per shot on the v2 timeline, ducks the music under it and muxes the video.
usage: python3 v2_voice_mix.py unstoppable|zingo VOICE_DIR
VOICE_DIR holds line01.mp3 ... lineNN.mp3 (one per line of ../narration.<video>.json, in order).
Writes ../v2/<video>_v2_voice.mp4 and ../v2/<video>_v2_voice_share.mp4 (~25 MB).
A line longer than its slot is sped up (atempo, at most 1.15) and the overflow is printed."""
import sys, json, subprocess, os
name, vd = sys.argv[1], sys.argv[2]
T = json.load(open(f'../v2/timing.{name}.json')); S = T['shots']; D = T['duration']
def dur(f): return float(subprocess.check_output(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', f]))
args, fc = [], ''
# EARLY="14:1.05" starts line 14 that many seconds before its voice_at (over its chapter card) when it is too long for its slot
EARLY = {int(k): float(v) for k, v in (x.split(':') for x in os.environ.get('EARLY', '').split(',') if x)}
for i, s in enumerate(S):
    f = os.path.join(vd, f'line{i + 1:02d}.mp3'); args += ['-i', f]
    at = s['voice_at'] - EARLY.get(i + 1, 0)
    slot = (S[i + 1]['voice_at'] if i + 1 < len(S) else D - .8) - at - .15
    d = dur(f); tempo = min(1.15, max(1.0, d / slot))
    if d / tempo > slot: print(f'line {i + 1}: {d:.2f}s, slot {slot:.2f}s, still {d / tempo - slot:.2f}s over')
    ms = int(at * 1000)
    fc += f'[{i}:a]aresample=48000,atempo={tempo:.3f},adelay={ms}|{ms},pan=stereo|c0=c0|c1=c0[a{i}];'
fc += ''.join(f'[a{i}]' for i in range(len(S))) + f'amix=inputs={len(S)}:normalize=0,apad=whole_dur={D}[v]'
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', *args, '-filter_complex', fc, '-map', '[v]', f'../v2/{name}_voice_track.wav'], check=True)
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', f'../v2/{name}_v2_music.wav', '-i', f'../v2/{name}_voice_track.wav', '-filter_complex',
    '[1:a]asplit=2[sc][vo];[0:a][sc]sidechaincompress=threshold=0.02:ratio=8:attack=30:release=500[m];'
    '[vo]highpass=f=80,acompressor=threshold=0.1:ratio=3:attack=5:release=120,volume=1.7[vv];'
    '[m][vv]amix=inputs=2:normalize=0,loudnorm=I=-16:TP=-1.5:LRA=11', '-ar', '48000', f'../v2/{name}_final_audio.wav'], check=True)
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', f'../v2/{name}_v2.mp4', '-i', f'../v2/{name}_final_audio.wav', '-map', '0:v', '-map', '1:a',
    '-c:v', 'copy', '-c:a', 'aac', '-b:a', '192k', '-shortest', f'../v2/{name}_v2_voice.mp4'], check=True)
kb = int(25 * 8 * 1024 / D) - 160
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', f'../v2/{name}_v2_voice.mp4', '-c:v', 'libx264', '-preset', 'medium', '-b:v', f'{kb}k',
    '-maxrate', f'{int(kb * 1.5)}k', '-bufsize', f'{kb * 2}k', '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '128k', '-movflags', '+faststart',
    f'../v2/{name}_v2_voice_share.mp4'], check=True)
print('done', name)
