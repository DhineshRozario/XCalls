# Security policy

## Supported versions

Fixes go into the newest release only. Please update before reporting a problem.

## Report a vulnerability

Please do not open a public issue. Email **contactdrexpo@gmail.com** with:

- what an attacker could do
- the steps to reproduce it
- the app version, phone model and Android or iOS version

Leave out real phone numbers. You will hear back once the report has been looked at, and again when a fix is
released. You will be credited if you want to be.

## What matters most here

- Reading saved rules, settings or call history from outside the app
- Making Solace block or silence a call that no rule or setting covers
- Any way for call data to leave the phone

How data is protected is described in the [design](docs/LOW_LEVEL_DESIGN.md) and the
[privacy policy](store/PRIVACY.md).
