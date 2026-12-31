#!/usr/bin/env bash
# End-to-end test on an emulator: real incoming calls through Android's telephony stack.
# Usage: e2e.sh rules | exceptions | groups | settings | access | alerts | photos | store | upgrade | first-region. The parts are independent, so CI runs groups of them at the same time.
set -uo pipefail
SUITE=${1:?which part, see above}
PKG=io.github.dhineshrozario.xcalls
APK=solace.apk # the release build, as users get it, but signed with the same throwaway key as r1.apk
R1_APK=r1.apk # the r1.0 code, for the upgrade part
SHOTS=screenshots
mkdir -p "$SHOTS"
failures=0

# The emulator can crash or freeze. Then stop at once: waiting is useless, and any result would be wrong.
# With these limits it never waits 5 minutes for an emulator that hangs.
adb() { if [ "$1" = install ]; then timeout 120 adb "$@"; else timeout 30 adb "$@"; fi; }
trap 'exit 3' TERM
need_android() {
  adb shell service check telephony.registry 2>/dev/null | grep -q ': found' && return
  sleep 5 # once more, in case it was only slow
  adb shell service check telephony.registry 2>/dev/null | grep -q ': found' && return
  echo "STOPPED  Android in the emulator no longer responds. This says nothing about the app; run the job again." >&2
  kill -TERM $$ # also ends the script when called inside $(...)
  exit 3
}

sdk=$(adb shell getprop ro.build.version.sdk | tr -d '\r')

taken=0
shot() { # pictures are named after the part and their order in it, such as rules-04-form-number.png
  sleep 2; taken=$((taken+1)); adb exec-out screencap -p > "$SHOTS/$SUITE-$(printf %02d $taken)-$1.png"
}
shot_once() { if [ "$SUITE" = rules ]; then shot "$1"; else sleep 2; fi; } # the start is the same in every part
screen_on() { # taps do nothing while the screen is off
  adb shell input keyevent KEYCODE_WAKEUP; adb shell wm dismiss-keyguard
  adb shell dumpsys power | grep -q 'mWakefulness=Awake' || echo "NOTE  the screen is off" >&2
}
# Short waits are enough here: "-W" waits for the first screen, and uiautomator waits until the screen is still.
# Clearing the task closes any Android screen left on top of Solace.
open_app() { screen_on; adb shell am start -W --activity-clear-task -n "$PKG/.MainActivity" >/dev/null; sleep 1; }
tap() { # tap the centre of the first element with exactly this text, or hold it for so many milliseconds
  need_android
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  read -r x y < <(adb shell cat /sdcard/ui.xml | python3 -c '
import re, sys
nodes = re.findall(r"<node [^>]*>", sys.stdin.read())
name = re.escape(sys.argv[1])
found = [n for n in nodes if re.search(f" (text|content-desc)=\"{name}\"", n)]
if found:
    a, b, c, d = map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", found[0]).groups())
    print((a + c) // 2, (b + d) // 2)
' "$1")
  # Never tap something else instead: that can open another screen and spoil the checks after it.
  if [ -z "${x:-}" ]; then echo "NOTE  nothing to tap with the text: $1" >&2; return; fi
  if [ -n "${2:-}" ]; then adb shell input swipe "$x" "$y" "$x" "$y" "$2"; else adb shell input tap "$x" "$y"; fi; sleep 1
}
# A release build does not open its files to adb, so this needs an emulator image with su (not a Google Play one).
prefs() { adb shell su 0 cat "/data/data/$PKG/shared_prefs/rules.xml" 2>/dev/null; }
call_state() { adb shell dumpsys telephony.registry | grep -m1 -o 'mCallState=[0-9]' | cut -d= -f2; }
check() { # name, expected, actual
  need_android
  if [ "$2" = "$3" ]; then echo "PASS  $1 ($3)"; else
    echo "FAIL  $1: expected $2, got $3"; failures=$((failures+1))
    adb exec-out screencap -p > "$SHOTS/failed-$SUITE-$failures.png"
    adb logcat -d -b all -v time -t 6000 > "$SHOTS/failed-$SUITE-$failures.log" # shows what Android and Solace did
  fi
}
incoming() { # name, number, expected: blocked | rings
  # Always wait the full time. The phone reports ringing before Solace has decided, so looking earlier could
  # give a wrong result.
  adb emu gsm call "$2" >/dev/null; sleep 7
  case "$(call_state)" in 1) result=rings ;; 0) result=blocked ;; *) result="unknown call state" ;; esac
  check "$1" "$3" "$result"
  adb emu gsm cancel "$2" >/dev/null 2>&1
  for _ in 1 2 3 4 5; do sleep 1; [ "$(call_state)" = 0 ] && break; done
  sleep 1
}

