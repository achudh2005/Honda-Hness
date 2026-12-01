# Master Test Cases (Modules A–O & Dual-Device Bluetooth Matrix)

> **Rule:** Never mark a case `PASS` unless actually executed on the target build/device. All unexecuted cases start as `NOT TESTED`.

## 1. Music Controller (Module B – P0)

| ID | Module | Feature ID | Priority | Preconditions | Steps | Expected Result | Actual Result | Status | Device | Build | Tester | Defect Link |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TC-B-01 | Music | B1–B4, B7–B9 | P0 | Notification Listener granted; Spotify playing | Open Music tab; tap Prev, Play/Pause, Next | Title, artist, album, artwork match Spotify; Prev/Pause/Next control Spotify within 1s; Prev button is equal-sized & visible | — | NOT TESTED | — | — | — | — |
| TC-B-02 | Music | B1–B4, B19 | P0 | Notification Listener granted; YouTube Music playing | Switch to YouTube Music; tap Prev, Play/Pause, Next | App chip shows YouTube Music; metadata & playback controls work with screen on & off | — | NOT TESTED | — | — | — | — |
| TC-B-03 | Music | B3 (Smart Prev) | P0 | Track > 5s elapsed; Smart Previous ON | Tap Previous Track once | App sends double-skip/seek+skip so player goes to previous song (app-dependent) | — | NOT TESTED | — | — | — | — |
| TC-B-04 | Music | B5–B6 | P0 | Active media session | Move volume slider; tap Vol-/Vol+; press phone hardware volume keys | System media volume changes and slider stays in sync | — | NOT TESTED | — | — | — | — |
| TC-B-05 | Music | B11–B13 | P0 | Track playing with known duration | Observe progress bar; drag seek bar | Progress advances smoothly while visible & playing; seeking updates position if supported | — | NOT TESTED | — | — | — | — |
| TC-B-06 | Music | B16–B17 | P1 | Mirror notification enabled | Lock screen while Spotify plays | Companion MediaStyle notification appears on lock screen with Prev/Play/Next | — | NOT TESTED | — | — | — | — |
| TC-B-07 | Music | B19–B22 | P0 | Listener access revoked or no music app open | Open Music tab | Access-needed banner or "No music playing" + "Open music app" shown; basic mode media keys work without crash | — | NOT TESTED | — | — | — | — |
| TC-B-08 | Music | B20 | P1 | Music playing; ad or session destroyed | Play ad on free tier / swipe away music app | Unsupported skip shows reason; state updates honestly to Paused/No session | — | NOT TESTED | — | — | — | — |

## 2. Bluetooth & Dual-Device Connection Matrix (Module J – P0)

*Run each case 3 times on real iQOO Neo 10 with Headset + Bike/Bike-like unit.*

