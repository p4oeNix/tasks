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
MP=/data/data/$P/shared_prefs/p4_messages.xml
note_prefs(){ adb shell cat $MP; }
adb root; sleep 3; adb wait-for-device; sleep 40
adb shell settings put system time_12_24 24; adb shell cmd uimode night yes; adb shell settings put global hide_error_dialogs 1; adb shell settings put secure immersive_mode_confirmations confirmed
adb shell settings put system screen_off_timeout 1800000
adb shell service call alarm 3 s16 America/Argentina/Buenos_Aires >/dev/null
adb shell "setprop persist.sys.locale ru-RU; stop; sleep 3; start"; sleep 50; adb wait-for-device; adb root; sleep 5
echo "##### nothing is allowed"
adb install fake/*.apk; open_app; sleep 20; shot 01_two; status "bell 2"; note_prefs
tap 'content-desc="[^"]*важн[^"]*"'; sleep 2; shot 02_list; status list
tap 'text="Разрешить"'; sleep 2; shot 03_dialog
back; back; open_app; sleep 5
echo "##### allow"
adb shell am force-stop $P; adb shell am start -n $P/org.tasks.preferences.MainPreferences --ez p4_messages true >/dev/null; sleep 5
dump _t; python3 - > _xy <<'PY'
import re
s=open('shots/_t.xml').read()
m=[n for n in re.findall(r'<node[^>]*>',s) if 'text="Разрешить"' in n][0]
b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]+)"',m)[1])));print((b[0]+b[2])//2,(b[1]+b[3])//2)
PY
adb shell input tap $(cat _xy); sleep 3; shot 04_dialog; tap 'resource-id="com.android.permissioncontroller:id/permission_allow_button"'; sleep 3; shot 05_one
tap 'text="Разрешить"'; sleep 3; shot 06_settings; tap 'class="android.widget.Switch"|checkable="true"'; sleep 2; shot 07_switched; back; sleep 3; shot 08_empty; status empty
back; open_app; sleep 5; tap 'text="Позже"'; shot 09_no_number; status "bell without a number" 8
echo "##### Google Drive"
adb shell am force-stop $P; prefs "$(date +%s)" '<string name="problem">LOGIN</string><long name="failed_at" value="'$(date +%s)'000" />'; adb shell cat $DP
open_app; sleep 6; tap 'text="Позже"'; shot 10_login; tap 'content-desc="[^"]*важн[^"]*"'; shot 11_login_list; status login
tap 'text="Войти"'; sleep 5; shot 12_sign_in
adb shell am force-stop $P; prefs "$(date +%s)" '<string name="problem">NO_SPACE</string><long name="failed_at" value="'$(date +%s)'000" />'
open_app; sleep 6; tap 'text="Позже"'; tap 'content-desc="[^"]*важн[^"]*"'; shot 13_space_list; status space
tap 'text="Повторить"'; wait_text 'Последняя удачная копия: [0-9]'; shot 14_retried; back; shot 15_solved; status "solved"
adb shell am force-stop $P; prefs "$(( $(date +%s) - 700000 ))" '<string name="problem">NETWORK</string>'; adb shell svc wifi disable; adb shell svc data disable
open_app; sleep 6; tap 'text="Позже"'; tap 'content-desc="[^"]*важн[^"]*"'; shot 16_stale; status "stale without a connection"
tap 'text="Скрыть"'; shot 17_hidden; note_prefs
adb shell am force-stop $P; U=$(adb shell stat -c %u /data/data/$P); adb shell "sed -i 's/\(hidden_DRIVE_COPY\" value=\"\)[0-9]*/\11/' $MP; chown $U:$U $MP; restorecon $MP"
open_app; sleep 6; tap 'text="Позже"'; shot 18_back_after_a_week; status "after a week" 8
adb shell svc wifi enable; adb shell svc data enable; sleep 10
echo "##### the permission for exact reminders is taken away"
adb shell am force-stop $P; prefs "$(date +%s)"; adb shell appops set $P SCHEDULE_EXACT_ALARM deny; adb shell am kill $P
adb shell rm -f /data/data/$P/no_backup/androidx.work.workdb*; open_app; sleep 25; notes "exact reminders"; note_prefs
adb shell cmd statusbar expand-notifications; shot 19_notification; tap 'text="Нет разрешения на точные напоминания"'; sleep 4; shot 20_from_notification; status "from the notification"
adb shell cmd uimode night no; sleep 3; shot 21_light; back; open_app; sleep 5; tap 'text="Позже"'; shot 22_light_main
adb shell appops set $P SCHEDULE_EXACT_ALARM allow; open_app; sleep 4; notes "solved"; adb shell pm revoke $P android.permission.POST_NOTIFICATIONS; open_app; sleep 6; shot 23_revoked
adb logcat -d | grep -E "FATAL|E AndroidRuntime" -A12 | head -40
rm -f $O/_*.xml _p.xml