finish() {
  check "Solace never crashed or stopped responding" 0 "$(adb logcat -d -b events | grep -E 'am_(anr|crash)' | grep -c "$PKG")"
  echo "$failures failure(s)"
  [ "$failures" -eq 0 ]; exit
}

adb shell svc power stayon true # do not let the screen switch off by itself
# A slow emulator says that its own home screen "isn't responding", on top of Solace and in every picture. Android then
# hides such messages about Solace too, so finish() looks for those in the log.
adb shell settings put global hide_error_dialogs 1
home_app=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1 | cut -d/ -f1)
adb shell am force-stop "$home_app" # closes a message that is already there
adb logcat -b events -c
adb uninstall "$PKG" >/dev/null 2>&1 # left by an earlier part on the same emulator
case "$SUITE" in upgrade|first-region) adb install -r "$R1_APK" ;; *) adb install -r "$APK" ;; esac
open_app; shot_once first-launch

role_holders() {
  if [ "$sdk" -ge 31 ]; then
    adb shell cmd role get-role-holders --user 0 android.app.role.CALL_SCREENING
  else # older versions have no command for this
    adb shell dumpsys role | grep -A3 'name=android.app.role.CALL_SCREENING' | sed -n 's/.*holders=//p'
  fi | tr -d '\r'
}
give_role() {
  for attempt in 1 2; do
    role_output=$(adb shell cmd role add-role-holder --user 0 android.app.role.CALL_SCREENING "$PKG" 2>&1)
    role_status=$?
    if [ "$role_status" -ne 0 ] || [ -n "$role_output" ]; then
      echo "Role grant attempt $attempt (exit $role_status): $role_output" >&2
    fi
    # RoleManager can complete the grant after its shell command times out.
    for _ in {1..30}; do
      holders=$(role_holders)
      printf '%s\n' "$holders" | grep -Fxq "$PKG" && return
      sleep 1
    done
  done
  return 1
}
if ! give_role; then
  check "role granted" "$PKG" "${holders:-<none>}"
  adb shell cmd role help >&2
  adb shell dumpsys package "$PKG" | grep -i -A3 -B3 'CallScreeningService\|BIND_SCREENING_SERVICE' >&2 || true
  adb logcat -d -t 300 | grep -iE 'RoleManager|RoleController|CALL_SCREENING|TimeoutException' | tail -n 40 >&2 || true
  exit 1
fi
echo "PASS  role granted ($PKG)"
open_app; shot_once protection-turned-on

