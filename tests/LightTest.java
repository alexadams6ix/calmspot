package ai.imagera.calmspot;

import java.util.List;
import java.util.Random;

/** The maths, without Processing. Run with build.sh; every check counts, the first wrong one stops the run. */
public final class LightTest {
  private static final float[] WHITE_AND_BLACK = {1, 0};
  private static int checks = 0;

  public static void main(String[] arguments) {
    goesToTheCalmSide();
    picksTheInk();
    noticesFineTexture();
    noticesEdges();
    noticesColour();
    survivesTooLargeBlocks();
    keepsOffAndComesNear();
    keepsItsInk();
    agreesWithTheLongWay();
    veilIsEnough();
    seeThroughIsWhite();
    speed();
    System.out.println(checks + " checks, all good");
  }

  private static void goesToTheCalmSide() {
    Random random = new Random(1);
    int[] pixels = paint(400, 200, (x, y) -> x < 200 ? grey(30) : grey(random.nextInt(256)));
    Light.Place place = new Light(pixels, 400, 200, 5).best(wish(20, 8, 80, 40));
    check(place.col() + 20 <= 40, "stands on the flat half, column " + place.col());
    check(place.ink() == 0 && place.contrast() > 14, "white on dark, " + place.contrast());
  }

  private static void picksTheInk() {
    check(ink(255) == 1, "black on white");
    check(ink(0) == 0, "white on black");
    check(ink(128) == 1, "black on middle grey: 5.3 against 3.9");
    Light.Place place = new Light(paint(90, 90, (x, y) -> grey(255)), 90, 90, 3).best(wish(5, 5, 30, 30));
    check(Math.abs(place.contrast() - 21) < 0.01, "21 to 1, " + place.contrast());
    Light lamp = new Light(paint(90, 90, (x, y) -> grey(x < 12 && y < 12 ? 250 : 25)), 90, 90, 3);
    check(lamp.look(wish(30, 30, 30, 30), 0, 0, -1).ink() == 0, "white in the dark, even when a lamp shines in");
    Light hole = new Light(paint(90, 90, (x, y) -> grey(x < 12 && y < 12 ? 5 : 230)), 90, 90, 3);
    check(hole.look(wish(30, 30, 30, 30), 0, 0, -1).ink() == 1, "black on a light wall, even with a hole in it");
    float red = Light.of(0xFFFF0000);
    check(Math.abs(Light.worst(red, 1, 1) - 3.998f) < 0.01, "red on white is 4.0, " + Light.worst(red, 1, 1));
  }

  private static void noticesFineTexture() {
    int[] pixels = paint(300, 100, (x, y) -> x < 150 ? ((x + y) % 2 == 0 ? grey(0) : grey(110)) : grey(80));
    Light light = new Light(pixels, 300, 100, 5);
    check(light.busy(2, 2, 10, 5) > 0.9f, "a chessboard of single pixels is busy, " + light.busy(2, 2, 10, 5));
    check(light.busy(40, 2, 10, 5) < 0.01f, "a flat wall is not, " + light.busy(40, 2, 10, 5));
    check(light.best(wish(10, 5, 60, 20)).col() >= 30, "words go to the wall");
  }

  /** Half black, half white in every square: grey on average, and no ink can be read on both halves. */
  private static void noticesEdges() {
    Light stripes = new Light(paint(80, 80, (x, y) -> grey(x % 8 < 4 ? 0 : 255)), 80, 80, 8);
    check(stripes.best(wish(4, 2, 10, 10)).contrast() < 1.1f, "stripes are not a grey, " + stripes.best(wish(4, 2, 10, 10)).contrast());
    Light wall = new Light(paint(80, 80, (x, y) -> grey(188)), 80, 80, 8);
    check(wall.best(wish(4, 2, 10, 10)).contrast() > 11, "a grey is, " + wall.best(wish(4, 2, 10, 10)).contrast());
    Light wire = new Light(paint(80, 80, (x, y) -> grey(y % 8 == 0 ? 90 : 20)), 80, 80, 8);
    check(wire.best(wish(4, 2, 10, 10)).contrast() > 10, "thin dim wires on a dark wall do no harm, " + wire.best(wish(4, 2, 10, 10)).contrast());
  }

