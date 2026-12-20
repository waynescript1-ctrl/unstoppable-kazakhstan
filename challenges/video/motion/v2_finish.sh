#!/bin/sh
# Muxes the silent 60 fps render with the synthesized music bed, then makes a ~25 MB H.264 share copy.
# usage: sh v2_finish.sh unstoppable|zingo
set -e
cd "$(dirname "$0")/../v2"
n=$1
ffmpeg -loglevel error -y -i ${n}_v2_silent.mp4 -i ${n}_v2_music.wav -map 0:v -map 1:a -c:v copy -c:a aac -b:a 192k -shortest -movflags +faststart ${n}_v2.mp4
d=$(ffprobe -v error -show_entries format=duration -of csv=p=0 ${n}_v2.mp4)
kb=$(python3 -c "print(int(24.5*8*1024/$d)-130)")
ffmpeg -loglevel error -y -i ${n}_v2.mp4 -c:v libx264 -preset slow -b:v ${kb}k -maxrate $((kb*3/2))k -bufsize $((kb*2))k -pix_fmt yuv420p -c:a aac -b:a 128k -movflags +faststart ${n}_v2_share.mp4
ls -la ${n}_v2.mp4 ${n}_v2_share.mp4
