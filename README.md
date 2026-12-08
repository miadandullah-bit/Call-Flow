# Call Flow

Minimal Material You (Material 3) Android app for per-SIM call forwarding.

## Features
- Dashboard listing every active SIM: carrier, forwarding status, last operation + MMI code + result + time.
- **Enable forwarding**: enter the destination number, per-SIM or global flow, runs `**21*<number>#`.
- **Disable All Forwarding**: runs the exact MMI code **`##002#`** — never substituted.
- SIM selection respects the system outgoing preference: default SIM 1 / default SIM 2 auto-select; **Ask Every Time** (or unknown default) always shows a SIM picker and never executes before a choice.
- No fake success: a launched request is recorded as *Submitted / Pending Verification* with status **Unknown** until a reliable network confirmation exists. The other SIM is never touched.
- Per-SIM records are keyed by dynamic subscriptionId and ICCID hash — a replaced SIM starts fresh.
- Duplicate submissions are blocked while an operation is processing.

## Android reality check
Third-party apps cannot guarantee invisible background MMI execution or a result callback for `##002#` on every OEM. Call Flow uses `ACTION_CALL` with the selected SIM's `PhoneAccountHandle`, and falls back to a pre-filled `ACTION_DIAL` handoff (no manual typing). Verify on physical dual-SIM devices (Pixel, Samsung, Xiaomi dialers behave differently).

## Build
JDK 17 + Gradle 8.11.1: `gradle assembleDebug`, tests: `gradle testDebugUnitTest`. CI builds the APK on every push.

Permissions: `CALL_PHONE`, `READ_PHONE_STATE`, `READ_PHONE_NUMBERS`.