# Replace the app's saved data: one rule of each type, plus one for a number that will be saved as a
# contact. Extra arguments are settings as raw XML. Without any, it is what r1.0 would have saved.
# EXTRA_RULES adds r2.0 rules, as a JSON array. With ONLY_EXTRA=1 there are no others.
seed() {
  adb shell am force-stop "$PKG"
  python3 - "$@" > rules.xml <<'PY'
import json, html, os, sys
rules = [("EXACT", "07700900123", ""), ("RANGE", "02079460000", "02079460999"),
         ("REGEX", "08451.*", ""), ("EXACT", "07700900555", "")]
if os.environ.get("ONLY_EXTRA"): rules = []
data = json.dumps([{"type": t, "value": v, "end": e} for t, v, e in rules] + json.loads(os.environ.get("EXTRA_RULES", "[]")))
extra = "".join(sys.argv[1:])
# Without a saved country code, Solace first asks for the region.
if 'name="cc"' not in extra and not os.environ.get("NO_COUNTRY"): extra += '<string name="cc">44</string>'
print(f'<?xml version="1.0" encoding="utf-8"?>\n<map><string name="rules">{html.escape(data)}</string>{extra}</map>')
PY
  adb push rules.xml /data/local/tmp/rules.xml >/dev/null
  # Written as root, so give the files back to the app.
  cat > seed.sh <<END
set -e
cd /data/data/$PKG
mkdir -p shared_prefs
cp /data/local/tmp/rules.xml shared_prefs/rules.xml
chown -R \$(stat -c %u:%g .) shared_prefs
chcon -R \$(ls -Zd . | cut -d' ' -f1) shared_prefs
chmod 771 shared_prefs
chmod 660 shared_prefs/rules.xml
END
  adb push seed.sh /data/local/tmp/seed.sh >/dev/null
  adb shell su 0 sh /data/local/tmp/seed.sh || echo "NOTE  could not write the saved data" >&2
  open_app
}
home() { adb shell input keyevent KEYCODE_HOME; sleep 1; }
in_front() { adb shell dumpsys activity activities | grep -m1 'ResumedActivity' | grep -c "$PKG"; } # 1 while Solace is on screen
dark() { # the Rules tab in dark colours
  if [ "$sdk" -ge 30 ]; then adb shell cmd uimode night yes; adb shell am force-stop "$PKG"; open_app
  else # the Android 10 emulator stays light with that command, so use the choice in Solace
    open_app; tap "Settings"; for _ in 1 2; do adb shell input swipe 500 1700 500 600; sleep 1; done; tap "Dark"; tap "Rules"
  fi
}
logged() { # how many entries in the Activity tab contain this text; saved data itself is encrypted
  open_app >&2; tap "Activity" >&2
  # Count only on the right screen: on another one, "0 calls" would look like a correct answer.
  for _ in 1 2 3 4 5 6; do
    adb shell rm -f /sdcard/ui.xml; adb shell uiautomator dump /sdcard/ui.xml >/dev/null
    adb shell cat /sdcard/ui.xml > activity.xml
    if grep -q 'text="Incoming calls checked"' activity.xml; then
      grep -o "text=\"[^\"]*$1[^\"]*\"" activity.xml | wc -l | tr -d ' '
      tap "Rules" >&2; home >&2
      return
    fi
    echo "NOTE  the Activity screen is not open yet" >&2; tap "Activity" >&2
  done
  echo "the Activity screen did not open (after $SECONDS s)" # the time makes two of these never equal
}
on_screen() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb shell cat /sdcard/ui.xml | grep -c "$1"; }
notices() { adb shell dumpsys notification --noredact | grep -c "android.title=String ($1)"; }
setting() { echo "<string name=\"$1\">$2</string>"; }
flag() { echo "<boolean name=\"$1\" value=\"$2\" />"; }

# Install r1.0, let it save its own data, then install this version over it, as Google Play does.
if [ "$SUITE" = upgrade ]; then
  # Country code 91 instead of the default, so that losing it would be noticed.
  seed "$(setting cc 91)"; home
  incoming "r1.0 blocks a fixed number" 07700900123 blocked
  incoming "r1.0 lets other callers through" 07700900999 rings
  check "r1.0 wrote its own history" 1 "$(prefs | grep -c 'blocked&quot;:true')"

  updated() { # a call first, without opening the app: that alone must be enough
    incoming "$1: fixed number still blocked, app not opened" 07700900123 blocked
    incoming "$1: range still blocked" 02079460500 blocked
    incoming "$1: pattern still blocked" 08451234567 blocked
    incoming "$1: fourth rule still blocked" 07700900555 blocked
    incoming "$1: country code kept" 917700900123 blocked
    incoming "$1: other callers still ring" 07700900999 rings
    check "$1: still the call-screening app" "$PKG" "$(role_holders)"
    check "$1: saved data is encrypted" 1 "$(prefs | grep -c 'name="sealed"')"
    check "$1: no readable copy is left" 0 "$(prefs | grep -c '07700900')"
  }
  check "update from r1.0 installs" Success "$(adb install -r "$APK" 2>&1 | tail -1 | tr -d '\r')"
  updated "r1.0 to this version"
  # One blocked call from r1.0 and two since, under both ways of writing the number.
  check "history from r1.0 is kept" 1 "$(logged ' · 3 calls')"
  open_app; shot after-upgrade; home
  check "next update installs" Success "$(adb install -r "$APK" 2>&1 | tail -1 | tr -d '\r')"
  updated "next update"

  finish
fi

if [ "$SUITE" = first-region ]; then
  # Someone who never changed the country code in r1.0, so none was saved. The emulator's own region is the US.
  check "r1.0 is the call-screening app" "$PKG" "$(role_holders)"
  NO_COUNTRY=1 ONLY_EXTRA=1 EXTRA_RULES='[{"type":"EXACT","value":"2025550123","end":""},{"type":"EXACT","value":"07700900123","end":""}]' seed; home
  incoming "r1.0 without a country code misses a US number saved without +1" +12025550123 rings
  check "update without a country code installs" Success "$(adb install -r "$APK" 2>&1 | tail -1 | tr -d '\r')"
  incoming "before choosing a region, rules work as in r1.0" +447700900123 blocked
  open_app; check "the screen says what the choice means" 1 "$(on_screen '2 saved rules have no country code')"
  shot first-choice; tap "Save regions"; home
  incoming "after choosing the US, the saved rule works" +12025550123 blocked
  finish
