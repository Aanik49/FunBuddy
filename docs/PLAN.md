# Fun Buddy: plan, UI system and status

## Status

| Phase | Scope | State |
|---|---|---|
| 1 | Project, brand, theme, mascot | Done |
| 2 | Splash, onboarding, home, navigation | Done. Onboarding pages 2 and 3 follow `art/mockups/onboarding_2_3.png`, approved 2026-12-28. The Home body was redesigned later from `home_body_3_ideas.png`: cards of A, My Creations on the string of B |
| 3 | My Stickers, Memes, GIFs, Profile (UI) | Done. Follows `art/mockups/stickers_memes.png` and `gifs_profile.png`, approved 2026-12-28. Profile was redesigned later from `profile_ribbon_full.png`: one ribbon runs from the name through counts, newest creations and badges to the next badge. My Stickers and Memes got new bodies later from `library_3_ideas.png`: glossy pack cards of B, taped photos of A. GIFs from `gifs_3_ideas.png`: the big TV of B, film strips and tickets of A |
| 4 | Sticker Maker and packs, Bangla and English | Done. Follows `art/mockups/maker_start_cutout.png` and `maker_decorate_save.png`, approved 2026-12-28. The start pages of all three makers were redesigned later: cards of `maker_start_a.png`, hills of `maker_start_b.png` |
| 5 | Sticker keyboard and setup wizard | Done. Follows `art/mockups/keyboard_setup.png` and `keyboard_chat.png`, approved 2026-12-28. The setup page was redesigned later: design B, the path, of `keyboard_setup_3_ideas.png` |
| 6 | Meme Creator, Bangla and English | Done. Follows `art/mockups/meme_start_edit.png` and `meme_layout_ready.png`, approved 2026-12-28 |
| 7 | GIF Maker and export, Bangla and English | Done, without video and trim as decided. Follows `art/mockups/gif_start_trim.png` (start only), `gif_photos_text.png` and `gif_speed_ready.png`, approved 2026-12-28 |
| 8 | Settings, storage, polish | Done, without a privacy page: a link to the privacy policy comes later. Follows `art/mockups/settings_storage.png` and `cleanup_privacy.png` (Clean Up only), approved 2026-12-28 |
| 9 | Testing and release APK | Not started |

Rule: a page without a mock is discussed before it is designed.

Still to come from the owner: the privacy policy link. It gets its own row in `ui/SettingsScreen.kt`.

## UI system

- One fixed light theme. Colors, type and nothing else live in `ui/Theme.kt`.
- Titles and buttons use Baloo Da 2, body text the system font. The license ships in the About dialog.
- Yellow is the stage, cream is the page, navy is text. Red marks the main action and the selected tab.
- Each tool keeps one color everywhere: Sticker Maker purple, Keyboard green, Memes crimson, GIFs blue.
- Corners: 20 to 26 dp on cards and tiles, full round on buttons. Page margin 18 dp, gap 12 dp.
- Motion: springs for things you touch, slow floating for decoration, 350 to 450 ms between screens.
- Touch targets are at least 48 dp. Decorative images carry no label; every action has one.

## Code

- `MainActivity.kt`: which screen shows, and whether onboarding was seen.
- `ui/Mascot.kt`: Buddy, traced from the approved pictures and drawn in code so the arms wave and the
  eyes blink at any size. `Pose` lists the poses and what legs and arms do in each.
- `ui/ProfilePage.kt`: Profile. `ui/Ribbon.kt` draws the ribbon that ties its parts together, `ui/BadgeRibbon.kt` has the badges and the next goal, `ui/BuddySheet.kt` picks the
  picture and name. Its Buddies and medals are pictures, cut from `art/gemini` with `tools/cut_sticker_sheet.py`.
- `ui/Decor.kt`: sun rays, sticker stars, floating and press effects, with `BuddyHills` and `WorkHills` for the end of a page. `HillPage` in
  `ui/maker/MakerParts.kt` puts them at the bottom of the screen. `ui/maker/StartCard.kt`: the big cards of the makers.