  /** Orange and blue of the same light: a black and white photo would show a flat wall. */
  private static void noticesColour() {
    int orange = 0xFFFF8C3C;
    int blue = 0xFF7DAAE6;
    check(Math.abs(Light.of(orange) - Light.of(blue)) < 0.02f, "the same light: " + Light.of(orange) + " and " + Light.of(blue));
    Light light = new Light(paint(300, 100, (x, y) -> x < 150 && (x / 15 + y / 15) % 2 == 0 ? orange : blue), 300, 100, 5);
    check(light.busy(2, 2, 12, 6) > 0.5f, "patches of colour are busy, " + light.busy(2, 2, 12, 6));
    check(light.best(wish(12, 6, 60, 20)).col() >= 30, "words go to the plain half");
  }

  private static void survivesTooLargeBlocks() {
    Light light = new Light(paint(50, 30, (x, y) -> grey(x * 5)), 50, 30, 7);
    Light.Place place = light.best(new Light.Wish(99, 99, 3, 3, 0, 0, WHITE_AND_BLACK, 4.5f, List.of(), 0, 0, 0));
    check(place != null && place.col() == 0 && place.row() == 0, "a block larger than the picture");
    check(new Light(new int[] {grey(9)}, 1, 1, 40).best(wish(3, 3, 1, 1)) != null, "a picture of one pixel");
  }

  private static void keepsOffAndComesNear() {
    Light light = new Light(paint(300, 300, (x, y) -> grey(20)), 300, 300, 3);
    Light.Wish near = new Light.Wish(10, 5, 0, 0, 90, 95, WHITE_AND_BLACK, 4.5f, List.of(), 70, 20, 0.6f);
    Light.Place place = light.best(near);
    check(Math.abs(place.col() + 5 - 70) <= 1 && Math.abs(place.row() + 2.5 - 20) <= 1, "stands where it was asked to");
    Light.Wish shut = new Light.Wish(10, 5, 0, 0, 90, 95, WHITE_AND_BLACK, 4.5f, List.of(new int[] {60, 10, 80, 30}), 70, 20, 0.6f);
    place = light.best(shut);
    check(place.col() + 10 <= 60 || place.col() >= 80 || place.row() + 5 <= 10 || place.row() >= 30, "keeps off the area");
    check(light.best(new Light.Wish(10, 5, 0, 0, 90, 95, WHITE_AND_BLACK, 4.5f, List.of(new int[] {0, 0, 100, 100}), 0, 0, 0)) == null, "everything shut");
  }

  private static void keepsItsInk() {
    Light light = new Light(paint(100, 100, (x, y) -> grey(118)), 100, 100, 5);
    Light.Wish wish = wish(5, 5, 20, 20);
    check(light.look(wish, 3, 3, -1).ink() == 1, "black is a little better on this grey");
    check(light.look(wish, 3, 3, 0).ink() == 0, "white stays white while it can be read: " + light.look(wish, 3, 3, 0).contrast());
    Light bright = new Light(paint(100, 100, (x, y) -> grey(230)), 100, 100, 5);
    check(bright.look(wish, 3, 3, 0).ink() == 1, "and changes when it cannot");
  }

  /** The quick search against one that looks at every square of every place. */
  private static void agreesWithTheLongWay() {
    Random random = new Random(7);
    for (int round = 0; round < 300; round++) {
      int width = 20 + random.nextInt(120);
      int height = 20 + random.nextInt(90);
      int kind = random.nextInt(3);
      int[] pixels = paint(width, height, (x, y) -> kind == 0 ? random.nextInt() | 0xFF000000 : kind == 1 ? grey((x * 3 + y) % 256) : grey(x / 9 * 40 % 256));
      Light light = new Light(pixels, width, height, 1 + random.nextInt(6));
      Light.Wish wish = wish(1 + random.nextInt(light.cols), 1 + random.nextInt(light.rows), light.cols, light.rows);
      Light.Place quick = light.best(wish);
      Light.Place slow = null;
      for (int row = 0; row <= light.rows - wish.height(); row++) {
        for (int col = 0; col <= light.cols - wish.width(); col++) {
          Light.Place place = light.look(wish, col, row, -1);
          if (slow == null || place.score() > slow.score()) slow = place;
        }
      }
      check(quick.equals(slow), "round " + round + ": " + quick + " and " + slow);
    }
  }