fi

check "no internet permission" 0 "$(adb shell dumpsys package "$PKG" | grep -c 'android.permission.INTERNET')"
seed
check "saved numbers are not readable in the app's file" 0 "$(prefs | grep -c 07700900123)"
check "saved data is encrypted" 1 "$(prefs | grep -c 'name="sealed"')"
shot_once rules-before-the-test
adb shell input keyevent KEYCODE_HOME; sleep 2

save_contact() { # a favourite, 07700900555, which also has a rule
  adb shell content insert --uri content://com.android.contacts/raw_contacts --bind account_type:n: --bind account_name:n: \
    --bind starred:i:1
  id=$(adb shell content query --uri content://com.android.contacts/raw_contacts --projection _id | grep -o '_id=[0-9]*' | tail -1 | cut -d= -f2)
  adb shell content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:"$id" \
    --bind mimetype:s:vnd.android.cursor.item/phone_v2 --bind data1:s:07700900555
  adb shell "content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:$id \
    --bind mimetype:s:vnd.android.cursor.item/name --bind data1:s:'Test Friend'"
  sleep 5
}

case "$SUITE" in
rules)
# One rule of each type, made in the form as a user does, with a picture of each filled-in form.
ONLY_EXTRA=1 seed
field() { tap "$1"; adb shell "input text '$2'"; sleep 1; } # %s is a space
filled() { adb shell input keyevent KEYCODE_BACK; shot "$1"; } # Back only closes the keyboard here
save_rule() { adb shell input swipe 500 1700 500 600; sleep 1; tap "Save rule"; }
tap "Add rule"; field "Phone number" 07700900123; filled form-number; save_rule
tap "Add rule"; tap "Range"; field "First number" 02079460000; field "Last number" 02079460999; filled form-range; save_rule
tap "Add rule"; tap "Starts with"; field "First digits" 0333; filled form-starts-with; save_rule
tap "Add rule"; tap "Country"; field "Find a country" United%sStates; tap "United States, Canada +1"; filled form-country; save_rule
tap "Add rule"; tap "Pattern"; field "Regular expression" '08451.*'; filled form-pattern; save_rule
check "all five rules were saved" 1 "$(on_screen 'Your rules (5)')"
shot all-types; home
incoming "fixed number"            07700900123  blocked
incoming "range"                   02079460500  blocked
incoming "starts with"             03331234567  blocked
incoming "country"                 +12025550123 blocked
incoming "pattern (national form)" 08451234567  blocked
incoming "number with no rule"     07700900999  rings
open_app; tap "Activity"; shot calls-of-all-types; home

# Outgoing calls must not be touched or logged.
before=$(logged "7700 *900 *123")
adb shell am start -a android.intent.action.CALL -d tel:07700900123 >/dev/null; sleep 6
check "outgoing call to a blocked number goes through" 2 "$(call_state)"
adb emu gsm cancel 07700900123 >/dev/null 2>&1; sleep 4
# Only while the call is still there: without a call, this key turns the screen off.
[ "$(call_state)" = 0 ] || { adb shell input keyevent KEYCODE_ENDCALL; sleep 4; }
check "the outgoing call has ended" 0 "$(call_state)"
check "outgoing call is not logged" "$before" "$(logged "7700 *900 *123")"

EXTRA_RULES='[{"type":"EXACT","value":"07700900777","end":"","active":false},
  {"type":"PREFIX","value":"077009008","end":"","active":true,"action":"SILENCE"}]' seed; home
incoming "rule that is off" 07700900777 rings
incoming "rule that silences does not reject" 07700900888 rings
check "the silenced call is logged as silenced" 1 "$(logged 'Silenced · ')"
;;
exceptions)
save_contact
# Choosing a contact must work without Contacts access. Android's own contact list does the asking.
adb shell pm revoke "$PKG" android.permission.READ_CONTACTS 2>/dev/null
seed; tap "Exceptions"; tap "Add exception"; shot new-exception
tap "Choose from contacts"; sleep 3; shot choose-contact; tap "Test Friend"; sleep 1; shot chosen-contact
check "the chosen contact is filled in" 1 "$(on_screen 'From your contacts: Test Friend')"
tap "Save exception"; check "the exception shows the contact's name" 1 "$(on_screen 'text="Test Friend"')"
shot exceptions; home

