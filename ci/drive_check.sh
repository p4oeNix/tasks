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
find_tap(){ for n in 1 2 3 4 5 6 7; do dump _t; if c=$(xy _t "$1"); then y=${c#* }; if [ $y -gt 2100 ]; then adb shell input swipe 540 1700 540 1300 600; sleep 1; continue; fi; adb shell input tap $c; sleep 2; return; fi; adb shell input swipe 540 1800 540 1000 600; sleep 1; done; echo "NOT FOUND $1"; }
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
adb root; sleep 3; adb wait-for-device; sleep 40
adb shell settings put system time_12_24 24; adb shell cmd uimode night yes; adb shell settings put global hide_error_dialogs 1; adb shell settings put secure immersive_mode_confirmations confirmed
adb shell settings put system screen_off_timeout 1800000
adb shell service call alarm 3 s16 America/Argentina/Buenos_Aires >/dev/null
adb shell "setprop persist.sys.locale ru-RU; stop; sleep 3; start"; sleep 50; adb wait-for-device; adb root; sleep 5
echo "##### real build"
adb install -g real/*.apk; adb shell pm list packages | grep p4oenix; open_app; sleep 15; shot 00_first; status first
adb shell am start -n $P/org.tasks.preferences.MainPreferences >/dev/null; sleep 6; shot 01_settings; find_tap 'text="Копии на Google Drive"'; shot 02_not_connected; status "not connected"
tap 'text="Подключить Google Drive"'; sleep 6; shot 03_google; back; back; shot 04_refused

echo "##### test build with a fake Google Drive"
adb install -r -g fake/*.apk; sleep 3
add_task "Buy_bread"; shot 05_new_task; tap 'content-desc="Сохранить"'; sleep 2; status "after back" 8
adb exec-out screencap -p > _img.png; adb shell am force-stop $P
A=/data/data/$P/files/attachments; DB=/data/data/$P/databases/database; adb shell ls /data/data/$P/databases; U=$(adb shell stat -c %u /data/data/$P)
adb shell mkdir -p $A; adb push _img.png $A/photo.png >/dev/null
adb shell "sqlite3 $DB \"insert into attachment_file(file_uuid,filename,uri) values('11','photo.png','file:///data/user/0/$P/files/attachments/photo.png'); insert into attachment(task,file_id,file_uuid) select _id,(select file_id from attachment_file where file_uuid='11'),'11' from tasks limit 1; select * from attachment; select * from attachment_file;\""
adb shell "chown -R $U:$U /data/data/$P/files /data/data/$P/databases; restorecon -R /data/data/$P"
open_app; sleep 6; shot 07_tasks; files "before the copy"
adb shell am force-stop $P; prefs "$(date +%s)"
drive_screen; shot 08_connected; status connected
mode slow; tap 'text="Сделать копию сейчас"'; adb exec-out screencap -p > $O/09_sending.png; wait_text 'Последняя удачная копия'; adb exec-out screencap -p > $O/10_done.png; mode ok; notes manual
adb shell cmd statusbar expand-notifications; shot 11_notification; adb shell cmd statusbar collapse; sleep 2
tap 'text="Как часто"'; shot 12_frequency; tap 'text="Раз в неделю"'; shot 13_week
tap 'text="\?"'; shot 14_help; back
mode quota; drive_screen; tap 'text="Сделать копию сейчас"'; wait_text 'нет места'; shot 15_no_space; notes "no space"
adb shell cmd statusbar expand-notifications; shot 16_problem; mode ok; tap 'text="Повторить"'; sleep 8; shot 17_after_retry; notes "after retry"
mode damage; tap 'text="Сделать копию сейчас"'; wait_text 'повредился'; status damaged 6; mode ok
adb shell svc wifi disable; adb shell svc data disable; sleep 5; tap 'text="Сделать копию сейчас"'; wait_text 'Нет связи'; status offline 6; adb shell svc wifi enable; adb shell svc data enable; sleep 15
echo "##### a new phone"
adb shell pm clear $P; for p in POST_NOTIFICATIONS READ_CALENDAR; do adb shell pm grant $P android.permission.$p; done
open_app; sleep 15; shot 20_empty; adb shell am force-stop $P; prefs "$(date +%s)"; files "cleared"
drive_screen; find_tap 'text="Вернуть из копии"'; wait_text 'По кнопке'; shot 21_list
tap 'text="Автоматическая'; shot 22_confirm; back
tap 'text="По кнопке'; tap 'text="Вернуть"'; wait_text 'Добавлено дел'; shot 23_restored; status restored; tap 'text="(OK|ОК)"'
files "restored"; open_app; sleep 8; tap 'text="Позже"'; shot 24_tasks; tap 'text="Buy_bread"'; sleep 4; adb shell input swipe 540 1800 540 600 400; shot 25_photo; status "task with photo"; back
drive_screen; find_tap 'text="Вернуть из копии"'; wait_text 'По кнопке'; tap 'text="По кнопке'; tap 'text="Вернуть"'; wait_text 'Добавлено дел'; shot 26_restored_twice; status "twice"; tap 'text="(OK|ОК)"'; files "restored twice"
drive_screen; find_tap 'text="Аккаунт"'; shot 27_disconnect; tap 'text="Отключить"'; shot 28_disconnected
adb shell ls /data/data/$P/cache; mode state
echo "##### automatic copy, overdue"
mode fill; adb shell pm clear $P; adb shell pm grant $P android.permission.POST_NOTIFICATIONS; open_app; sleep 12; adb shell am force-stop $P; prefs "$(( $(date +%s) - 200000 ))"
open_app; sleep 30; notes automatic; mode state; adb shell cat $DP
adb shell am start -n $P/org.tasks.preferences.MainPreferences >/dev/null; sleep 5; find_tap 'text="Резервные копии"'; shot 30_backups
adb shell cmd uimode night no; drive_screen; shot 29_light
adb logcat -d | grep -E "FATAL|E AndroidRuntime|Google Drive copy|Cannot read an attached|Unable to remove" | head -40
rm -f $O/_*.xml _p.xml _img.png
