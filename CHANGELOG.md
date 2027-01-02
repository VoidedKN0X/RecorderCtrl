# Changelog

What changed in each RecorderCtrl release. Every release on the [Releases page](https://github.com/VoidedKN0X/RecorderCtrl/releases) also lists the exact changes in that build.

To publish a new version: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add a section here, and push to `main`. Pushes without a version bump only build; they don't make a release.

## v0.14.11 (2027-01-02)

Checked before this release was published, with builds shrunk like the released one, without internet, and without a crash. **On a Samsung Galaxy S9:** updated from 0.14.10 with the app lock on, where a wrong PIN was refused and the right one opened the app; a new PIN, with Back tapped twice while it was being saved; the lock off and on again, with restarts; nine settings changed, which were kept after a restart; and its tallest panel, the choice of a quality, in six text sizes on its side and in three upright: opened, an entry tapped, scrolled to its last line and closed with Back. **On an Android emulator, without its speech-to-text part:** a recording of 12 seconds with a made-up microphone, renamed and trimmed; the trimmed copy's name of 50 characters, changed, which kept its 50 characters; and the line with the date, length and size at the largest text, upright and on its side. **Not tried:** a real microphone, turning speech into text, and a real fingerprint; nothing in them changed.

### Fixed
- **A panel that fills almost the whole screen reacts to taps.** In two of the Ctrl apps, such a panel took no tap and didn't close with Back, with the phone on its side or with large text. RecorderCtrl has the same kind of panel; a narrow strip above it stays free now.
- A recording with a name longer than 40 characters is no longer cut to 40 when you rename it. The name can't get longer than it was: what you add pushes out the end.
- With large text, the date, length and size of a recording are shown in full.
- With large text or the phone on its side, the question about settings that can't be read scrolls to its end, like the other questions.

## v0.14.10 (2026-12-31)

Checked before this release was published, with builds shrunk like the released one that had no network permission, and without a crash. **On a Samsung Galaxy S9:** updated from 0.14.9 with the app lock on, where a wrong PIN was refused, the right one opened the app and the recordings were kept; "Forgot PIN?" read to its end in German with the largest text, upright and on its side, and left with "Cancel"; and the app lock turned off and on again, with a restart after each. **On an Android emulator:** "Forgot PIN?" in German, English, Dutch and French with the largest text, upright and on its side, to its last word; a question with a field and the keyboard open: the typed text stayed in sight with normal and with the largest text, upright and on its side, also when the phone was turned, and "Save" saved it; the handles on "Trim or cut" dragged in from both edges with slow and quick swipes: they moved, where the page of 0.14.9 closed; the search under "Recordings" typed with the phone on its side, in English and in German with the largest text; the menu of a made-up transcript on its side, in both, to its last line, and the transcript saved as text and as subtitles and deleted; a recording renamed; all settings changed and still there after a new start; the settings file saved and read into a new installation. **Not tried:** recording with the microphone with this version, and a real finger.

### Fixed
- **With large text or the phone on its side, a question uses more of the screen and scrolls as a whole,** so that a long one can be read to its end. Buttons that don't fit beside each other stand under each other.
- **With the phone on its side, what you type in the search field under "Recordings" stays in sight.** It stood behind the keyboard. The title makes room for it while the keyboard is open.
- **With the phone on its side, the menu of a transcript scrolls to its last line.**
- With large text, titles get more lines instead of ending in dots.
- **While you type in a question, the field stays in sight and the buttons come right after it.** Before, they were behind the keyboard, with large text and with the phone on its side.
- **On the page "Trim or cut", the handles can be dragged from the edge of the screen.** Android took a swipe that started there for "Back" and the page closed.
- While a list is open at the bottom of the screen, the letters of the status bar follow a change between light and dark.

## v0.14.9 (2026-12-27)

Checked before this release was published, with test builds shrunk like the released ones, without internet, with made-up recordings and transcripts; no crash was logged. **On a Samsung Galaxy S9:** after updating from 0.14.8 with the app lock on, the PIN and the recordings were kept, also after a restart, and a wrong PIN was refused. A transcript saved as text and as subtitles was whole although Android had ended RecorderCtrl while the file page was open; the PIN was asked first. Saving the settings while they couldn't be read, with RecorderCtrl ended in the same way, left no new file, and an earlier file as it was. **App lock:** off and on again, each with a restart; Cancel and Back tapped while it was being saved; the PIN page with the phone on its side, in Dutch and German with large text, where digits already typed stayed; "Forgot PIN?" to the end, and a new recording after it. Turning on the fingerprint asked for the PIN first, and it stayed off after a wrong PIN and after Back, with a stand-in for the finger. **Looks:** the first page in Dutch, German and French, and the list and the settings in the light theme and with large and the largest text. **On an Android emulator:** the transcripts again, also over an earlier file; with the recording gone, 0.14.8 emptied that earlier file and said "Saved", and this version left it as it was and left no new file behind. The app lock again, with the emulator's made-up fingerprint reader: the finger opened the app, a finger nobody had saved didn't, and the switch stayed off after Cancel. **Not tried:** a real recording with the microphone, making a transcript, and a real finger.

**Correction (31 December 2026):** in the test copy used for the fingerprint, its key wasn't tied to the finger as in the released app, so the finger that opened the app was only a stand-in for a finger. The same code was tried with the real key in CraftyCtrl and PaperCtrl.

### Changed
- **Turning on fingerprint unlock asks for your PIN first.** That way nobody can add their own finger while the app happens to be open. If it is on already, nothing changes.

### Fixed
- **A transcript that can't be read any more no longer empties the file you save it to.** When Android had closed RecorderCtrl while you chose the file, and the recording was gone, the older file you picked was left empty and the app said "Saved". Now the older file stays as it is, a new one isn't left behind, and the app says that it couldn't save.
- Turning the lock off is refused when the app locks at that same moment.
- Back and Cancel no longer leave a PIN page while your PIN is being checked or saved. The page says "Saving…" meanwhile.
- The PIN keys no longer move when a longer message comes or goes.
- With the phone on its side, the PIN keys are beside the title. Before, some or all of them were below the edge of the screen.
- The message when "Forgot PIN?" couldn't delete everything is short enough to be read whole.
- After a wrong PIN, some of the keys you had pressed lost their background.
- When your settings can't be read, saving them to a file says so and leaves no empty file behind.
- With large text, long texts in the settings are no longer cut off with dots.
- In Settings, two different rows were both called "Microphone" (not in Dutch). The one for how the sound is processed is now "Microphone mode".

## v0.14.8 (2026-12-26)

Checked before this release was published, on a Samsung Galaxy S9, with made-up sound and made-up transcripts, in test copies shrunk like the released ones, without internet and without a crash. **By tapping:** typing the PIN after updating from 0.14.7, and turning the app lock off and on again. A recording deleted while its transcript was still being saved: 0.14.7 left the transcript on the phone, this version leaves nothing. "Forgot PIN?" while a trimmed copy was still being made: recordings, transcripts and key were gone, and still were after the trim had ended; a recording made after that stayed after a restart. An ordinary trim arrived in the list with the right length, and its original stayed. **With test commands:** saving the transcripts, and slowing down the saving and that one trim so that there was time to tap. A transcript that 0.14.7 left behind isn't cleaned up yet. **Not seen:** the real microphone, a real fingerprint, the reset with a real screen lock, a full phone, and the phone switching off during those seconds.

### Fixed
- **A deleted transcript doesn't come back.** When you deleted a recording, or everything with "Forgot PIN?", just while its transcript was being saved, the transcript stayed on the phone. It is dropped now.
- A trimmed copy that was still being made during "Forgot PIN?" is deleted too.

### Security
- "Forgot PIN?" also deletes the key that the names and transcripts were encrypted with, and only counts when all of it is gone.

## v0.14.7 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with test builds shrunk like the released ones, without internet and without a crash. **The part that reads the real microphone was not run on a phone:** instead of it, the lossless recorder got made-up sound that counts up, so that a missing piece shows. Whether the last word before Stop or Pause is there now wasn't heard. **With taps, as you would do it:** Record, Pause, Resume and Stop gave one recording of the right length that opened, with everything up to the pause and up to the end in it and nothing missing in between. After Stop was tapped twice, the recording was saved once, and a new one that was started afterwards went on until its own Stop. After the quality was set to Lossless, exported settings held that. The app lock was turned off and on again. **With test commands, because taps weren't quick enough to come while a recording is being saved,** and with a simpler made-up recorder: Stop and Record right after each other, and Pause and Stop twice; each recording was saved once. **Also seen:** a lossless file that was cut off, with three seconds in it of which only one was marked as written, was listed as one second long by 0.14.6 and as three by this version. A recording that 0.14.6 already listed too short keeps that length. Updating from 0.14.6 with the app lock on kept the recordings and their bookmarks. **Only read in the code or in automatic tests:** storage that hangs, another app that asks for a recording, and exporting the settings after Android ended RecorderCtrl.

### Fixed
- **The very end of a lossless recording is no longer cut off.** When you paused or stopped, the last bit of sound that the microphone had already given wasn't written: usually up to a tenth of a second, more when the phone's storage was slow.
- A lossless recording that was cut off, for example because the battery ran out, keeps its last two seconds too. They were in the file, but weren't played.
- Stopping no longer waits without end when the phone's storage hangs. What was written until then is kept.
- A second tap on Stop while a recording is being saved no longer interrupts the saving, and a new recording that you start meanwhile no longer ends with it.
- An app that asks RecorderCtrl for a new recording no longer gets the one that was just being saved.
- An exported settings file always holds your own settings, also when Android ended RecorderCtrl while you were choosing where to save it.

## v0.14.6 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with test builds shrunk like the released ones and made-up sound files, without the microphone, without internet and without a crash: updating from 0.14.5 with the app lock on, where the recording, its name and its bookmarks stayed; turning the lock off and on again; damaged settings, which 0.14.5 silently replaced by the standard ones and this version says and keeps, with "Try again" and "Start over"; a damaged lock file, where the PIN still worked; and "Forgot PIN?" to the end. **Only in automatic tests:** a full storage, a lock that can't be turned off or reset because nothing can be saved, and both lock files damaged. **Not tried:** a real recording and a real fingerprint.

### Fixed
- **Settings that can't be read are no longer taken for the standard ones.** RecorderCtrl says so and lets you try again or start over. Until then RecorderCtrl hides itself in screenshots and recent apps, transcribes nothing by itself, and shows no name of a recording on the lock screen, and nothing is written over the damaged file.
- **A damaged lock file no longer turns the app lock off.** RecorderCtrl keeps a second copy, and your PIN is checked with that. If both can't be read, the app stays locked.
- "Forgot PIN?" only turns the app lock off once everything it deletes is gone from the phone, the names and bookmarks of your recordings too. When something can't be deleted, the lock stays on and RecorderCtrl says so.
- Turning the app lock off only counts once that is saved. When it can't be, the lock stays on, your PIN keeps working and RecorderCtrl says so.

## v0.14.5 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with test builds shrunk like the released ones. The microphone was never used: the recordings were made-up silent files, and Android's media reader was made to fail. With 0.14.4 a finished recording and a cut-off one were gone then. This version kept them and showed them in the list, and once the reader worked they had their length and one was played. Also tried: a cut-off recording with the file name of another one, one without any sound at two starts, deleting one by hand while it can't be played, saving a copy of one, a new name given while the names couldn't be opened, and the update with the app lock on. Not tried: a real recording that Android can't read.

### Fixed
- **A recording you finished is never deleted because Android can't read it for a moment.** Earlier versions looked once at a recording right after you tapped Stop, and deleted it when that failed. It now stays in the list, marked "Can't be played right now". You can try again, share it, save a copy or delete it.
- **A recording that was cut off is kept when there is any sound in it,** also when it can't be played now. One without any sound is only removed at the second start of the app.
- **A recording never takes the place of another one** with the same file name.
- When names and bookmarks can be opened again after a time without them, nothing chosen meanwhile is lost: a new name stays, and the old bookmarks come back with it.
- **The Recordings page no longer closes the app when two recordings have the same time.** That could happen when two cut-off recordings were recovered at one start.
- A recovered recording shows the time it was made, not the time it was recovered.

## v0.14.4 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with made-up recordings and test builds shrunk like the released ones. The S9 has no separate security chip, so lost and busy keys, the fingerprint and the phone's screen lock were stand-ins. Tried: updating from 0.14.3 with the app lock on, closed by force at each step of the move to the new key; a key that is busy, lost and back again; new recordings while the old names can't be opened; both ways back in when the PIN's key is lost; and a cut-off recording that can't get its name: 0.14.3 deleted it, this version keeps it and shows it at a later start. No recording was made with the microphone.

### Fixed
- **Your PIN works again after a phone update that broke its key.** Some phones lose the key behind the PIN when the system is updated, and then refuse the right PIN. RecorderCtrl now says so, and lets you in with your fingerprint or by resetting the lock with your phone's screen lock. What the app keeps stays.
- **Names, bookmarks and transcripts after a phone update.** Some phones lose the key that encrypts them when the system is updated. The key is now kept in a way that doesn't depend on the phone's separate security chip; a key that still works moves over by itself.
- **When the key doesn't work, the app says so** in the Recordings list, and offers to try again. Your recordings are all there and can be played, shared and changed. The names you gave come back by themselves if the key works again. What was encrypted only with a key that is really lost can't be recovered.
- **When the phone's secure storage is only busy for a moment, nothing is moved or replaced.** The app waits and asks again.
- **Names, bookmarks and transcripts are never saved unencrypted any more.** Earlier versions did that when there was no key.
- **Transcripts that were set aside more than once** are all looked at again, not only the first.
- **A save that can't be put in its place no longer removes the copy that was there.**
- **A recording that was cut off is only deleted when it can't be played,** no longer when it couldn't get its name.

## v0.14.3 (2026-12-23)

Seen on a Galaxy S9 with this version's code and a made-up sound instead of the microphone: the calm page, back to tenths after a touch, and the update from 0.14.2 with the app lock on and its recording kept. Left alone while recording, the app took 8 to 10 % of one processor core between 10 and 40 seconds after the last touch, against 19 % in 0.14.2 (three measurements each). In the first ten seconds nothing changes.

### Changed
- **The Record page is calm sooner when you leave it open:** ten seconds after the last touch instead of half a minute. The time then shows whole seconds and the page is drawn twice a second. Touch the screen and it is back to tenths at once. The recording itself doesn't change.

## v0.14.2 (2026-12-23)

Seen on a Galaxy S9 with the code of this version, dark, in English: the calm page after half a minute, pause, resume, a bookmark, going to another app and back, saving, playing a recording, and the update from 0.14.1 with its recording kept. Left alone, recording with the page open now takes about 8 % of one processor core, against 27 to 30 % before (three measurements each); in the first half minute it is as before.

### Changed
- **The Record page is calm when you leave it open.** After half a minute without a touch, the time shows whole seconds and the page is drawn twice a second instead of ten times. Touch the screen and it is back to tenths at once. The recording itself doesn't change.

## v0.14.1 (2026-12-23)

Seen on a Galaxy S9 with the code of this version: recording, pause and resume, a bookmark, saving, recording with the app in the background, dark and light, and the update from 0.14.0 with its recording kept. Playing a recording was not tried again; nothing in it changed. The processor time was measured once for each version: 8.8 seconds per 20 seconds of recording before, 5.9 now.

### Fixed
- **Recording with the app open costs a third less of the phone's processor** than in 0.14.0, and each picture on the Record page is drawn faster. The page looks the same. Recording with the app in the background already cost next to nothing.

## v0.14.0 (2026-12-22)

Seen on a phone with this version: recording, saving, playback, and recording and playback in the background. Pause, bookmarks, the name in the media controls and the update from the version before (recordings kept) were seen on a test build before the last changes to the recording page.

### Added
- **Name in the media controls** (Settings › Privacy and security, off by default). Android's media controls and the lock screen say "Playing a recording"; with this on they show the recording's name instead. Not offered while the app lock is on, because those controls show on the lock screen. The same switch as in RecorderCtrl for Linux.
- **Tap the tab you're on to go back to the top** of Record or Recordings (the side rail in landscape does the same).

### Fixed
- **Largest text sizes:** the names of settings are no longer cut after two lines.
- **Stop and save** is no longer cut off in German and French or with large text: it gets a row of its own when the names don't fit side by side. The word under the running time no longer breaks in the middle either.
- **Recording with the screen on used far more of the phone than it needed.** The running time, the ring and the loudness bars are now drawn in layers of their own: ten times a second only those few pixels are drawn again, not the whole page and the blurred tab bar with it. On an older phone: 9.2 seconds of processor time per 20 seconds of recording instead of 24, and about 10 drawn frames a second instead of 60.
- **The recording clock kept ticking ten times a second with RecorderCtrl in the background** (another app in front while recording). It now only ticks while the page is on screen; the recording itself was never affected.
- **Playback:** the position is read four times a second instead of ten, and only while a screen shows it. Android's own media controls count by themselves.
- **Turning the phone** no longer starts the page you were on again.
- **The selected tab's name** in the bottom bar could stay hidden after it hadn't fit once; it now shows whenever there is room.
- **Side rail (landscape, tablets):** tab names keep a margin and end in an ellipsis instead of touching the edge.
- Text fields ask the keyboard not to learn from what you type.

### Behind the scenes
- The blurred tab bar is drawn by RecorderCtrl's own code now (one library fewer in the app).
- Releases are now signed with APK Signature Scheme v3 as well as v2 (same key: installs as an update). Every release build is checked for unexpected permissions, libraries with known vulnerabilities and logging, and the unit tests run before a release is built.

## v0.13.2 (2026-12-15)

Checked on a phone with a debug build before this release was published: Back, the bottom bar, landscape, large text and Dutch. The fix for opening the app from a notification after Android closed it is covered by unit tests only, and the settings switch change is checked in code only.

### Fixed
- **Back tapped twice quickly** on a screen could also close the screen under it and leave an empty screen. Back is now ignored while a screen is still closing, and never closes the first screen.
- **Opening the app from a notification, link, share or shortcut after Android had closed it in the background** could do nothing; the app now takes it. Rotating the screen no longer takes the same one twice.
- **Large text and larger display size:** every tab of the bottom bar stays whole and tappable. The selected tab's name shows only when it fits; the tab keeps its name for TalkBack either way.
- **Landscape:** screens keep clear of the navigation buttons and the camera cutout at the side of the screen; the background still runs edge to edge.
- **Empty and error messages** stay clear of the bottom bar and scroll when large text doesn't fit them on screen, so their button is always reachable.
- **Settings switches** show their whole explanation instead of cutting it after three lines.

## v0.13.1 (2026-12-15)

The new position of the tab bar was checked on a phone with a debug build before this release was published; the rest is built and checked by CI.

### Changed
- **The floating tab bar sits lower.** It is now 12 dp above the navigation bar instead of 28 dp, so it sits closer to the bottom edge and covers less of the screen. Everything that floats above it (buttons and pop-up messages) and the room left at the end of lists move down with it, so the gaps stay the same.

### Documentation
- README: the Ctrl series table now lists DiagCtrl, the new offline phone test and report app. Docs only; the app itself is unchanged.
- README: the Ctrl series table now lists AuthCtrl, the new offline two-factor authenticator (TOTP, HOTP, Steam, Yandex and mOTP codes in an encrypted vault, with Aegis-compatible backups). Docs only; the app itself is unchanged.

## v0.13.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **A hidden easter egg.** A recording that is exactly 4:20 or 13:37 long gets a wink next to its length.

### Changed
- **System fonts only.** The app no longer bundles its own fonts: numbers, IDs and other fixed-width text now use your phone's built-in monospace font, and everything else uses the system font as before. The app is a little smaller too.

## v0.12.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **New look: Ctrl Tonal.** The background glows are gone. Every screen is built from deep, dark tones in one colour family (soft light ones in light mode), with cards as solid rounded blocks one tone above the background instead of glass.
- **Colours follow your wallpaper.** With "Colour from wallpaper" on (the default), the background, cards, text tones and accent all come from your wallpaper. Turn it off in Settings and the same tones are worked out from the app's own colour instead.
- **Buttons and the selected tab** use the accent: main buttons are filled with it, and the selected tab sits on a soft pill of a deeper accent tone instead of a white (or black) pill.
- **Stronger blur** on the floating tab bar: what scrolls under it is blurred more, and the bar is more see-through. "Reduce transparency" in Settings still makes it solid.
- **Switches** are one solid accent colour when on (no more two-colour gradient).

## v0.11.0 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **New look: Ctrl Island.** Cards and settings lists now sit in frosted-glass islands with rounded corners and a thin edge, over a true-black (or light) background with soft glows in two colours. Text inside cards keeps clear of the edges.
- **New app icon.** A drawn microphone on coral on a tile that follows your phone's theme: light in light mode, dark graphite in dark mode. With themed icons turned on, it takes your system colours like the other icons.
- **Reduce transparency** (Settings): turns the glass into solid panels and switches off the blur, if you find it easier to read or want to save a little battery.

### Changed
- **Colours from your wallpaper are now on by default.** The accent and the second glow colour come from your wallpaper (Material You). To keep the app's own green, turn off "Colour from wallpaper" in Settings; if you had turned it off before, it stays off.
- **Switches** run from the accent into the second colour when on, the knob is white and springs across, and the phone gives a light tick when you flip one.
- **Tab bar**: the floating tab bar is frosted glass that blurs whatever scrolls under it, and the selected tab is a soft tint of the accent instead of a solid white (or black) pill.

## v0.10.2 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Text and icons are readable again.** The previous version made screen backgrounds see-through to show the glow, and on those screens text and icons without their own colour, such as screen titles, list names and top-bar icons, fell back to black on the dark background. They use the theme's text colour again.
- **No more bright blocks in lists.** Every row drew its glow past its own edges, so the rows stacked their glow on top of each other and the top of a list showed a bright, hard-edged block of colour. Each row now draws only its own part of the glow, so the glow looks the same as on the rest of the screen.
- **Labels above the big number are no longer cut off.** The first and last letters of the small labels at the top of the main card (for example the label on the left and the sort order on the right) were clipped by the card's rounded corners, left over from when the card had a box.

## v0.10.1 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The status bar is no longer black.** The app asked Android to paint the status bar (and the navigation bar) a solid colour, which your phone draws over the app. Both are now see-through, so the accent glow carries on behind the clock and icons, and the gesture bar sits over the app instead of a black strip.
- **The glow on every screen.** Screens, top bars, tab rows and the lock screen used to paint a plain background over the accent glow, so it only showed on some screens, or only behind the status bar. They now draw the same glow, lined up with the rest of the app, so it looks the same everywhere and nothing shows through when a list scrolls under a top bar.
- **A softer status bar over pictures.** The layer behind the clock is now slightly see-through (92%), so over a backdrop or artwork it reads as a soft shade rather than a solid band, while text that scrolls under it stays hidden.

## v0.10.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **The Pulse ring on the main screen.** The recording time now sits inside a glowing ring that goes round once a minute, with the quality and bookmarks under it and the live levels below.
- **The status bar follows the theme.** The strip behind the clock and icons now shows the app's soft accent glow over its background instead of plain black (or white), and lists scroll softly under it instead of stopping at a hard edge.

## v0.9.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **Your phone's own font.** All text now uses your phone's system font (Roboto, or the font your phone maker uses) instead of the bundled Instrument Sans, so the app matches the rest of your phone. Numbers and code keep JetBrains Mono. The app is a little smaller because it no longer carries its own font.
- **A floating tab bar.** The tab bar at the bottom is now a rounded pill only as wide as its tabs, centred, slightly see-through with a soft shadow and no outline. The selected tab is a round white pill (black in light mode) with its name; the others show just their icon.
- **A smaller tab title.** Each tab's title is now 24-point semibold instead of the big bold heading, and sits right under "RecorderCtrl", so lists start higher on the screen.
- **Icons in small tiles.** Icons in lists and settings sit in small rounded grey tiles, and grey icons are drawn in the text colour so they're easier to see.

## v0.8.1 (2026-12-02)

Built and checked by CI only: not yet run on a phone when it was published.

### Fixed

- **"Colour from wallpaper" now reaches every control.** With the switch on, standard controls such as loading spinners, text cursors and selections, sliders and date or time pickers also take your wallpaper's colour instead of staying in RecorderCtrl's own colour.

## v0.8.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Colour from wallpaper.** A new switch in Settings, "Colour from wallpaper", lets RecorderCtrl use your wallpaper's colour (Material You) as its accent instead of its own, for the glow, switches, highlights and anything else in the accent colour. It's off by default; black, white and the rest of the look stay the same.

### Changed

- **No more boxes.** Lists, settings groups, cards and stat tiles no longer sit in grey boxes: everything is straight on the background, separated by spacing and thin lines, like AdCtrl.
- **The big card at the top is no longer a coloured box.** Its big number and text now sit straight on the background in white (black in light mode), with the accent kept for highlights.
- **A simpler header.** The top of each tab shows "RecorderCtrl" small and grey instead of the capitalised wordmark.
- **Main buttons are white pills** (black in light mode), like in the other Ctrl apps.

## v0.7.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **A new look: Pulse.** RecorderCtrl gets the calmer, more modern design that AdCtrl got first, replacing the violet "Signal" look. Dark mode is now pure black with deeper, borderless cards; light mode is a soft cool white. Dark or light still follows your phone.
- **A colour of its own.** RecorderCtrl's accent is now mint instead of violet, so each Ctrl app is easy to tell apart while they all share the same look.
- **A soft glow.** A faint mint glow sits behind the top of the screen.
- **The selected tab is a white pill** (black in light mode) in the tab bar, instead of a violet one.
- **Main buttons are white pills** (black in light mode) instead of violet rounded rectangles.
- **Rounder controls.** Switches, chips, small buttons and the profile picture are now fully round.
- **A new font.** Text uses Instrument Sans instead of Space Grotesk, and small labels use it too instead of a monospaced font, so the app reads more calmly.
- **Cards no longer have outlines**; they stand out from the background by their colour alone.

## v0.6.1 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

Built and checked by CI only: nothing here has been run on a phone yet.

### Fixed

- **A recording cut short by an error is kept instead of deleted.** When the recorder failed in the middle of a recording (the phone's media service stopped, storage ran full, another app took the microphone), RecorderCtrl tried to stop it, that failed, and the recording was thrown away. Now whatever was recorded up to that moment is saved as a normal recording when it can be played (Opus and Lossless recordings nearly always; an AAC recording that was cut off before it was finished can't be read and is still removed). A Lossless (WAV) recording's header is repaired first, as at start-up recovery. A tap on Stop right after Record, with nothing recorded yet, still saves nothing.

### Security

- **The recording's name no longer shows in Android's media player.** While a recording plays, Android's media controls (in the notification shade and on the lock screen, and apps with notification access) read the name from the playback session, not from RecorderCtrl's notification, so the lock screen could show the recording's name even though the notification itself hides it there. The media controls now only say "Playing a recording". The name still shows in RecorderCtrl's own notification when the phone is unlocked and in the app.
- **"Forgot PIN?" now asks for your phone's screen lock first.** Resetting RecorderCtrl's app lock deletes the recordings kept in the app, so it now needs your phone's own PIN, pattern, password or a strong fingerprint first; someone who picks up your unlocked phone can't simply reset it. Cancelling the prompt changes nothing. If your phone has no screen lock, the reset works as before, after the confirmation.

## v0.6.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **RecorderCtrl in French and German, following the phone's language.** Every screen, message and setting now also comes in French (polite "vous" form) and German (informal "du"), next to English and Dutch. Android's per-app language setting (Settings > Apps > RecorderCtrl > Language) now offers all four. Translated by Claude and checked by script for missing strings and placeholders; not yet read through by a native speaker or run on a phone.

## v0.5.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Bookmarks while recording.** While recording, tap **Add bookmark** on the Record screen or **Add bookmark** in the recording notification to mark that moment (at most one a second). The Record screen counts them, they're saved with the recording, and the recording's player in the Recordings tab lists them: tap one to play from there. A recording recovered after a crash has no bookmarks. Bookmarks are stored in the encrypted list of recordings.
- **Pause during calls** (Settings → Recording, on by default). While the phone rings or a phone or internet call is going on, a recording pauses by itself ("Paused for a call") and carries on when the call is over, unless you pressed Pause or Resume yourself in the meantime. RecorderCtrl only looks at Android's audio mode for this; it gets no phone permission and learns nothing about the call.
- **Microphone choice** (Settings → Recording → Microphone): Automatic (as before), Phone, Wired or USB, or Bluetooth. A Bluetooth headset's microphone is recorded in mono with voice processing, because that's the only way Android offers it. If the microphone you chose isn't connected when you start, the recording uses the phone's own choice and the Record screen says so. Needs confirming on your phone, especially Bluetooth.
- **Lossless quality.** A new **Lossless** option records 16-bit PCM WAV at 48 kHz (about 330 MB an hour, 660 MB in stereo), with nothing thrown away. A lossless recording that's cut off by a crash or power loss is repaired and recovered like the others. WAV files stop just before their 4 GB limit (about 6 hours in stereo) and are saved.
- **Trim and cut.** The scissors in a recording's player open **Trim or cut**: pick a part with the slider (and nudge the start and end a second at a time), play it, then **Keep only the selection** or **Remove the selection**. The result is saved as a new recording ("… (trimmed)" or "… (cut)") with the bookmarks moved along; the original stays as it is, so delete it yourself if you don't need it. Nothing is re-encoded: WAV is cut to the sample, .m4a and .ogg to the nearest audio packet (about 20 ms).
- **Playback controls in the notification.** While a recording is loaded in the player, a notification (and Android's media controls) has play/pause and 10 seconds back or forward; swipe it away to stop. On the lock screen it only says "Playing a recording". While the app lock is locked it can pause and stop but not start playback.
- **Transcribe while charging** (Settings → Speech to text, off by default). Recordings that have no transcript yet are transcribed by themselves, oldest first and one at a time, while the phone is charging, with the usual progress notification. Unplugging stops it and it carries on the next time; one that fails or that you cancel is left alone until RecorderCtrl restarts. It needs an imported model and **Unrestricted** battery use (Android only lets an app start this in the background then; Settings links to App info). After a phone restart it's set up again the next time RecorderCtrl runs.
- **Export and import of settings** (Settings → Export and import). Saves your recording and speech-to-text settings (quality, stereo, microphone mode and choice, pause during calls, keep screen on, language, transcribe while charging) to a JSON file you choose, and imports such a file after showing what you'll get and asking first. Recordings, transcripts, the speech model, the PIN, the app lock and the privacy settings are never in the file and an import never changes them.

- **RecorderCtrl in Dutch.** When your phone is set to Dutch (Nederlands), RecorderCtrl now shows every screen and notification in Dutch (Belgian Dutch, informal "je"); in any other language it stays in English. It follows the phone's language setting (also Android's per-app language), with no language choice inside the app. Technical names (whisper.cpp, ggml, AAC, Opus, WAV), units and the app name stay as they are. New recordings get a Dutch default name ("Opname …") when the phone is in Dutch; existing names don't change.

### Changed

- The recording notification has a third button, **Add bookmark**.

## v0.4.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published. It is the first release built with the new build tools (Android Gradle Plugin 9, stricter code shrinking), so update over your installed version and check that your data and settings are still there.

### Changed

- **Renaming a recording no longer makes the screen wait for storage.** The list of recordings (which is encrypted and written safely to disk on every change) was saved on the screen's own thread when you renamed a recording, and had to wait its turn if the app was still reading the recordings just after opening. It is now saved in the background, like adding and deleting a recording already were. The new name shows a moment after you confirm it instead of in the very same instant; nothing else changes.
- **Newer build tools and libraries; nothing changes in how RecorderCtrl looks or works.** RecorderCtrl is now built with the current stable toolchain: Android Gradle Plugin 8.11.1 → 9.5.1, Gradle 8.14.3 → 9.9.2, Kotlin 2.2.0 → 2.4.21 (with its Compose and serialization compiler plugins) and Compose BOM 2025.07.00 → 2026.09.00 (Compose 1.12.1, Material 3 1.4.0). The libraries move to the versions the newest Ctrl apps use: AndroidX Activity 1.10.1 → 1.13.0, Core 1.16.0 → 1.18.0, Lifecycle 2.9.1 → 2.10.0, Navigation 2.9.1 → 2.9.8, DataStore 1.1.7 → 1.3.0, kotlinx.serialization 1.9.0 → 1.13.0 and kotlinx.coroutines 1.10.2 → 1.11.0. No library was added, and the app is still Google-free and offline (CI checks both).
- **Compiled against the Android 17 SDK.** Compose 1.12 needs `compileSdk` 37, so that goes from 36 to 37. The Android versions RecorderCtrl runs on and targets are unchanged (`minSdk` 35, `targetSdk` 36), so Android treats the app exactly as before.
- **The app is shrunk by a newer R8.** Android Gradle Plugin 9 compiles Kotlin itself (the separate Kotlin Android plugin is gone from the build files) and brings the R8 version that understands Kotlin 2.4. RecorderCtrl's own keep rules are unchanged.
- The checksums Gradle verifies every download against (`gradle/verification-metadata.xml`) were regenerated on CI for the new versions. Built and checked by CI only; not yet run on a phone.

### Security

- **The signing key is no longer available to the build.** Until now the release key and its passwords were present in the same GitHub Actions job that runs Gradle, so any build plugin or library could in principle have read them. The build job now has no secrets at all and produces an unsigned APK. A separate job, which checks out no code and runs no Gradle, signs it with `apksigner`, and then refuses to hand it on unless it is signed by exactly the certificate published in SECURITY.md and README.md and its contents are identical to what the build job made. Builds are signed with the same key and the same signature scheme (v2) as before, so updates install as usual. Nothing in the app itself changed for this.
- **The build checks that the published fingerprint and the enforced one are the same.** If `build.yml`, SECURITY.md and README.md ever disagree about the signing certificate, the build fails.

### Project

- **Builds no longer use a saved Gradle cache.** Ctrl apps had builds fail with "Dependency verification failed ... from repository Gradle Central Plugin Repository", and keep failing until the caches were deleted by hand. The cause, reproduced on DateCtrl: with a restored cache Gradle still fetches the plugin files from Maven Central on every build; when Maven Central can't be reached for a moment, Gradle takes the Kotlin plugin "marker" file from the Gradle plugin portal instead, the portal serves a different file under the same name, verification rightly refuses it, and the failed run then saved that state as the cache for every later run. Now every build and the code scan start from a clean Gradle home, and the plugin portal is no longer a plugin source at all (`settings.gradle.kts`): everything the build needs is on Maven Central and Google's Maven. Dependency verification itself is unchanged and as strict as before.
- The new build-and-sign path has run for ordinary builds only. RecorderCtrl's release job (publishing) has not run with it yet; the next real release is its first use here.

## v0.3.0 (2026-11-20)

**This release encrypts some of what the app stores on the phone. An older version cannot read it afterwards, so export or back up anything you need before you update (details below).** Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **Transcripts and the list of recordings are now encrypted on the phone.** Every transcript (`<recording>.transcript.json`) and the index that holds your recordings' names, dates and lengths (`recordings.json`) are sealed with AES-256-GCM under a random 256-bit data key. That key is stored in `data.key` in RecorderCtrl's private storage, itself encrypted by a key in the phone's secure hardware (Android Keystore, StrongBox when the phone has it) that can't be exported. This protects those files when they are copied off the phone (a backup image, a forensic copy, a rooted file manager); it does not protect against something already running inside RecorderCtrl while the app is open. The key needs no fingerprint or PIN, so a transcript can still be saved with the screen off, and it is independent of the app lock.
- **The audio itself is deliberately not encrypted by this change.** Recordings stay ordinary audio files in RecorderCtrl's private storage (still protected by the phone's own storage encryption and invisible to other apps). The reasons: the recorder writes them while recording and that path must not change; Android's player, the speech-to-text decoder and the length check open them by file path; Share and "record a sound for another app" hand another app a link straight to the file; and long recordings are far larger than can be decrypted in memory in one piece. The imported speech-to-text model (hundreds of megabytes, opened by whisper.cpp by path, not personal) and the settings are not encrypted either. The app lock's own storage is unchanged.
- **The move is automatic and can't lose a transcript.** When this version starts, each existing transcript and the index are read as before. An encrypted copy is then written to a temporary file, synced to disk, read back, decrypted and compared byte for byte; only when it matches does it take the old file's place, in one step. If anything goes wrong the old file stays in use and RecorderCtrl tries again at the next start. Both kinds of file are read from now on. All of this runs in the background, not on the screen's thread.
- **If an encrypted transcript can't be opened** (the key is missing from the phone's secure storage, or the file is damaged), it is not deleted or overwritten. The transcript screen says "Can't open this transcript" with **Try again**, and the recording itself still plays, shares and exports normally. You can make a new transcript with **Transcribe** in the Recordings list; the one that can't be opened is then kept aside as `<recording>.transcript.json.unreadable`. Deleting the recording or the transcript deletes it as well.
- **If the encrypted list of recordings can't be opened**, it is kept aside as `recordings.json.unreadable` and the list is built again from the audio files, as RecorderCtrl already did for a missing index: every recording is still there, but shows its file name (`rec_...`) instead of the name you gave it. If the key works again at a later start, the names come back by themselves. "Forgot PIN?" deletes a list that was kept aside along with everything else.
- **Without a working key** (the phone's secure hardware can't provide one) RecorderCtrl keeps reading and writing ordinary files exactly as before.
- **Exports are unchanged.** Exporting a transcript as .txt or .srt, sharing its text, sharing a recording and Save a copy produce the same ordinary files as before.
- **No going back to an older version with your transcripts.** RecorderCtrl 0.2.1 and older can't read the encrypted files: they show no transcripts and file names instead of your recording names, and rewrite the index. Export the transcripts you need (.txt or .srt) before installing an older version. The recordings themselves are not affected.

