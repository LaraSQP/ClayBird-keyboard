# ClayBird

A small, thumb-swipe keyboard for Android with word suggestions.

It is inspired by [Thumb-Key](https://github.com/dessalines/thumb-key), but simpler.

ClayBird has a grid of just 12 big keys, one tap and four swipe directions per key always to a corner.

English only, portrait only, no ads, no internet access, no account.

<img src="docs/images/letter-pad.png" width="600">

## Contents

- [ClayBird](#claybird)
	- [Contents](#contents)
	- [Install](#install)
	- [Typing](#typing)
		- [Function keys](#function-keys)
		- [Swipe detection](#swipe-detection)
	- [The pads](#the-pads)
	- [Suggestions](#suggestions)
	- [Settings](#settings)
	- [Privacy](#privacy)
	- [Licenses](#licenses)

## Install

1. Download the latest APK released on your phone and install it.
2. Open the ClayBird app and tap **Enable keyboard**, then switch ClayBird on. (Or: Settings > System > Keyboard > On-screen keyboard > Manage on-screen keyboards.)
3. Tap into any text field and pick ClayBird with the keyboard icon at the bottom right of the navigation bar.

Requires Android 16. To update, install the new APK over the old one. Your settings are kept.

<img src="docs/images/enable.png" width="500">

## Typing

The keyboard is a grid of 3 rows by 4 columns. Each key shows one big character in the middle and up to four small ones in its corners.

- **Tap** a key to type the big character in the middle.
- **Swipe** diagonally toward a corner to type that corner's character. Swipes are short, about a quarter of a key's width, and may end anywhere, even on another key.
- A swipe that is too short, too flat, or aimed at an empty corner types the middle character. See [Swipe detection](#swipe-detection).
- The character is typed when you lift your finger. There is no pop-up bubble and no key highlight.
- **Two spaces** in a row type a comma and a space (`word, `), but not after punctuation or in an empty field.
- Keys click with Android's key sound (it follows your phone's touch-sound setting, and ClayBird also has its own volume setting).

<img src="docs/images/swipe.png" width="300">

### Function keys

The two right-hand keys in the middle and bottom rows are the same on every pad. The top-right key is the pad switcher and differs per pad (see [The pads](#the-pads)).

<table>
<tr>
	<td rowspan="3"><img src="docs/images/function-keys-number-pad.png" width="300"></td>
	<td><img src="docs/images/icon-case.png" width="48" align="absmiddle"></td>
	<td>Lower and upper case toggle.
	<br>Swipe it twice in a row for caps lock. A third swipe switches back.
	<br>Upper case stays until you switch it back, unless the setting "Back to lower case after one capital" is on (off by default): then it returns to lower case after one letter (caps lock stays)</td>
</tr>
<tr>
	<td><img src="docs/images/icon-numbers.png" width="48" align="absmiddle"></td>
	<td>Number pad (on the other pads this key shows the letters icon)</td>
</tr>
<tr>
	<td><img src="docs/images/icon-symbols.png" width="48" align="absmiddle"></td>
	<td>Symbols pad</td>
</tr>
<tr>
	<td rowspan="3"><img src="docs/images/function-keys-backspace.png" width="300"></td>
	<td><img src="docs/images/icon-delete-word.png" width="48" align="absmiddle"></td>
	<td>Delete the word to the left</td>
</tr>
<tr>
	<td><img src="docs/images/icon-backspace.png" width="48" align="absmiddle"></td>
	<td>Delete one character (holding does not repeat)</td>
</tr>
<tr>
	<td><img src="docs/images/icon-delete-all.png" width="48" align="absmiddle"></td>
	<td>Delete everything in the field (no undo, no confirmation)</td>
</tr>
<tr>
	<td rowspan="4"><img src="docs/images/function-keys-space.png" width="300"></td>
	<td><img src="docs/images/icon-undo.png" width="48" align="absmiddle"></td>
	<td>Undo the last edit (typing, deleting, a tapped suggestion). There is no redo. Some apps' fields have no undo</td>
</tr>
<tr>
	<td><img src="docs/images/icon-cursor.png" width="48" align="absmiddle"></td>
	<td>Move the cursor to the start of the word to the left</td>
</tr>
<tr>
	<td><img src="docs/images/icon-space.png" width="48" align="absmiddle"></td>
	<td>Space</td>
</tr>
<tr>
	<td><img src="docs/images/icon-enter.png" width="48" align="absmiddle"></td>
	<td>Enter (send, search, go, next or done, or a new line in multi-line fields)</td>
</tr>
</table>

The top key is shown as on the letter pad. The settings key is the **t** key, swipe down-left (letter pad): <img src="docs/images/icon-settings.png" width="32" align="absmiddle"> opens the settings.

### Swipe detection

When you lift your finger, ClayBird looks at the straight line from where you touched down to where you lifted. Only its length and direction count. The **Looser swipes** setting picks one of two detectors.

| | Default (Looser swipes off) | Looser (on) |
|---|---|---|
| Length | Sideways distance must exceed the swipe length setting (25% of a key's width) | Straight-line distance must exceed it, so up and down count too |
| Tap | Within about 27° of horizontal (set by the swipe angle setting) | Within 15° of straight sideways or straight up or down, and the angle setting is ignored |
| Corner | Left or right, and up or down | Whichever corner the swipe leans toward |

Example, the **h** key (j up-left, b up-right, v down-left, y down-right), with a key about 270 px wide, so the length is about 67 px:
- 80 px left and 25 px down, toward v: default types **h** (too flat), looser types **v**.
- 30 px left and 80 px up, toward j: default types **h** (only 30 px sideways), looser types **j**.
- 80 px straight sideways: **h** with either.

Turn Looser swipes on if you often get the middle character when you meant a corner. If it types corners you did not mean, turn it off or raise the swipe length.

**Training aid:** turn on **Show the finger's path** in Settings. A faint line follows your finger and fades about 2 seconds after you lift, so you can see why a swipe missed.

## The pads

There are four pads. The top-right key switches between them: its middle character is one pad and its corners are the others (shown in the key's corners).

| Pad | How to get there | What is on it |
|---|---|---|
| **Letters** | Starts here (except in number fields).<br>Use <img src="docs/images/icon-abc.png" width="32" align="absmiddle"> on the other pads | a to z and `. , ' ? –` |
| **Numbers** | <img src="docs/images/icon-numbers.png" width="32" align="absmiddle"> (tap the top-right key on the letter pad) | 1 to 9 as a phone pad, `0` (swipe up-left on 9), and `% ( ) = – * / + . ¥` |
| **Symbols** | <img src="docs/images/icon-symbols.png" width="32" align="absmiddle"> (swipe down-right on the top-right key of the letter or number pad) | centers `. , ? ! @ - / ' =` corners `( ) < > [ ] & ~ ^ } { % * + # " : : _` |
| **Extra symbols** | The <img src="docs/images/icon-extra-pad.png" width="32" align="absmiddle"> key (swipe up-right on the top-right key of the number or symbols pad) | currency (`€ £ $ ¢`), maths (`± × ÷ ° μ`), quotes (`“ ” ‘ ’ „ « » ‹ ›`), arrows, `© ® ™ † ‡ § ¶ • … ¡ ¿ —` and more |

What the top-right key does, by pad (tap = middle, then the corners):

| Pad | Tap | Up-right | Down-right |
|---|---|---|---|
| Letters | <img src="docs/images/icon-numbers.png" width="32" align="absmiddle"> Numbers | <img src="docs/images/icon-case.png" width="32" align="absmiddle"> Upper/lower case | <img src="docs/images/icon-symbols.png" width="32" align="absmiddle"> Symbols |
| Numbers | <img src="docs/images/icon-abc.png" width="32" align="absmiddle"> Letters | <img src="docs/images/icon-extra-pad.png" width="32" align="absmiddle"> Extra symbols | <img src="docs/images/icon-symbols.png" width="32" align="absmiddle"> Symbols |
| Symbols | <img src="docs/images/icon-abc.png" width="32" align="absmiddle"> Letters | <img src="docs/images/icon-extra-pad.png" width="32" align="absmiddle"> Extra symbols | <img src="docs/images/icon-numbers.png" width="32" align="absmiddle"> Numbers |
| Extra | <img src="docs/images/icon-abc.png" width="32" align="absmiddle"> Letters | <img src="docs/images/icon-numbers.png" width="32" align="absmiddle"> Numbers | <img src="docs/images/icon-symbols.png" width="32" align="absmiddle"> Symbols |

After you type a character, the keyboard stays on the number, symbols and extra pads. Tap <img src="docs/images/icon-abc.png" width="32" align="absmiddle"> to return. Number, phone and date fields open on the number pad.

<img src="docs/images/pads.png" width="800">

## Suggestions

A slim bar above the keys shows up to a few words as you type.

- **Tap a suggestion** to complete the word. A space is added after it.
- **Nothing is ever changed unless you tap a suggestion.** There is no autocorrect.
- Suggestions come from a built-in list of 30,000 common American English words, best fit first. Words you use often move up.
- **Spelling slips:** if few words match what you typed, the bar also tries a letter left out, an extra letter, a wrong letter, or two letters swapped, so `frend`, `teh` or `seperate` still find the right word.
- **Learned words:** a word you type twice that is not on the list (a name, a slang word) is remembered and offered next time. You can see and remove them in **Settings > Learned words**, or switch learning off.
- The bar is off in password fields and fields that ask for no personalised learning, and it is shown only on the letter pad.

<img src="docs/images/suggestions.png" width="500">

## Settings

Open them from the **⚙** key (swipe down-left on the **t** key) or from ClayBird's entry in Android settings. The screen shows the real keyboard at the bottom, so every change applies at once.

- **Size:** key height, suggestion bar height, bottom gap, and the size and boldness of the big and small characters. A line at the top shows how much of the screen the keyboard takes.
- **Swipe:** how long a swipe must be and how steep its angle must be, if the keyboard types the wrong character or the middle one too often.
- **Looser swipes** and **Show the finger's path:** both off by default. See [Swipe detection](#swipe-detection).
- **Sound:** key click volume.
- **Colors:** keyboard, key, right-column, text and line colors, each with a color picker. The default is dark.
- **Back to lower case after one capital** (off by default): upper case lasts for one letter, then the keys return to lower case. Swipe the case key twice in a row for caps lock, which ignores this setting.
- **Learn words I type** on or off, and the **Learned words** list.
- **About:** version, license and credits.

<img src="docs/images/settings.png" width="500">

## Privacy

ClayBird has no internet permission and has no code to send anything anywhere.

Learned words and word counts are stored only in the app's private storage on your phone, and are never taken from password fields. "Clear all" on the *Learned words* screen deletes them.

## Licenses

Code: MIT ([`LICENSE`](LICENSE)).

Word list: CC-BY-SA 4.0 ([`data/NOTICE.md`](data/NOTICE.md)).

Function key icons are Material Symbols (Apache 2.0).

Launcher icon artwork supplied by the project owner.

The software comes with no warranty.
