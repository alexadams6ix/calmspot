/**
 * The library inside a real sketch: draws, reads the canvas back and counts. For the tests only, not in the download.
 */
import ai.imagera.calmspot.*;

String renderer = "P2D".equals(System.getenv("CALMSPOT_RENDERER")) ? P2D : JAVA2D;
int checks = 0;
int wrong = 0;

void settings() {
  size(800, 450, renderer);
}

void setup() {
  noStroke();
  noLoop();
}

void draw() {
  calmHalf();
  wordsFitTheirSpot("Hello, calm place", 48);
  wordsFitTheirSpot("Two lines\nof different length", 40);
  wordsFitTheirSpot("Ågypj", 90);
  sheetIsEnough();
  twoTextsApart();
  staysAndWalks();
  offTheCanvas();
  styleComesBack();
  mapShowsTheCalmHalf();
  println(checks + " checks, " + wrong + " wrong, " + renderer);
  println(wrong == 0 ? "ALL GOOD" : "FAILED");
  exit();
}

void noise(int left, int right) {
  loadPixels();
  randomSeed(4);
  for (int y = 0; y < pixelHeight; y++) for (int x = left; x < right; x++) pixels[y * pixelWidth + x] = color(random(255), random(255), random(255));
  updatePixels();
}

void calmHalf() {
  background(24, 20, 48);
  noise(0, width / 2);
  textSize(48);
  Spot spot = new CalmSpot(this).find("Quiet");
  check(spot.x >= width / 2 - 4, "stands on the calm half: " + spot);
  check(spot.ink == color(255) && spot.readable() && spot.veil == 0, "white, readable, no sheet: " + spot);
  check(spot.x + spot.width <= width && spot.y + spot.height <= height, "inside the canvas: " + spot);
}

/** Only pixels inside the spot may change when the words are drawn. */
void wordsFitTheirSpot(String words, float size) {
  background(250, 246, 240);
  textSize(size);
  loadPixels();
  int[] before = pixels.clone();
  Spot spot = new CalmSpot(this).write(words);
  loadPixels();
  int left = width, right = 0, top = height, bottom = 0;
  for (int y = 0; y < height; y++) {
    for (int x = 0; x < width; x++) {
      if (pixels[y * width + x] == before[y * width + x]) continue;
      left = min(left, x); right = max(right, x); top = min(top, y); bottom = max(bottom, y);
    }
  }
  check(right > left && bottom > top, "something was drawn: " + words);
  float air = (textAscent() + textDescent()) / 5;
  check(left >= spot.x - 3 && right <= spot.x + spot.width + 3, "as wide as said: " + left + " to " + right + " in " + spot);
  check(top >= spot.y - air && bottom <= spot.y + spot.height + air, "as high as said, and what sticks out stands in the air: " + top + " to " + bottom + " in " + spot);
  check(right - left > spot.width * 0.8, "not wider than needed: " + left + " to " + right + " in " + spot);
  check(spot.ink == color(0), "black on paper: " + spot);
}

void sheetIsEnough() {
  noise(0, width);
  textSize(40);
  CalmSpot calm = new CalmSpot(this);
  Spot spot = calm.find("Nowhere is calm");
  check(!spot.readable() && spot.veil > 0 && spot.veil < 255, "needs a sheet: " + spot + ", " + spot.veil);
  fill(spot.ground, spot.veil);
  rect(spot.x - 20, spot.y - 20, spot.width + 40, spot.height + 40);
  float after = calm.look(spot.x, spot.y, spot.width, spot.height).contrast;
  check(after >= 4.5, "readable on its sheet: " + after);
}

void twoTextsApart() {
  background(200);
  CalmSpot calm = new CalmSpot(this);
  textSize(60);
  Spot first = calm.write("Headline");
  textSize(24);
  Spot second = calm.keepOff(first).near(first.x, first.y).write("a line close to it");
  boolean apart = second.x >= first.x + first.width - 1 || second.x + second.width <= first.x + 1 || second.y >= first.y + first.height - 1 || second.y + second.height <= first.y + 1;
  check(apart, "two texts do not touch: " + first + " and " + second);
  check(dist(first.x, first.y, second.x, second.y) < 260, "but stay close: " + second);
}