# Written as r2.0 saved them: a rule with the action Ring, and no exception list.
EXTRA_RULES='[{"type":"EXACT","value":"08451234599","end":"","active":true,"action":"RING"},
  {"type":"EXACT","value":"07700900999","end":"","active":true,"action":"RING"}]' \
  seed "$(flag contactRules false)$(setting unknown BLOCK)"
adb shell pm grant "$PKG" android.permission.READ_CONTACTS; home
incoming "always rings although a pattern blocks it" 08451234599 rings
incoming "its neighbour is still blocked" 08451234598 blocked
incoming "always rings although unknown callers are blocked" 07700900999 rings
incoming "another unknown caller is blocked" 07700900998 blocked

EXTRA_RULES='[{"type":"RANGE","value":"08451234000","end":"08451234999","active":true,"action":"RING","exception":true},
  {"type":"EXACT","value":"08451234500","end":"","active":true,"action":"BLOCK","exception":true},
  {"type":"EXACT","value":"07700900123","end":"","active":false,"action":"RING","exception":true}]'
export EXTRA_RULES
seed "$(flag contactRules true)$(flag favourites true)"; home
incoming "a range on the list rings although a pattern blocks it" 08451234567 rings
incoming "one number in that range is set to block" 08451234500 blocked
incoming "a paused exception leaves the rule in charge" 07700900123 blocked
incoming "a favourite rings although a rule blocks the number" 07700900555 rings
seed "$(flag contactRules true)$(flag favourites true)$(flag exceptions false)"; home
incoming "the whole list is off, so the pattern blocks" 08451234567 blocked
incoming "the whole list is off, so a favourite is blocked by its rule" 07700900555 blocked

;;
groups)
save_contact
adb shell pm grant "$PKG" android.permission.READ_CONTACTS
# A contact group, chosen on the screen. Favourites are off, so only the group can let this contact ring.
adb shell content insert --uri content://com.android.contacts/groups --bind title:s:Family --bind account_type:n: --bind account_name:n:
group=$(adb shell content query --uri content://com.android.contacts/groups --projection _id:title | grep 'title=Family' | grep -o '_id=[0-9]*' | tail -1 | cut -d= -f2)
adb shell content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:"$id" \
  --bind mimetype:s:vnd.android.cursor.item/group_membership --bind data1:i:"$group"
seed "$(flag contactRules true)"; tap "Exceptions"; tap "Contact groups"; tap "Family"; shot groups; tap "Save groups"; home
incoming "a member of the chosen group rings although a rule blocks the number" 07700900555 rings
;;
settings)
save_contact
# Without Contacts access, Android does not pass calls from a saved contact to Solace.
if [ "$sdk" -ge 30 ]; then
  incoming "saved contact without Contacts access" 07700900555 rings
else
  # Android 10 passes contacts too. Rules still work, but nobody may be treated as an unknown caller.
  incoming "Android 10 without Contacts access, a rule still blocks" 07700900123 blocked
  seed "$(setting unknown BLOCK)"; home
  incoming "Android 10 without Contacts access, nobody is an unknown caller" 07700900999 rings
  adb shell pm grant "$PKG" android.permission.READ_CONTACTS
fi

# Settings. Each block starts from fresh data, with Contacts access still off.
seed "$(flag protection false)"; shot protection-off; home
incoming "protection off, number with a rule" 07700900123 rings
check "protection off, call is not logged" 0 "$(logged ' · ')"

seed "$(flag contactRules false)$(setting unknown SILENCE)"; home
incoming "silenced unknown caller is not rejected" 07700900999 rings
check "silenced unknown caller is logged as silenced" 1 "$(logged 'Silenced · ')"
adb shell dumpsys telecom | grep -i 'silen' | tail -5
incoming "rule still blocks when unknown callers are silenced" 07700900123 blocked

seed "$(flag contactRules false)$(setting unknown BLOCK)"; home
incoming "unknown caller blocked" 07700900999 blocked
incoming "saved contact is not an unknown caller" 07700900555 rings

seed "$(flag history false)"; home
incoming "history off, rule still blocks" 07700900123 blocked
check "history off, call is not logged" 0 "$(logged ' · ')"

;;
access)
save_contact
# Access taken away and given back in Android. The app is not opened in between: the next call must follow.
adb shell pm grant "$PKG" android.permission.READ_CONTACTS
if [ "$sdk" -ge 30 ]; then
  seed "$(flag contactRules true)"; home
  number=07700900555 # a contact with a rule
else
  seed "$(flag contactRules false)$(setting unknown BLOCK)"; home
  number=07700900999 # an unknown caller
