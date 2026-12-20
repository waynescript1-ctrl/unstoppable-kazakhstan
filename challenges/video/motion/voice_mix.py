"""Places the narration lines on the video timeline and ducks the music under them."""
import subprocess

COLD = 3.5
LINES = [(0.6, 1.0), (6.0, 1.04), (18.4, 1.0), (22.5, 1.0), (30.3, 1.0), (41.3, 1.0), (56.2, 1.0), (71.2, 1.0), (82.9, 1.0)]
END = {5: 4.95, 7: 7.3}  # seconds of the source line to keep
args, fc = [], ''
for i, (at, tempo) in enumerate(LINES):
    args += ['-i', f'voice/line{i}.mp3']
    d = int((COLD + at) * 1000)
    cut = f'atrim=end={END[i]},afade=t=out:st={END[i] - .08}:d=0.08,' if i in END else ''
    fc += f'[{i}:a]{cut}aresample=48000,atempo={tempo},adelay={d}|{d},pan=stereo|c0=c0|c1=c0[a{i}];'
fc += ''.join(f'[a{i}]' for i in range(len(LINES))) + f'amix=inputs={len(LINES)}:normalize=0,apad=whole_dur={90 + COLD}[v]'
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', *args, '-filter_complex', fc, '-map', '[v]', 'voice_track.wav'], check=True)
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', 'unstoppable_sound.wav', '-i', 'voice_track.wav', '-filter_complex',
                '[1:a]asplit=2[sc][vo];[0:a][sc]sidechaincompress=threshold=0.02:ratio=8:attack=30:release=500[m];'
                '[vo]highpass=f=80,acompressor=threshold=0.1:ratio=3:attack=5:release=120,volume=1.7[vv];'
                '[m][vv]amix=inputs=2:normalize=0,loudnorm=I=-16:TP=-1.5:LRA=11',
                '-ar', '48000', 'unstoppable_final_audio.wav'], check=True)
