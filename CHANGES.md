# TripShare: what changed

## Version 2 (redesign to match the hi-fi prototype)

Every change from this round is marked in the code with a comment containing `(v2)`.
Search the project for `(v2)` in Android Studio (Edit > Find > Find in Files) to jump to each one.
`TripShare-v2-changes.diff` shows every line changed since version 1.

### Brand
- Colours now come from the TripShare logo: sun yellow `#F4BF6A`, logo blue `#2F6A82` / `#1E4A5C`, warm cream `#FBF8F2` (res/values/colors.xml, themes.xml)
- Headings use **League Spartan ExtraBold** (res/font), the same style of font as the logo's wordmark. It is free to use (SIL Open Font License).
- The logo is now a vector (res/drawable/ic_tripshare_logo.xml): the plane and curved dashed flight path are traced from the original logo, with the full sun and a white cloud. It's used on the splash screen, log in, sign up, the Home header, empty screens and New post.
- New launcher icon from the logo (adaptive icon plus all mipmap sizes)

### Screens
- **Log in / Sign up:** full-width travel photo with the logo, and the form on a rounded cream sheet
- **Bottom bar:** floating dark blue bar, selected tab in sun yellow
- **Home:** logo header with greeting, "Where to next?", a search pill that opens Explore, and destination bubbles for the most posted places (tap one to search it). Post cards are now photo-first: the author and Save button sit on the photo, and the place and title sit on a dark fade at the bottom of it.
- **Explore:** "Destination of the week" photo card (the most posted place), destination chips, and a staggered grid of tall and short photos
- **Post details:** big photo with floating Back, Save and Share buttons, tiles for cost, likes and comments, and a **real map** of the place
- **Profile:** cover photo (your newest post), overlapping avatar, tiles for posts, places and likes, a Posts / Saved switch, and a 3-column photo grid
- **New post:** restyled, with a new Rough cost choice (Free, $, $$, $$$)

### New features
- **Save (bookmark)** on any post. Saved posts appear under Saved on your profile. Stored at `Saves/{userId}/{postId}`. This is the first step towards Collections.
- **Maps** on Post details using OpenStreetMap through the osmdroid library: free, and no API key needed. New posts save the place's map point (`plat`, `plng`). Older posts look the place up by name when opened.
- **Rough cost** saved as `pcost` and shown on cards ("2 days ago · $$") and in Post details

### Firebase rules
Add this to `database.rules.json` (under "rules") so people can save posts:

```
"Saves": { "$uid": { ".read": "auth != null && auth.uid === $uid", ".write": "auth != null && auth.uid === $uid" } }
```
(The rules file in this folder already includes it.)

### Photo credits
The log in photo is "Lake Moraine, Banff National Park" by Florian Fuchs, CC BY 3.0, via Wikimedia Commons.
The prototype photos are also from Wikimedia Commons; see `PHOTO-CREDITS.md`.

### Before you run it
Let Gradle sync (it downloads osmdroid). I couldn't build the app in my workspace (no Android SDK there), but every Java file passes a syntax check and every layout, colour, string, style and drawable reference resolves. If Android Studio shows an error, send it to me.

---

## Version 1

Every changed spot in the code is marked with a comment starting with
`FIX:`, `CHANGED:`, `NEW:` or `REMOVED:`. Search the project for those words
in Android Studio (Edit > Find > Find in Files) to jump to each one.
`TripShare-changes.diff` shows every changed line, old and new.

## 1. Bug fixes

| Problem | Where | What I did |
|---|---|---|
| App froze while uploading (busy loop on the main thread) | AddBlogsFragment, EditProfilePage | Wait for the download link with a listener (`continueWithTask`) |
| Posts saved with no author (`uid`, `uname`, `udp` were null) | AddBlogsFragment | Author comes from the signed-in user and `Users/{uid}` |
| Changing your name did not update your posts, and could loop | EditProfilePage | Real uid, one-time read; also updates your photo on posts |
| Database listeners piled up every time you left Edit Profile | EditProfilePage, ProfileFragment | One listener each, removed when the screen closes |
| Photos uploaded as huge PNGs | AddBlogsFragment, EditProfilePage | Resized to 1600px (800px for avatars), JPEG 80% |
| Gallery never opened on Android 12 and below | PhotoPicker (new) | Android photo picker, which needs no storage permission |
| Login screen titled "Create Account" | LoginActivity | New header: "Welcome back" |
| Password reset box pre-filled with the word "Email" | LoginActivity | Now a real hint, pre-filled with what you typed |
| Errors only said "Failed" / "Error Occurred" | all screens | Clear messages (wrong password, no internet, email in use...) |
| Password rule said "greater than 6" but allowed 6 | RegistrationActivity | Says "at least 6"; name is now required |
| Rotating the phone stacked a second Home screen | DashboardActivity | Home is only added the first time |
| Duplicate Material library, unused Compose setup | app/build.gradle.kts | Cleaned up and updated versions |
| Unused storage and video permissions | AndroidManifest.xml | Removed; only Internet and Camera remain |

## 2. New look

- Material 3 theme with one palette: deep teal `#0F5C63`, coral `#F2704E`, warm off-white `#F8F6F2` (res/values/colors.xml, themes.xml)
- Redesigned: splash, log in, sign up, bottom navigation, New Post, Profile, Edit Profile, password dialog
- Progress bars and Snackbars instead of the old blocking pop-ups and Toasts
- All screen text moved into res/values/strings.xml

## 3. New features in the code

- **Home feed** (was blank): post cards, pull to refresh, like, comment, share, empty state
- **Explore** (was the blank Users tab): search by city, country or idea, popular destination chips, photo grid
- **Post Details** (new screen): full post, like button with count, comments with a reply box
- **New Post**: new Location field, saved as `plocation`
- **Profile**: post and like counts, grid of your posts, Collections tab (placeholder for the next feature)
- **Log out** button on Edit Profile
- Chats shows a "coming soon" screen instead of blank text

## 4. Database changes

- Likes are now stored as `Likes/{postId}/{userId} = true`, one per person, so counts are always right and the heart shows if you liked it. Likes saved in the old `plike` text field are not carried over.
- Comments are stored at `Posts/{postId}/Comments/{commentId}`.
- Posts have a new `plocation` field. Older posts without it still load (the location chip is just hidden).

## 5. Before you run it

1. Open the project in Android Studio and let Gradle sync (it will download the updated libraries).
2. In the Firebase console, paste `database.rules.json` into Realtime Database > Rules and `storage.rules` into Storage > Rules. The rules only let signed-in users read, and only let you edit your own posts, likes and profile.
3. Run it on a phone or emulator. I could not build it here (no Android SDK in my workspace), so if Gradle reports anything, send me the error.

## Still to build (see the prototype canvas)

- Collections (trip boards)
- Who's going (travellers with overlapping dates)
- Chat