fi
incoming "with Contacts access" "$number" blocked
adb shell pm revoke "$PKG" android.permission.READ_CONTACTS
incoming "Contacts access removed" "$number" rings
adb shell pm grant "$PKG" android.permission.READ_CONTACTS
incoming "Contacts access given back" "$number" blocked
adb shell cmd role remove-role-holder --user 0 android.app.role.CALL_SCREENING "$PKG"; sleep 3
incoming "call screening removed" 07700900123 rings
open_app; check "the app shows that protection is off" 1 "$(on_screen 'text="Protection is off"')"

# Regions: India is the main one, and one rule is British.
give_role
EXTRA_RULES='[{"type":"EXACT","value":"9876543210","end":"","active":true},
  {"type":"EXACT","value":"07700900777","end":"","active":true,"region":"44"}]' \
  ONLY_EXTRA=1 seed "$(setting cc 91)$(setting regions 91,44)"; home
incoming "Indian number saved without a 0" +919876543210 blocked
incoming "the same without a country code" 09876543210 blocked
incoming "British rule, British caller" +447700900777 blocked
incoming "British rule, caller without a country code is Indian" 07700900777 rings

# Certain hours, on the phone's own clock: a whole country, with one exception.
adb shell settings put global auto_time_zone 0
zone() { adb shell su 0 cmd alarm set-timezone "$1" >/dev/null; sleep 2; check "time zone" "$1" "$(adb shell getprop persist.sys.timezone | tr -d '\r')"; }
zone Europe/London
IFS=: read -r hour minute < <(adb shell date +%H:%M | tr -d '\r')
now=$((10#$hour * 60 + 10#$minute))
window() { # block India from and until so many minutes from now
  EXTRA_RULES="[{\"type\":\"PREFIX\",\"value\":\"+91\",\"end\":\"\",\"active\":true,\"action\":\"BLOCK\",\"from\":$(((now + $1 + 1440) % 1440)),\"to\":$(((now + $2 + 1440) % 1440))},
    {\"type\":\"EXACT\",\"value\":\"+919876543211\",\"end\":\"\",\"active\":true,\"action\":\"RING\",\"exception\":true}]" ONLY_EXTRA=1 seed; home
}
window 60 120
incoming "a country outside its hours" +919876543210 rings
window -60 60
incoming "a country during its hours" +919876543210 blocked
incoming "an exception during those hours" +919876543211 rings
zone Asia/Kolkata # the clock moves by hours, and the app is not opened
incoming "after travelling, the phone's new clock counts" +919876543210 rings

# A schedule: the same country, on some days of the week.
days=(MONDAY TUESDAY WEDNESDAY THURSDAY FRIDAY SATURDAY SUNDAY)
today=$(($(adb shell date +%u | tr -d '\r') - 1))
on_days() {
  EXTRA_RULES='[{"type":"PREFIX","value":"+91","end":"","schedules":"1"}]' ONLY_EXTRA=1 \
    seed "$(setting schedules "[{\"id\":1,\"name\":\"Test\",\"days\":\"$1\"}]")"; home
}
on_days "${days[(today + 3) % 7]}"
incoming "a schedule for another day" +919876543210 rings
on_days "${days[today]},${days[(today + 1) % 7]}" # tomorrow too, in case midnight passes
incoming "a schedule for today" +919876543210 blocked
;;
alerts)
save_contact
[ "$sdk" -ge 30 ] || adb shell pm grant "$PKG" android.permission.READ_CONTACTS
# Notifications: only when turned on and allowed. Android 13 and newer must ask first; older versions cannot.
if [ "$sdk" -ge 33 ]; then
  # Android gives this permission with the call-screening role, and gives it back while Solace has the role.
  # So take the role away until the prompt has been answered.
  seed
  adb shell cmd role remove-role-holder --user 0 android.app.role.CALL_SCREENING "$PKG"; sleep 3
  adb shell pm revoke "$PKG" android.permission.POST_NOTIFICATIONS
  adb shell pm clear-permission-flags "$PKG" android.permission.POST_NOTIFICATIONS user-set user-fixed
  open_app; tap "Settings"
  adb shell dumpsys package "$PKG" | grep 'POST_NOTIFICATIONS: granted' | tee permission.txt
  check "the notification permission is gone" 1 "$(grep -c 'granted=false' permission.txt)"
else
  seed; tap "Settings"
fi
tap "Notify me"; shot notification-permission
asked=$(on_screen 'permission_allow_button')
if [ "$sdk" -ge 33 ]; then
  check "Android $sdk asks before notifications" 1 "$asked"
  tap "Allow"
  give_role; check "call screening is back" "$PKG" "$(role_holders)"
else
  check "Android $sdk has no notification prompt" 0 "$asked"
fi
home
incoming "blocked, after turning notifications on in Settings" 07700900123 blocked
check "notification after turning it on in Settings" 1 "$(notices 'Call blocked')"
seed; home
incoming "blocked, notifications off" 07700900123 blocked
check "no notification when turned off" 0 "$(notices 'Call blocked')"
seed "$(flag notifyCalls true)$(setting unknown SILENCE)"; home
incoming "blocked, notifications on" 07700900123 blocked
check "notification for a blocked call" 1 "$(notices 'Call blocked')"
incoming "same caller again" 07700900123 blocked
check "still one notification for the same caller" 1 "$(notices 'Call blocked')"
check "the notification counts the calls" 1 "$(adb shell dumpsys notification --noredact | grep -c 'android.text=String (07700900123 · 2 calls)')"
check "the caller is listed once with a count" 1 "$(logged ' · 2 calls')"
incoming "silenced, notifications on" 07700900999 rings
check "notification for a silenced call" 1 "$(notices 'Call silenced')"
adb shell cmd statusbar expand-notifications; shot notification; adb shell cmd statusbar collapse; sleep 1

# With Contacts access, Android sends calls from contacts too.
adb shell pm grant "$PKG" android.permission.READ_CONTACTS
seed "$(flag contactRules false)$(setting unknown BLOCK)"; home
incoming "saved contact rings although a rule matches and unknown callers are blocked" 07700900555 rings
check "the contact was recognised by Solace" 1 "$(logged 'Allowed · ')"
seed; home # r1.0 data: rules applied to contacts once access was granted, and must keep doing so
incoming "upgrade from r1.0 with Contacts access keeps blocking a contact" 07700900555 blocked

;;
photos)
# Screens for a person to look at.
adb shell pm grant "$PKG" android.permission.READ_CONTACTS
EXTRA_RULES='[{"type":"PREFIX","value":"0333","end":"","active":true},
  {"type":"EXACT","value":"07700900777","end":"","active":false},
  {"type":"PREFIX","value":"0345","end":"","active":true,"action":"SILENCE"}]' seed; shot rule-list
adb shell input swipe 500 1700 500 600; shot other-callers; tap "Unknown callers"; tap "Silence"; shot unknown-callers
adb shell input keyevent KEYCODE_BACK; sleep 1; home
incoming "number with a rule, next to a rule that is off" 07700900123 blocked
open_app
tap "Activity"; shot activity
tap "Settings"; shot settings
tap "Test a number"; shot test; adb shell input keyevent KEYCODE_BACK; sleep 1
adb shell input swipe 500 1700 500 600; shot settings-end
tap "Rules"; tap "Add rule"; shot add-rule
tap "Country"; tap "United Kingdom +44"; tap "Certain hours"; shot country-at-night
adb shell input swipe 500 1700 500 600; tap "Save rule"; shot rules-with-hours
adb shell input keyevent KEYCODE_BACK; sleep 2
dark; shot dark
adb shell cmd uimode night no

# Two regions: the rule list, the new rule form and the choice itself. These pictures are public, so use only numbers
# reserved for examples. India has none; the United States has 555 0100 to 0199.
EXTRA_RULES='[{"type":"EXACT","value":"2025550123","end":"","active":true},
  {"type":"EXACT","value":"07700900777","end":"","active":true,"region":"44"}]' \
  ONLY_EXTRA=1 seed "$(setting cc 1)$(setting regions 1,44)"; shot two-regions
