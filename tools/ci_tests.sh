#!/usr/bin/env bash
# Runs one part of the emulator tests on GitHub, then makes sure that the emulator really stops.
# Usage: ci_tests.sh screens | forms | <a part of e2e.sh>
suite=${1:?which part}
tests=-Pandroid.testInstrumentationRunnerArguments
case "$suite" in
  # The tests that need no calls: AppScreenTest, and all others.
  screens) gradle -p android connectedDebugAndroidTest $tests.class=io.github.dhineshrozario.xcalls.AppScreenTest ;;
  forms) gradle -p android connectedDebugAndroidTest $tests.notClass=io.github.dhineshrozario.xcalls.AppScreenTest ;;
  *) bash tools/e2e.sh "$suite" ;;
esac
result=$?
# The emulator sometimes confirms its shutdown and keeps running. The job would then wait until its time limit.
# The brackets keep pkill from finding this command itself.
setsid bash -c 'sleep 30; pkill -9 -f "[q]emu-system"; pkill -9 -f "[c]rashpad_handler"' >/dev/null 2>&1 </dev/null &
exit $result