| ID | Module | Feature ID | Priority | Preconditions | Steps | Expected Result | Actual Result | Status | Device | Build | Tester | Defect Link |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TC-BT-01 | Bluetooth | J1–J4 | P0 | Both devices paired; Bike unit & Headset labelled | Connect Bike unit first, then Headset | Connections panel shows both Connected within 3s; Bike unit undisturbed | — | NOT TESTED | — | — | — | — |
| TC-BT-02 | Bluetooth | J1–J4 | P0 | Both devices paired & labelled | Connect Headset first, then Bike unit | Connections panel shows both Connected within 3s | — | NOT TESTED | — | — | — | — |
| TC-BT-03 | Bluetooth | J4 | P0 | Both paired | Power on Bike unit & Headset simultaneously | Both reach Connected state cleanly without crash or wrong state | — | NOT TESTED | — | — | — | — |
| TC-BT-04 | Bluetooth | J4 | P0 | Both connected | Turn off / take Headset out of range while Bike stays connected | Headset shows Disconnected within 3s; Bike unit stays Connected | — | NOT TESTED | — | — | — | — |
| TC-BT-05 | Bluetooth | J4 | P0 | Both connected | Turn off Bike unit (ignition off) while Headset stays connected | Bike unit shows Disconnected within 3s; Headset stays Connected | — | NOT TESTED | — | — | — | — |
| TC-BT-06 | Bluetooth | J4 | P0 | Both connected | Disconnect both, then reconnect in reverse order | Both transition Disconnected -> Connected accurately | — | NOT TESTED | — | — | — | — |
| TC-BT-07 | Bluetooth | J1, J4 | P0 | Both connected | Toggle phone Bluetooth OFF then ON from Quick Settings | Status shows Phone Bluetooth OFF, then updates as devices reconnect | — | NOT TESTED | — | — | — | — |
| TC-BT-08 | Bluetooth | J4 | P0 | Both connected | Toggle Airplane mode ON then OFF | Clean transition to Disconnected and back to Connected without crash | — | NOT TESTED | — | — | — | — |
| TC-BT-09 | Bluetooth | J4, B17 | P0 | Both paired; auto-reconnect enabled | Reboot phone; wait for devices to reconnect; open app | Notification listener & BT monitoring rebind; both devices show Connected | — | NOT TESTED | — | — | — | — |
| TC-BT-10 | Bluetooth | J4 | P0 | Both connected | Force-stop app from Android settings, then reopen | App immediately displays accurate Connected state for both devices | — | NOT TESTED | — | — | — | — |
| TC-BT-11 | Bluetooth | J4 | P0 | Both connected; app backgrounded | Turn screen off for 30 minutes, then resume app | Status matches real device connection state on resume | — | NOT TESTED | — | — | — | — |
| TC-BT-12 | Bluetooth | J4, Sec 1.3 | P0 | iQOO battery optimizations exempted; Battery Saver ON | Background app, disconnect/reconnect headset | Status updates and notifications still arrive reliably | — | NOT TESTED | — | — | — | — |
| TC-BT-13 | Bluetooth | J6 | P0 | Fresh or granted state | Deny `BLUETOOTH_CONNECT`, revoke while running, then re-grant | No crash; permission banner shown; recovers without app restart | — | NOT TESTED | — | — | — | — |
| TC-BT-14 | Bluetooth | J3, J4 | P1 | Device labelled as Bike unit | Unpair device in Android Settings while app is open | App handles missing bonded device gracefully without crash | — | NOT TESTED | — | — | — | — |
| TC-BT-15 | Bluetooth | J4 | P0 | Two headsets paired | Rapidly connect/disconnect headset 5 times in 10s (flapping) | Debounced UI updates; zero crashes, zero notification spam | — | NOT TESTED | — | — | — | — |
| TC-BT-16 | Bluetooth | J2–J3 | P1 | HFP-only / A2DP-only / LE Audio / unnamed device | Connect each device type | Displays available profiles/name safely without crashing on null name | — | NOT TESTED | — | — | — | — |
| TC-BT-17 | Bluetooth | B18, J5 | P0 | Headset + Bike unit connected | Play Spotify to Headset while Bike unit connected; tap Prev/Next/Play | Music plays on Headset; controls work; Bike unit unaffected | — | NOT TESTED | — | — | — | — |
| TC-BT-18 | Bluetooth | C9, D2, J5 | P0 | Music playing on Headset | Trigger Voice Assistant TTS or Navigation prompt | TTS heard on Headset; music ducks then restores | — | NOT TESTED | — | — | — | — |
| TC-BT-19 | Bluetooth | K1–K4, B20 | P0 | Music playing on Headset; Call Info ON | Receive incoming phone call | Audio routes to Headset; music pauses; call info shown; no forced resume after call | — | NOT TESTED | — | — | — | — |
| TC-BT-20 | Bluetooth | K1–K4, J5 | P0 | Bike unit + Headset connected | Receive incoming call | No duplicate/lost audio; app state remains accurate | — | NOT TESTED | — | — | — | — |
| TC-BT-21 | Bluetooth | J5, B18 | P0 | Music playing | Switch audio output using Android Media Output Switcher mid-song | Active audio route label updates within 3 seconds | — | NOT TESTED | — | — | — | — |
| TC-BT-22 | Bluetooth | J8 | P1 | Headset connected | Tap "Play test sound"; test Yes & No flows | Tone plays on active route; "No" displays troubleshooting advice | — | NOT TESTED | — | — | — | — |
| TC-BT-23 | Bluetooth | B5–B6, J8 | P0 | Headset connected | Change volume via headset buttons, phone buttons, and app slider | All three stay synchronized | — | NOT TESTED | — | — | — | — |
| TC-BT-24 | Bluetooth | E1, B18, J4 | P0 | Ride tracking + Music + BT active | Record ride for 45 minutes with screen off | Continuous GPS points with no gaps; BT status remains accurate | — | NOT TESTED | — | — | — | — |
| TC-BT-25 | Bluetooth | Sec 3 | P0 | Honda RoadSync running + Bike unit paired | Run Honda RoadSync and Companion simultaneously | Zero conflict, zero connection drop, Bike unit unaffected | — | NOT TESTED | — | — | — | — |

