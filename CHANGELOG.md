# Changelog

## [1.10.20-beta] - 2026-12-21

### Megaphone
- Reduce feedback by replacing automatic amplification with fixed mic gain. Normal uses 4×, High 4.5× and Max 5×. Speech may sound quieter than in previous versions.
- Use smaller audio blocks and request low-latency playback. Tested with simulated feedback. In-car results may vary.
- เริ่มใช้โทรโข่งที่ระดับปกติ หากได้ยินเสียงสะท้อนหรือเสียงหอน ให้ลดระดับเสียงลง

## [1.10.19-beta] - 2026-12-10

### Support 7xDash
- **Thai QR Payment card.** The PromptPay QR now sits on a Thai QR Payment style card: a navy header with the official Thai QR logo, the PromptPay badge, the QR, and "พร้อมเพย์ · PromptPay" under it. The card stays white and navy in dark theme. The QR itself is unchanged.
- **New thank-you text** above the card, in English and Thai: "Enjoying 7xDash? ☕ Buy the developer a coffee! These days, AI tokens run out faster than coffee 😂"

## [1.10.18-beta] - 2026-12-10

### Support 7xDash
- **Support popup.** A PromptPay QR to buy the developer a coffee, in English and Thai. It shows only the QR and "PromptPay"; scan it with any Thai bank app.
- **Orange "Support" button** at the top right of the home clock card and the Settings card, and a "Support 7xDash" row in Settings under About & credits.
- **A gentle reminder.** The popup shows by itself at most once every 7 days, never on the first day, and never while driving, recording or with another window open. "Don't show again" turns the reminder off; the buttons keep working.

## [1.10.17-beta] - 2026-12-09

### Dash panel
- **Battery colours.** Green above 20%, yellow from 11% to 20%, red at 10% and under (was green from 50%, red at 20%). The floating battery pill uses the same colours.

## [1.10.16-beta] - 2026-12-09

### Light Studio on 7x-dash
- **Same as 1.10.15-beta on the car.** Adds a check that Stargate frames from the web are read dot for dot as the page drew them (460 hex characters a frame, four dots each), so a later change cannot break designs sent from 7x-dash without the build failing.

## [1.10.15-beta] - 2026-12-09

### Light Studio on 7x-dash
- **Make Stargate designs and DRL patterns on the web and play them on the car.** On 7x-dash, Car settings › Light Studio lists the designs and patterns on the car and the ready-made ones, and plays, saves and deletes them on the car: Stargate designs on the curtain, DRL patterns on the day lights front and back. A DRL pattern plays only in P. Stargate text is written in the car's own letters. Designs can also be made from a GIF, and shared as .7xlight files.
- Car settings on 7x-dash shows only Light Studio for a car on 7xDash; the other settings need 7xbox.

## [1.10.14-beta] - 2026-12-08

### Stargate light curtain
- **One button turns a design on and off.** The shortcut action is now **Stargate on / off**: press a sticker, button or Macro pad key once to show its design on the curtain, press it again to stop it and give the curtain back to the car. If another design is showing, the press switches to this one. **Stop Stargate** is no longer offered when picking an action; buttons that already have it, and buttons set to the old Play on Stargate, keep working.

## [1.10.13-beta] - 2026-12-08

### Stargate light curtain
- **Sends the car's own picture format.** 7xDash handed the car's light show service 1840 bytes, row after row, each 0 or 255, with "230, 8" as if they were the picture's size. The service reads those numbers as the frame count and the picture number, needs 1841 bytes (230 × 8 dots, a column of 8 at a time from the left, top dot first, each 0 to 15, then the logo lamp), and stopped on the short frame, so the curtain stayed dark. Now each picture is sent exactly as the car's own Draw and Say hello screens send it.
- **The picture stays up.** The current frame is sent again every 80 ms, as the car's own screens do, for a still and for an animation, until Stop. Stop clears the curtain at once.
- **No car show first.** 7xDash no longer previews one of the car's light shows before drawing by default; that show fought the dots. Old saved test settings are ignored, and the car test offers only **Car** and **Car, mirrored** (use mirrored if text comes out backwards).

## [1.10.12-beta] - 2026-12-05

### Remote view
- **Live view in the car's log.** Each watch from 7x-dash now leaves a few lines in the logs the car sends (Settings › Send logs): which camera, whether the cameras could be used, how the picture is made (GPU, screen or stills), the first picture and how long it took, or "no picture after 10 s" with why (camera not open, taking a photo, …), the main screen brought up, retries, and the watch's end. Read them on 7x-dash under **Car log › Live view**.

## [1.10.11-beta] - 2026-12-05

### Remote view
- **Live view from the web no longer spins on "Starting…"** with the outside cameras: watching camera 1–4 or All now opens the outside camera by itself. Before, the picture only came while the camera screen was open on the car or recording was on. The camera closes again shortly after you stop watching.
- **Live view after 7xDash started in the background** (for example when the car wakes): Android gives such an app no camera until its screen has been shown once. When someone starts watching then, 7xDash opens its main screen briefly so the cameras can be used, as it already does before recording. Not while the car's screen is dark. Needs 7xDash's accessibility service on; the car's screen may stay on 7xDash.

## [1.10.10-beta] - 2026-12-04

### Stargate light curtain
- **Register as, in the car test** (bottom of the Stargate page): the name 7xDash gives the car's light show service. On cars where 7xDash runs inside a container app, the car sees the calls coming from that app, and the service may turn down a name that is not the caller's; that would explain the service stopping about a second after every send. **Container** gives the container's own name (shown on the button), **Do not register** skips it. Try HELLO 7X with each.
- The Stargate log says with every send how the car sees 7xDash: its user, where its data is kept, its process, and the container it runs in, if any.

## [1.10.9-beta] - 2026-12-04

### Stargate light curtain
- **Seven more formats to try in the car test**, 13 in all, the likelier ones first: Rows and Columns with 1 for a lit dot instead of 255; Row bits low bit first; Row bits with each row on whole bytes (232 B); Column bits with the top dot as the high bit; RGB (5520 B); RGB565 (3680 B). They are guesses at what the car's light show service reads. The choices now sit four to a row.
- The car test's help says how to use it: pick a byte order, send HELLO 7X, wait about 10 seconds, try the next.

## [1.10.8-beta] - 2026-12-04

### Stargate light curtain
- **Two more formats in the car test** (bottom of the Stargate page, Byte order): **Colour (7360 B)**, a full-colour picture with 4 bytes per dot, and **PNG picture**, the dots as a picture file. The car's light show service stops about a second after 7xDash hands over its 1840 bytes; if it wants a bigger picture, one of these should keep it running. The Stargate log says after each send whether the service is still alive.
- **HELLO 7X in the car test**: a test picture with words across the curtain, first in the row of test buttons. The other tests light one dot, one column or one row, which is easy to miss.

## [1.10.7-beta] - 2026-12-04

### Megaphone
- **Louder, by itself**: the megaphone now raises a quiet voice towards a steady loud level, up to 4 times more than before, whichever mic the car gives (on the 7X it peaks at a few percent of full scale). It only learns while you speak, so the echo between words is not raised. The volume slider still turns it down.
- **Mic boost** (Settings → Megaphone, under the volume): Normal, High or Max, louder still on top. Turn it back down if it echoes or howls.

### Battery
- **Battery on its own** (Settings → Floating windows → Battery, off by default): a small pill over any app with the car's battery percent and the same green, yellow and red battery as on the Dash panel. Drag to move, pinch to resize, push to a side to tuck it away; tap to open 7xDash. While the whole Dash panel is up the pill steps aside, since the panel shows the battery after its clock; it comes back when the panel is minimized or closed.
- **Minimized Dash panel**: the small pill now shows the battery under the speed too.

### Stargate light curtain
- **Watches the car's light show service after each send**: for 5 seconds after a still picture, or from an animation's first frame, 7xDash notes whether the service stops and how many milliseconds after the send. It has stopped about a second into every animation on the car; for a still 7xDash let go at once and never saw it. A stop is shown on screen and written to the Stargate log and Send logs.
- **The car's own crash lines**: when the service stops, 7xDash reads the head unit's recent log lines about the light show service and crashes into the Stargate log and Send logs, so the reason can be seen. On a head unit that does not let apps read its log, the log says so.

## [1.10.6-beta] - 2026-12-04

### Dash panel
- **Battery percent** after the clock, with a small battery filled to match: green from 50%, yellow from 21%, red at 20% and under. It is the car's own figure; it stays hidden until the car reports it.

## [1.10.5-beta] - 2026-12-03

### Stargate light curtain
- **A different way of signing in to the car's light show service**: it signs in with the service's own handle instead of one of 7xDash's, and gets the player and the car's shows before switching the player on. The curtain still did not light, even for a still picture.

## [1.10.4-beta] - 2026-12-03

### Megaphone and announcements
- **The megaphone and Record hear you again**: on the 7X the car's voice-call mic opens but stays silent outside a phone call, so 1.10.2 sent nothing. Each mic input is now listened to for half a second first, and one that hears nothing at all is skipped: the voice-call mic, then the voice-recognition mic, then the plain mic. Which one was used, and its level, is in the black box and in Send logs.

### Stargate light curtain
- **Animations run at 200 ms a frame at the fastest**: at 100 ms the car's light show service stopped after about 10 frames. Faster designs play at 200 ms.

## [1.10.3-beta] - 2026-12-03

### Stargate light curtain
- **Any gear**: Send, hold and animations no longer check the gear, and an animation no longer stops when the car leaves P. The car's own light show service decides when the curtain may light. The gear is still written in the Stargate log.
- **Stargate lab and Button lab send in any gear**: Send to a car setting still asks first, but no longer needs P. The gear is written with each send in the black box.

## [1.10.2-beta] - 2026-12-03

### Megaphone and announcements
- **Less echo from the mic**: the megaphone and Record now ask for the car's voice-call mic first, which runs the head unit's own echo canceller, noise suppressor and de-reverb before 7xDash hears it, and keep its automatic gain off so the echo is not pumped back up between words. When that mic will not open they use the plain mic as before. Which one opened is in the black box and in Send logs. Re-record older phrases to get it.
- **Play inside the car works again**: tapping Play on an announcement or a recording now asks the car for the media channel while it plays (as AirPlay does), so it is heard on the cabin speakers instead of playing silent. Music pauses for it and comes back after. Holding Play for the outside speaker is unchanged.

## [1.10.1-beta] - 2026-12-03

### Logs
- **Send logs to 7xDash** (Settings → System, on by default): warnings, errors with their stack traces, crashes and Stargate steps go to the 7xDash server as they happen and are kept 14 days, so a problem on the car can be looked at without adb. The setting shows this car's id. Turn it off to stop sending. Lines wait while the car is offline; a crash is sent on the next start.
- **Stargate log**: every send is written to its own file with the settings used, each call to the car's light show service and what came back, the first frame's bytes, and any error with its stack trace. It is in Diagnostics (section 9.2).

### Stargate light curtain
- **Errors are shown**: a send that fails says why on screen, from the page, a button, the Macro pad or an automation: not in P, no light show service, no car show to start, the service not answering or dropping out, an animation that stopped. The same message is not repeated within 10 seconds.
- **Sends when the gear is not known**: it was refused with "Only in P (gear unknown)" whenever the head unit had not reported the gear. Now only D, R and N stop it; an animation still stops when the car leaves P.
- **A call the car ignores is an error**: it used to say Painted when the light show service did not take the call.

## [1.10.0-beta] - 2026-12-03

### Stargate light curtain
- **Stargate page**: on the side rail, between AirPlay and Settings, only on cars that have the car's light show app. It opens in place, like Settings. It shows what is on the curtain now, then your designs and the ready-made ones as cards with a moving preview. Tap a card to edit it, **Send** to show it on the curtain now, **⋮** to duplicate or delete. Only in P.
- **Editor**: each design opens on its own screen. Change the name at the top. Changes save by themselves (Saving… / Saved ✓), so going back never loses anything; changing a ready-made design saves your own copy. Undo and Redo, and **Send to car** at the top.
  - **Draw**: a zoomed-in grid of the curtain's 230 × 8 dots. Touch and drag with Pen or Eraser; touch the preview, or use the slider, to move along the curtain. Invert and Clear.
  - **Text**: type one line onto the frame in five sizes, with ♥ ★ ◆ ·. **Make it scroll** turns it into an animation that slides across.
  - **Frames**: tap a frame in the strip to draw on it, **+ Frame** adds a copy after it, Duplicate, Delete, and move a frame left or right. Play it on the preview at 100 to 800 ms a frame.
- **On the car**: an animation plays until Stop and stops by itself when the car leaves P. **Hold** paints a still picture again every 35 seconds so the car keeps it.
- **Play on Stargate** and **Stop Stargate** actions, under Lights, for buttons, stickers, the Macro pad and automation. Picking Play on Stargate lists your designs and the ready-made ones, each with its name and a moving preview; the button then shows the design's name.
- **Ready-made designs**: arrows running left and right, rolling wave, scanner, twinkle; still arrows, wave, hearts, stars, sparkle, bars, checker, frame and all on.
- **Car test** (folded at the bottom of the page): how the car reads the dots is not known yet. Choose a byte order and what happens before the dots, then send the test patterns (first dot, left column, top row, left half) to find the right one.

## [1.9.10-beta] - 2026-11-22

### HUD
- **HUD status card**: an always-on card on the HUD with recording (REC and time, starting, waiting for cameras, stopped and why), cameras, USB stick, the last instant capture, announcements and the clock. Each line can be switched on or off; the card is dragged into place on a HUD preview. Needs no overlay permission.
- **HUD menu**: HUD notifications and the status card have their own section in Settings.
- **Blind spot on the HUD**: works without the overlay permission or accessibility. It stays above every other HUD window, and HUD notices wait while it shows. When the centre screen can't draw, the HUD gets the main window.
- **Super mirror and Both mirrors on the HUD**: start without the overlay permission or accessibility.

### Floating windows
- **Picture-in-picture removed**: it didn't work on the car. Without the overlay permission, centre-screen windows use the accessibility service.
- **No more settings pages at start**: 7xDash no longer opens the overlay or accessibility settings by itself when it starts.

### Dim
- **Other ways to dim (test)**: system brightness, Android Extra dim, the car's display brightness and a dark floating window, each switched on and off from the Dim settings, for cars where the dim shade can't open.

### Screen probe
- **Main screen floating window test**: checks whether a small window can open over other apps without the overlay permission.

### Instant capture
- **Copy to USB fixed**: clips were cut but never copied ("copy failed … .part (0 KB)"); the finished clip is now the one copied.

### Removed
- YouTube and Netflix buttons and shortcuts, DRM lab, Download apps to USB, Netflix and YouTube lab.

### Other
- All screens are marked safe to show while driving (`distractionOptimized`).

## [1.9.9-beta] - 2026-11-22

### Car library
- **7X overseas head units**: the car library there is built into the system with every member hidden, so 7xDash saw an empty `Car` and vehicle signals, car lights and car automations never connected. 7xDash now lifts that block for the ECARX library only.
- **Other ways to build the car object**: when the head unit has no `Car.create(Context)`, 7xDash tries the library's other factories and constructors.
- **Diagnostics**: the black box records whether the block was lifted, where `Car` was loaded from, and each way of building the car object it tried. Car and vehicle-signal log lines are now in English.

## [1.9.8-beta] - 2026-11-20

### Car library
- **ECARX on a Store install**: when the head unit's car library is not on the app's class path, 7xDash loads that jar from the head unit itself. Car lights and the new inventory show the loader line (`loaded …`, `no ecarx jar`, or `not readable`). A write the car refuses still says so. Nothing is downloaded.

### Floating windows
- **Centre screen**: overlay, then the accessibility service, then picture-in-picture. Dash panel, macro pad, dim, gauges, navigation float, AirPlay and the browser float follow that order. Picture-in-picture is one window; the app sets only the aspect ratio.
- **HUD**: a HUD-only window no longer waits for the overlay permission. It uses a presentation on the HUD display.

### Developer options
- **Files this app can see**: this app's own folders, with each file's Unix mode and user and group ids. Pick a file to see its name and size. Tap an apk to choose an installer that already handles apks.
- **Permissions and libraries**: every permission this app declares (granted or not, and the protection level) and the shared and native libraries it can load.

## [1.9.7-beta] - 2026-11-19

### Floating windows on the car
- **No more "Grant the overlay permission first" on the car**: the head unit has no page to allow showing over other apps, so every floating window was refused. When that permission is missing, floating windows (Dash panel, gauges, mirrors, blind spot, navigation, HUD notices, messages and the rest) now open through 7xDash's accessibility service instead. The accessibility service must be on (it switches itself on once WRITE_SECURE_SETTINGS has been granted over ADB); the first tap after it starts can still show the message.
- **Installs on the car**: camera, Bluetooth, GPS and other hardware are no longer required, so the car's installer doesn't refuse the app.

