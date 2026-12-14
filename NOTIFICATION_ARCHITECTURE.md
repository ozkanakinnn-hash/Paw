# Phase 2 notification architecture

- AlarmManager schedules a single rolling inexact RTC_WAKEUP alarm.
- CareReminderReceiver re-evaluates real plans, recorded completions and recent
  delivery keys; it reschedules on reboot, updates and system time/time-zone changes.
- The device notification permission and app notification state are checked before
  delivery. Notification categories use individual channels.
- A stock threshold entered by the owner may trigger a local low-stock notification.
  Delivery is deduplicated per product/pet/unit until inventory is replenished.
- The notification opens the relevant pet's dashboard. No dose is marked as given
  without an explicit app action. Notification titles avoid medical identifiers.
- No exact alarm entitlement, network permission, push provider or background
  location permission is used. Android may delay or suppress reminders. Force
  stop and OS power policies cannot be bypassed; this app is not a medical alarm.
- GPS sessions run only when explicitly started/resumed. Foreground service records
  route and distance locally, and stops on pause, finish or pet removal.
- Remaining: direct snooze/actions, expanded category preferences and device validation.