## 3. Ride Tracking & Data Safety (Module E – P0)

| ID | Module | Feature ID | Priority | Preconditions | Steps | Expected Result | Actual Result | Status | Device | Build | Tester | Defect Link |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TC-E-01 | Rides | E1–E8 | P0 | Location & Notification permissions granted | Start ride, walk/ride 500m+, Pause, Resume, Stop & Save | Foreground notification updates; pause excluded from duration; GPS distance within expected range | — | NOT TESTED | — | — | — | — |
| TC-E-02 | Rides | E4 | P1 | Active ride < 100 m | Tap Stop | Prompts "Short Ride (< 100 m): Save or Discard?" | — | NOT TESTED | — | — | — | — |
| TC-E-03 | Rides | Sec 1.3 #4 | P0 | Ride in progress | Force-kill app process, relaunch | App prompts "Your ride was interrupted. Last saved point at HH:MM" with Save/Discard | — | NOT TESTED | — | — | — | — |
| TC-E-04 | Rides | E9–E10, E16, E20 | P1 | Completed ride with >20 points | Open Ride Details | Polyline preview, speed-over-time chart, GPS stats, editable notes render cleanly | — | NOT TESTED | — | — | — | — |
| TC-E-05 | Rides | E12–E15 | P1 | Multiple completed rides | Switch Day / Week / Month / Year on Rides screen | Bar chart and total GPS distance update per period | — | NOT TESTED | — | — | — | — |
| TC-E-06 | Rides | E17–E18 | P0 | Completed ride with pause segment | Export CSV and Export GPX via SAF | Valid CSV rows and GPX 1.1 with multiple `<trkseg>` blocks saved | — | NOT TESTED | — | — | — | — |
| TC-E-07 | Rides | E19 | P1 | Completed ride | Delete ride and confirm | Ride and cascade `RideLocation` rows removed | — | NOT TESTED | — | — | — | — |

## 4. Backup, Restore & Data Management (Module O – P0)

| ID | Module | Feature ID | Priority | Preconditions | Steps | Expected Result | Actual Result | Status | Device | Build | Tester | Defect Link |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TC-O-01 | Settings | O13–O14 | P0 | Rides, fuel, profile data present | Create `.zip` backup; clear data / fresh install; restore `.zip` | Summary shown; safety backup created; app restarts with all data intact | — | NOT TESTED | — | — | — | — |
| TC-O-02 | Settings | O14 | P0 | Corrupt or non-backup `.zip` | Attempt restore | Fails gracefully with readable error; existing data untouched | — | NOT TESTED | — | — | — | — |
| TC-O-03 | Settings | O16 | P0 | Data present | Delete ALL data (type `DELETE`) | Database tables & encrypted documents emptied cleanly | — | NOT TESTED | — | — | — | — |