### Netflix and YouTube
- **Android TV builds** of Netflix and YouTube open from the cards too.
- **Cards always shown**: a tap says when the app can't be found. Diagnostics → Video apps lists what was found.

## [1.9.6-beta] - 2026-11-17

### Netflix and YouTube
- **Netflix and YouTube cards on Home**: tap to open the app in a floating window on the right (on head units with floating windows; split screen or full screen where those are all there is). Each card shows only when its app is installed.
- **YouTube** opens Google's app, or the first installed of ReVanced, SmartTube, NewPipe, LibreTube and YouTube for Android TV.
- **Shortcut actions**: "Netflix in a floating window" and "YouTube in a floating window", for the Macro pad and steering keys.

### Navigation
- **No more crash with microG**: on head units where microG's map can't draw (a part of its maps package missing), the app crashed on the first route line. Now the map switches to TomTom's on the spot, and that microG version isn't tried again. Navigation settings → Map says when this is why the map is TomTom's; turn "Google map when available" off and on to try again.

## [1.9.5-beta] - 2026-11-17

### Navigation
- **Google's map where the head unit has Google Play services or microG**: the full screen, the floating window and the HUD draw Google's map; routes and search still come from TomTom. Without Play services or microG it stays TomTom's map.
- **Falls back by itself**: a Google map that fails or isn't up within 8 seconds gives way to TomTom's map in the same place, until the app restarts.
- **Google map when available**: Navigation settings → Map; turn it off to keep TomTom's map. It says whether Google was found.

### Floating windows
- **Open an app in a window**: Settings → Floating windows. Tap any app to open it in a floating window on the right where the head unit has floating windows, else in split screen beside 7xDash, else full screen with a note that the head unit allows neither. The top line says which this head unit allows.

## [1.9.4-beta] - 2026-11-17

### Gauges
- **Three round gauges**, like a car-scanner app: a 270° dial with a needle, the number and unit, a red zone, and a white notch where the needle has gone furthest. Settings → Floating windows → Gauges.
- **Choose what each shows**: speed, throttle, brake, G-force (worked out from the speed), steering angle, battery, range, battery temperature, outside and cabin temperature. Tap a gauge to change it.
- **Under the Dash panel**, as wide as it, with the Macro pad under the gauges. They hide when the panel is minimized.
- **Gauges only**: turn off the Dash panel and the gauges float on their own, with the panel's buttons (surround photo, instant capture, Super mirror, open 7xDash along the bottom; minimize, record, dim and quit on the right). Move, pinch and dock them like the panel; minimize folds them to the buttons.

### Settings
- **Browser and Netflix while driving** moved from Floating windows to Interface.

## [1.9.3-beta] - 2026-11-16

### Megaphone
- **Less echo in hold mode.** The outside speaker no longer feeds back into the cabin mic: the mic uses the car's echo canceller and noise suppressor where it has them, only the voice band goes out (no rumble or hiss), the sound drops 24 dB a moment after you stop talking so the echo cannot keep going round, and loud words are rounded off instead of crackling.

### Announcements
- **Pitch for your own recordings**, separate from speed: higher or lower without getting faster or slower. Built-in sounds still play like a tape.

## [1.9.2-beta] - 2026-11-16

### Equalizer
- **Tone and dynamics** under the faders: Bass, Treble, Loudness, Compressor (night mode), Pre-amp and left/right Balance. Tap a value to reset it. They apply on top of every preset.
- **More presets**, in two rows: Flat, Natural, Warm, Vocal, Bass, Live, V-Shape; and Rock, Pop, K-Pop, Hip-hop, Jazz, Classical, Dance, Acoustic, Electronic, Podcast.
- **The real response is drawn over the faders** as a smooth line, bass, treble and loudness included.
- **Live spectrum** behind the faders (needs the microphone permission; it only reads levels, nothing is recorded). Some head units do not share one.
- **Hold A/B** to hear the music untouched; let go for the EQ.
- **Floating EQ** over any app: on/off, presets, bass, treble and A/B. Drag it by its title.
- Double-tap a fader for 0 dB. Hold a My preset to rename it.

### Announcements
- **Speed and pitch for each announcement**, with a Play preview. Your own recordings and the built-in sounds play like a tape: faster is also higher.
- **Choose a voice** for English phrases: Standard, or a man or woman, deeper and older to lighter and younger (needs the English voice download).
- **Play checks it inside the car** on the normal speakers; hold Play to hear it on the outside speaker.
- **Less echo in recordings**: low rumble is cut, the room echo between and after words fades out, and silence at both ends is trimmed. Re-record older phrases to get it.

### Automation
- **Gear P → Where I parked** is offered as an example even with no Home saved.
- Examples you have not added yet stay offered under your own automations.

## [1.9.1-beta] - 2026-11-14

### Side view (blind spot camera)
- **Smoother with a map on screen.** While the side view shows, every map (guiding or not, the HUD map too) slows to 5 frames a second, jumps instead of gliding and moves the route line once a second, so the camera gets the head unit. Full speed again when the side view closes.
- Lighter while waiting in D: the hidden side view no longer straightens a picture nobody sees on every camera frame.
- Straightening reuses its work from frame to frame instead of redoing it.

### Mood lights
- **Red only with the red edge.** The lights go red exactly when the side view's red edge is red, and hold red as long as the screen does. No red edge on screen, no red lights.
- In N the lights go back to their usual colour after a blink instead of staying red.
- The lights connect as soon as the app starts, not only once the gear is known.

### Where I parked
- **No more black photo** when another app is on screen as you shift into P: the photo now comes straight from the camera.

## [1.9.0] - 2026-11-14

Everything since 1.8.29.

### AirPlay
- **Live YouTube casts now play.** The car starts at the live edge, tells the iPhone the video is live (so it no longer stops "at the end" after a few seconds), and refreshes the live playlist as often as the stream needs, so low-latency streams keep going.
- Live streams with ad markers no longer stop after a few seconds with a source error.
- A live cast that falls behind after a network hiccup jumps back to live instead of stopping.

### Automation
- **New action: Sentry Mode on or off.** Pair it with "Car turns off" to have Sentry Mode come on every time you park. It leaves Sentry Mode alone when it's already on or armed, and only turns it on in P.
- **Time** under "And only if": **After** or **Before** a time, on a 24-hour clock. For example: the car turns on and after 18:00 → close the sunroof shade.

### Where I parked
- **Photos come out flat and fill the frame.** The left, front and right photos no longer come out shrunk, with bent lines, black on the right and a black arc at the bottom.
- Parking photos are always straightened flat (110°), whatever the screen's straightening setting is.
- Remote view's straightened cameras get the same fix.

### Netflix
- While driving, 7xDash covers the Netflix app's picture, including its small picture-in-picture window; the sound keeps playing. It uses the accessibility service to know where Netflix's windows are, nothing inside them.

### Shortcuts
- New action **Minimise and open the app 60 times** (Car tab): opens 7xDash on Home and goes to the home screen in turn, every 0.5 seconds, 30 times each. Press it again to stop.

### Labs (experimental)
- **Netflix and YouTube lab** (Settings → System): tries every way to play Netflix and YouTube on the car and shows how smoothly each plays.
  - **Check this car**: screen and refresh rate, WebView version, Widevine level (L1 or L3), which video formats the car decodes in hardware and whether they reach 1080p60, and installed player apps, with a verdict for each route.
  - **Check the web player**: which formats web pages can play, whether each is smooth at 720p, 1080p and 4K, and which Widevine levels a page can get.
  - **Routes**: Netflix app, netflix.com, YouTube app, other YouTube apps (SmartTube, NewPipe…), the YouTube TV page, and desktop, mobile and embedded YouTube.
  - **Smooth meter**: resolution, frames per second, dropped frames and buffer every 2 seconds, with an average when you leave a route.
  - **Force H.264**: makes YouTube send H.264 for smoother video.
  - **Picture-in-picture**: check whether the car and Netflix allow a small window, test it, turn it on or off, and put the lab's own web video into a small window.
- **DRM lab** (Settings → System): shows Widevine on this car (L1 or L3, HDCP, secure decoders) and plays Google's Widevine test videos (SD, HD, UHD), showing each step.
- **Stargate lab** (Settings → Mood light): looks for a way to draw on the Stargate light curtain of the 7X AWD Performance: finds matching car settings, lists the car interface and light apps, saves an app's APK to the USB drive, and listens while you change Light Studio. Every line is saved to `7xDash/stargate_logs` on the USB drive.

## [1.8.37-beta] - 2026-11-14

### Automation
- **New action: Sentry Mode on or off.** Pair it with "Car turns off" to have Sentry Mode come on every time you park. It leaves Sentry Mode alone when it's already on or armed, and only turns it on in P.

### AirPlay
- **Live YouTube no longer stops after a few seconds with a source error.** Live streams with ad markers lost the address of every chunk after the first marker, so the car couldn't load the live edge. Every chunk now keeps its address.

## [1.8.36-beta] - 2026-11-14

### AirPlay
- **Live YouTube casts now play.** The car starts at the live edge instead of a spot the stream doesn't have, tells the iPhone the video is live (so it no longer stops "at the end" after a few seconds), and refreshes the live playlist as often as the stream needs, so low-latency streams keep going.
- A live cast that falls behind after a network hiccup jumps back to live instead of stopping.

## [1.8.35-beta] - 2026-11-14

### Netflix and YouTube lab (beta)
- **Netflix in a small window (picture-in-picture).** New buttons in the Netflix row:
  - **PiP check**: whether the car allows small windows at all, whether Netflix can and is allowed to use one, and where Netflix's windows are now.
  - **PiP test**: opens Netflix; start a video within 20 seconds. 7xDash then presses Home, Netflix shrinks into a small window, and the lab comes back and shows whether it worked.
  - **PiP settings**: turns Netflix's small window on or off.
- **PiP this page**: the lab's own web video (YouTube) goes into a small window. Pressing Home while a page video plays does the same.
- While driving, the small Netflix window is covered too; the sound keeps playing.

## [1.8.34-beta] - 2026-11-14

### Netflix and YouTube lab (beta)
- **A new screen that tries every way to play Netflix and YouTube on the car, and shows how smoothly each one plays.** Settings → System → Netflix and YouTube lab.
- **Check this car**: screen and refresh rate, the WebView's version, Widevine level (L1 or L3), which video formats (H.264, HEVC, VP9, AV1) the car decodes in hardware and whether they reach 1080p60, and which player apps are installed. It ends with a verdict for each route.
- **Check the web player**: which video formats web pages can play, whether each plays smoothly at 720p, 1080p and 4K, and which Widevine levels a page can get (what netflix.com needs).
- **Routes**: Netflix app, netflix.com, YouTube app, other YouTube apps (SmartTube, NewPipe…), the YouTube TV page (light, made for slow chips), desktop, mobile and embedded YouTube.
- **Smooth meter**: while a page plays, a line every 2 seconds with resolution, frames per second, dropped frames and buffer. Leaving a route shows its average.
- **Force H.264**: makes YouTube send H.264, which almost every car decodes in hardware, for smoother video.
- The picture is hidden while driving, like the browser.

## [1.8.33-beta] - 2026-11-13

### Where I parked
- **Photos come out flat and fill the frame.** In the car, the left, front and right photos came out shrunk, with bent lines, black on the right and a black arc at the bottom. Fixed.
- Parking photos are always straightened flat (110°), whatever the screen's straightening setting is.
- Remote view's straightened cameras get the same fix.

### Automation
- **Time** under "And only if": **After** or **Before** a time, on a 24-hour clock. For example: the car turns on and after 18:00 → close the sunroof shade.

### Shortcuts
- New action **Minimise and open the app 60 times** (Car tab): opens 7xDash on Home and goes to the home screen in turn, every 0.5 seconds, 30 times each. Press it again to stop.

### Netflix
- The Netflix card on Home, the Netflix button in the browser and the Open Netflix shortcut are removed. The browser starts on Google. The Netflix app's picture is still hidden while driving.

## [1.8.32-beta] - 2026-11-13

### Fixed
- A unit test that sometimes failed the build now checks its results safely. No change to the app itself; same features as 1.8.31-beta.

## [1.8.31-beta] - 2026-11-13

### Browser (beta)
- **A web browser, full screen or floating.** Home → Browser (hold the card for the floating window), or the new shortcut action. Sites see a desktop computer, so they show their desktop pages.
- Toolbar: back, forward, reload, address, Netflix, YouTube, floating/full screen, hide toolbar and close. Hide the toolbar for a bigger video; the round button brings it back, also during full-screen video.
- Floating window: drag the bar on top to move it, the corner at the top left to resize it. It remembers where it was.
- The picture is hidden while driving. **Show for passengers** (hold it) or Settings → Floating → Show the picture while driving shows it.

### Netflix
- Netflix plays only in the Netflix app on Android, so the Netflix button, the new Home card and the new shortcut open the Netflix app (or netflix.com in the browser when the app is not installed).
- While driving, 7xDash covers the Netflix app's picture, the same as the browser; the sound keeps playing. It uses the accessibility service to know where Netflix's windows are, nothing inside them.

### DRM lab (experimental)
- **Settings → System → DRM lab** shows how Widevine works on this car: its security level (L1 hardware or L3 software), HDCP and secure video decoders, which decide whether apps like Netflix can play HD.
- Plays Google's Widevine test videos (SD, HD, UHD) through Google's test license server, and shows each step: license request, answer, keys loaded, decoder and resolution.

## [1.8.30-beta] - 2026-11-13

### Stargate lab (experimental)
- **A new screen to find out whether 7xDash can draw on the Stargate light curtain** of the 7X AWD Performance. Settings → Mood light → Stargate lab.
- **Find** lists the car settings whose names match light-curtain words (CURTAIN, ISD, PIXEL, LIGHT SHOW…), with what they read now. The words can be changed.
- **Car API** lists what the car interface can do. A ★ marks calls that take bytes, text or arrays, which drawing a picture would need.
- **Light apps** lists the car's light and Zeekr apps and what they offer to other apps. **Save APK** copies an app to the USB drive for a closer look on a computer.
- **Listen**: change things in the car's Light Studio one at a time. Each change shows here: a setting that changed, anything the car sends out for any setting (any zone, raw data included), or a system log line about lights.
- Every line is saved to `7xDash/stargate_logs` on the USB drive, and **Copy all** copies it. Read any setting, or send one in P after you confirm.

## [1.8.29] - 2026-11-12

### Where I parked
- **Photos when no sign is read.** If the cameras can't read a floor or bay sign, 7xDash sends the left, front and right camera pictures at a bigger size (960×540, was 640×360), so you can still tell where the car is from what's around it.
- **All three on 7xDash web.** With no sign read, the Where I parked card shows Left · Front · Right side by side. Tap one to see it big, or All three to go back.
- The pillar scan no longer makes photos it never sends, so it does less work while you creep along.

## [1.8.28] - 2026-11-12

### Remote view
- **Keeps going on weak signal.** The car no longer drops the link when its upload is slow: stills wait their turn, and the live video lowers its quality on a weak signal and raises it again when the signal is back.
- **Comes back by itself.** A drop in a tunnel or on a network change reconnects in seconds (was up to half a minute), and the phone's live view carries on without pressing Watch again.
- **Camera status on 7xDash web.** The page says when the camera you picked can't be watched: the car itself is using it, it stopped responding, the car can't open cameras right now, or the car has no such camera.
- **Retry from 7xDash web.** Looks for the cameras again and starts the picture over.
- **Any camera.** Remote view can now watch a cabin camera even when it is switched off in the camera profile. It is opened only while you watch: not recorded, not shown on the car screen.
- A camera another app is using is checked every 10 seconds (was 30), so the picture comes back sooner once it is free.

## [1.8.27] - 2026-11-12

### Navigation
- **Arrival time on the floating map.** While guiding, the bar shows when you arrive ("Arrive 14:35") and, under it, the time and distance left ("25 min · 12 km"). Battery at arrival stays on the chip over the map.

## [1.8.26] - 2026-11-11

Stable release of 1.8.25-beta, plus steering feel.

### Car
- **Steering feel**, a new Automation action: Light, Balanced or Heavy. For example: Sport drive mode → steering heavy.
- **Steering feel buttons:** light, balanced, heavy, and one button that goes to the next, for a steering wheel button or the Macro pad.

### Car buttons (experimental)
- **Read or send any car setting.** A new box on the Car buttons screen: type a function (a number such as `0x20080100`, or its name), an optional zone and a value. Read shows whether the car supports it and what it reads; Send sets it (only in P, after you confirm) and reads it back. Everything goes to the black box.
- **Copy name** on each car setting heard while listening: copies the setting's name and puts it in the Function box, ready to read or send.

