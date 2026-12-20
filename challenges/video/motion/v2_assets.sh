#!/bin/sh
# Copies the real emulator screenshots used by the v2 videos and cuts the clip frames (30 fps, 540 px wide).
set -e
cd "$(dirname "$0")"
K="$HOME/Desktop/видео-кадры"
U="../../unstoppable-kazakhstan/docs/kazakhstan-edition"
A=v2assets
mkdir -p $A
for f in B1-invoice8 P2-paste-filled U-cashier-invoice-confirm P4-paid9 P5-paid10 K1-invoice-kk K4-paid11-kk U53-u12-partial-kk U53-u12-paid-kk B-cashier-paid B7-cashier-8 \
         B2-zingo-send B3-zingo-review B5-zingo-sent B5a-zingo-nym-timeout Z44-invoice-kk; do cp "$K/живые-оплаты/$f.png" $A/; done
for f in Z-local-registry-439 Z-local-registry-status B6-zingo-tx testnet-zt-qrlabel-send testnet-zt-qrlabel-review testnet-zt-review-checked testnet-zt-review-fresh testnet-zt-send-fresh; do cp "$K/zingo/$f.png" $A/; done
cp "$U/11_watch_wallet_testnet.png" "$U/08_main_screen_kazakh_tenge.png" "$U/06_language_list_kazakh.png" $A/
clip() { # name source start seconds speed
  rm -rf $A/$1; mkdir -p $A/$1
  ffmpeg -loglevel error -y -ss $3 -t $4 -i "$2" -vf "setpts=PTS/$5,fps=30,scale=540:-2" -q:v 4 $A/$1/%04d.jpg
  echo "$1 $(ls $A/$1 | wc -l) frames"
}
clip issue "$K/живые-оплаты/s1.mp4" 1 15 2
clip pay "$K/живые-оплаты/s2.mp4" 13.5 34.4 3.5
clip e2e "$K/живые-оплаты/cashier-e2e.mp4" 24.3 5.7 1
clip kk "$K/живые-оплаты/cashier-e2e-kk.mp4" 0 25.6 2
rm -rf $A/zlook; mkdir -p $A/zlook; ffmpeg -loglevel error -y -i "$K/zingo/rec_Z1.mp4" -vf "fps=60,trim=2:14.4,setpts=(PTS-STARTPTS)/1.4,fps=30,scale=540:-2:flags=lanczos" -q:v 2 $A/zlook/%04d.jpg
rm -rf $A/zlive; mkdir -p $A/zlive
ffmpeg -loglevel error -y -i "$K/zingo/rec_Z2_raw.mp4" -filter_complex "[0:v]fps=60,split=5[s1][s2][s3][s4][s5];[s1]trim=2.5:6.5,setpts=(PTS-STARTPTS)/2.86[a];[s2]trim=7:11,setpts=(PTS-STARTPTS)/2.2[b];[s3]trim=22:54,setpts=(PTS-STARTPTS)/17.8[c];[s4]trim=55:69,setpts=(PTS-STARTPTS)/8.75[d];[s5]trim=69:71.4,setpts=PTS-STARTPTS[e];[a][b][c][d][e]concat=n=5:v=1:a=0,fps=30,scale=540:-2:flags=lanczos[o]" -map "[o]" -q:v 2 $A/zlive/%04d.jpg