## 5. Maintenance, Fuel, Expenses & Notifications (Modules G, H, I, K – P1)

| ID | Module | Feature ID | Priority | Preconditions | Steps | Expected Result | Actual Result | Status | Device | Build | Tester | Defect Link |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TC-G-01 | Maintenance | G5–G16 | P1 | Notifications granted | Tap "Check Now"; tap "Mark Done" on notification | Due reminder posts notification; Mark Done creates MaintenanceRecord & linked Expense | — | NOT TESTED | — | — | — | — |
| TC-H-01 | Fuel | H1–H8, H14 | P1 | None | Add 2 full-tank fills (1000 km & 1360 km, 9 L total); export CSV | Mileage = 40.0 km/l; synced `Petrol` expense created; CSV valid | — | NOT TESTED | — | — | — | — |
| TC-I-01 | Expenses | I1–I10 | P1 | Fuel & Service records exist | Open Expenses; tap linked record; add manual expense; export CSV | Totals equal visible records (no double-counting); linked item shows "Open source" | — | NOT TESTED | — | — | — | — |
| TC-K-01 | Notifications | K1–K9 | P1 | Notification permission granted | Open Calls & Notifications; tap "Send Test Notification" | Test notification arrives on maintenance channel | — | NOT TESTED | — | — | — | — |

## 6. Navigation, Voice, Home, Profile, Trips, Documents, Analytics & General Settings (P1/P2)

| ID | Module | Feature ID | Priority | Preconditions | Steps | Expected Result | Actual Result | Status | Device | Build | Tester | Defect Link |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TC-C-01 | Navigation | C1–C16 | P1 | Location granted | Search destination; long-press Home chip; tap "Start in Google Maps" | Saved place works; Google Maps launches with `mode=l`; missing-key banner shown if no key | — | NOT TESTED | — | — | — | — |
| TC-C-02 | Navigation | Safety | P0 | Moving > 10 km/h | Attempt to type in search box | Search input disabled with "Stop safely to search" | — | NOT TESTED | — | — | — | — |
| TC-D-01 | Voice | D1–D8 | P1 | Mic permission granted | Tap Mic; speak "Play music", "Start ride", "Where am I"; test manual buttons | Music/location execute; Start ride asks confirmation; mic released immediately | — | NOT TESTED | — | — | — | — |
| TC-A-01 | Home | A1–A19 | P1 | Profile & settings saved | Open Home; enter Edit dashboard; reorder & hide a card; restart app | All visible cards show real data; order & visibility persist | — | NOT TESTED | — | — | — | — |
| TC-F-01 | Profile | F | P1 | None | Pick photo, set registration + mask toggle, update odometer, enter lower reading | Photo saved privately; mask works; lower reading prompts correction confirm | — | NOT TESTED | — | — | — | — |
| TC-L-01 | Trips | L1–L11 | P2 | None | Create trip with 3 stops, favourite it, export GPX, share text | Trip saves, filters by favourite, exports valid GPX waypoints | — | NOT TESTED | — | — | — | — |
| TC-M-01 | Documents | M1–M7 | P1 | None | Import PDF & image, view with PdfRenderer, enable lock, share, delete | Encrypted in app-private dir; previews cleanly; lock prompts; delete removes file & row | — | NOT TESTED | — | — | — | — |
| TC-N-01 | Analytics | N1–N14 | P2 | Completed rides & expenses exist | Open Analytics; export CSV | Numbers match Ride/Fuel/Expense totals; manual odometer shown separately | — | NOT TESTED | — | — | — | — |
| TC-O-04 | Settings | O1–O3, O10–O12, O17–O19 | P1 | None | Switch Dark/Light/System, km/mi, INR/USD, Rider Name | Theme & units update immediately and persist across restarts | — | NOT TESTED | — | — | — | — |