## [1.8.25-beta] - 2026-11-11

### Car buttons (experimental)
- **Read or send any car setting.** A new box on the Car buttons screen: type a function (a number such as `0x20080100`, or its name), an optional zone and a value. Read shows whether the car supports it and what it reads; Send sets it (only in P, after you confirm) and reads it back. Everything goes to the black box.
- **Copy name** on each car setting heard while listening: copies the setting's name and puts it in the Function box, ready to read or send.

## [1.8.24] - 2026-11-11

Stable release of 1.8.23-beta.

### Car
- **Sunroof shade**, a new Automation action: Closed, 25%, 50%, 75% or Open. For example: it gets hot, or you leave home → sunroof shade closed.
- **Sunroof shade buttons:** open, close, and open / close on one button, for a steering wheel button or the Macro pad.

## [1.8.23-beta] - 2026-11-11

### Car
- **Sunroof shade**, a new Automation action: Closed, 25%, 50%, 75% or Open. For example: it gets hot, or you leave home → sunroof shade closed.
- **Sunroof shade buttons:** open, close, and open / close on one button, for a steering wheel button or the Macro pad.
- Not tried on the car yet: tell us if the shade does not move, or only moves all the way.

## [1.8.22] - 2026-11-10

Stable release of 1.8.20-beta and 1.8.21-beta.

### Navigation
- **Navigation is no longer beta.** It works without Beta features turned on, and its Home card sits with the other regular cards. Battery at arrival from the iPhone, Where I parked and OBD2 are still beta.
- **Zoom buttons on the floating map**, as on the full screen. While guiding they move the map closer or further and keep it for the next drive.

### Blind spot
- **Smoother blind-spot camera with the floating map open.** While the side view shows, the map moves 12 times a second instead of 30, so the camera picture no longer stutters. It goes back to full speed when the side view closes.
- **The red edge stays in step with the ambient light**, also when the head unit is busy.
- **The car's ambient light turns red on time.** When the blink starts with the ambient light off, the red now goes before the power, so the light comes on red instead of in its old colour for a quarter second.

## [1.8.21-beta] - 2026-11-10

### Navigation
- **Navigation is no longer beta.** It works without Beta features turned on, and its Home card sits with the other regular cards. Battery at arrival from the iPhone, Where I parked and OBD2 are still beta.

## [1.8.20-beta] - 2026-11-10

### Blind spot
- **Smoother blind-spot camera with the floating map open.** While the side view shows, the map moves 12 times a second instead of 30, so the camera picture no longer stutters. It goes back to full speed when the side view closes.
- **The red edge stays in step with the ambient light**, also when the head unit is busy: it turns red on the first camera frame after the shared blink clock does.
- **The car's ambient light turns red on time.** When the blink starts with the ambient light off, the red now goes before the power, so the light comes on red instead of in its old colour for a quarter second.

### Navigation
- **Zoom buttons on the floating map**, as on the full screen. While guiding they move the map closer or further and keep it for the next drive.

## [1.8.19] - 2026-11-10

Stable release of 1.8.14-beta to 1.8.18-beta.

### Automation
- **And only if.** Under When, pick what must also be true for the automation to run: days (Workdays, Weekend or single days), dark or light, raining or not, at or away from a saved place. For example: Leave Home, on workdays → Navigate to Office. Something the car has not told yet, such as a GPS fix, counts as not true.
- **New actions:** tailgate opening height (50 to 100%), lock / unlock feedback (hazard lights only, or with sound, headlights or the light signal) and rear fog light on or off.
- **A notice when an automation runs** by itself: what happened, what it did, and anything that failed.
- **New examples:** leave home → tailgate opens to 50%; rain starts while it is dark → rear fog light on; it gets dark → mood light on.

### Navigation
- **Space map.** A new map colour next to Follow screen, Light and Dark: a night city with lit 3D buildings, a glowing route (teal when clear, amber when slow, red in a jam), a lower camera that fades into the night at the horizon, and a dark glass turn banner. Navigation → Settings → Map colours.
- **Zoom buttons** on the map. While guiding they move the map's own zoom closer or further and keep it for next time; the floating map follows. Otherwise they zoom as a pinch would.
- **HUD turn card follows the map colours:** white on Light, black on Dark, dark glass with a teal arrow on Space.

### Buttons
- **HUD map zoom in / zoom out**, and **HUD map zoom: normal / far** for one button that switches between the two. For a steering wheel button or the Macro pad; kept for the next drive.

### Blind spot
- **The red edge and the mood lights blink in step**, on one clock.
- **The lights stay with the red edge:** while the red edge shows on screen the mood lights keep blinking red, also below the warning speed or while the side view waits to close.

### OBD2 (beta)
- **Battery values from the battery module:** pack voltage, current and power, average and highest pack temperature, battery health (SOH) and odometer. Worked out the way a Volvo EX30 is (same platform) and not checked on a 7X yet: the raw bytes are shown next to each value.
- **Scan battery module:** reads every identifier from 224800 to 2249FF once (up to 4 minutes) and saves the answers to `7xDash/odb_logs/becm-scan-….txt` on the USB drive.
- Still read only.

## [1.8.18-beta] - 2026-11-10

### Blind spot
- **The red edge and the mood lights blink in step.** Both follow one clock now, so they turn red at the same moment instead of drifting apart.
- **The lights stay with the red edge.** While the red edge shows on screen the mood lights keep blinking red, also below the warning speed or while the side view waits to close.

### Navigation
- **HUD map zoom: normal / far**, a new shortcut for a steering wheel button or the Macro pad. Press once to see further out, again to go back to normal. It is kept for the next drive.

## [1.8.17-beta] - 2026-11-10

### Navigation
- **Space map.** A new map colour next to Follow screen, Light and Dark: a night city with lit 3D buildings, a glowing route (teal when clear, amber when slow, red in a jam), a lower camera that fades into the night at the horizon, and a dark glass turn banner. Navigation → Settings → Map colours.
- **Zoom buttons** on the map. While guiding they move the map's own zoom closer or further and keep it for next time; the floating map follows. Otherwise they zoom as a pinch would.
- **HUD turn card follows the map colours:** white on Light, black on Dark, dark glass with a teal arrow on Space. The HUD map uses the Space look too when Space is picked.

### Buttons
- **HUD map zoom in / zoom out:** put them on a steering wheel button or the Macro pad to bring the HUD map closer or further. Kept for next time.

## [1.8.16-beta] - 2026-11-10

### Automation
- **And only if.** Under When, pick what must also be true for the automation to run: days (Workdays, Weekend or single days), dark or light, raining or not, at or away from a saved place. For example: Leave Home, on workdays → Navigate to Office. Something the car has not told yet, such as a GPS fix, counts as not true.
- **A notice when an automation runs** by itself: what happened and what it did, and anything that failed.
- **New examples:** leave home → tailgate opens to 50%; rain starts while it is dark → rear fog light on; it gets dark → mood light on.

## [1.8.15-beta] - 2026-11-10

### Automation
- **Tailgate opening height.** Set how far the power tailgate opens: 50, 60, 70, 80, 90 or 100%.
- **Lock / unlock feedback.** Choose what the car does outside on lock and unlock: hazard lights only, or with sound, headlights or the light signal, the same choices as the car's own settings.
- **Rear fog light.** Turn it on or off.

## [1.8.14-beta] - 2026-11-10

### OBD2 (beta)
- **Battery values, read straight from the battery module:** pack voltage, current and power, average and highest pack temperature, battery health (SOH) and odometer. They are worked out the way a Volvo EX30 is, a car on the same platform, and are not checked on a 7X yet: the raw bytes are shown next to each value. Compare them with the car's own screen.
- **Scan battery module, new.** Asks the battery module for every identifier from 224800 to 2249FF once (up to 4 minutes) and saves what answered to `7xDash/odb_logs/becm-scan-….txt` on the USB drive. Two scans at different battery levels or temperatures show which bytes follow which value, such as cell voltages.
- Still read only: the only new requests are reads by identifier in that range and the odometer.

## [1.8.13] - 2026-11-10

### Navigation
- **The freeze is fixed.** When a route started, Navigation said the first turn. The head unit's speech engine failed while starting, and 7xDash kept asking for it again in a loop: the screen froze for about 7 seconds, then the app closed and restarted. This was in every version since 1.8.0.
- **No spoken turns any more.** The voice and its mute button are gone; turns stay on screen and on the HUD.
- **Saved places are back.** **Save place** on the route card, named as you like.

### Automation
- **Place conditions are back.** **Arrive at** or **Leave** a saved place (inside means within 150 m), and **Save this spot** right in the rule. **Navigate to** a saved place as an action.

### Dash panel
- **Minimize.** The orange arrows at the top of the right-hand buttons shrink the panel to a speed pill with the turn arrows; the expand button brings it back. It remembers which you chose.
- **Macro pad docks under the panel** when both are on, the same width, and moves with it. Minimized, it spans the pill and its buttons. Without the macro pad, the minimized buttons sit under the pill.

## [1.8.12-beta] - 2026-11-09

### Navigation
- **A place from your phone opens the full Navigation screen**, no longer the floating map. You can still float it with its button.
- **No window update when guiding starts.** The floating map keeps the screen on from the moment it opens, instead of switching that on at Start. The full Navigation screen switched it on or off at every update, about once a second, which made the window lay itself out again with the map in it; now it does that only when guiding starts or ends.
- Floating map updates over 150 ms are written to the black box, like the other map steps.

## [1.8.11-beta] - 2026-11-09

### Blind-spot log
- **Every value, every change.** With **Report blind-spot signals** on, the log now writes each change of every value in the car's settings service and of every ECARX signal, not only the blind-spot-looking ones. Settings-service values are also read once a second, since some are never sent by the car.
- **LCMA marker.** Each change of the blind spot lamp (`ID_SETTING_FUNC_LCMA_INDCN_DATA`) gets a `##### LCMA LEFT / RIGHT #####` line, so what changed around it is easy to find.
- **On the USB drive too.** The log is also written to `7xDash/bsd-log/` on the USB drive. A drive put in later is picked up within 30 seconds with everything so far. Send blind-spot log to phone still works.

## [1.8.10-beta] - 2026-11-09

A test build to find the navigation freeze. The freeze is in 1.8.0 too (1.8.9-beta is the 1.8.0 app), so this build records what the screen is stuck on. After a freeze, send the black box export.

### Navigation
- **Freeze tracing.** When the screen is stuck for more than 2 seconds, the black box records the code it is stuck in. At start it also saves Android's own report if the app was closed for not responding. Showing the HUD turn card, the HUD map and drawing the map are timed; anything over 150 ms is written down with the route size.
- **No HUD search when guiding starts.** Finding the HUD screen can take 2 seconds. It is done once in the background when the app starts, then remembered.

### Blind spot
- **Warning alone from 60 km/h.** Without a turn signal, the car's warning opens the side camera and blinks the lights only from 60 km/h, so city traffic stops setting it off. Change the speed in Settings → Side mirror.
- **Signalling toward a warned side always shows it**, at any speed, with the red edge blinking.
- **The mood lights blink in the same rhythm as the red edge**, whenever the warning shows, instead of staying steady red.

### Dash panel
- **The floating button is now part of the Dash panel.** Record, the dim moon (tap to turn on or off, slide to change darkness) and Quit (tap twice) sit in a column on the panel's right edge.

## [1.8.9-beta] - 2026-11-09

### Blind spot
- **The car's own blind spot lamp counts as a warning.** 7xDash now also reads the blind spot lamp in the mirrors from the car's settings service (`ID_SETTING_FUNC_LCMA_INDCN_DATA`, left and right). Like the mirror lamp and rear cross traffic alert, it puts the red edge on that side of the side view, blinking while you signal toward it, and turns the mood lights red. Not yet checked on a car; left and right may be swapped.
- **The blind-spot log captures more.** With **Report blind-spot signals** on, the log you send to your phone now also lists every value in the car's settings service at the start, then each one that changes, with gear, speed and turn signal. Blind spot, door open warning, cross traffic and lane change values are written on every change; the rest at most once a second.

## [1.8.8] - 2026-11-08

### Back to 1.8.0
- **1.8.8 is the 1.8.0 app.** 1.8.1 to 1.8.7 could freeze when a route started; 1.8.0 never did. It installs over 1.8.7 and keeps your settings.
- Gone for now, to come back one at a time: recent places, picking a place on the map, live car signals, Automation conditions (time, days, places, several at once), map buttons, Dash panel buttons and drag to dim, the Google Drive On / Off button.
- An automation with more than one condition runs on its first condition only. One that starts with time, days or a place is not shown.

## [1.8.7] - 2026-11-08

### Navigation
- **Back to the 1.8.0 map engine.** 1.8.6 still froze after picking a route, so the map follows the car the way it did in 1.8.0 again. Gone: the map slowing down while a side view is on screen (1.8.1), and the 1.8.6 limit on map pictures. Map zoom and HUD map zoom stay.
- **No freeze when guiding starts.** Showing the turn card on the HUD looked at every screen to find the HUD, which can take seconds, and the screen froze meanwhile. 7xDash now finds the HUD once in the background at start and remembers it.

### Home
- **Google Drive card: On / Off button** for uploading captures and clips, the same as the Google Drive upload shortcut. Tap the card for its settings.

## [1.8.6] - 2026-11-08

### Navigation
- **No more freezes while guiding.** The map drew as fast as the head unit could, and the whole screen waited on it, freezing for up to a second at a time. Now each map (screen, floating, HUD) draws at most 15 pictures a second, moves again only once the last picture is drawn, and draws nothing while the car stands still. Not tried on a car yet.

### Dash panel
- **Drag on Dim to set how dark**, like the moon on the floating button: right or down darker, left or up lighter. A tap still turns the dim on or off.
- The panel stays above the dim, so its buttons still work at full dark.

## [1.8.5] - 2026-11-08

### Navigation
- **Smoother head unit.** The map moves about 10 times a second instead of 30. The camera still eases between moves.
- **Recent places.** A place shared from the iPhone no longer opens a route or the floating map by itself, and no longer switches a trip being guided. It goes on top of **Recent** under the search box (the list opens when it comes in), with places you searched for. Pick one to see its route.

### Dash panel
- **Record, Dim and Quit** on a card of their own to the right of the panel, one above the other: the same three as the floating button. The four buttons along the bottom stay as they were. While the Dash panel is up the floating button hides, and comes back when the panel closes.

## [1.8.4] - 2026-11-08

Changes since 1.8.2 (includes 1.8.3-beta).

### Navigation is no longer beta
- **Navigation is on for everyone.** No need to turn on Beta features: the **Navigation** card is with the other cards on Home, and the BETA tag is gone. Places shared from the iPhone (battery at arrival) no longer need Beta features either.
- **Save place** on the route card. Saved places show at the top when you tap search.
- The search list opens on tap even when the box already has focus.

### Automation
- **Pick on map.** Under **Place** and **Navigate to**, open a map, move it until the pin is on the place, and **Save place**: it is picked for the rule straight away. With no saved places yet, choosing **Arrive at** or **Leave** opens the map.
- **Run history.** The history button at the top right of the Automation page shows the last 50 runs, what each did, and why a step failed. "Sent, no error" means the car did not refuse; it is not proof the change happened.
- **Time and day conditions.** **At a time**, **Between two times**, and **Days** (weekdays, weekend, every day, or chosen days). Time rules cannot run while the head unit is asleep; **Between** still runs when you start the car inside that window.
- **Place conditions.** **Arrive at** or **Leave** a saved place (inside means within 150 m). While a place rule is on, location keeps running in the background, so the Navigation notice stays.
- **Navigate action.** Starts guiding to a saved place. A trip already on is left alone.
- **Save this spot** saves where the car is. Hold a place to delete it; rules that use it stop running.
- **More examples**, always shown under your rules, plus two more once you save a place.
- **Speak notifications.** A row on the Automation page reads every 7xDash notification aloud on the speaker you pick, at its own volume. Off by default. Pick the driver headrest from the list and press **Test**. Thai may stay silent if the car has no Thai voice.
- Car on together with another condition now runs when the head unit starts with the car.

### Live car signals (experimental)
- **Settings → Live car signals.** Every signal the car offers, live: a signal that changes moves to the top and lights up, with its old value and how often it changed. Search by name or id, **Changed** for only the ones that moved, **Pause**, **Mark** a moment in the log, **Save** to the USB drive or send to the **Phone**.
- **Send** a value back to a car function: only in P and standing still, after you confirm, and every send goes to the black box. The row reads the value back, because sent is not proof. A wrong number can change how the car behaves.

