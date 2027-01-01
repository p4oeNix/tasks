#!/usr/bin/env bash
# Walks through the alarm editor on an emulator and records screenshots.
set -u
adb(){ timeout 90 "$(type -P adb)" "$@" </dev/null; }
P=com.p4oenix.todo; O=shots; mkdir -p $O
dump(){ dump1 $1; for k in 1 2 3; do grep -q 'responding' $O/$1.xml || break; adb shell input tap $(xy $1 'text="Wait"'); sleep 3; dump1 $1; done; }
dump1(){ for i in 1 2 3 4 5; do adb shell rm -f /sdcard/u.xml; adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb pull -q /sdcard/u.xml $O/$1.xml >/dev/null && break; sleep 3; done; }
shot(){ sleep 2; dump $1; adb exec-out screencap -p > $O/$1.png; }
open_app(){  adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; }
xy(){ python3 - "$1" "$2" <<'PY'
import re,sys
s=open(f'shots/{sys.argv[1]}.xml').read()
m=[n for n in re.findall(r'<node[^>]*>',s) if re.search(sys.argv[2],n)]
if not m: sys.exit(1)
b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]+)"',m[-1])[1])))
print((b[0]+b[2])//2,(b[1]+b[3])//2)
PY
}
tap(){ dump _t; c=$(xy _t "$1") && adb shell input tap $c || { echo "NO NODE $1"; return 1; }; sleep 2; }
# scrolls down until the node is on the screen, then taps it
find_tap(){ for n in 1 2 3 4 5 6 7; do dump _t; if c=$(xy _t "$1"); then y=${c#* }; if [ $y -gt 2100 ]; then adb shell input swipe 540 1700 540 1300 600; sleep 1; continue; fi; adb shell input tap $c; sleep 2; return; fi; adb shell input swipe 540 1800 540 1000 600; sleep 1; done; c=$(xy _t "$1") && { adb shell input tap $c; sleep 2; return; }; echo "NOT FOUND $1"; }
top(){ for n in 1 2 3 4; do adb shell input swipe 540 1000 540 1700 150; sleep 1; done; }
back(){ adb shell input keyevent 4; sleep 2; }
status(){ dump _t; echo "-- $1"; grep -oE '(text|content-desc)="[^"]{2,}"' $O/_t.xml | head -${2:-26}; }
export LC_ALL=C.UTF-8
wait_text(){ for n in $(seq 1 25); do dump1 _t; grep -qE "$1" $O/_t.xml && return 0; sleep 2; done; echo "TIMEOUT $1"; return 1; }
mode(){ curl -s "http://127.0.0.1:8099/mode/$1"; echo; }
notes(){ echo "-- notification: $1"; adb shell dumpsys notification --noredact | grep -A60 "pkg=$P" | grep -E "android.title=|android.bigText=|Channel.*mId" | sort -u | head -12; }
drive_screen(){ adb shell am force-stop $P; adb shell am start -n $P/org.tasks.preferences.MainPreferences --es p4_drive_action ${1:-none} >/dev/null; sleep 6; }
prefs(){ printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><string name="account">test@example.com</string><long name="auto_since" value="%s000" />%s</map>\n' "$1" "${2:-}" > _p.xml; "$(type -P adb)" push _p.xml $DP >/dev/null; U=$(adb shell stat -c %u /data/data/$P); adb shell "chown $U:$U $DP; chmod 660 $DP; restorecon $DP"; }
add_task(){ adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "$1" -n $P/com.todoroo.astrid.activity.ShareLinkActivity >/dev/null; sleep 6; }
files(){ echo "-- files: $1"; adb shell "find /data/data/$P /sdcard/Android/data/$P -path '*attachments*' -type f -size +0 | xargs -r ls -la"; }
DP=/data/data/$P/shared_prefs/p4_drive.xml
MP=/data/data/$P/shared_prefs/p4_messages.xml
note_prefs(){ adb shell cat $MP; }
adb root; sleep 3; adb wait-for-device; sleep 40
adb shell settings put system time_12_24 24; adb shell cmd uimode night yes; adb shell settings put global hide_error_dialogs 1; adb shell settings put secure immersive_mode_confirmations confirmed
adb shell settings put system screen_off_timeout 1800000
adb shell service call alarm 3 s16 America/Argentina/Buenos_Aires >/dev/null
local_files(){ echo "-- local: $1"; adb shell "find /sdcard/Android/data/$P /data/data/$P/files -name '*.json' | sort"; }
settings(){ adb shell am force-stop $P; adb shell am start -n $P/org.tasks.preferences.MainPreferences >/dev/null; sleep 6; }
down(){ for n in 1 2 3; do adb shell input swipe 540 1800 540 600 300; sleep 1; done; }
save_file(){ sleep 3; shot $1; tap 'text="(СОХРАНИТЬ|Сохранить|SAVE|Save)"'; sleep 4; adb exec-out screencap -p > $O/$1b.png; echo "-- downloads"; adb shell ls -l /sdcard/Download; }
pick_file(){ sleep 4; shot $1; tap "text=\"$2[^\"]*\"" || { tap 'content-desc="[^"]*(корнев|roots)[^"]*"'; tap 'text="(Скачанные файлы|Загрузки|Downloads?)"'; tap "text=\"$2[^\"]*\""; }; sleep 5; }
phone(){ adb shell "setprop persist.sys.locale $1; stop; sleep 3; start"; sleep 50; adb wait-for-device; adb root; sleep 5; adb shell input keyevent 82; sleep 2; echo "phone: $(adb shell getprop persist.sys.locale), app: $(adb shell cmd locale get-app-locales $P)"; }
words(){ dump _t; echo "-- $1"; grep -oE 'text="(Мои задачи|My Tasks|Внешний вид|Look and feel|Язык|Language|Как в телефоне|Same as the phone|Русский|English)[^"]*"' $O/_t.xml | sort -u | tr '\n' ' '; echo; }
language(){ settings; find_tap 'text="(Внешний вид|Look and feel)"'; sleep 2; find_tap 'text="(Язык|Language)"'; shot $1_choice; tap "text=\"$2\""; sleep 4; shot $1_chosen; words "chose $2"; back; sleep 1; shot $1_back; adb shell am force-stop $P; open_app; sleep 7; words "$2, opened again"; }
look(){ settings; find_tap 'text="(Внешний вид|Look and feel)"'; sleep 2; shot $1; words "$1"; }
text(){ dump _t; echo "-- $1"; grep -oE 'text="[^"]{2,}"' $O/_t.xml | head -30; grep -c . $O/_t.xml >/dev/null; python3 - <<'PY'
import re
s=open('shots/_t.xml').read(); print('cyrillic:', re.findall(r'(?:text|content-desc)="([^"]*[А-Яа-я][^"]*)"', s))
PY
}
help(){ tap 'text="\?"'; shot $1; text "$1"; back; }
echo "##### English"
phone en-US; adb install fake/*.apk; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
open_app; sleep 15
adb shell am force-stop $P; settings; down; find_tap 'text="About"'; sleep 2; text about; back; help 04_help_about_en
settings; find_tap 'text="Look and feel"'; sleep 2; help 05_help_look_en
settings; find_tap 'text="Task list options"'; sleep 2; help 06_help_list_en; down; text "list options"
settings; find_tap 'text="Notifications"'; sleep 2; help 07_help_notifications_en
echo "##### title follows the language"
language 08 'Русский'; settings; find_tap 'text="Внешний вид"'; sleep 2; help 09_help_look_ru
mode update; adb shell am force-stop $P; open_app; sleep 10; shot 10_update_ru; text "update window, Russian"; mode ok
adb shell am force-stop $P; language 11 'English'
echo "##### update inside the app"
mode update; adb shell am force-stop $P; open_app; sleep 10; shot 01_update_en; text "update window"; tap 'text="Update"'; sleep 1; adb exec-out screencap -p > $O/02_downloading.png; sleep 12; shot 03_android; text "Android asks"
if tap 'text="(Settings|SETTINGS)"'; then sleep 3; shot 04_allow; tap 'text="Allow from this source"'; sleep 2; back; sleep 2; shot 05_install; text "after allowing"; fi
tap 'text="(Update|UPDATE|Install|INSTALL)"'; sleep 25; shot 06_installed; text "installed"; adb shell dumpsys package $P | grep versionName
open_app; sleep 10; text "opened after the update"
adb logcat -d | grep -E "FATAL|E AndroidRuntime" -A12 | head -60
rm -f $O/_*.xml _p.xml
