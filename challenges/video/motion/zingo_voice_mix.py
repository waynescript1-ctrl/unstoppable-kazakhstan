"""Places the Zingo narration lines on the timeline and ducks the music under them."""
import subprocess
LINES = [1.0, 10.0, 19.0, 28.5, 34.8, 39.4, 47.2, 52.0, 58.4]
args, fc = [], ''
for i, at in enumerate(LINES):
    args += ['-i', f'voice_zingo/line{i}.mp3']
    d = int(at * 1000)
    fc += f'[{i}:a]aresample=48000,adelay={d}|{d},pan=stereo|c0=c0|c1=c0[a{i}];'
fc += ''.join(f'[a{i}]' for i in range(len(LINES))) + f'amix=inputs={len(LINES)}:normalize=0,apad=whole_dur=76[v]'
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', *args, '-filter_complex', fc, '-map', '[v]', 'zingo_voice_track.wav'], check=True)
subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', 'zingo_sound.wav', '-i', 'zingo_voice_track.wav', '-filter_complex',
                '[1:a]asplit=2[sc][vo];[0:a][sc]sidechaincompress=threshold=0.02:ratio=8:attack=30:release=500[m];'
                '[vo]highpass=f=80,acompressor=threshold=0.1:ratio=3:attack=5:release=120,volume=1.7[vv];'
                '[m][vv]amix=inputs=2:normalize=0,loudnorm=I=-16:TP=-1.5:LRA=11',
                '-ar', '48000', 'zingo_final_audio.wav'], check=True)