## [1.8.3-beta] - 2026-11-08

### Automation
- **Run history.** The history button at the top right of the Automation page shows the last 50 runs, what each did, and why a step failed. "Sent, no error" means the car did not refuse; it is not proof the change happened.
- **Time and day conditions.** **At a time**, **Between two times**, and **Days** (weekdays, weekend, every day, or chosen days). Time rules cannot run while the head unit is asleep; **Between** still runs when you start the car inside that window.
- **Place conditions.** **Arrive at** or **Leave** a saved place (inside means within 150 m). While a place rule is on, location keeps running in the background, so the Navigation notice stays.
- **Navigate action.** Starts guiding to a saved place. A trip already on is left alone.
- **More examples**, always shown under your rules, plus two more once you save a place.
- **Speak notifications.** A row on the Automation page reads every 7xDash notification aloud on the speaker you pick, at its own volume. Off by default. Pick the driver headrest from the list and press **Test**. Thai may stay silent if the car has no Thai voice.
- Car on together with another condition now runs when the head unit starts with the car.

### Navigation (beta)
- **Save place** on the route card, and **Save this spot** in Automation. Saved places show at the top when you tap search. Hold a place in Automation to delete it; rules that use it stop running.
- The search list opens on tap even when the box already has focus.

## [1.8.2] - 2026-11-07

Changes since 1.8.0 (includes 1.8.1-beta).

### Navigation (beta)
- **Your trip survives a crash.** If the app stops or closes during a trip, the destination comes back when you open it within an hour, and guiding goes on if it was on. **End** or arriving clears it. A route you picked by hand is found again from where you are. If bringing a trip back keeps the app from starting, the trip is dropped.
- **Blind spot and the map share the head unit better.** While a side view is on screen, the full-screen and floating maps slow down only if the camera picture falls behind, one step at a time, and go back up when it keeps time. The HUD map never slows. Not tried on a car yet.
- **The route you pick stays yours.** The 10-minute route refresh no longer swaps it. If you leave the route, a new one is found.
- **Floating map:** a second resize grip at the top left, and arrival time above the battery while guiding.
- **Navigation tab in the action picker**, for any button, sticker, Macro pad or automation: **Floating map on / off**, **Map zoom in / out**, and **HUD map zoom** (Furthest, Medium, Close, Adaptive to speed). Each change shows a notice, on the HUD too.

### Automation
- **Several conditions on the left.** Pick more than one **When** to need them all: "it gets dark" and "it starts raining" runs when both are true, in either order. Only one choice per group. Old automations keep working.
- **Try it now** no longer covers a shortcut's own notice with "Sent".

## [1.8.1-beta] - 2026-11-07

### Navigation
- **Blind spot and the map share the head unit better.** While a side view is on screen, the full-screen and floating maps slow down only if the camera picture falls behind, one step at a time, and go back up when it keeps time. The HUD map never slows. Not tried on a car yet.
- **The route you pick stays yours.** The 10-minute route refresh no longer swaps it. If you leave the route, a new one is found.
- **Floating map:** a second resize grip at the top left, and arrival time above the battery while guiding.
- **Navigation tab in the action picker**, for any button, sticker, Macro pad or automation: **Floating map on / off**, **Map zoom in / out**, and **HUD map zoom** (Furthest, Medium, Close, Adaptive to speed). Each change shows a notice, on the HUD too.

### Automation
- **Several conditions on the left.** Pick more than one **When** to need them all: "it gets dark" and "it starts raining" runs when both are true, in either order. Only one choice per group. Old automations keep working.
- **Try it now** no longer covers a shortcut's own notice with "Sent".

## [1.8.0] - 2026-11-07

Changes since 1.7.0 (includes 1.7.1-beta to 1.7.20-beta).

### Automation (new)
- **When something happens on the car, 7xDash does what you picked.** Open the **Automation** card on Home and turn on **Run my automations**. It is off by default: 7xDash changes settings on the car by itself.
- **When:** the car turns on or off, shift to P, D or R, speed reaches or drops to a number, it gets dark or light, it starts or stops raining, battery drops to a number, outside temperature reaches or drops to a number.
- **Do, as many as you like:** drive mode (Comfort, Normal, Sport), AC on or off, temperature zones (synced or dual), open the glovebox (only in P; close it by hand), mood light on or off and its colour, car ambient light and its brightness, dim overlay, or any shortcut action.
- **One page.** When on the left, Do on the right, and a line at the bottom that reads back what you built. Tap a choice again to take it back. Examples are there to start from.
- **Try it now** runs the actions straight away. Use it while parked first.
- **No flip-flopping.** Automations run on a change, not on a state. A speed has to drop 3 km/h back before it runs again, and a number or rain runs at most once in 30 seconds.
- Not tried on a car yet. Setting the drive mode and the AC has never been sent to a real car: tell us if the car refuses.

### Customize Home (new)
- **Move cards where you want them.** Hold a card on Home and drag it to another card's place. Holding and letting go still opens its settings.
- **Choose what is on Home.** **Customize Home**, the last card, lists the cards on Home: drag by the dots to move, × to remove, tap a hidden card to bring it back. **Reset** puts everything back.
- With Beta features on, **Stable** and **Beta** tabs split the cards. New cards in later versions appear by themselves.

### Navigation (beta)
- **Turn-by-turn navigation, new.** Search a place, take one sent from the iPhone or 7xDash web, or hold on the map. Up to three routes with time, distance, traffic and battery at arrival; Start for the turn banner, spoken turns, a new route when you leave it, and the next turn on the HUD.
- **TomTom map, routes and search.** The map is drawn inside the app, so it looks the same on every head unit. Thai labels, Thai turn instructions, Thai place search, and road works, closures, accidents and jams on the map.
- **Floating map** over any app, with its own settings window, and a **map on the HUD**. Guiding goes on with Navigation closed.
- **A Zeekr 7X on the map** in your colour, that stays on the road between GPS fixes and sits above the route. The zoom follows the speed.
- **Battery at arrival is part of Navigation now.** Its own screen and Home card are gone. Google Maps places, including ones shared by name only, work.

### OBD2 (beta)
- **OBD2 card, new.** Plug in an ELM327 adapter: Bluetooth Classic, Wi-Fi or Bluetooth LE. Shows the 12 V battery, the standard values the car reports and trouble codes, made for a pure electric car.
- **Record all signals** to `7xDash/odb_logs` on the USB drive, with a **live signals window** over any app.
- **Read only.** 7xDash cannot clear codes or change anything through the adapter. Unplug the adapter when you are done: many keep drawing from the 12 V battery. Not tried with a real adapter yet.

### Blind spot
- **Tells left from right,** from the warning lamps in the mirrors and the cross traffic flags. A signal taught in the finder still wins for its side.
- **Red blink on the warning side of the video,** like Tesla.
- **The camera opens on the warning** without the turn signal (on by default). The turn signal still wins, never in R. **Show a test warning** in Settings → Side mirror shows it parked.

### Mood light
- **Red for the blind spot:** steady while a car is there, blinking between red and your colour when you signal towards it. Add Car ambient light to a group to use the car's own light.
- **The car's ambient light follows the speed as fast as an LED strip.** It takes a new value every 40 ms instead of every 250 ms, and the last colour goes once more when the speed settles, in case the car missed one. Not tried on a car yet: tell us if the colour stutters.

### Shortcuts and Smart sticker
- **Play / pause, Next track and Previous track,** new actions for any button, steering-wheel key or Smart sticker.
- **Battery on the Smart sticker screen,** in steps of 25%.

### Climate (experimental)
- **Keep rear AC on,** in Settings → System, off by default. Turns the rear AC back on after the car's climate went off and on, if it was on before. Only in P.

### Car signal logs (experimental)
- **Save or record all car signals** to `7xDash/signals` on the USB drive, in Settings → System, off by default.

### Thai
- Clearer words on Home, the side rail, Automation and Customize Home. Instant capture now says what it does: it saves a clip.

## [1.7.20-beta] - 2026-11-07

Test build from the develop branch. Not tried on a car yet: tell us what you see.

### Automation (beta)
- **Automation card, new.** Turn on Settings → Interface → Beta features, then open the card and turn on **Run my automations**. It is off by default: 7xDash changes settings on the car by itself.
- **Pick when.** The car turns on or off, shift to P, D or R, speed reaches or drops to a number, it gets dark or light, battery drops to a number, outside temperature reaches or drops to a number.
- **Pick what to do, as many as you like.** Drive mode (Comfort, Normal, Sport), mood light on or off, mood light colour, car ambient light and its brightness, dim overlay, or any shortcut action.
- **One page.** When on the left, Do on the right, and a line at the bottom that reads back what you built. Tap a choice again to take it back. Five examples are there to start from.
- **Try it now** runs the actions straight away. Use it while parked first. Setting the drive mode has never been sent to a real car: tell us if the car refuses it.
- **No flip-flopping.** Automations run on a change, not on a state. A speed has to drop 3 km/h back before it runs again, and a number runs at most once in 30 seconds.

## [1.7.19-beta] - 2026-11-07

Test build from the develop branch. Not tried with a real Bluetooth LE adapter yet: tell us what you see.

### OBD2 (beta)
- **Bluetooth LE adapters work now.** No pairing: press **Scan for BLE** on the OBD2 screen and choose the adapter. It is remembered for next time. Smart stickers drop off during the 10-second search, then come back.
- Live values and Record all signals work the same as with other adapters. Bluetooth LE is slower, so a recording on a busy bus may lose more frames than with Bluetooth Classic.

## [1.7.18-beta] - 2026-11-06

Test build from the develop branch. Not tried on a car or with a real adapter yet: tell us what you see.

### OBD2 (beta)
- **OBD2 card, new.** Turn on Settings → Interface → Beta features, plug an ELM327 adapter into the OBD socket and pair it. Bluetooth Classic and Wi-Fi adapters.
- **Made for a pure electric car.** Shows the 12 V battery, the standard values the car reports, and trouble codes. No engine values. It also asks the battery module directly, the way the Zeekr 001 and Geely EX5 are read, and shows the raw bytes or the car's refusal. What the bytes mean on the 7X is not known yet.
- **Record all signals.** Saves everything the adapter can hear to `7xDash/odb_logs` on the USB drive, with the time and the car's gear, speed and turn signal. After a short check at the start it only listens. It stops after 1 hour, at 200 MB, or after 5 minutes of silence. An empty file is a real answer: it means the car keeps that socket quiet.
- **Live signals window.** Floats over any app while recording and lists bytes that sat still and then changed, so counters stay out of the way. Tap **Mark** when something happens: the log notes the moment and what changed. Have a passenger watch it.
- **Read only.** 7xDash cannot clear codes or change anything through the adapter. Unplug the adapter when you are done: many keep drawing from the 12 V battery.

## [1.7.17-beta] - 2026-11-05

Test build from the develop branch.

### Shortcuts and Smart sticker
- **Play / pause, Next track and Previous track**, new actions in the **Sound** tab for any remote button, steering-wheel key or Smart sticker. A sticker in the back seat can now run the music. The key goes to whichever app is playing.
- **Battery on the Smart sticker screen.** Press a sticker while scanning and its row shows the battery, read from its broadcast with no connection. The level comes in steps of 25%. This is new on the car: tell us if it never moves.

### Climate (experimental)
- **Keep rear AC on**, in Settings → System, off by default. The car turns the rear AC off when the whole climate system goes off and on. With this on, 7xDash turns it back on if it was on before. It sends one command, only in P and not during maximum front defrost, and leaves the rear off if you turned it off yourself.

## [1.7.16-beta] - 2026-11-04

Test build from the develop branch.

### Navigation (beta)
- **A new look for the map.** Pale land, white roads, yellow highways, soft green parks and blue water, with a slate version at night. The floating map and the HUD map get the same colours. Buildings are soft blocks instead of dark slabs.
- **Everything in proportion.** Roads, lanes, buildings, labels and the route line are drawn bigger together, and so is the car, so the map no longer looks small and far away on the wide screen.
- **The zoom follows the speed in a calmer range.** Closest up to 25 km/h, further out as you speed up, close again before a turn. The floating map and the HUD map sit a little further out with a smaller car, so they show more road ahead.
- **The controls match the map.** A pill search bar, a green turn banner, round floating buttons and a blue Start. While guiding, the time left is big and green beside a round X that ends the trip. The cards turn dark with the night map.

## [1.7.15-beta] - 2026-11-04

Test build from the develop branch: the TomTom map is back, with the fixes from 1.7.13-beta and 1.7.14-beta.

### Navigation (beta)
- **The route sits on the road again.** Map and route both come from TomTom, so the line follows the drawn road; on the Google map in 1.7.13-beta and 1.7.14-beta it ran metres beside it, because the head unit draws its own non-Google map.
- **The car stays on the road between GPS fixes,** moving along the route round bends, and is drawn where it is now rather than where the last fix was.
- **No jumps from network location,** and fewer false "off the route" with a weak GPS fix (as in 1.7.13-beta).

## [1.7.14-beta] - 2026-11-04

Test build from the develop branch (Google map).

### Navigation (beta)
- **The car is drawn on top of the route.** On head units the blue line ran over the car; the car is now drawn above the map, so the route always passes under it.

## [1.7.13-beta] - 2026-11-04

Test build from the develop branch: Navigation on the Google map again (the TomTom map of 1.7.10-beta to 1.7.12-beta is not in it).

### Navigation (beta)
- **The car stays on the road.** Between GPS fixes the car now moves along the route, round bends and corners, the way Google Maps does; before, it slid straight ahead off the road on every curve.
- **The car is where it is now, not a second ago.** Each GPS fix is timed from when it was measured, not when it reached the map, so at speed the car no longer trails behind.
- **No more jumps from network location.** Rough positions from cell towers and Wi-Fi are ignored while the GPS has a fix; they pulled the car hundreds of metres away, gave a wrong km left and set off false re-routing.
- **Fewer false "off the route".** A weak GPS fix (under a roof, between tall buildings) is given its accuracy before the car counts as off the route.

## [1.7.12-beta] - 2026-11-04

Test build from the feature/tomtom-map branch.

### Navigation (beta)
- **Place names found with TomTom.** A shared Google Maps link without coordinates, or a typed name, is now looked up in TomTom's search instead of Google's search page. Links with coordinates still go straight to the exact pin.

## [1.7.11-beta] - 2026-11-04

Test build from the feature/tomtom-map branch.

### Navigation (beta)
- **The route sits on the road.** Routes now come from the same TomTom map as the tiles; before, the line ran metres beside the drawn road.
- **No red left behind the car.** TomTom's jam lines along the roads are hidden while guiding, so the route alone shows the traffic and clears as you drive. They still show before you start, and incident icons stay on.
- **Guiding goes on with Navigation closed.** The position keeps updating on any screen, which a quiet notification shows during a trip; before, the map and the HUD could freeze.
- **Closer at low speed.** The map is twice as close up to 25 km/h.
- **HUD text fits.** The turn card shrinks its text so the arrival time is never cut off.

## [1.7.10-beta] - 2026-11-04

Test build from the feature/tomtom-map branch.

### Navigation (beta)
- **TomTom map, routes and search instead of Google's.** The map is drawn inside the app with MapLibre, so it looks the same on every head unit and no longer depends on Play services. Thai labels, Thai turn instructions and Thai place search.
- **Construction and accidents on the map.** Road works, closures, accidents and jams show as icons, with their delay.
- **Floating settings.** The floating map has a Settings button that opens the settings in their own window beside it, over any app, so the car's screens can't cover them. Place on the HUD, Set up iPhone and the HUD preview stay on the full screen.
- **The map stays still when parked.** Below 3 km/h the car no longer moves or turns with the GPS wandering, which swung the map under a roof.
- **The route runs under the car.** The car is drawn above the map, so the line never covers it.

## [1.7.9-beta] - 2026-11-04

### Navigation (beta)
- **Choose your route.** Before you start, up to three routes show as cards with their time, distance and the road they go by, the recommended one marked Best. Tap a card, or a grey line on the map, to pick one.
- **Traffic on the route.** The route line itself shows the traffic: blue when clear, orange when slow, red in a jam. Google's traffic layer over the whole map is gone, so the only coloured line is your route.
- **Smoother driving.** Between GPS fixes the map works out where the car is from its speed and moves it every frame, so the car glides instead of stepping once a second.
- **The road behind you is gone.** The blue line now starts at the car and is trimmed as you drive, and it no longer comes back when you arrive.
- **A notice when a place arrives.** A place sent from the iPhone or 7xDash web shows a notice as soon as the car gets it, and another if the place can't be found.

## [1.7.8-beta] - 2026-11-03