## v0.2.1 (2026-11-20)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **Much less battery use on long recordings.** The level meter behind the waveform used to wake the phone 20 times a second for the whole recording, also with the screen off, in another app and while paused: about 72,000 times an hour for a waveform nobody was looking at. It now runs only while you are recording and the Record screen is actually showing. The recording itself is not affected in any way. When you come back to the Record screen the waveform carries on from where it was, and the few seconds from before scroll away.
- **Smoother lists while recording.** The Recordings list and an open transcript no longer redraw 20 times a second while a recording is running.
- **Opens with your settings already in place.** RecorderCtrl now waits a few milliseconds (half a second at most) for your saved settings before it draws its first screen, so the Record screen no longer shows the default quality for a moment and then changes.

### New

- **A warning when storage is almost full.** With less than 100 MB free on the phone, the Record screen shows a note that a long recording may not fit. It is only a warning: you can still record.

### Privacy

- **"Hide in screenshots" is on from the very first frame.** The app's window now starts hidden from screenshots and screen recordings, and that is lifted only once your saved settings say the switch is off. Before, the protection was switched on a few frames after the app opened.

## v0.2.0 (2026-11-13)

Speech to text, on your phone. RecorderCtrl can now turn a recording into text with timestamps, without going online.

### New

- **Transcribe a recording.** Open a recording and tap **Transcribe**. It runs on your phone with [whisper.cpp](https://github.com/ggml-org/whisper.cpp) and a model you import; the audio and the text never leave RecorderCtrl. It keeps going with the screen off or in another app, shows its progress in the recording and in a notification, and can be cancelled from both. You get a notification when the transcript is ready. Works with every recording format (Standard, High and Small, mono or stereo).
- **Language:** detect it automatically, or pick one of the nearly 100 languages whisper knows. The choice is remembered (Settings > Speech to text > Language) and can be changed each time you transcribe. English-only models (`.en`) always transcribe English.
- **Bring your own model.** RecorderCtrl has no internet access, so it never downloads a model itself. Download a whisper.cpp model on your phone or computer (for example `ggml-base.bin`, or `ggml-small.bin` for better accuracy), then import it under **Settings > Speech to text > Import a model** with the system file picker. **Where do I get a model?** opens the whisper.cpp models page in your browser. RecorderCtrl checks that the file really is a whisper model before it copies it, then shows its name, type and size, with **Replace** and **Delete**.
- **Read along.** The transcript shows every line with its time. Tap a line to play the recording from there; the line being played is highlighted and the list follows the playback.
- **Search transcripts.** The search in the Recordings tab now finds words in transcripts as well as in names, and shows where it found them. Recordings with a transcript have a small subtitles mark.
- **Export:** save a transcript as plain text (.txt) or subtitles (.srt) wherever you choose, or share the text with another app.
- **Transcripts are kept next to their recordings,** in RecorderCtrl's private storage. Deleting a recording deletes its transcript; you can also delete just the transcript, or transcribe again (for example with a bigger model).
- **Open-source parts** on the You page shows the licence of whisper.cpp and ggml (MIT).

### Changed

- **Two new install-time permissions, no prompts:** "run foreground service with the type media processing" lets a transcription keep going in the background (Android allows this for up to 6 hours a day), and "prevent phone from sleeping" keeps the processor awake while it runs. Both are used only while a transcription is running.
- **Bigger download:** the speech-to-text engine adds about 1.7 MB to the app. Models are separate files you import (from about 30 MB for tiny up to about 3 GB for large).
- Speech to text needs a phone processor with ARMv8.2 and dot product (nearly every phone from 2018 on). On older processors RecorderCtrl says so instead of transcribing.

## v0.1.6 (2026-11-13)

A small security and privacy update. Recording, playback and sharing work as before.

### Privacy

- **No debug logging in the app.** Release builds now strip debug, verbose and info log messages from the app and the libraries it uses, so nothing about your recordings can end up in the phone's system log.

### Security

- **Checked build tools.** The build now checks the Gradle download against its published checksum, so a tampered build tool can't slip into a release.

## v0.1.5 (2026-11-12)

### Changed

- **Slightly smaller download.** The bundled JetBrains Mono font (numbers, readouts and labels) no longer carries the Cyrillic, Vietnamese and maths-alphabet letters RecorderCtrl never shows itself, which takes about 0.1 MB off the download and 0.2 MB off the installed app. Everything looks the same; if a name or a log line shown in that font uses one of those scripts, those letters are now drawn with your phone's own font.

## v0.1.4 (2026-11-05)

### Changed

- **Needs Android 15 or newer.** Android 13 no longer gets security updates and Android 14's updates end in early 2027, so RecorderCtrl now supports Android 15, 16 and 17 only. On older phones the version you have keeps working, but it won't get updates.

## v0.1.3 (2026-11-05)

### Changed

- **Delete and discard confirmations work with accessibility apps again.** Since 0.1.2 these confirmations, like the lock and PIN screens, were hidden from apps that use accessibility access without being an accessibility tool (automation apps, for example). Now only the lock and PIN screens are hidden from them. Other apps' floating windows are still hidden over the confirmations, as in 0.1.2, and TalkBack works everywhere as before.

## v0.1.2 (2026-11-05)

### Security

- **No overlays over the lock screen.** While the lock screen, a PIN screen (turning the lock on or off, changing the PIN), "Forgot PIN?" or a delete or discard confirmation is showing, other apps' floating windows (chat heads, screen overlays) are hidden over it, so no other app can cover it or put a fake screen on top. They come back as soon as that screen closes, and work as usual everywhere else. This uses a new install-time permission, "Hide other apps' floating windows"; there's no prompt.
- **PIN screens hidden from accessibility misuse.** On Android 14 and newer, the lock and PIN screens and those confirmations are marked as sensitive, so apps that misuse accessibility access can't read them. Real accessibility tools such as TalkBack keep working.
- **Stricter intents from other apps.** On Android 16 and newer, other apps can only open RecorderCtrl's screens with an intent that really matches them (opening the app, and "Record audio"). Nothing changes for you: the launcher and apps that ask for a recording work as before.

### Project

- **Checked dependencies:** every library and build plugin download is now checked against sha256 checksums in `gradle/verification-metadata.xml`, and the build fails on any mismatch.
- **Verifiable releases:** this is the first release with a signed build provenance attestation and the APK's SHA-256 in the release notes. The README explains how to check a download with `gh attestation verify`.

## Project updates (2026-11-05, workflows)

No new app version: these changes are to the repo's build workflows only.

### Project

- **Signed build provenance:** every release from now on gets a GitHub build attestation, signed through Sigstore, which proves the APK was built by this repo's workflow from the tagged commit. You can check it with `gh attestation verify`.
- **Checksum in the release notes:** the release notes end with the APK's SHA-256, so you can check a download before installing it.
- **Least privilege:** the workflows get no permissions by default; each job gets only what it needs, and only the release job can write to the repo.
- **Workflow security check:** a new zizmor check runs on every change to the workflows, offline, with zizmor pinned by its checksum.
- **Code scanning:** CodeQL analyses the app's code every week and on every app change; results go to the repo's Security tab.
- **Dependency checksums:** a new manually started workflow writes `gradle/verification-metadata.xml`, the list of sha256 checksums every library and build plugin download is checked against.

## v0.1.1 (2026-11-05)

### Fixed

- **A running recording is no longer thrown away when another app asks for a recording.** If you were already recording in RecorderCtrl and another app (a messenger, a notes app) opened RecorderCtrl to record something for it, tapping the close button or Back on that screen discarded your running recording. Now that screen only discards a recording it started itself: the one you started in RecorderCtrl keeps recording, with Pause and Stop still in its notification. If you stop and save that recording from the other app's screen, it's saved in RecorderCtrl as usual but isn't handed to the other app.

## Project updates (2026-11-05)

No new app version: these changes are to the repo, its build checks and its documentation only.

### Project

- **README:** the permissions table also lists the plain foreground-service permission and the app-internal permission AndroidX adds (it only lets RecorderCtrl talk to itself and isn't something you grant), and the Ctrl series list now includes RecorderCtrl itself.
- **Build:** every build now also checks that the Gradle wrapper in the repo hasn't been tampered with, before anything is compiled.
- **Repo:** `.gitignore` also keeps `google-services.json` out of the repo, next to the signing files it already covered.

## v0.1.0 (2026-11-05)

The first release of RecorderCtrl: a private, offline voice recorder in the Ctrl series, made to replace your phone's recorder app on any Android 13+ phone.

### New

- **Record** with a large timer and a live level meter, Pause and Resume, Stop and save, and Discard (asks first).
- **Keeps recording** with the screen off or in another app, with a notification that has Pause, Resume and Stop and save.
- **Quality:** Standard (AAC, about 45 MB an hour), High (AAC, about 85 MB an hour) or Small (Opus, about 30 MB an hour), mono or stereo.
- **Microphone modes:** Standard, Voice (less background noise and echo) and Unprocessed (for music, where the phone supports it).
- **Recordings tab** with name, date, length and size, search when there are more than a few, and a player with seeking and speeds from 0.75× to 2×.
- **Share** a recording, **save a copy** to Recordings/RecorderCtrl, **rename** or **delete** it.
- **Private storage:** recordings stay inside RecorderCtrl until you share them or save a copy.
- **Recovery:** a recording cut off by a crash or the phone switching off is kept when it can still be played.
- **Works with other apps:** apps that ask for a voice recording can get one from RecorderCtrl.
- **Settings:** quality, stereo, microphone mode and keep the screen on while recording.
- **App lock** with its own PIN (at least 6 digits) and optional fingerprint unlock, **Hide in screenshots** and **Hide in recent apps**, both off by default.
- **Ctrl / Signal look** in dark and light, following your phone's theme, with layouts for phones, tablets and foldables.
