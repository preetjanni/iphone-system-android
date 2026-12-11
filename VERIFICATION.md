# Verification — every control checked (hard rule: real or removed)

Status at handoff (2026-12-12): code complete locally, static checks pass
(all 17 required composable signatures present, no duplicate public names in
feature package, brace balance clean, manifest XML + workflow YAML parse).
CI build NOT yet run: GitHub repo creation is blocked for the connector
(403 "Resource not accessible by integration" on create_repository;
push_files 404 because repo does not exist). Repo must be created once via
the logged-in browser (github.com/new, name `iphone-system-android`,
public, no README), then snapshot-push this folder to `main`; CI then
builds, runs Rust tests, validates libiphone_core.so in APK, publishes
release. Not device-tested by builder.

## Control-by-control table
Legend: W = works directly in app, P = real route via Android system
panel/settings (Android 12 forbids direct toggle), X = not possible, removed/honest note.

### Home / status bar / dock
| Control | Action | Type |
|---|---|---|
| Status row time/battery/wifi/signal | Real values, tap or swipe-down opens Control Center | W |
| Clock widget | Real time/date, tap opens Clock | W |
| Calendar widget | Real date, tap opens Calendar | W |
| Battery widget | Real %, tap opens system battery settings | W |
| Storage widget | Real free GB (StatFs), tap opens system storage settings | W |
| Internal tiles (12) | Navigate to real screens | W |
| Installed app icons | Real icons, tap launches app | W |
| Long-press app menu | Open / App info / Add to folder / Uninstall (system) | W |
| Folder tile / overlay | Real stored folders, rename/delete, apps hidden from grid | W |
| App Library search + groups | Rust-ranked search, real categories | W |
| Spotlight search | Apps ranked + contacts (permission), tap dials/launches | W |
| Dock Phone/Safari/Camera | Internal real screens | W |
| Dock Messages | Opens phone's real default SMS app (no fake inbox) | W |
| Long-press empty area | Change/remove wallpaper (photo picker), Home settings | W |
| Page dots | Reflect real pager page | W |

### Control Center
| Airplane / Mobile Data / Wi-Fi / Bluetooth | Real state shown, tap opens Android system panel/settings | P |
| Torch | CameraManager.setTorchMode | W |
| Rotation lock | Settings.System, WRITE_SETTINGS grant route if needed | W |
| Do Not Disturb | NotificationManager filter, policy-access grant route | W |
| Brightness slider | Settings.System brightness, grant route if needed | W |
| Volume slider | AudioManager stream volume | W |
| Battery % | Real, charging state | W |
| Shortcuts Calculator/Camera/Clock/Photos | Navigate | W |

### App Store look
| Today/Games/Apps/Search tabs | Real switching, Rust catalog data | W |
| GET | Opens app's real Play Store page to install | W |
| OPEN | Launches installed app | W |
| Search | Local catalog filter + Play Store search intent | W |
| iPhone app install | Impossible on Android — honest note in UI | X |

### Camera
| Shutter photo/video, flip, flash cycle, zoom 1x/2x, tap-focus, thumbnail, close | CameraX real capture to MediaStore | W |
| PORTRAIT / PANO modes | Cannot do really here — removed, not faked | X |

### Browser (Safari look)
| Address/search, back, forward, reload, share, tabs (add/switch/close), bookmarks save/open/delete, desktop-site toggle, progress | Real WebView | W |

### Phone
| Keypad + call, backspace, contacts search/tap-call/long-press open, favorites (starred), recents (call log) | Real providers + ACTION_CALL/DIAL | W |

### Photos
| Library grid, albums, viewer swipe, video play/pause, share, delete (system request), info | Real MediaStore | W |

### Clock
| World clock real zones, add/delete city | W |
| Alarms add/on-off/delete, rings full-screen with sound+vibration, reschedules daily, survives reboot | W |
| Stopwatch laps, Timer countdown+ringtone (in-app, honest note) | W |

### Calendar
| Month grid, event dots/list (real calendar), add event insert, tap opens system calendar | W |

### Notes / Reminders / Voice Memos / Files / Calculator / Weather
| Notes create/edit/auto-save/search/delete | W |
| Reminders add/complete/delete, due notification | W |
| Voice Memos record/play/delete/share via MediaStore | W |
| Files browse real folders, open via MediaStore uri, delete with honest result | W |
| Calculator all keys, Rust-evaluated | W |
| Weather Open-Meteo real data, refresh, error state (never invented) | W |

### Lock screen / Settings
| Lock screen time/date/battery, torch + camera buttons, swipe-up unlock | W |
| Replacing secure keyguard (PIN/fingerprint) | Android forbids without root — device lock remains, honest note | X |
| Settings rows (Wi-Fi/BT/Airplane/Data/Notifications/Sound/Display/Battery/Privacy) | Real system settings | P |
| Wallpaper pick/remove, Lock screen on/off (overlay grant route), Default Home request (RoleManager), Permissions status/request, About (Rust version) | W |

### Messages clone
| Not built: SMS needs sensitive permissions + default-SMS role. Dock opens real SMS app instead. | X |