- `data/Library.kt`: starter stickers, memes and GIFs, filters, badges. `data/Store.kt`: saved name, profile picture,
  favorites, recent stickers, the buzz switch and the onboarding flag; the only place that touches preferences.
- `data/Works.kt`: the only owner of the user's stickers, packs and unfinished stickers. `data/Creations.kt`: the
  same for finished and unfinished memes and GIFs, one object for each. All save through `data/Shelf.kt`.
- `data/StorageModel.kt`: measures what the app stores and cleans it up. `ui/SettingsScreen.kt` and
  `ui/StorageScreen.kt` are its pages.
- `data/Photos.kt`: reads a picked photo upright and scaled down. `data/Gallery.kt`: saves to the phone's gallery.
- `maker/`: the makers without their screens. `MakerModel.kt` holds the open sticker, `MakerBase.kt` what all
  makers share. `Project.kt` and `ProjectModel.kt` are what memes and GIFs share; `MemeDesign.kt` and `MemeModel.kt`,
  `GifDesign.kt` and `GifModel.kt` add the rest. `Motion.kt` holds the moves, `GifWriter.kt` writes GIF files, `Cut.kt` the photo and its mask, `Flood.kt` Tap Erase, `Design.kt` the layers, `Pictures.kt` draws them, `History.kt` undo.
- `ui/maker/`: their pages. `LayerCanvas.kt` moves, resizes and turns layers for both; `LocalAccent` is the
  color of the open tool. `ui/FileImage.kt` shows stickers from app storage.
- `FunBuddyApp.kt`: holds the one `Store`, `Works` and the shelves for memes and GIFs that the app and the keyboard share.
- `keyboard/StickerKeyboard.kt`: the keyboard service. `ui/keyboard/KeyboardPanel.kt` is what it shows,
  `ui/keyboard/KeyboardSetupScreen.kt` the setup wizard, `StepPath.kt` its winding path. `data/Sharing.kt`: sticker files for other apps.
- `ui/LibraryPage.kt`: the frame My Stickers, Memes and GIFs share, with header, filters, hearts, viewer.
- `ui/BottomBar.kt`: the notch bar. One animated number drives notch, ball and icons.
- `ui/SplashScreen.kt`, `ui/OnboardingScreen.kt`, `ui/HomeScreen.kt`: the pages. `ui/PhotoLine.kt` is the string of photos on Home; `ui/Latest.kt` finds the newest creations for Home and Profile.
- `ui/OnboardingArt.kt`: the three onboarding pictures, including the turning film strip.

## Sticker Maker

- Cutting out is manual by choice: Lasso, Tap Erase, Eraser, Restore. No machine learning library.
- The photo is never changed. A mask of one byte per pixel says what stays, so Restore and undo are exact.
- `drawSticker` draws both the screen and the saved file. Finished stickers are 512x512 PNG.
- Never apply the mask with an off-screen `Canvas`: it ignores the empty parts of an `ALPHA_8` bitmap.
  `Bitmap.cutOut` does it by hand.
- Drafts save 0.7 s after each change, on every step and when the app goes to the background.
- Starter packs cannot be renamed or deleted. Deleting a pack deletes its stickers, after a question.
- `StarterArt` ids and `Kind` names are stored in drafts, so they must not change.

## Meme Creator

- One photo keeps its own shape. Layouts of two to four photos are square. The caption bar adds height to a
  single photo and takes it from a layout.
- All places are in canvas widths, so y runs from 0 to `MemeDesign.height`.
- `drawMeme` draws both the screen and the saved file: JPEG, up to 2048 px on the longest side.
- Long words get smaller letters, one line first and then two, and always start inside the picture.
  The Sticker Maker uses the same rule.
- An own sticker is copied into the meme, so deleting the sticker later does not change it.
- Finishing the same meme again replaces it. After the maker is closed a finished meme cannot be edited.
- Checked on a Galaxy A06 with Android 17. Not checked: the storage question on Android 8 and 9, tablets.

## GIF Maker

- A GIF is up to 20 photos shown in turn, or one starter character on a flat color, with moving layers on top.
  There is no video: that was left out on purpose.
