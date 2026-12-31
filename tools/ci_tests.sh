#!/usr/bin/env bash
# Runs one group of tests on a GitHub emulator, then makes sure that the emulator really stops.
# Usage: ci_tests.sh rules | settings | pictures | update | screens, or one part of e2e.sh
touch tests-started # from here on, a failure is a real one
case "${1:?which group}" in
  rules) parts="rules alerts" ;;
  settings) parts="settings access" ;;
  pictures) parts="photos store groups" ;;
  update) parts="upgrade first-region exceptions" ;;
  screens) parts="app" ;; # the tests that need no calls
  *) parts=$1 ;;
esac
result=0
for part in $parts; do
  echo "=== $part, after $SECONDS s"
  if [ "$part" = app ]; then
    # Keeps "Pixel Launcher isn't responding" out of the pictures, as in e2e.sh. A crash of Solace still fails its test.
    adb shell settings put global hide_error_dialogs 1
    home_app=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1 | cut -d/ -f1)
    adb shell am force-stop "$home_app" # closes a message that is already there
    gradle -p android connectedDebugAndroidTest; code=$?; gradle --stop >/dev/null
    mkdir -p screenshots # made by HomeScreenTest and AppScreenTest
    find android/app/build/outputs \( -name 'widget-*.png' -o -name update-available.png -o -name '*schedule*.png' -o -name 'activity-*.png' -o -name 'large-text-*.png' \) -exec cp {} screenshots/ \;
  else bash tools/e2e.sh "$part"; code=$?; fi
  [ "$code" = 0 ] || { result=1; echo "FAILED  $part"; }
  [ "$code" = 3 ] && break # the emulator hangs, so the other parts cannot run
done
echo "=== done after $SECONDS s"
# The emulator sometimes confirms its shutdown and keeps running. The job would then wait until its time limit.
# The brackets keep pkill from finding this command itself.
setsid bash -c 'sleep 30; pkill -9 -f "[q]emu-system"; pkill -9 -f "[c]rashpad_handler"' >/dev/null 2>&1 </dev/null &
exit $result
