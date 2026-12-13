#!/usr/bin/env bash
# Turns your original sound files into the small mp3s Cadence expects in app/src/main/res/raw.
#
#   tools/convert-audio.sh /path/to/folder/with/your/files
#
# Needs ffmpeg. Files that are not in the folder are skipped (that sound is then simply not offered in the app).
# FORMAT=ogg tools/convert-audio.sh ...   makes .ogg instead, which loops with no gap at all if an mp3 ever clicks at the loop point.
set -e
SRC="${1:?usage: tools/convert-audio.sh <folder with your sound files>}"
OUT="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/res/raw"
EXT="${FORMAT:-mp3}"
mkdir -p "$OUT"

conv() { # <name pattern in your folder> <resource name> <quality: mp3 0-9 lower is better>
  local f
  f="$(find "$SRC" -maxdepth 1 -iname "$1" | head -n1)"
  if [ -z "$f" ]; then echo "missing: $1"; return; fi
  rm -f "$OUT/$2".wav "$OUT/$2".m4a "$OUT/$2".mp3 "$OUT/$2".ogg "$OUT/$2".flac   # one file per name, or the build stops on a duplicate
  if [ "$EXT" = "ogg" ]; then
    ffmpeg -y -loglevel error -i "$f" -vn -ac 2 -ar 44100 -codec:a libvorbis -q:a 4 "$OUT/$2.ogg"
  else
    ffmpeg -y -loglevel error -i "$f" -vn -ac 2 -ar 44100 -codec:a libmp3lame -q:a "$3" "$OUT/$2.mp3"
  fi
  echo "ok: $2.$EXT"
}

# ambient sounds (these loop)
conv 'city-pouring-rain.*'                  amb_rain  4
conv 'ambience-seaside-waves.*'             amb_waves 4
conv 'solifer_fireplace.*'                  amb_fire  4
conv 'brown_noise-10s.*'                    amb_brown 4
conv 'clock-ticking.*'                      amb_clock 4
# chimes and notification sounds
conv 'shine-chime.*'                        chime_shine      2
conv 'notification-two-tone-vibraphone.*'   chime_vibraphone 2
conv 'gentle-reminder-chime.*'              chime_gentle     2
conv 'digital-notification-blips.*'         chime_blips      2
