# Android device acceptance — Phase 2

Automated code and SQLite tests do not establish OS-level behavior.

- [ ] Install the latest debug APK and upgrade a Phase 1 database without losing profiles.
- [ ] Create two pets; check that plans, photos, history, calendar and stock do not mix.
- [ ] Add a vaccination, medicine plan and vet entry; edit, archive and delete.
- [ ] Complete and undo a scheduled dose; repeated taps must not duplicate it.
- [ ] Add stock, record feeding, edit/reverse feeding, check low-stock threshold.
- [ ] Record water, weight and activities; check units, history and graphs.
- [ ] Add and remove a picked photo; cancel selection; verify no unnecessary storage permission.
- [ ] Create daily/weekly/monthly/custom-day plans, including month end / leap day.
- [ ] Deny and grant notification permission; disable a channel; add/remove a plan.
- [ ] Reboot; change timezone and clock; check no stale/duplicate alarms.
- [ ] Start a GPS walk, deny permission, use manual entry, grant permission, pause and resume.
- [ ] Walk with the screen off; check ongoing notification and route/distance; finish.
- [ ] Verify GPS disabled, approximate location and process-kill recovery behavior.
- [ ] Delete a pet during an active walk; check route and pending alarms are removed.
- [ ] Remove all local data; check photos, records, routes and onboarding reset.
- [ ] Confirm 10 languages, light/dark modes, 320dp screens, large text and tablets.