- `GifDesign.at(time)` says what shows at any moment. The screen plays by it and `frames()` samples it for the
  file, so both look the same. Every round holds a whole number of moves, so the end meets the beginning.
- Files are up to 480 px on the longest side, about 14 pictures a second, and about 160 pictures at most. A longer
  GIF gets fewer pictures a second instead of a bigger file.
- `GifWriter` writes GIF89a without a library: up to 255 colors per photo, and only the part that changed.
- The first photo gives the GIF its shape. Later ones fill it; drag a picked photo to choose the part that shows.
- `GifImage` plays files. Android 8 has no animated drawable, so it uses `Movie` there.
- Starter GIFs are drawn live. Sharing or saving one writes its real file to the cache first.

## Settings and storage

- Clean Up deletes only what is ticked: unfinished work, temporary files, or both. Finished work always stays.
  Unfinished work starts unticked, because it cannot be made again.
- Temporary files are the copies in `cache/shared`. Never clear the whole cache folder: Android keeps its own files there.
- Makers delete their own drafts (`MakerBase.deleteDrafts`), so a draft still being written never lands afterwards.
- One ball in the jar is 2 MB. A full jar shows shares instead.
- Buzz on Tap: `bouncyClick` buzzes by itself, any other tap handler wraps its action in `buzzing`. It drives the
  motor directly (`VIBRATE` permission), because the Galaxy A06 ignores `performHapticFeedback` for taps. The row is
  hidden on devices without a motor, and the phone's own touch feedback setting still counts.
- See the Welcome Again opens onboarding; Back on its first page returns to the app.

## Sticker keyboard

- Stickers only, no letters. The globe key goes back to the keyboard used before. It never reads typed text.
- Stickers are sent as PNG with `commitContent`. A field that lists no image type gets a card that offers
  the share sheet.
- That card is cleared when input ends, so it does not follow the user into the next app.
- With gesture navigation Android draws 48 dp of its own keyboard buttons but reports a thinner bar, so
  the panel sets that height itself.
- Apps decide what they do with the picture. Many chats show it as a plain image, not as a sticker.
- Checked on a Galaxy A06 with Android 17: Samsung Notes takes stickers, Chrome takes none and gets the card.
  Not checked: Google Messages (needs a SIM card), WhatsApp, Messenger, Telegram, tablets, older Android.

## Approach for the tool phases

- Pick images with the system photo picker, so reading needs no permission.
- Decode images scaled to the canvas, never at full camera size, to stay inside memory limits.
- Save projects in app storage; export through MediaStore and FileProvider.
- Text in the makers uses Baloo Da 2 (SIL OFL), which covers Bangla and English.

## Art

Animated Buddy is code. Stickers and illustrations come from Gemini, with the app icon as reference.
The app has 71 starter stickers in seven packs: ten from Gemini, and 61 cut from four sheets the
user supplied (Love, Money, Bhai & Cat, Buddy & Boy). In 18 of those, wrong Bangla was set right,
by Gemini or in Baloo Da 2. There are 30 starter memes: ten with a sticker and
a caption, and 20 whole scenes from Gemini and the user. A scene is two files, `meme_*` and `meme_*_words`, so the Meme
Creator can start from it without the words. The words are set in Baloo Da 2. There are 20 starter GIFs. Ten are one
picture and a move each. Ten show four poses from Gemini in turn (`PoseGif.kt`): `gif_*` is one row with the background
and the poses, `gif_*_words` the words. The GIF Maker starts from them with the four poses as photos, without the words. Starter memes and GIFs become real files when shared or saved.

Page titles are pictures too (`title_*`, listed in `ui/PageTitle.kt`): Baloo Da 2 letters drawn in the style of the logo,
because the font does not look the same on every phone. A new page needs its own picture.

The app speaks English and Bangla. It follows the phone until the user picks one in Settings (`Language.kt`, saved in `Store`).
`art/bangla/words.txt` holds the Bangla texts: `make_list.py` makes `values-bn/strings.xml` from it, `make_titles.py` draws the Bangla titles.
Words on stickers, memes and GIFs are the same in both languages (`translatable="false"`).