  /** Lays the sheet over real pixels, the way Processing mixes colours, and measures again. */
  private static void veilIsEnough() {
    Random random = new Random(3);
    float weakest = 21;
    double extra = 0;
    int sheets = 0;
    int[] colours = {0xFFFFFFFF, 0xFF000000, 0xFFFFE08A, 0xFF1B2A6B};
    for (int round = 0; round < 20000; round++) {
      int base = random.nextInt(256);
      int spread = random.nextInt(256);
      int grain = 1 + random.nextInt(4);
      int[] pixels = new int[3600];
      for (int i = 0; i < pixels.length; i++) pixels[i] = i % 60 % grain != 0 ? pixels[i - 1] : rgb(near(random, base, spread), near(random, base, spread), near(random, base, spread));
      Light before = new Light(pixels, 60, 60, 4);
      int colour = colours[round % colours.length];
      Light.Wish wish = new Light.Wish(before.cols, before.rows, 0, 0, 0, 0, new float[] {Light.of(colour)}, 4.5f, List.of(), 0, 0, 0);
      Light.Place place = before.look(wish, 0, 0, -1);
      int veil = before.veil(place, wish);
      check(place.contrast() < 4.5f || veil == 0, "no sheet where none is needed");
      if (veil == 0) continue;
      float contrast = covered(pixels, veil, colour);
      check(contrast >= 4.5f, "round " + round + ", colour " + Integer.toHexString(colour) + ", veil " + veil + ": " + contrast);
      weakest = Math.min(weakest, contrast);
      int less = veil;
      while (less > 0 && covered(pixels, less - 1, colour) >= 4.5f) less--;
      extra += veil - less;
      sheets++;
    }
    System.out.println("weakest words on a sheet: " + weakest + ", sheets " + sheets + ", on average " + Math.round(10 * extra / sheets) / 10.0 + " of 255 stronger than needed");
  }

  private static float covered(int[] pixels, int veil, int colour) {
    int ground = Light.isLight(Light.of(colour)) ? 0 : 255;
    int[] covered = pixels.clone();
    for (int i = 0; i < covered.length; i++) {
      int p = covered[i];
      covered[i] = rgb(mix(p >> 16 & 255, ground, veil), mix(p >> 8 & 255, ground, veil), mix(p & 255, ground, veil));
    }
    Light light = new Light(covered, 60, 60, 4);
    Light.Place after = light.look(wish(light.cols, light.rows, light.cols, light.rows), 0, 0, -1);
    return Light.worst(Light.of(colour), after.darkest(), after.lightest());
  }

  private static void seeThroughIsWhite() {
    check(new Light(paint(40, 40, (x, y) -> 0x00000000), 40, 40, 4).best(wish(2, 2, 10, 10)).ink() == 1, "black on nothing");
  }

  private static void speed() {
    Random random = new Random(5);
    int[] pixels = paint(1920, 1080, (x, y) -> random.nextInt() | 0xFF000000);
    long best = Long.MAX_VALUE;
    for (int i = 0; i < 12; i++) {
      long start = System.nanoTime();
      new Light(pixels, 1920, 1080, 12).best(wish(40, 7, 160, 90));
      best = Math.min(best, System.nanoTime() - start);
    }
    System.out.println("1920 x 1080: " + best / 100_000 / 10.0 + " ms");
  }

  private static int ink(int grey) {
    return new Light(paint(60, 60, (x, y) -> grey(grey)), 60, 60, 4).best(wish(3, 3, 15, 15)).ink();
  }

  private static Light.Wish wish(int width, int height, int cols, int rows) {
    return new Light.Wish(width, height, 0, 0, Math.max(0, cols - width), Math.max(0, rows - height), WHITE_AND_BLACK, 4.5f, List.of(), 0, 0, 0);
  }

  private interface Paint { int at(int x, int y); }

  private static int[] paint(int width, int height, Paint paint) {
    int[] pixels = new int[width * height];
    for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) pixels[y * width + x] = paint.at(x, y);
    return pixels;
  }

  private static int near(Random random, int base, int spread) {
    return Math.max(0, Math.min(255, base + (spread == 0 ? 0 : random.nextInt(spread) - spread / 2)));
  }

  private static int mix(int from, int to, int veil) {
    return (from * (255 - veil) + to * veil) / 255;
  }

  private static int grey(int value) {
    return rgb(value, value, value);
  }

  private static int rgb(int red, int green, int blue) {
    return 0xFF000000 | red << 16 | green << 8 | blue;
  }

  private static void check(boolean good, String what) {
    checks++;
    if (!good) throw new AssertionError(what);
  }
}
