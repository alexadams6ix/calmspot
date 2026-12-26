# CalmSpot

A library for [Processing](https://processing.org) that finds the calm place in a picture, where words are easy to read.

Put a headline on a photo and it usually lands on a face, a tree or a bright cloud. CalmSpot looks at the picture first. It finds the quietest place that is large enough for your words, picks the colour that reads best there, and measures the contrast. In a moving sketch the words step aside when something gets in their way.

![Two words walk around in a sky. A swarm of paper lanterns comes close, the words step aside, and change from white to black as the day begins.](pictures/make-way.webp)

```java
import ai.imagera.calmspot.*;

CalmSpot calm;
PImage photo;

void setup() {
  size(960, 540);
  photo = loadImage("harbour.jpg");
  calm = new CalmSpot(this);
}

void draw() {
  image(photo, 0, 0, width, height);
  textSize(72);
  calm.write("Slow morning");
}
```

## Install

Download [CalmSpot.zip](https://github.com/alexadams6ix/calmspot/releases/latest/download/CalmSpot.zip) and unpack it into the `libraries` folder of your sketchbook. Restart Processing. The examples are under File > Examples > Contributed Libraries.

With Processing 4.4 or newer this link does the same: `pde://https://github.com/alexadams6ix/calmspot/releases/latest/download/CalmSpot.pdex`

## Examples

- **Poster**: four pictures, one headline each. Nobody told the words where to stand or what colour to have.
- **MakeWay**: the moving picture above. The swarm follows your mouse, so try to catch the words.
- **CalmMap**: a picture as the library sees it. Hold the mouse button.

![Four posters: a woman under a street lamp, a stone head with moss, the Earth, an owl. Each has a headline and a small second line in a quiet corner.](pictures/posters.jpg)

## Commands

Draw your picture first, then ask.

| Command | What it does |
|---|---|
| `calm.write("words")` | finds the place, picks the colour, draws the words |
| `calm.follow("words")` | the same in every frame: the words stay while their place is good, and walk when it is not |
| `calm.follow("words", 0.2)` | faster; 0.02 strolls, 0.3 jumps |
| `calm.find("words")` | only finds the place, you draw |
| `calm.find(w, h)`, `calm.find(picture, w, h)` | the same for a block of any size, or in a picture that is not on the canvas |
| `calm.look(x, y, w, h)` | how well can words be read in this place? |
| `calm.map(w, h)` | a picture of all places: the lighter, the easier to read |
| `calm.colors(a, b, ...)` | the colours the words may have; white and black unless you say otherwise |
| `calm.margin(d)` | how far from the edge the words stay |
| `calm.near(x, y)` | prefers places close to this point |
| `calm.keepOff(x, y, w, h)`, `calm.keepOff(spot)` | keeps words off a face, a logo or other words |
| `calm.anywhere()` | forgets every `near` and `keepOff` |

`write`, `follow`, `find` and `look` give back a `Spot`:

| Field | Meaning |
|---|---|
| `x`, `y`, `width`, `height` | the block; with `textAlign(LEFT, TOP)` the words start at `x`, `y` |
| `ink` | the colour that reads best there, for `fill()` |
| `contrast` | against the worst square under the words, 1 to 21 |
| `readable()` | true from 4.5, what [WCAG 2.2](https://www.w3.org/TR/WCAG22/#contrast-minimum) asks for normal text |
| `busy` | how much goes on there, 0 to 1 |
| `ground`, `veil` | when no place is good enough: the colour and strength of a see-through sheet that makes the words readable. `write` and `follow` draw it by themselves |

The full reference is in the download, in the folder `reference`.

## How it decides

The canvas is cut into squares, about a third of a letter high. For each square the library knows how light it is, how far its pixels stray from that, and how much the colour changes from one pixel to the next. A place counts by the worst square under and right around the words, because one bright cloud behind one letter is enough to lose the word. Among the places that can be read, the calmest wins.

A picture of 1920 x 1080 pixels takes about 10 ms on a laptop, so there is time for it in every frame.

It does not know what is in the picture. A calm cheek is as good as a calm sky to it. Use `keepOff` for faces.

## Tested

Processing 4.5.8 on Linux (x64), macOS (Apple silicon) and Windows (x64), and Processing 4.0 and 4.3 on Linux. The default renderer everywhere, P2D only with 4.5.8 on Linux and macOS. [The tests](https://github.com/alexadams6ix/calmspot/actions) install the download, run every example and check a sketch that reads its own canvas back. P3D and FX2D are not tested.

No other libraries needed. To build it yourself, run `./build.sh` with a JDK from 17 on.

## About

Made by the [imagera.ai](https://imagera.ai) team. We use the same measuring in [Words on Photos](https://github.com/alexadams6ix/penpot-words-on-photos), our plugin for Penpot. The pictures in the examples were made with AI on Imagera. The code was written with AI assistance (Claude Code).

Something wrong, or an idea? [Open an issue](https://github.com/alexadams6ix/calmspot/issues).

Keywords: typography, text on photos, contrast, readable, accessibility, WCAG, poster, captions, layout. Last update: 26 December 2026. Licence: MIT.