tap "Add rule"; tap "Phone number"; adb shell input text 2025550123; sleep 1
adb shell input keyevent KEYCODE_BACK; sleep 1 # Back only closes the keyboard here
tap "United States, Canada +1"; shot number-which-region
adb shell input keyevent KEYCODE_BACK; sleep 1
tap "Settings"; tap "Regions"; shot regions

# Outside Solace: a long press on its icon. The pictures depend on the emulator's own home screen, the check does not.
if [ "$sdk" -ge 31 ]; then # on the Android 10 emulator, this swipe does not open the list of apps
  home; adb shell input swipe 500 1900 500 300; sleep 2; tap "Solace" 1200; shot icon-menu
  tap "Widgets"; shot widget-choice
  # The list has a sample of each widget with its name below it. Drag the sample of the overview.
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  read -r x y < <(adb shell cat /sdcard/ui.xml | python3 -c '
import re, sys
found = re.search(r"text=\"Solace overview[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", sys.stdin.read())
if found: a, b, c, d = map(int, found.groups()); print((a + c) // 2, b - 100)')
  check "the overview is offered as a widget" yes "$([ -n "${x:-}" ] && echo yes)"
  adb shell input draganddrop "${x:-540}" "${y:-1950}" 540 900 3000; sleep 3
  adb shell input keyevent KEYCODE_BACK; sleep 1 # the home screen first offers to change the size
  check "the widget is on the home screen" 1 "$(on_screen 'content-desc="Turn protection off"')"
  tap "Turn protection off"
  incoming "protection turned off in the widget" +447700900777 rings
  home; tap "Turn protection on"
  incoming "protection turned on in the widget" +447700900777 blocked
  home; shot widget
  open_app; home; tap "Protection is on" # the text in the widget
  check "a touch on the widget opens Solace" 1 "$(in_front)"
  adb shell input keyevent KEYCODE_BACK; sleep 2
  check "Back then leaves Solace at once" 0 "$(in_front)"
fi
# Adding one from Solace's own settings: each time, the home screen has to come forward and ask.
open_app; tap "Settings"
for _ in 1 2 3 4 5 6; do
  [ "$(on_screen 'text="Home screen widgets"')" = 0 ] || break
  adb shell input swipe 500 1600 500 900 500; sleep 1
done
tap "Home screen widgets"
for kind in "Overview" "Protection switch" "Buttons"; do
  [ "$(on_screen "content-desc=\"Add $kind\"")" = 0 ] && { adb shell input swipe 500 1700 500 700 500; sleep 1; }
  tap "Add $kind"; sleep 2
  check "the home screen offers to add: $kind" 0 "$(in_front)"
  adb shell input keyevent KEYCODE_BACK; sleep 1
done
adb shell am start -W --activity-clear-task -a "$PKG.ADD_RULE" -n "$PKG/.MainActivity" >/dev/null; sleep 1
check "the Add rule shortcut opens the form" 1 "$(on_screen 'text="Starts with"')"
# Opening Solace again, from the icon, the widget or a notification, must not leave a second one behind it.
copies() { adb shell dumpsys activity activities | grep -c "Hist .*$PKG/.MainActivity"; }
home; adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$PKG/.MainActivity" >/dev/null; sleep 1
check "one Solace after a shortcut and then the icon" 1 "$(copies)"
home; adb shell am start -W -f 0x34000000 -n "$PKG/.MainActivity" >/dev/null; sleep 1 # as the widget and notifications do
check "one Solace after the widget too" 1 "$(copies)"
check "Android knows the widget" 1 "$(adb shell dumpsys appwidget | grep -c -m1 "$PKG/.*StatusWidget")"
;;
store)
adb shell pm grant "$PKG" android.permission.READ_CONTACTS
# The images for the README and Google Play: few rules, sample numbers and a clean status bar.
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
adb shell settings put global sysui_demo_allowed 1
demo enter; demo clock -e hhmm 0900; demo notifications -e visible false
demo battery -e level 100 -e plugged false; demo network -e wifi show -e level 4 -e mobile show -e datatype none -e level 4
EXTRA_RULES='[{"type":"EXACT","value":"07700900123","end":"","active":true,"action":"BLOCK"},
  {"type":"PREFIX","value":"0845","end":"","active":true,"action":"SILENCE"}]' \
  ONLY_EXTRA=1 seed "$(flag contactRules false)$(setting unknown SILENCE)"; shot show-rules
home
incoming "sample: blocked" 07700900123 blocked
incoming "sample: silenced by a rule" 08451234567 rings
incoming "sample: blocked again" 07700900123 blocked
open_app; tap "Activity"; shot show-activity
tap "Settings"; shot show-settings
tap "Test a number"; tap "Phone number"; sleep 1; adb shell input text 08451234567; sleep 1
adb shell input keyevent KEYCODE_BACK; shot show-test # Back only closes the keyboard here
check "the number test names the rule that silences" 1 "$(on_screen 'Silenced: starts with 0845')"
adb shell input keyevent KEYCODE_BACK; sleep 1
tap "Rules"; tap "Unknown callers"; shot show-unknown; adb shell input keyevent KEYCODE_BACK; sleep 1
tap "Add rule"; tap "Starts with"; tap "Silence"; shot show-add-rule
adb shell input keyevent KEYCODE_BACK; sleep 1
dark; shot show-dark
adb shell cmd uimode night no
demo exit
;;
*) echo "Unknown part: $SUITE" >&2; exit 2 ;;
esac

finish