### Navigation (beta)
- **The car sits at the bottom centre.** While guiding, the map faces the way you drive with the car near the bottom and the road ahead filling the screen. The camera now aims ahead of the car instead of using map padding, which head units' MapLibre-based Play services ignore (the car sat in the middle there), and checks where the car landed to correct itself.
- **A Zeekr 7X instead of the arrow,** drawn from Zeekr's top view: short bonnet, the dark glass roof with its bright trim, the light bar at the front and the red bar at the back. Pick its colour in Settings: forest green, silver, black or white. It always points the way the car goes (the arrow pointed sideways on head units).
- **Closer, smoother zoom.** The camera now glides every frame instead of jumping once a second. The map stays at its closest up to 25 km/h (side streets and alleys show), eases out as the speed goes up, comes in again before a turn, and comes in quicker when slowing down than it goes out when speeding up. Past the closest Google's map goes, the map is drawn bigger, since the big head unit screen still shows a lot at that.
- **Settings in one place.** The trip panel keeps a single Settings button; the settings open in three groups: Voice and HUD (spoken turns, the HUD turn card, the HUD map, Place on the HUD), Map (map colours as Follow screen / Light / Dark, the car colour as four swatches, the HUD card on the map), and iPhone (places from the iPhone, Set up iPhone).
- **Floating map:** resize it freely, by the corner grip (bigger and easier to see now) or by pinching the bar, which sets the width and height separately instead of keeping the shape. The re-centre button is bigger.
- The three buttons at the bottom right of the full screen are the same size, and the HUD preview no longer repeats the turn banner while guiding.

## [1.7.7-beta] - 2026-11-03

### Navigation (beta)
- **Send a place from 7xDash web.** For when the iPhone Shortcut is not set up: on 7xDash web, the Navigation card (Beta) takes a Google Maps or Apple Maps link or a typed place name, and the car shows the route, the same as a place shared from the iPhone (the floating map opens if Navigation is closed; while guiding it switches to the new place). The card shows where the car is going and the trip (km left · battery at arrival), and whether the car found the place. Needs the car linked to 7xDash web.

## [1.7.6-beta] - 2026-11-03

### Navigation (beta)
- **Turn-by-turn on a Google map.** Search a place, take the one sent from the iPhone, or hold on the map; see the route with traffic, its time, distance, arrival time and battery at arrival; Start for the next-turn banner, the map following the car, a new route when you leave it, spoken turns and the next turn on the HUD. Guiding goes on when the screen closes. Needs Google Play services for the map.
- **Battery at arrival is part of Navigation now.** Its own screen and Home card are gone. The trip, "4.4 km · 23%" (km left · battery at arrival), shows on the Dash panel, the Home card, the floating map and the HUD card; orange when low, red when the range runs out first. A place from the iPhone still gets its battery estimate without a route from Google.
- **Floating map.** The map in a window over any app: drag its bar to move it or push it to a side to dock it, drag the corner to change the width and height, double-tap the bar for small / large. The bar shows the next turn and the trip, with a battery-at-arrival chip on the map; Start, Full screen and × on the bar. A new shortcut action turns it on and off.
- **Map like a phone's navigation.** While guiding the car sits centred and low, heading up; the zoom follows the speed (close in when slow so side streets show, further out when fast, close again before a turn), easing instead of jumping. Live traffic shows on the route preview and goes while guiding, so the only coloured line is your route.
- **Day and night.** The map follows the head unit's day / night as it switches, or stays light or dark (Map: follow the screen / light / dark).
- **HUD.** The turn card adds the arrival time and battery at arrival. A live map can go on the HUD too (Map on the HUD). Place on the HUD shows the HUD small with the card and the map on it: drag to move, drag the corner to resize, and the HUD follows as you go. A HUD preview over the map shows what the HUD shows (a sample when nothing is guided).
- **Sending places from the iPhone.** Set up iPhone (in Navigation) shows the QR code. The page it opens takes a pasted Google Maps or Apple Maps link or just a typed place name, so no Shortcut is needed; Add to Home Screen keeps it one tap away. A place sent while guiding switches to it; with Navigation closed, the floating map opens with its route.

## [1.7.5-beta] - 2026-11-03

### Battery at arrival
- **Google Maps places work.** Sharing a place from Google Maps said "could not find a place in that link" while Apple Maps worked. Google sends its pages without a length, and 7xDash's link reader gave up on them; it now reads them.
- **Places shared by name only are found.** The iPhone's Google Maps links often end at a link with the place's name but no coordinates (`?q=Name, Address&ftid=...` or `/maps/place/Name/data=...`). 7xDash now looks that name up in Google's map search and takes the first place found.
- The small map picture on Google's page is no longer taken for the place: its centre is only the area shown, often where the reader is.

## [1.7.4-beta] - 2026-11-03

Same as 1.7.4-alpha, now as a beta so the car's update check offers it.

### Signal recorder
- **Listens for blind-spot signals the car pushes.** Two drives showed no blind-spot reading changing when asked every few seconds: the mirror lamps (BCM_DOOR_OPEN_WARN_*) stayed 0, RCTA and the blind-spot warnings stayed 255. Some car values are only ever pushed, so the USB recorder now also asks the car to push every change of 58 candidates (blind spot, RCTA, cross traffic, door open warning, lane change, rear collision, turn signal) and writes each push at once with its zone, read as "callback zone N". Other callbacks for them are written as "(callback)".
- The first line under Changes says whether the car took the request ("watching 58 as one list").
- The blind-spot warning itself is unchanged; the mirror lamps are likely the door open warning (parked), not the driving blind-spot warning.

## [1.7.4-alpha] - 2026-11-03

### Signal recorder (test build)
- **Listens for blind-spot signals the car pushes.** Two drives showed no blind-spot reading changing when asked every few seconds: the mirror lamps (BCM_DOOR_OPEN_WARN_*) stayed 0, RCTA and the blind-spot warnings stayed 255. Some car values are only ever pushed, so the USB recorder now also asks the car to push every change of 58 candidates (blind spot, RCTA, cross traffic, door open warning, lane change, rear collision, turn signal) and writes each push at once with its zone, read as "callback zone N". Other callbacks for them are written as "(callback)".
- The first line under Changes says whether the car took the request ("watching 58 as one list").
- The blind-spot warning itself is unchanged; the mirror lamps are likely the door open warning (parked), not the driving blind-spot warning.

## [1.7.3-beta] - 2026-11-03

### Mood light
- **The blind-spot blink keeps your colour.** While the turn signal is on towards a car in the blind spot, the mood lights now blink between red and the colour their gear rules show right now (for example blue in D), instead of red and off. Each group, the car's own ambient light included, follows its own colour.
- The red uses the lights' current brightness, so the warning matches the cabin; full brightness when the lights are off. Steady red with no turn signal also keeps the brightness.

## [1.7.2-beta] - 2026-11-03

### Blind spot, Tesla style
- **The mirror warning lamps tell left from right.** 7xDash now reads BCM_DOOR_OPEN_WARN_LEFT_INDCN and RIGHT_INDCN (the warning lamps in the mirrors, found in the all-signals recording) as the built-in warning, with the RCTA flags as a second source: either one warning counts. Every change of them goes to the black box.
- **Red blink on the warning side of the video.** While the car warns, the side view's edge on that side (left edge for the left camera, right edge for the right) glows red and blinks, like Tesla, instead of a red frame all round. It shows at once, even before the first picture arrives.
- **The camera opens on the warning** (Show the side when the car warns, on by default), without the turn signal; the turn signal still wins, never in R.
- **Show a test warning** in Settings → Side mirror → Blind spot: pretends the car warns on the left for 4 seconds, to see it parked.
- **Removed: the full-screen red edge** from 1.7.1-beta, with its setting and test button.
- A side taught in the blind-spot finder no longer counts when it was taught 255 (the car's "no reading"); the built-in signals take over for that side.

## [1.7.1-beta] - 2026-11-03

### Blind spot
- **The car's cross traffic flags tell left from right.** 7xDash now reads PAS_FUNC_RCTA_LEFT_WARNING and PAS_FUNC_RCTA_RIGHT_WARNING (found with the blind-spot finder) as the built-in warning; a signal you taught in the finder still wins for its side. 0 is quiet, 255 is no reading, anything between counts as a warning. Every change of them goes to the black box, to check what the car really sends.
- **Red screen edge, like Tesla.** While the car warns of a car on one side, that edge of the screen blinks red over any app; touches go through. Settings → Side mirror → **Red screen edge for the blind spot** (on), with **Show a test blink**.
- **Show the side when the car warns** (new, on): that side's camera opens even without the turn signal. The turn signal still wins; never in R.
- The red border on the side view now **blinks** instead of staying on.
- **Mood lights go red** instead of orange: steady red while a car is in the blind spot, blinking red when you signal towards it. Add Car ambient light to a group to use the car's own ambient light, as in Tesla's 2026.14 update.

### Car signal logs (experimental)
- **Save all car signals to USB now** (Settings → System): one file with every signal the car offers right now and its value, read as a car setting, a sensor event and a sensor value, plus whether the car supports it. Works parked.
- **Record all car signals to USB:** while the screen is on and a USB drive is in, writes all signals and then every change, with the time, gear, speed and turn signal. Off by default; turn it off when done.
- Both write tab-separated text to 7xDash/signals on the USB drive.
- **Report blind-spot signals** also writes a log file (all car settings at the start, then each change of the blind-spot ones), with **Send blind-spot log to phone** in Settings → Side mirror.

## [1.7.0] - 2026-10-31

Changes since 1.6.0 (includes 1.6.1-beta to 1.6.13-beta).

### Floating tools over any app
- **Macro pad (new).** A small pad of six buttons that floats over maps, CarPlay or anything else. Choose what each button does on the **Macro pad** card on Home, from the same action tabs as Shortcuts. Tap a button to run it; drag to move, pinch to resize, push to an edge to tuck it away. An empty button shows a plus that opens its picker. Starts with Recording, Photo, Instant capture, Super mirror, Dim display and Announcements.
- **Dash panel (new).** A mini instrument cluster over any app: speed, gear, turn signals, the clock and whether 7xDash is recording, with buttons for a surround photo, an instant capture, Super mirror and opening 7xDash.
- Both are off by default. Switch them with the pill on their Home card, in Settings → Floating button, or with the new shortcut actions **Macro pad on / off** and **Dash panel on / off**.

### Battery at arrival (beta)
- **See your battery at the destination while navigating with CarPlay.** Share the place from Google Maps or Apple Maps on the iPhone (Share → **Send to 7xDash**) and the Dash panel shows km to go and battery when you arrive, for example "198 km · 26%": white when fine, orange below 15%, red with how many km short.
- Worked out from the car's own battery % and range estimate, with road distance from a free OpenStreetMap route service (a straight-line guess, marked "~", without internet).
- Needs Settings → Interface → **Beta features** and wireless CarPlay, so the iPhone is on the car's Wi-Fi. The **Battery at arrival** card has a QR code that opens the iPhone setup page. Not tried in the car yet.

### Blind spot and side view
- **Centre screen and HUD switch on separately**, or both at once. The Blind spot card cycles off, screen, HUD, screen + HUD.
- **Shows over the car's own view** (on by default): the side view opens even while the car shows its 360 view, its own side view or park assist. Never in R.
- **Pop-up style: Square or Wide.** Wide is a landscape picture in the top-right corner, like Tesla's blind-spot camera. Square now sits to the right.
- **Show the side when a door opens** (on by default): while stopped, opening a door shows the camera on that side, to see cars and bikes coming from behind.
- **Blind-spot warning finder** in Settings → Side mirror: teach 7xDash which car signal is the blind-spot warning, and the side view gets a red edge on that side.
- The blind-spot assist switch in the info bar now follows the car's own Lane Change Assist switch.

### AirPlay
- **Smoother, quicker mirroring:** up to 60 fps (was 30), drawn straight to the screen, using the car's hardware decoder in low-latency mode. A still Mac screen no longer shows up late.
- **The car's Wi-Fi stays awake while mirroring**, so pocket Wi-Fi no longer makes the picture stutter.
- The AirPlay window opens full width; double-tap switches between small and full width.
- The AirPlay log shows the mirroring delay every 5 seconds.

### What's new
- **After an update, 7xDash shows what changed** since the version you last opened, once. **Settings → Check for updates → What's new** shows the last three versions any time.

### Mood light
- **LED lights reconnect on their own more reliably**, with quicker retries and a short background scan for your saved lights.
- **Blink orange for a car in the blind spot** while you signal, once the blind-spot warning has been found.

### Look and feel
- **Home:** card names line up in every row, and "Off" is grey, so the cards that are on stand out.
- **Videos and Saved captures:** with nothing to show, a message says why and what to do.
- **Settings:** a switch locked by the one above it stays dimmed orange instead of looking off; long descriptions wrap; Side mirror is split into Where it shows, When it shows, Picture and Blind spot.

### Diagnostics
- The report says whether this head unit allows split screen and floating windows for normal apps.

### Fixes
- The app could crash when Settings was opened right as the Home page was laid out.

### Guide
- A new online guide shows every feature on the real Home screen, with how to use each one, in Thai and English: https://kitnipanz.github.io/7xdash-companion/

## [1.6.13-beta] - 2026-10-31

### Macro pad
- **Your own floating buttons over any app.** A small pad of six buttons, like the floating buttons, that sits over maps, CarPlay or anything else. Tap a button to run it; drag to move, pinch to resize, push to an edge to tuck it away.
- **Choose what each button does** on the new **Macro pad** card on Home: tap a button on the big copy of the pad and pick any action from the same tabs as Shortcuts, or Clear it. The pad changes straight away. An empty button shows a plus; tapping it on the pad opens the picker for it.
- Starts with Recording, Photo, Instant capture, Super mirror, Dim display and Announcements.
- Switch it on and off with the pill on the card, in Settings → Floating button, or with the new shortcut action **Macro pad on / off**. Off by default.

## [1.6.12-beta] - 2026-10-31

### Battery at arrival (beta)
- **See how much battery you will have when you get there, while navigating with CarPlay.** In Google Maps or Apple Maps on the iPhone, open the destination → Share → **Send to 7xDash**. The Dash panel's top line then shows km to go and battery at arrival (for example "198 km · 26%"): white when fine, orange below 15%, red with how many km short when the range will not reach.
- Uses the car's own battery % and range estimate, so driving style and air conditioning are already counted. Road distance comes from a free OpenStreetMap route service and is checked again every few minutes; without internet it guesses from the straight line ("~").
- **Battery at arrival** card on Home and its own screen: the estimate in big numbers, a Clear destination button, and a QR code that opens the iPhone setup page (how to make the Shortcut once, plus a box to paste a link). The destination clears itself when you arrive.
- Needs **Settings → Interface → Beta features** on, and wireless CarPlay so the iPhone is on the car's Wi-Fi. Not tried in the car yet.

## [1.6.11-beta] - 2026-10-31

### Dash panel
- **A small card that floats over any app**, from the new **Dash panel** card on Home or Settings → Floating button: speed, gear, turn signals, the clock and whether 7xDash is recording, with buttons for a surround photo, an instant capture, Super mirror and opening 7xDash. Drag to move, pinch to resize, push to a side to dock. Off by default.
- **Switch it on and off** with the pill on the Home card, in Settings → Floating button, or from a button or sticker (new shortcut action **Dash panel on / off**).

### Diagnostics
- The report now says whether this head unit allows **split screen** and **floating windows** for normal apps, to see if 7xDash could sit next to another app.

## [1.6.10-beta] - 2026-10-30

### What's new screen
- **The first time 7xDash opens after an update, it shows what changed**, like Tesla's release notes: every version since the one you last opened, newest first. It shows once per update and works without a connection.
- **Settings → Check for updates → What's new** shows the last three versions any time.

## [1.6.9-beta] - 2026-10-30

### Removed
- **Sentry-lite** is gone again: the car's own Sentry Mode already covers it. The setting disappears; nothing else changes.

## [1.6.8-beta] - 2026-10-30

### Sentry-lite (experimental)
- **Settings → System → Sentry-lite**, off by default. While parked and still recording, someone moving near the car saves an instant capture (10 seconds before and after, in the instant captures folder) and sends the event with a photo from each surround camera to 7xDash web, which lists the last 10. It starts 1 minute after the screen goes off, or straight away when the car's own Sentry Mode is on. Only works while the head unit is awake.
- Motion is judged from the surround recording itself, so the thresholds are first guesses: each event writes its motion level to the black box to tune them. Events made without signal are sent when the car reconnects.

### Look and feel
- **Home:** card names line up in every row, and "Off" is grey instead of orange, so the cards that are on stand out.
- **Videos and Saved captures:** with nothing to show, a centred message says why and what to do (start recording, insert the USB drive, flash the high beam). Videos no longer shows play controls or a pop-up when there is nothing to play.
- **Settings:** a setting that is on but locked by the one above it keeps a dimmed orange switch instead of looking off. Long descriptions wrap into short lines instead of one line across the screen. Side mirror is split into Where it shows, When it shows, Picture and Blind spot.

## [1.6.7-beta] - 2026-10-30

### Blind spot
- **Blind-spot warning finder**, in Settings → Side mirror. With a car in your blind spot, the car setting that changes lights up; tap Left or Right on it and 7xDash remembers it. From then on, while you signal, the side view gets a **red edge** on the warning side (screen and HUD) and the orange mood-light blink from 1.6.6 works.
- **Report blind-spot signals (experimental)**, off by default: while the screen is on, every change of a blind-spot-looking car setting goes to the log and black box and shows on the HUD as "BSD? name old→new", so you notice what the car sends as a car passes.
- The blind-spot assist switch in the info bar now reads the car's Lane Change Assist setting (0x20070300), which follows the car's own switch. The old number always read 0.

### Side view
- **Show the side when a door opens**, on by default: while stopped (P or under 3 km/h), opening a door shows the camera on that side, to see cars and bikes coming from behind. It closes when the doors close. A turn signal still wins.

## [1.6.6-beta] - 2026-10-30

### Blind spot (turn-signal side view)
- **Centre screen and HUD switch on separately.** Settings → Side mirror has **On the centre screen** and **On the driver HUD**: either one, or both at once. With both, the HUD picture shares the centre screen's camera stream. The home **Blind spot** card cycles off, screen, HUD, screen + HUD. Your current choice carries over.
- **Shows over the car's own view**, a new setting, on by default: the side view opens even while the car shows its 360 view, its own side view or park assist. Never in R.
- **Pop-up style: Square or Wide.** Wide is a landscape picture with rounded corners in the top-right corner for both sides, sliding in from the right, like Tesla's blind-spot camera.
- **Square sits to the right.** The right side opens at the right edge, the left side in the middle of the screen.

### Mood light
- **Blink orange for a car in the blind spot**, a new setting, on by default: while you signal and the car warns of a car on that side, the mood lights blink orange. It does nothing yet: the car's left/right blind-spot warning signal still has to be found.

### Fixes
- The app could crash when Settings was opened right as the home page was laid out.

## [1.6.5-beta] - 2026-10-29

### AirPlay
- **Smoother mirroring, as in the original AirPlay receiver app.** The picture now runs at up to 60 fps (was 30) and goes straight to the screen instead of through 7xDash's busy display thread, so it no longer waits on the cameras and overlays.
- 7xDash picks the car's hardware H.264 decoder by name (Android's own pick can be a slow software one), and asks Qualcomm decoders to hand out each picture at once at full clock speed.
- While the picture is hidden (waiting, or while driving) a black card covers it, so the picture comes back at once instead of waiting for the sender's next full frame. The picture's corners may look square.

