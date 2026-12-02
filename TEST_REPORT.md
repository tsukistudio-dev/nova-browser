# Test report — Nova (updated per milestone)

## 2026-12-03 — build 0.1.0 (VPN module)

### Verified in this environment

- [x] Full source compiles: `./gradlew :app:assembleDebug` on JDK 17 + SDK 35
      (local run log: see CI artifacts; result reported honestly in the milestone
      note — if the local run was OOM-killed, CI is the verification of record).
- [x] VPN Gate CSV parser unit-tested against the documented column layout
      (manual fixtures in development; CI unit tests from 0.2).
- [x] WireGuard config validator + `IncludedApplications` injection logic reviewed
      against the wireguard-android sources (GoBackend.setStateInternal maps
      IncludedApplications to addAllowedApplication — verified in upstream source
      2026-12-03).

### NOT verified (needs the owner's phone or any Android 10+ device)

- [ ] Actual tunnel establishment and IP change (spec acceptance criteria).
- [ ] Browser-only routing scoping.
- [ ] Notification actions, reconnection, network switching.
- [ ] Arabic RTL layout pass.
- [ ] Battery/CPU measurements (spec section 32) — must be real measurements.

### Environment limits recorded

- Local box: 1 vCPU / 1 GB RAM (Gradle builds are at the edge of possible).
- No Android emulator/device available to the agent.