/** The words stay put while nothing changes, leave when something comes, and never jump. */
void staysAndWalks() {
  CalmSpot calm = new CalmSpot(this).near(width / 2, height / 2);
  textSize(48);
  Spot at = null;
  for (int i = 0; i < 40; i++) {
    background(30);
    Spot now = calm.follow("stay");
    check(at == null || dist(at.x, at.y, now.x, now.y) < 0.01, "stays: " + at + " then " + now);
    at = now;
  }
  float longest = 0;
  Spot old = at;
  for (int i = 0; i < 160; i++) {
    background(30);
    randomSeed(9);
    for (int k = 0; k < 400; k++) {
      fill(random(255));
      rect(old.x - 40 + random(old.width + 80), old.y - 30 + random(old.height + 60), 9, 9);
    }
    Spot now = calm.follow("stay");
    longest = max(longest, dist(at.x, at.y, now.x, now.y));
    at = now;
  }
  boolean away = at.x >= old.x + old.width || at.x + at.width <= old.x || at.y >= old.y + old.height || at.y + at.height <= old.y;
  check(away, "walked away from " + old + " to " + at);
  check(longest > 1 && longest < 40, "without jumping: " + longest);
}

/** A picture that is not on the canvas, once with one and once with four pixels for each point. */
void offTheCanvas() {
  Spot[] spots = new Spot[2];
  for (int density = 1; density <= 2; density++) {
    PImage picture = new PImage(400, 200, RGB, density);
    picture.loadPixels();
    randomSeed(2);
    for (int y = 0; y < picture.pixelHeight; y++) for (int x = 0; x < picture.pixelWidth; x++) picture.pixels[y * picture.pixelWidth + x] = x > 180 * density && y < 100 * density ? color(236) : color(random(255));
    spots[density - 1] = new CalmSpot(this).margin(0).find(picture, 120, 30);
    check(spots[density - 1].x >= 180 && spots[density - 1].y + 30 <= 101, "density " + density + ": " + spots[density - 1]);
  }
  check(spots[0].ink == spots[1].ink && abs(spots[0].contrast - spots[1].contrast) < 0.1, "the same at both densities: " + spots[0] + " and " + spots[1]);
  PGraphics layer = createGraphics(300, 150);
  layer.beginDraw();
  layer.background(10, 60, 40);
  check(new CalmSpot(this).find(layer, 100, 20).ink == color(255), "a PGraphics");
  layer.endDraw();
}

void styleComesBack() {
  background(90);
  fill(12, 34, 56);
  textAlign(RIGHT, BOTTOM);
  rectMode(CENTER);
  int fill = g.fillColor;
  new CalmSpot(this).colors(color(255, 220, 120)).write("style");
  check(g.fillColor == fill && g.textAlign == RIGHT && g.textAlignY == BOTTOM && g.rectMode == CENTER, "fill and alignment are as before");
  textAlign(LEFT, BASELINE);
  rectMode(CORNER);
}

void mapShowsTheCalmHalf() {
  background(24, 20, 48);
  noise(0, width / 2);
  PImage map = new CalmSpot(this).map(100, 40);
  map.loadPixels();
  check(map.width == width && map.height == height, "as large as the canvas");
  check(alpha(map.get(width * 3 / 4, height / 2)) > 200 && alpha(map.get(width / 4, height / 2)) < 60, "light on the calm half: " + alpha(map.get(width * 3 / 4, height / 2)) + " and " + alpha(map.get(width / 4, height / 2)));
}

void check(boolean good, String what) {
  checks++;
  if (good) return;
  wrong++;
  println("WRONG: " + what);
}