## [1.6.4-beta] - 2026-10-29

### AirPlay
- **Car Wi-Fi stays awake while mirroring.** When the car joins a network (pocket Wi-Fi), Android's Wi-Fi power saving lets it doze between beacons and collect packets in bursts, which made the mirrored picture lag and stutter. 7xDash now keeps it fully awake while mirroring and lets it doze again after.
- **Mirroring delay in the AirPlay log.** Every 5 s a "mirror delay" line shows how late pictures arrive (the sender's encoding plus Wi-Fi), how long decoding takes, the frame rate, and dropped pictures.
- Tip: with the Mac and the car both on pocket Wi-Fi, every packet crosses Wi-Fi twice. Joining the Mac to the car's hotspot is one hop.

## [1.6.3-beta] - 2026-10-29

### AirPlay
- **Less delay when mirroring, mostly from a Mac.** Each picture now shows the moment it is decoded. Before, the newest picture waited inside the decoder until the next one arrived, and a Mac sends nothing while its screen is still, so typing or a stopped mouse showed up late (in a test, about half the pictures of a still screen waited about 300 ms).
- The car's video decoder is asked for low-latency output on older Android too (Qualcomm and Exynos keys), and falls back to the plain way if it refuses.
- The AirPlay log names the decoder and says whether low latency was asked, and notes when the decoder falls behind and drops pictures.

## [1.6.2-beta] - 2026-10-29

### AirPlay
- **The AirPlay window opens full width.** Double-tap now switches between small and full width (large was 86% before).
- Window sizes and places saved before this version are forgotten once, so everyone starts full width. A size you set after that is kept as before.

## [1.6.1-beta] - 2026-10-29

### Mood light
- **LED lights reconnect on their own more reliably**, without opening the Mood light screen. When a light drops or misses its dial, 7xDash tries again sooner (2 s, 2 s, 5 s, 10 s, then every 15 s), and from the third miss every other try waits up to 60 s for the light to appear, which catches lights that power up after the head unit.
- **Background light scan.** After two misses, 7xDash looks for your saved lights for 20 s, at most once a minute, and dials one as soon as it hears it. It does not drop Smart sticker links, so with a sticker connected this scan may find nothing on some head units; the quicker retries still apply.
- The black box notes the first missed dial (then every tenth) with the reason, and "up after N missed dials" when the light comes back.

## [1.6.0] - 2026-10-28

Changes since 1.5.1 (includes 1.5.2-beta to 1.5.9-beta).

### Car volume
- **Volume up** and **Volume down**, new actions in the **Sound** tab for any remote button, steering-wheel key or Smart sticker. Each press turns the car's main volume one step, as the steering wheel button does, from any screen.
- **Car volume from 7xDash web.** A linked car shows a **Car volume** card on the web page with **Down** and **Up**, one step per tap. The car does not report its volume level, so there is no slider.

### Shortcuts and Smart sticker
- **Rear fog lamp on/off**, a new action. Each press reads the car's rear fog lamp and sends the other way, then says "Rear fog lamp on" or "off", or why the car refused.
- **New Lights & display tab** in the action picker, with Dim display, Mood light on/off and Rear fog lamp on/off (Dim and Mood light moved from Car & app).
- The Edit dialog in Shortcuts is wider, so all five tabs fit on one line.

### Remote view
- **No more blank page when the phone cannot play the live video.** The web page tells the car when live video does not play (the browser cannot play H.264, the phone rejects or fails to decode the stream, or no frame shows within 3 s). The car then sends still pictures for the rest of that watch, and the page shows why under the picture. The next watch tries video again.
- **Surround falls back instead of staying blank.** Surround tries the GPU path first, then a grab of the surround picture on the car's screen, then stills from the surround camera (one a second) when 7xDash is not on screen. The GPU path is checked by the frames it actually draws.
- The path in use and any switch to stills, with the reason, are written to the log and the black box.

### Crash reports and usage stats
- **New first-open question: "Help fix and improve 7xDash?"** It explains what each part sends and has three answers: **Send both**, **Crash reports only** and **No thanks**. The answer is remembered; closing it without answering asks again on the next open. People who said no before are asked once more; people who said yes are not asked again.
- **Crash reports are separate from usage stats**, each with its own switch in Settings › Interface. A yes to usage stats from before covers crash reports too.
- **Crash reports say where a crash happened:** the kind of error plus where in 7xDash's code it happened (class, method and line). Never the error's message.
- **Usage stats show how actions are used:** where each action was run from and how the button was pressed, which actions get put on buttons and stickers, and which 7xDash web controls are used.
- Thai text for the question and both switches reads more naturally.

### Labs (experimental, Settings › Mood light)
- **Car volume:** tries four ways to change the car's main volume, each with Read, Down and Up. The volume key way is the one that works on the 7X and is what Volume up/down use.
- **Car buttons:** press **Listen**, then the car's buttons one at a time, to see what each one sends: a key (code, scan code, device), a car setting that changed, or system log lines. **Press again** sends the same key from 7xDash; **Send** sends a car setting value (asks first, only in P). Shortcuts are paused while listening.

## [1.5.9-beta] - 2026-10-28

### Remote view
- **Stills when the phone cannot play the live video.** The 7xDash web page now tells the car when live video does not play on the phone: the browser cannot play H.264, the phone rejects or fails to decode the stream, or no frame shows within 3 s. The car then stops the video and sends still pictures for the rest of that watch, on every camera, instead of a blank page. The next watch tries video again.
- The web page shows why under the picture, and the car writes it to the black box (`remote: phone cannot play the live video (…), sending stills`).

## [1.5.8-beta] - 2026-10-28

### Remote view
- **Surround on the web page falls back instead of staying blank.** Surround tries three paths and moves on when one gives no picture: the GPU path (as before); a grab of the surround picture on the car's screen; stills from the surround camera, one a second, when 7xDash is not on screen. The GPU path is checked by the frames it actually draws: before, a stalled GPU path still sent repeated (black) video, and the web page then ignored the backup pictures.
- The path in use and why it changed are written to the log and the black box (`remote surround via gpu | screen | stills: …`).

## [1.5.7-beta] - 2026-10-27

### Crash reports and usage stats
- **New first-open question: "Help fix and improve 7xDash?"** It explains what each part sends and has three answers: **Send both**, **Crash reports only** and **No thanks**. The answer is remembered (the "Remember my choice" box is gone); closing it without answering asks again on the next open. Change it any time in Settings › Interface.
- **Asked once more if you said no before.** People who said yes are not asked again.
- **Crash reports are separate from usage stats**, with their own switch in Settings › Interface. A yes to usage stats from before covers crash reports too.
- **Crash reports say where a crash happened:** the kind of error plus where in 7xDash's code it happened (class, method and line, up to 5 values). Never the error's message.
- **Usage stats show how actions are used:** where each action was run from (home card, side rail, button, sticker, instant button, floating button) and how the button was pressed, which actions get put on buttons and stickers, and which 7xDash web controls are used.
- Thai text for the question and both switches reads more naturally.

## [1.5.6-beta] - 2026-10-27

### 7xDash web
- **Car volume from the web.** A linked car now tells 7xDash web it can take volume steps, and the web shows a **Car volume** card with **Down** and **Up**. Each tap turns the car's main volume one step, the same way as the Volume up/down shortcut actions. The car does not report its volume level, so there is no slider. Each step is written to the black box.

## [1.5.5-beta] - 2026-10-27

### Car buttons lab (experimental)
- **New test screen: what does each car button send?** Settings → Mood light → **Car buttons (experimental)**. Press **Listen**, then press the car's buttons one at a time (steering wheel, knobs, screen buttons). Each press shows up as a card:
  - **Key**: key code, scan code and the input device that sent it.
  - **Car setting**: an ECARX setting the button changed, with its value before and now (settings that change by themselves are ignored).
  - **System log**: key-related lines of the system log around the press, when the car lets 7xDash read it.
- **Simulate from 7xDash.** A key card has **Press again**, which sends the same key from 7xDash (the way Volume up/down works). A car setting card has **Send** buttons for its old and new value; they ask first and only work in P.
- Shortcuts are paused while listening, so every button does only what the car does. Everything heard and sent is written to the black box.

## [1.5.4-beta] - 2026-10-27

### Shortcuts and Smart sticker
- **Volume up** and **Volume down**, new actions in the **Sound** tab for any remote button, steering-wheel key or sticker. Each press turns the car's main volume one step, as the steering wheel button does, from any screen. It uses the volume key way that worked in the Car volume lab (way 3); the car refuses its volume API to apps.

## [1.5.3-beta] - 2026-10-27

### Car volume lab (experimental)
- **New test screen: can 7xDash change the car's main volume?** Settings → Mood light → **Car volume (experimental)**. It tries four ways, each with **Read**, **Down** and **Up**, and shows what happened:
  1. **Car volume group**: Android's car audio volume for media (`CarAudioManager.setGroupVolume`).
  2. **Android media volume**: `AudioManager.adjustStreamVolume` on media.
  3. **Volume key**: a volume up/down key press handed to the system, like the steering wheel button.
  4. **ECARX audio library**: lists the audio classes and volume methods in the car's ECARX library and tries their getter/setter pairs.
- Play some music first, then press Up or Down on each way and listen. Every press and its result is written to the black box.

## [1.5.2-beta] - 2026-10-27

### Shortcuts and Smart sticker
- **Rear fog lamp on/off**, a new action for any button or sticker. Each press reads the car's rear fog lamp and sends the other way (`BCM_FUNC_LIGHT_REAR_FOG_LAMPS`, 0 off, 1 on), then says "Rear fog lamp on" or "off", or why the car refused.
- **New Lights & display tab** in the action picker, with Dim display, Mood light on/off and Rear fog lamp on/off (Dim and Mood light moved from Car & app).
- The Edit dialog in Shortcuts is wider, so all five tabs fit on one line.

## [1.5.1] - 2026-10-26

### Shortcuts and Smart sticker
- **Actions in tabs.** Picking what a button or sticker does now shows four tabs instead of one long list: **Recording**, **Camera**, **Sound** and **Car & app**. Each action has an icon, and each tab lists its actions A to Z. Add shortcut, Smart sticker and the Edit dialog in Shortcuts all use the same tabs; Edit opens on the tab of the button's current action and outlines it.
- Add shortcut is labelled step by step: **How you press it** (tap, long press, double) and then **What it does**.
- **Mood light on/off** and **Outside speaker on/off** can now be picked when adding a button or sticker (before, only from Edit). **HUD on/off** can now be picked for a sticker.
- Action names start with the thing they control, so they sort together: for example "Recording start/stop", "Super mirror on/off", "Photo (cabin)", "Google Drive upload on/off". Saved shortcuts keep working.

## [1.5.0] - 2026-10-26

Changes since 1.4.0 (includes 1.4.1-beta and 1.4.2-beta).

### Recording
- **One encoder for the whole trip.** Each camera used to stop and rebuild its video encoder at every 1-minute video. That lost the last frames of every video and rebuilt the car's encoder thousands of times a week. Now the encoder keeps running: at each minute it asks for a keyframe, and the next video starts exactly on it. Videos follow on from each other with no missing frames, so instant captures and flash-to-pass clips that cross two videos are complete too. If the encoder gives no keyframe within 7 seconds, or is not working right, 7xDash falls back to the old rebuild for that video.
- **Recording pipeline setting removed** from Developer options. Recording always uses MediaCodec; a saved MediaRecorder choice no longer has any effect.

### Mood light
- **Car ambient light follows brightness.** In a group, the car's ambient light now takes the look's brightness on the car's own 0–10 scale (1–100 % becomes 1–10, never 0 while on). Brightness 0 still turns it off.

### Car lights lab (experimental)
- **Renamed from Car ambient light**, and it looks for more lights: Scan also lists rear cabin and reading lights, foot lights and hazard lights, with each row labelled by kind.
- **Watch** finds a light by its button. It reads every car setting over and over: keep still for 3 seconds (anything that changes by itself then is left out), press the car's own light or hazard button, and what changed shows at the top as "was … · now …", with **Try** to send a value back.
- Hazard lights, and anything found only by watching, can be sent only in P.

## [1.4.2-beta] - 2026-10-26

### Mood light
- **Car ambient light follows brightness.** In a group, the car's ambient light now takes the look's brightness on the car's own 0–10 scale (1–100 % becomes 1–10, never 0 while on). Brightness 0 still turns it off.

### Car lights lab (experimental)
- **Renamed from Car ambient light**, and it now looks for more lights: Scan also lists rear cabin and reading lights, foot lights and hazard lights, with each row labelled by kind.
- **Watch** finds a light by its button. It reads every car setting over and over: keep still for 3 seconds (anything that changes by itself then is left out), press the car's own light or hazard button, and what changed shows at the top as "was … · now …", with **Try** to send a value back.
- Hazard lights, and anything found only by watching, can be sent only in P.

## [1.4.1-beta] - 2026-10-26

### Recording
- **One encoder for the whole trip.** Each camera used to stop and rebuild its video encoder at every 1-minute video, which lost the last frames of each video and rebuilt the car's encoder thousands of times a week. Now the encoder keeps running: at each minute it asks for a keyframe, and the next video starts exactly on it. Videos follow on from each other with no missing frames, which also fills in instant captures and flash-to-pass clips that cross two videos. If the encoder gives no keyframe within 7 seconds, or is not working right, 7xDash falls back to the old rebuild for that video.
- **Recording pipeline setting removed** from Developer options. Recording always uses MediaCodec; a saved MediaRecorder choice no longer has any effect.

## [1.4.0] - 2026-10-26

### Mood light
Mood light is now a regular feature: it no longer needs **Beta features**. Bluetooth light strips and the car's own ambient light change color with the gear and the speed. Find it on the home screen, or in Settings › Mood light (under Smart sticker).

- **Lights**: ELK-BLEDOM and Happy Lighting (Triones) Bluetooth strips. Tap **Scan**, then **Connect** or **Add to group**.
- **Car ambient light**: the car's own top-zone ambient light can be in a group too, so it changes with your strips. It shows a solid color or turns off, and keeps the car's own brightness. It does not count towards the 4 Bluetooth lights.
- **Groups**: name groups of lights (for example Footwell and Dashboard). Each group has its own lights, color and gear and speed colors. Up to 4 groups and 4 Bluetooth lights in all.
- **Change with gear**: a color and brightness for P, R, D and D at 0 km/h, or Light off, or leave the light as it is. N leaves the light as it is.
- **Speed colors in D**: up to 8 "from X km/h" colors. **Blend between speed colors** fades from one to the next, so orange at 80 km/h turns to red by 120 km/h.
- **Try it**: a pretend car runs the group's colors. Pick P, R, N or D and hold **Hold to accelerate** or **Brake**; the connected lights follow, so you can check the colors parked.
- **On/off**: a master switch in the Mood light screen, an On/Off pill on the home card, and a **Mood light on/off** shortcut for any button or sticker.
- Strips keep up with fast color changes: power-on goes only when a strip is off, and the latest color is sent once more when changes stop, so a lost command is fixed.
- Lights show solid colors only. The strips' built-in animations did not look like their previews, so effects are not offered.

### Car ambient light (experimental)
- Settings › Mood light › **Car ambient light (experimental)** lists the car's ambient-light settings, with what each one reads now, and can send one value after you confirm. It is for finding out what else the car's ambient light can do; try it parked. Every scan and send goes in the black box.

## [1.3.20-beta] - 2026-10-26

### Mood light
- **Bluetooth strip keeps up with color changes.** The strip sometimes stayed on an old color while the car's ambient light changed. Power-on now goes only when the strip is off, so it no longer brings back its last color on top of the new one. A command lost on the way is fixed too: half a second after the last change, the strip gets its latest color once more.
- **Effects are off for now.** The built-in animations did not look like their previews on a real strip, so every gear and speed color is a solid color or off. One button in the editor switches between **Solid color** and **Light off**. Looks saved with an effect show as a steady light in their color. The default P and 120 km/h colors are solid now, so the default speed colors blend.

## [1.3.19-beta] - 2026-10-26

### Car ambient light in Mood light
- The car's own ambient light (the top zone) can now be one of the lights in a Mood light group, so it follows gear and speed with your Bluetooth lights. Find **Car ambient light** in the lights list and tap **Add to group**. It does not count towards the 4 Bluetooth lights.
- It gets the same colour as the rest of the group, blends between speeds too, and turns off when the look is Off or the Mood light switch is off. It cannot animate or dim: an effect shows as a steady colour in that colour, and the car keeps its own brightness.
- The car takes a new colour at most every quarter second, so it is not flooded while the speed blend changes colour.

## [1.3.18-beta] - 2026-10-26

### Car ambient light (experimental)
- New **Car ambient light (experimental)** screen in Settings › Mood light, to find out whether 7xDash can set the car's own ambient light. Nobody knows yet which car setting drives it, so **Scan car** lists every name in the car's system that sounds like ambient light, with whether the car supports it and what it reads now.
- **Try** on a setting sends one value (one that goes with it, or a number you type) only after you confirm, then shows what the car reads after. It only sends to ambient-light names, never on its own; try it parked. Every scan and send goes in the black box, so a Diagnostics report shows what worked.

## [1.3.17-beta] - 2026-10-26

### Mood light (beta)
- **Mood light on/off** master switch. Off, every group stops following the gear and the connected lights turn off; on, each group follows its own rules again. It sits in the Mood light screen's title bar, as an On/Off pill on the Mood light home card, and as a new **Mood light on/off** shortcut for any button or sticker. The pill and the shortcut say which way it went; with Beta features off they only say to turn it on first.
- The Mood light screen is easier to find your way around: under the group there are three pages, **Color**, **Gear & speed** and **Try it**, one at a time (it opens on the one you used last). **Scan** now sits above the lights list, titled with the open group's name, and an empty list shows the three steps to add a light.
- Without a connected light the Color page no longer looks greyed out: a note says to connect one, and the color you pick is still saved for the group. Only On and Off wait for a light.
- Shorter help text throughout, the connection status moved into the group's card, and a new first group is named "Group 1".

## [1.3.16-beta] - 2026-10-26

### Mood light (beta)
- New **Try it** card at the bottom of the Mood light screen: a pretend car runs the open group's gear and speed colors, even with Change with gear off. Pick P, R, N or D, hold **Hold to accelerate** to speed up (about 0 to 100 km/h in 6 seconds), hold **Brake** to slow down, or let go to coast. It shows the speed, which rule is showing (for example "80 → 120 km/h · 20% of the way") and the color on an LED strip, and the group's connected lights follow too.
- Up to 8 speed colors in D (was 6). Every pair of solid colors next to each other blends, so a chain like 10, 20, 40, 70, 80, 120, 150 km/h fades all the way through.
- For development: `tools/mood-light-sim` is the same simulator as a web page for Chrome on a computer, talking to a real light over Web Bluetooth.

## [1.3.15-beta] - 2026-10-25

### Mood light (beta)
- Mood light is now a beta feature: it shows only while **Beta features** is on (Settings → Interface). It has its own **Mood light (beta)** section under Smart sticker and a home card.
- **Effects** for ELK-BLEDOM and Happy Lighting lights: Breathe, Blink, Rainbow fade, Rainbow jump, Rainbow strobe and Light off, with an effect speed. Breathe and Blink use the nearest basic color (red, green, blue, yellow, cyan, magenta or white). Each effect plays as a moving LED strip in the picker, so you can see what it looks like first.
- **Change with gear**: pick a color, brightness and effect for P, R, D and D at 0 km/h, or leave the light as it is for a gear. N leaves the light as it is.
- **Speed colors in D**: up to 6 "from X km/h" colors. **Blend between speed colors** mixes two solid colors by speed (blue at 100 and red at 120 give 75% blue, 25% red at 105). Effects switch at their speed.
- **Groups**: name groups of lights (for example Footwell and Dashboard). Lights in a group act together, and each group has its own lights, color and gear and speed colors. A light is in one group at a time; up to 4 groups and 4 lights in all. Your earlier light becomes the first group, "Lights".
- While the car is on, 7xDash keeps each group's lights connected and changes them with the gear; opening the Mood light screen takes them over until you close it.
## [1.3.14] - 2026-10-25

- Auto dim no longer turns off a dim you switched on by hand outside the night hours. It used to re-check every minute and undo it; now it only switches dim when the night window starts or ends (and once when you turn Auto dim on or change its hours).

## [1.3.13] - 2026-10-25

Everything since 1.3.9, the last stable release.

### Anonymous usage stats (new, opt-in)
- **Anonymous usage stats**, off until you say yes. On first open 7xDash asks whether to turn them on; tick **Remember my choice** and it never asks again, otherwise it asks on the next open. The **Anonymous usage stats** switch in Settings → Interface turns them on or off any time (and stops the question). Both are kept in the USB stick settings copy. With them on, 7xDash sends which features get used to Google Analytics: app start (app version, system build), home card taps and holds, pages opened, shortcuts run (from any card, side rail, key or sticker), recording start and stop (reason, rough length) and a count of crashes (the error type only). Only a random install id is sent, no email, plate or location. Events go out together at most once a minute while in use, about 20–50 KB of data a day. Turning the switch off stops sending at once. Builds without `GA_MEASUREMENT_ID` / `GA_API_SECRET` send nothing.

### Diagnostics
- New **Install history** section. Every start records when 7xDash was installed and last updated and which system build the car runs, in the app and in `7xDash/history/install.txt` on the USB stick (that copy outlives an uninstall). A new line appears only when something changed, marked REINSTALLED, app updated or SYSTEM CHANGED, so the next time the car removes the app it can be matched to a system update.
- New **Memory over time** section for spotting a leak. Every 5 minutes 7xDash notes its memory (Java heap, native heap, total and graphics memory, threads, open files), plus a line whenever the system asks for memory back; about a week is kept, also in `7xDash/history/memory.txt` on the USB stick. Each run shows start, peak and latest values and growth per hour (after a 30-minute warm-up), marked GROWING when a value keeps climbing. A new run in the list means 7xDash restarted or was stopped by the system.

## [1.3.12-beta] - 2026-10-25

- **Anonymous usage stats**, off until you say yes. On first open 7xDash asks whether to turn them on; tick **Remember my choice** and it never asks again, otherwise it asks on the next open. The **Anonymous usage stats** switch in Settings → Interface turns them on or off any time (and stops the question). Both are kept in the USB stick settings copy. With them on, 7xDash sends which features get used to Google Analytics: app start (app version, system build), home card taps and holds, pages opened, shortcuts run (from any card, side rail, key or sticker), recording start and stop (reason, rough length) and a count of crashes (the error type only). Only a random install id is sent, no email, plate or location. Events go out together at most once a minute while in use, about 20–50 KB of data a day. Turning the switch off stops sending at once. Builds without `GA_MEASUREMENT_ID` / `GA_API_SECRET` send nothing.

## [1.3.11-beta] - 2026-10-25

- Diagnostics: new **Memory over time** section for spotting a leak. Every 5 minutes 7xDash notes its memory (Java heap, native heap, total and graphics memory, threads, open files), plus a line whenever the system asks for memory back; about a week is kept, also in `7xDash/history/memory.txt` on the USB stick. Each run shows start, peak and latest values and growth per hour (after a 30-minute warm-up), marked GROWING when a value keeps climbing. A new run in the list means 7xDash restarted or was stopped by the system.

## [1.3.10-beta] - 2026-10-25

- Diagnostics: new **Install history** section. Every start records when 7xDash was installed and last updated and which system build the car runs, in the app and in `7xDash/history/install.txt` on the USB stick (that copy outlives an uninstall). A new line appears only when something changed, marked REINSTALLED, app updated or SYSTEM CHANGED, so the next time the car removes the app it can be matched to a system update.

## [1.3.9] - 2026-10-25

Everything since 1.3.6, the last stable release.

### Remote view
- The Driver face and Backseat cameras now show on 7xDash web when the car screen is off or 7xDash is not in front. While your phone watches a cabin camera, that camera stays open with the screen dark (only that one; the other cabin camera is still let go). When the main screen's preview is not available, the picture comes from the camera's photo output, a few frames a second.
- The cabin cameras are no longer skipped when the surround camera is not up, and a dropped link lets the watched cabin camera go.

### Where I parked (beta)
- New **Pillar scan** switch on its home card (off by default). While you creep under 3 km/h in D or R, 7xDash reads the column signs from the front and side cameras every 3 seconds and remembers the latest floor and bay. Each new one shows on the HUD; at P it fills in whatever the parked read could not see. Forgotten after 10 minutes or when you drive off from P.
- Hold the card for a scan window. **Scan now** reads once and shows the photo, the floor and bay, what is remembered and the raw text read, and sends the spot to 7xDash web.

## [1.3.8-beta] - 2026-10-25

- Remote view: the Driver face and Backseat cameras now show on 7xDash web when the car screen is off or 7xDash is not in front. While your phone watches a cabin camera, that camera stays open with the screen dark (only that one; the other cabin camera is still let go). When the main screen's preview is not available, the picture comes from the camera's photo output, a few frames a second.
- Remote view: the cabin cameras are no longer skipped when the surround camera is not up, and a dropped link lets the watched cabin camera go.

## [1.3.7-beta] - 2026-10-25

- Where I parked: new **Pillar scan** switch on its home card (off by default). While you creep under 3 km/h in D or R, 7xDash reads the column signs from the front and side cameras every 3 seconds and remembers the latest floor and bay. Each new one shows on the HUD; at P it fills in whatever the parked read could not see. Forgotten after 10 minutes or when you drive off from P.
- Where I parked: hold the card for a scan window. **Scan now** reads once and shows the photo, the floor and bay, what is remembered and the raw text read, and sends the spot to 7xDash web.

## [1.3.6] - 2026-10-24

- Side mirror: new defaults tuned on the car. Rotate left is -37° (right stays 37°), and the picture on the HUD is 47% wide (was the full strip). Values you already set are kept.
- AirPlay: the floating window's hint now describes its gestures (pinch to resize, push to a side to dock) instead of the removed corner handle.

## [1.3.5] - 2026-10-24

- Announcements is no longer a beta feature: its home card, the Announcements entry in Settings › Megaphone and playing when Sentry Mode arms work without Beta features, and "beta" is gone from its shortcut names. Where I parked stays beta.
- The AirPlay and cabin passenger windows move, resize and dock like Super mirror: drag anywhere to move, pinch to resize around your fingers (the shape is kept), push or flick to a side to dock with a strip showing, tap the strip to bring it back. Position and size are remembered. The AirPlay corner resize handle is gone; double-tap still switches small and large.

## [1.3.4] - 2026-10-24

Everything since 1.2.1, the last stable release.

### Settings on USB (new)
- Settings are kept on the USB stick (`7xDash/settings/`) a few seconds after any change, and come back by themselves after a reinstall or Clear data: switches, shortcuts, stickers, the mood light, speakers, EQ, profiles, announcements and their recordings. Settings › System has Back up settings to USB and Restore settings from USB. Android permissions and Bluetooth pairing are not part of the copy.

### Announcements (beta)
- Play a phrase or a sound on the speakers picked for the megaphone, at the megaphone volume. Eight built-in sounds (Chime, Double beep, Siren, Horn, Ding-dong, Alarm, Reversing beeps, Attention chime) and ready English phrases; add your own in Settings › Megaphone › Announcements.
- Phrases play in your own recorded voice (the mic on each phrase), or in 7xDash's offline English voice (downloaded once, 22 MB), or the head unit's voice. Thai phrases play only when recorded; the ready-made Thai phrases are gone.
- A floating picker opens over any screen from the Announcements shortcut or the home card. Another shortcut action plays one chosen announcement straight away.
- When Sentry Mode arms, a chosen announcement can play (at most once a minute).
- With Beta features off, the home card, the Megaphone settings entry and the Sentry Mode trigger are hidden or off; the shortcuts still work.

### Speakers
- The megaphone and the outside speaker play on every speaker you tick in Settings › Megaphone › Speakers, at the same time. 7xDash web can tick them too.

### Shortcuts
- Each saved shortcut has an Edit button to change its action or press type.

### Mood light (experimental)
- Settings › Smart sticker › Mood light finds and controls cheap Bluetooth RGB lights (ELK-BLEDOM and Triones types): on/off, colour and brightness.

### Size
- The APK is about 30 MB bigger, for the offline speech engine.

## [1.3.2-beta] - 2026-10-24

- Settings are kept on the USB stick (`7xDash/settings/`) a few seconds after any change, and come back by themselves after a reinstall or Clear data: switches, shortcuts, stickers, the mood light, speakers, EQ, profiles, announcements and their recordings. Settings › System has Back up settings to USB and Restore settings from USB. Android permissions and Bluetooth pairing are not part of the copy.
- Announcements: record a phrase in your own voice (the mic on each phrase, or Record next to Add); it then plays instead of a voice engine. This is how Thai phrases play when the head unit has no Thai voice.
- Announcements: 7xDash's own English voice, downloaded once (22 MB) and working offline, for head units with no English voice. The APK grows by about 30 MB for the offline speech engine.
- Shortcuts: each saved shortcut has an Edit button to change its action or press type.
- New experimental Mood light screen (Settings › Smart sticker) for cheap Bluetooth RGB lights (ELK-BLEDOM and Triones types): find, connect, on/off, colour and brightness. Granting Bluetooth permission from a light's Connect button now connects it instead of scanning.

## [1.3.1-beta] - 2026-10-24

- Announcements: phrases said "no voice" on the car. 7xDash now declares that it uses text-to-speech (from Android 11 an app cannot see speech engines it does not declare), tries every speech engine on the head unit, and tries several English (US, UK, generic, Australian) and Thai variants. The black box lists the head unit's speech engines and what each answered, so a car with no English or Thai voice shows what it does have.
- New shortcut action: Play an announcement (beta). Pick which one when you set the button; pressing it plays that announcement straight away. Shortcut lists show it as "Play: <name>".
- Five more sounds: Horn, Ding-dong, Alarm, Reversing beeps and Attention chime. They join your list once, after your other sounds; sounds you deleted stay deleted.

## [1.3.0-beta] - 2026-10-24

- New beta Announcements: play a phrase or a sound on the speakers picked for the megaphone, at the megaphone volume. Comes with Chime, Double beep and Siren, and ready phrases in English and Thai; type your own in Settings > Megaphone > Announcements. Phrases are read out by the head unit's own voice (Thai when the phrase has Thai in it). While one plays, AirPlay music on the outside speaker drops to 15%.
- Floating picker: the new Announcements shortcut (steering wheel keys, controllers, stickers) or the home card opens it over any screen; tap one to play it. Hold the home card for the list.
- When Sentry Mode arms: pick an announcement to play each time Sentry Mode changes to armed, at most once a minute. Every Sentry Mode change goes to the black box.
- With Beta features off, the home card, the Megaphone settings entry and the Sentry Mode trigger are hidden or off; the shortcut still works.

## [1.2.1] - 2026-10-24

- Pick several speakers in Settings > Megaphone > Speakers: the megaphone and the outside speaker play on every ticked speaker at the same time. Tap a speaker to add or remove it; at least one stays ticked. A speaker the car refuses is skipped, and the black box says which ones played. Your earlier pick carries over.
- 7xDash web: the Outside speaker card lists the car's speakers to tick, and shows Off instead of Beta.

## [1.2.0] - 2026-10-24

Everything since 1.1.1, the last stable release.

### Outside speaker (new, out of beta)
- What you AirPlay to 7xDash also plays on the outside speaker, the one the megaphone uses: music, screen mirroring, and videos cast from a video app's AirPlay button. It has its own volume, and drops to 15% while the megaphone talks.
- Turn it on from the home card, the new Outside speaker on/off shortcut, Settings > Megaphone > Outside speaker (hold the home card to get there), or 7xDash web.
- CarPlay, Spotify on the head unit and the radio cannot be sent outside: the car does not let apps copy their sound. Play from your phone over AirPlay instead.

### AirPlay
- Sound plays as soon as the iPhone connects, for music, mirroring and cast videos, without starting a radio channel first. 7xDash now asks the car for media audio focus while it plays, so starting AirPlay may pause the radio or another media app.

### 7xDash web
- New Outside speaker card: turn it on or off, and set the outside speaker and megaphone volumes.

### Quit
- Quit button on the floating buttons, right of the dim moon. The first tap turns it red; a second tap within 3 seconds stops recording and closes 7xDash.
- Quit app can be picked as a shortcut for steering wheel keys, controllers and stickers.

### Cabin passenger
- Shows the rear cabin camera (Cabin 2), also with Cabin 1 or Cabin 2 off in the camera profile; the camera is then opened for the window only, not recorded.
- No longer opens blank: the window gives its picture back when closed, re-attaches when no frame arrives for 4 s, and says why when the car has no cabin camera.

### Home
- Fits the screen: the widget column takes 30% of the width, and the cards take 2 to 4 columns with rows of equal height, scrolling when they do not fit.

### Beta features
- New Settings > Interface > Beta features switch, off by default. Beta features are hidden and do not run while it is off.
- Where I parked (beta): when the car shifts into P, 7xDash reads the floor and bay signs from the cameras, offline, and shows them with a photo in the notification shade and on 7xDash web. Home card with an Auto on P switch, and a Where did I park shortcut.

### Logs
- Black box lines for start-up, switches, exits, quitting, AirPlay audio focus and the outside speaker are in English.

## [1.1.14-beta] - 2026-10-24

- Videos cast from the iPhone (the AirPlay button inside a video app) now ask the car for media audio focus, so their sound plays without starting a radio channel first.
- Outside speaker: cast videos also play on the outside speaker, not only AirPlay music and screen mirroring.

## [1.1.13-beta] - 2026-10-24

- AirPlay sound plays as soon as the iPhone connects, without starting a radio channel first. 7xDash now asks the car for media audio focus while AirPlay audio plays (the car opens its media channel only for the app holding it), and its output counts as media, not game. Starting AirPlay may pause the radio or another media app.
- Outside speaker: AirPlay audio now reaches the outside speaker the same way the megaphone does. The black box notes the outside speaker track and which device the car routed it to.

## [1.1.12-beta] - 2026-10-24

- Outside speaker now plays what you AirPlay to 7xDash, at its own volume, as well as on the cabin speakers. No more Start now screen capture prompt. The 1.1.10 black box showed copying the head unit's own sound cannot work on this car: CarPlay and music apps refuse capture, and even apps that allow it come back silent. While the megaphone talks, the music outside drops to 15% as before.
- Video links the phone hands over (played in 7xDash's own player) are not sent outside yet.

## [1.1.11-beta] - 2026-10-23

- Quit button moved from the side rail to the floating buttons, right of the dim moon. The first tap turns it red and asks to tap again; a second tap within 3 seconds stops recording and closes 7xDash.
- Quit app can now be picked as a shortcut for steering wheel keys, controllers and stickers.

## [1.1.10-beta] - 2026-10-23

- Quit button in the side rail, right under Dim. It asks before quitting, because quitting stops recording. New "Quit app" shortcut action quits straight away.
- Outside speaker: after 6 seconds of pure silence from the head unit, the black box lists every app playing and whether it allows its sound to be captured, and the screen says when the playing app (CarPlay and some music apps) blocks capture.
- Black box log lines for start-up, switches, exits and quitting are now in English.

## [1.1.9-beta] - 2026-10-23

- Cabin passenger (and its shortcut) shows the rear cabin camera, Cabin 2, again. 1.1.8 opened the Cabin 1 slot, which on the car is the driver face camera. With Cabin 2 off in the camera profile, the rear cabin camera is built for the cabin passenger window only, as 1.1.8 did for Cabin 1.

## [1.1.8-beta] - 2026-10-23

- Cabin passenger works with Cabin 1 off in the camera profile. The front cabin camera is built for the cabin passenger window only: it is not recorded, not in photos, and the main screen layout stays as the profile says. Turning cabin passenger on for the first time restarts the camera pipeline once (a recording in progress ends its segment and carries on).
- Cabin passenger no longer stays blank when there is no front cabin camera at all: it says why (not in the head unit's camera list) and turns itself off.

## [1.1.7-beta] - 2026-10-22

- Cabin passenger: still opens blank from a shortcut on some cars. This build writes a trace of every open to `Download/EVCam_Log/cabin-yyyyMMdd.log` (on the USB stick, else internal storage): the shortcut, the window, the camera connection and its state, frames received and drawn, and the automatic retries. Send it after a blank open.

## [1.1.6-beta] - 2026-10-22

- New beta Outside speaker: what the head unit plays (music, radio, AirPlay) also plays on the outside speaker, the one the megaphone uses. Home card (with Beta features on) and a new Outside speaker on/off shortcut; hold the card for its section in Settings > Megaphone, with its own volume. Android only lets an app hear other apps through a screen capture grant, so every start asks on the screen: tap Start now. Apps that block capture stay silent outside. While the megaphone talks, the music drops to 15%. The megaphone's voice is no longer captured, so it is not played twice.
- 7xDash web: an Outside speaker card turns it on or off and sets its volume, and sets the megaphone volume. Turning it on from the web still needs Start now on the car screen.

## [1.1.5-beta] - 2026-10-22

- Home fits the screen: the widget column takes 30% of the width (240-360dp), and the feature cards take 2 to 4 columns depending on the space, with rows of equal height. When there are more rows than fit, the cards scroll.
- New Settings > Interface > Beta features switch, off by default. While it is off, beta features are hidden from the home page and their automatic triggers do not run. Beta now: Where I parked (home card, and Auto on P). The Where did I park shortcut still works.

## [1.1.4-beta] - 2026-10-22

- Cabin passenger: fixed the window sometimes opening blank. Closing it used to throw away its picture while the cabin camera was still sending to it, which stopped the whole cabin stream (window, main-screen cabin pane and cabin recording) until the camera rebuilt it. The window now hands its picture back, like Super mirror, and takes it back when opened again. It also re-attaches when no new frame arrives for 4 s, and after the camera pipeline restarts.

## [1.1.3-beta] - 2026-10-22

- Home: the feature cards are more compact so all four rows fit. Smaller icons, one-line descriptions, and smaller Flash-to-pass and Auto on P pills.

## [1.1.2-beta] - 2026-10-22

- Where I parked: when the car shifts into P, 7xDash reads the floor and bay signs (B2, LEVEL 4, 5F, A-12, ZONE C 045…) from the front and side cameras on the car, offline. The result pops up in the notification shade with a photo, and goes to 7xDash web over the Car Link (it waits and resends when the car park has no signal). Reads Latin letters and digits only, not Thai. Needs the main screen running.
- Home: new Where I parked card. Tap to read the signs now; the Auto on P pill turns the automatic read on or off (on by default).
- Shortcuts: Where did I park.

## [1.1.1] - 2026-10-22

- Shortcuts: Toggle Google Drive upload. Shows an error when Drive is not connected and leaves the switch as it is.
- Shortcuts: Take photo (every camera), AirPlay on/off, and EQ on/off. Photo stays on the current page. EQ stays off if the head unit refuses the equalizer.

## [1.1.0] - 2026-10-18

- Settings reorganised into tabs. New tabs for Shortcuts, Smart sticker (with BLE signals), Controller, Megaphone and Side mirror, at the top of the list; Dim overlay keeps its own tab. Megaphone shows its button, volume and speaker settings right in the tab.
- Side mirror (turn-signal side view) moved out of Super mirror into its own tab, with new defaults tuned on the car: view width 86°, aim back 52°, aim up 17°, rotate left and right 37°, stays open 500 ms after the signal, and fills the whole HUD (width and height 100%). HUD width now goes up to 100% (was 40%); with both side mirrors on the HUD each picture stays under half the width. Settings you already changed are kept.
- Home: long-press Blind spot opens the Side mirror tab; long-press Megaphone opens the Megaphone tab.

## [1.0.15-beta] - 2026-10-18

- AirPlay casting starts much sooner. Before playing, the receiver fetched every YouTube track list through the iPhone, about 19 of them at ~0.6 s each. It now keeps only what the car plays (H.264 at 360p-1080p and the better audio in every language), about 6 lists. The player also starts after 1 s of video instead of 2.5 s.

## [1.0.14-beta] - 2026-10-18

- AirPlay casting downloads over the car's Wi-Fi when it has one with internet, instead of the car's own mobile data (the 7X sends everything over its in-car network by default, even on a home Wi-Fi). Falls back to the default network otherwise; the log says which route each cast used.
- AirPlay log: "iPhone at" now finds the car's Wi-Fi (inside the virtual-app host Android only shows 7xDash the default network, so it said "not on any of the car's networks").

## [1.0.13-beta] - 2026-10-18

- AirPlay casting follows the audio track picked on the iPhone. The receiver used to keep only the language matching the car's setting and drop the rest (a Thai video played its English auto-dub); now every language YouTube offers reaches the player, YouTube's own default plays first, and the player switches when you pick another track.
- AirPlay log: network lines ("net:"). Which network the car uses for internet (its own mobile data, a Wi-Fi router, or a phone hotspot, with Wi-Fi name and router), every time that changes; where each connecting iPhone is; and how much data each cast or mirroring session received and over what.

## [1.0.12-beta] - 2026-10-18

- AirPlay: "Video casting" switch on the AirPlay page (on by default). Off keeps the iPhone on screen mirroring, so YouTube no longer switches to casting and the car uses no internet for it.
- AirPlay page: the status line follows the app language (it could show English on a Thai screen).

## [1.0.11-beta] - 2026-10-18

- AirPlay log: long messages are no longer cut (up to 16 KB per line), so a cast's full track list and the iPhone's track choice are recorded.

## [1.0.10-beta] - 2026-10-18

- HUD notice: new Right position setting (default 20% in from the right), next to Left position, with a test card; the card runs between the two, so long notices no longer go past the right edge of the visible HUD.

## [1.0.9-beta] - 2026-10-18

- AirPlay video casting: tap the AirPlay button in a video's player on the iPhone and choose 7xDash. Only the video plays, in the floating window (ExoPlayer, HLS); play, pause and seeking follow the iPhone's controls. Copy-protected apps still won't play.
- AirPlay: new switch on the AirPlay page, "Show the picture while driving" (off by default, for passengers, with a warning). When on, the picture no longer hides in gear or while moving.
- HUD notice: the card runs full width, from its left position to the right edge. Long text wraps onto more lines (the card grows taller) instead of being cut. The card is slim: only as tall as its text, with little padding.

## [1.0.8-beta] - 2026-10-18

- AirPlay: fixed "see 7xDash but can't connect". The car's system mDNS told the iPhone an internal address (198.18.34.15). 7xDash now runs its own mDNS responder that answers each network with its own address (Wi-Fi 192.168.5.x), and stays off the car's internal links. Falls back to the system one if the mDNS port can't be shared.
- HUD notice: no "7xDash" line on top of the card any more; it took too much room.

## [1.0.7-beta] - 2026-10-18

- HUD notice: new setting (Settings > Rear view > HUD notifications, or long-press the home HUD card) to move the card right until it is fully visible; a test card shows on the HUD each time you change it. Default 20% from the left.
- AirPlay page shows the car's receiver address and port, with a Safari test for when the iPhone can't connect.
- AirPlay log: also records the address the car announces to the iPhone and every address it can be reached at.

## [1.0.6-beta] - 2026-10-18

- HUD notice: the card now sits left-aligned at the top-left of the HUD (8 px in), kept inside the screen; it no longer draws partly outside the visible HUD area.
- AirPlay: the receiver again offers the audio feature an iPhone expects from a mirroring receiver; without it the iPhone could see "7xDash" but not connect.
- AirPlay: fixed "AirPlay could not start" after turning it off and on quickly (the old receiver still held port 7000). Starts and stops now run one after another, and a busy port is retried, then spare ports 7001–7003 are used.
- AirPlay log on the USB drive: EVCam_Log/airplay-yyyyMMdd.log. It records the networks, each iPhone connection and request, the video and audio steps, and how the last run ended.

## [1.0.5-beta] - 2026-10-17

- AirPlay screen mirroring: the head unit shows up as "7xDash" in the iPhone's Screen Mirroring list. The iPhone screen plays in a floating window: drag to move, drag the corner to resize, double-tap for small or large, × to stop. Sound plays through the car speakers.
- AirPlay has its own page and a cell on the side rail. It stays on after a restart if you leave it on.
- The picture hides while the car is in gear or moving; sound keeps playing.
- Built on UxPlay through jqssun/android-airplay-server (both GPL-3.0). Music-only AirPlay and video URL casting are not included. Copy-protected apps show a black screen.

## [1.0.4-beta] - 2026-10-17

- Fixed "The head unit refused the equalizer." The EQ now falls back to a setup the head unit accepts, keeping the smooth curve, headroom and limiter when it can.
- HUD notices show at the top left instead of the centre.

## [1.0.3-beta] - 2026-10-17

- EQ is on the side rail.
- Built-in EQ presets: Flat, Rock, Jazz, Hip-hop, Pop and K-Pop.
- Five presets of your own (My 1 to My 5). Moving a fader on a built-in preset saves the curve to your last My preset.
- Cleaner EQ sound: smoother curve between the 15 faders, automatic headroom so boosts no longer clip, a limiter as a safety net, and lower processing delay.

## [1.0.2-beta] - 2026-10-17

- New app icon: a dashcam lens inside an orange gauge.
- One notice style everywhere: every message shows as the same 7xDash card, and also on the HUD when HUD notifications are on.
- HUD notifications show 7xDash's own messages (recording, captures, photos, dim, mirror, megaphone). No permission needed.
- No more mixed languages: services, notices and pop-ups follow the app language, and the Language setting has a single-language title.
- Instant capture and flash-to-pass are one feature: tap the card, press a shortcut, or flash the high beam (switch on the card). Saved captures has its own card.
- The home Photo card takes a photo in place instead of opening the camera page.
- New shortcut actions: Take photo (surround) and Take photo (cabin).
- About: thanks to dts88, maintainer of zeekr-shortcut-car.

## [1.0.1-beta] - 2026-10-17

- Google Drive sign-in is built in: the release now carries the OAuth client, so there is no client ID or secret to paste on the car.

## [1.0.0-beta] - 2026-10-17

First 7xDash build for the Zeekr head unit, based on zeekr-shortcut-car 2.11.47-beta.

- Home screen in the Zeekr OS 7 style: clock and drive-recorder widgets with a live camera picture, and one card per feature.
- Fixed control bar on every page: Home, Record, Dim, Rear camera, Instant capture, Megaphone, Settings. Can sit on the left or the right.
- Drive recorder for surround and cabin cameras, with the driving info bar.
- Photo, instant capture and flash-to-pass capture.
- Rear camera mirror and turn-signal blind-spot view, on the screen or the HUD.
- Other apps' notifications on the HUD.
- Smart sticker (ZEEKR_button) and shortcuts.
- Megaphone through the outside speaker.
- Remote view and Google Drive upload.
- Settings with a Basic / All switch. Basic shows the everyday options only.
- Vertical equalizer.
- English and Thai.
