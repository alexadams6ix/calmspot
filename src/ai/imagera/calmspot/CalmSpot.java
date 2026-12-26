package ai.imagera.calmspot;

import java.util.ArrayList;
import java.util.List;

import processing.core.PApplet;
import processing.core.PConstants;
import processing.core.PGraphics;
import processing.core.PImage;

/**
 * Finds the calm place in a picture, where words are easy to read.
 *
 * <p>Draw your picture first, then ask. Three ways to use it, from the quickest to the one with the most control:</p>
 * <pre>
 * calm.write("Slow morning");              // finds the place, picks the colour, draws the words
 * calm.follow("Slow morning");             // the same in every frame: the words walk to a better place when they have to
 * Spot spot = calm.find("Slow morning");   // only finds the place; you draw
 * </pre>
 */
public class CalmSpot {
  private static final float ENOUGH = 4.5f;

  private final PApplet sketch;
  private final List<float[]> shut = new ArrayList<>();
  private int[] inks = {0xFFFFFFFF, 0xFF000000};
  private float margin = -1;
  private float aimX = Float.NaN;
  private float aimY = Float.NaN;

  private boolean walking;
  private float nowX;
  private float nowY;
  private float goalX;
  private float goalY;
  private int nowInk = -1;

  /**
   * One for a sketch is enough. For several texts that move on their own, make one for each.
   *
   * @param sketch your sketch: <code>new CalmSpot(this)</code>
   */
  public CalmSpot(PApplet sketch) {
    this.sketch = sketch;
  }

  /**
   * The best place on the canvas for these words, in the font and size that are set now. Draws nothing.
   *
   * @param words one line, or several with line breaks
   * @return the place, the colour that reads best there, and how well it reads
   */
  public Spot find(String words) {
    PGraphics canvas = canvas();
    return find(canvas, wide(canvas, words), tall(canvas, words), letter(canvas), air(canvas));
  }

  /**
   * The best place on the canvas for a block of this size.
   *
   * @param width of the block
   * @param height of the block
   * @return the place, the colour that reads best there, and how well it reads
   */
  public Spot find(float width, float height) {
    return find(canvas(), width, height, height, 0);
  }

  /**
   * The best place for a block in a picture that is not on the canvas. Positions count from the picture's own corner.
   *
   * @param picture any PImage, also a PGraphics
   * @param width of the block, in the picture's pixels
   * @param height of the block, in the picture's pixels
   * @return the place, the colour that reads best there, and how well it reads
   */
  public Spot find(PImage picture, float width, float height) {
    return find(picture, width, height, height, 0);
  }

  /**
   * How well can a block be read in this place on the canvas? Looks at what is drawn there now.
   *
   * @param x left edge
   * @param y top edge
   * @param width of the block
   * @param height of the block
   * @return the same place, with the colour that reads best there and how well it reads
   */
  public Spot look(float x, float y, float width, float height) {
    PGraphics canvas = canvas();
    Light light = read(canvas, height);
    float unit = unit(canvas, light);
    Light.Wish wish = wish(canvas, light, width, height, 0);
    return spot(light, wish, light.look(wish, Math.round(x / unit), Math.round(y / unit), -1), x, y, width, height);
  }

  /**
   * Finds the best place and draws the words there. Where even that place is too restless, a see-through sheet goes under
   * them, just strong enough.
   *
   * @param words one line, or several with line breaks
   * @return where they stand now
   */
  public Spot write(String words) {
    Spot spot = find(words);
    draw(words, spot);
    return spot;
  }

  /**
   * Like {@link #write}, for sketches that move: call it in every frame, after the picture. The words stay where they are
   * as long as that place is good, and walk to a better one when something gets in their way.
   *
   * @param words one line, or several with line breaks
   * @return where they stand in this frame
   */
  public Spot follow(String words) {
    return follow(words, 0.08f);
  }

  /**
   * Like {@link #follow(String)}, at your own pace.
   *
   * @param words one line, or several with line breaks
   * @param pace how much of the way is made in one frame: 0.02 strolls, 0.3 jumps
   * @return where they stand in this frame
   */
  public Spot follow(String words, float pace) {
    PGraphics canvas = canvas();
    float width = wide(canvas, words);
    float height = tall(canvas, words);
    Light light = read(canvas, letter(canvas));
    float unit = unit(canvas, light);
    float air = air(canvas);
    Light.Wish wish = wish(canvas, light, width, height, air);
    if (walking && Float.isNaN(aimX)) wish = near(wish, (nowX + width / 2) / unit, (nowY + height / 2) / unit, 0.2f);
    Light.Place best = light.best(wish);
    if (!walking) {
      if (best != null) {
        goalX = left(best, unit, canvas, width, air);
        goalY = top(best, unit, canvas, height, air);
      }
      nowX = goalX;
      nowY = goalY;
      walking = true;
    } else if (best != null) {
      Light.Place goal = light.look(wish, Math.round((goalX - air) / unit), Math.round((goalY - air) / unit), -1);
      if (best.score() > goal.score() + 0.1f) {
        goalX = left(best, unit, canvas, width, air);
        goalY = top(best, unit, canvas, height, air);
      }
    }
    float step = PApplet.constrain(pace, 0, 1);
    nowX += (goalX - nowX) * step;
    nowY += (goalY - nowY) * step;
    Light.Place here = light.look(wish, Math.round((nowX - air) / unit), Math.round((nowY - air) / unit), nowInk);
    nowInk = here.ink();
    Spot spot = spot(light, wish, here, nowX, nowY, width, height);
    draw(words, spot);
    return spot;
  }

  /**
   * The colours the words may have. White and black unless you say otherwise.
   *
   * @param colours one or more, made with <code>color()</code>
   * @return this, so that calls can be chained
   */
  public CalmSpot colors(int... colours) {
    if (colours.length > 0) {
      inks = colours.clone();
      nowInk = -1;
    }
    return this;
  }

  /**
   * How far from the edge the words stay. A twentieth of the shorter side unless you say otherwise.
   *
   * @param distance in the units of your sketch
   * @return this, so that calls can be chained
   */
  public CalmSpot margin(float distance) {
    margin = Math.max(0, distance);
    return this;
  }

  /**
   * Prefers places close to this point, when they are about as good.
   *
   * @param x of the point
   * @param y of the point
   * @return this, so that calls can be chained
   */
  public CalmSpot near(float x, float y) {
    aimX = x;
    aimY = y;
    return this;
  }

  /**
   * Keeps words off an area: a face, a logo, other words.
   *
   * @param x left edge
   * @param y top edge
   * @param width of the area
   * @param height of the area
   * @return this, so that calls can be chained
   */
  public CalmSpot keepOff(float x, float y, float width, float height) {
    shut.add(new float[] {x, y, x + width, y + height});
    return this;
  }

  /**
   * Keeps the next words off the ones that stand there already.
   *
   * @param spot what {@link #write}, {@link #follow} or {@link #find} gave back
   * @return this, so that calls can be chained
   */
  public CalmSpot keepOff(Spot spot) {
    return keepOff(spot.x, spot.y, spot.width, spot.height);
  }

  /**
   * Forgets every {@link #keepOff} and {@link #near}. Colours and margin stay.
   *
   * @return this, so that calls can be chained
   */
  public CalmSpot anywhere() {
    shut.clear();
    aimX = Float.NaN;
    aimY = Float.NaN;
    return this;
  }

  /**
   * The canvas as this library sees it: for a block with its centre in a place, white where words are easy to read,
   * clear where they are not. Draw it over your picture with <code>image(map, 0, 0)</code> or <code>tint()</code> it first.
   *
   * @param width of the block
   * @param height of the block
   * @return a picture as large as the canvas
   */
  public PImage map(float width, float height) {
    PGraphics canvas = canvas();
    Light light = read(canvas, height);
    Light.Wish wish = wish(canvas, light, width, height, 0);
    PImage map = sketch.createImage(light.cols, light.rows, PConstants.ARGB);
    map.loadPixels();
    for (int row = 0; row < light.rows; row++) {
      for (int col = 0; col < light.cols; col++) {
        Light.Place place = light.look(wish, col - wish.width() / 2, row - wish.height() / 2, -1);
        float good = Math.min(1, place.contrast() / 7) * (1 - place.busy());
        map.pixels[row * light.cols + col] = Math.round(255 * good) << 24 | 0xFFFFFF;
      }
    }
    map.updatePixels();
    map.resize(sketch.width, sketch.height);
    return map;
  }

  private Spot find(PImage picture, float width, float height, float letter, float air) {
    Light light = read(picture, letter);
    Light.Wish wish = wish(picture, light, width, height, air);
    Light.Place best = light.best(wish);
    if (best == null) best = light.look(wish, 0, 0, -1);
    float unit = unit(picture, light);
    return spot(light, wish, best, left(best, unit, picture, width, air), top(best, unit, picture, height, air), width, height);
  }

  private PGraphics canvas() {
    return sketch.g;
  }

  /** Squares about a third of a letter high: smaller ones cost time, larger ones miss what stands between two letters. */
  private static Light read(PImage picture, float letter) {
    picture.loadPixels();
    int shorter = Math.min(picture.pixelWidth, picture.pixelHeight);
    int side = Math.max(Math.round(shorter / 160f), Math.min(Math.round(letter * picture.pixelDensity / 3), Math.round(shorter / 24f)));
    return new Light(picture.pixels, picture.pixelWidth, picture.pixelHeight, Math.max(1, side));
  }

  /** One square in the units of the sketch. */
  private static float unit(PImage picture, Light light) {
    return (float) light.side / picture.pixelDensity;
  }

  private Light.Wish wish(PImage picture, Light light, float width, float height, float air) {
    float unit = unit(picture, light);
    float edge = Math.max(0, (margin >= 0 ? margin : Math.min(picture.width, picture.height) / 20f) - air);
    float wide = width + 2 * air;
    float tall = height + 2 * air;
    float[] lights = new float[inks.length];
    for (int i = 0; i < inks.length; i++) lights[i] = Light.of(inks[i]);
    List<int[]> areas = new ArrayList<>();
    for (float[] area : shut) {
      areas.add(new int[] {(int) Math.floor(area[0] / unit), (int) Math.floor(area[1] / unit), (int) Math.ceil(area[2] / unit), (int) Math.ceil(area[3] / unit)});
    }
    int first = (int) Math.ceil(edge / unit);
    Light.Wish wish = new Light.Wish(Math.max(1, (int) Math.ceil(wide / unit)), Math.max(1, (int) Math.ceil(tall / unit)), first, first,
        Math.max(0, (int) Math.floor((picture.width - edge - wide) / unit)), Math.max(0, (int) Math.floor((picture.height - edge - tall) / unit)),
        lights, ENOUGH, areas, 0, 0, 0);
    return Float.isNaN(aimX) ? wish : near(wish, aimX / unit, aimY / unit, 0.6f);
  }

  private static Light.Wish near(Light.Wish wish, float col, float row, float pull) {
    return new Light.Wish(wish.width(), wish.height(), wish.left(), wish.top(), wish.right(), wish.bottom(), wish.inks(), wish.needed(), wish.shut(), col, row, pull);
  }

  private Spot spot(Light light, Light.Wish wish, Light.Place place, float x, float y, float width, float height) {
    return new Spot(x, y, width, height, inks[place.ink()], place.contrast(), place.busy(),
        light.veil(place, wish), Light.isLight(wish.inks()[place.ink()]) ? 0xFF000000 : 0xFFFFFFFF);
  }

  /** Words that are wider than the picture stand in its middle and hang over on both sides. */
  private static float left(Light.Place place, float unit, PImage picture, float width, float air) {
    return width >= picture.width ? (picture.width - width) / 2 : Math.min(place.col() * unit + air, picture.width - width);
  }

  private static float top(Light.Place place, float unit, PImage picture, float height, float air) {
    return height >= picture.height ? (picture.height - height) / 2 : Math.min(place.row() * unit + air, picture.height - height);
  }

  private static float wide(PGraphics canvas, String words) {
    return canvas.textWidth(words);
  }

  private static float tall(PGraphics canvas, String words) {
    int breaks = 0;
    for (int i = 0; i < words.length(); i++) if (words.charAt(i) == '\n') breaks++;
    return letter(canvas) + breaks * canvas.textLeading;
  }

  private static float letter(PGraphics canvas) {
    return canvas.textAscent() + canvas.textDescent();
  }

  /** Room around the words that has to be calm too. The ring of an Å and the sheet stand in it. */
  private static float air(PGraphics canvas) {
    return letter(canvas) / 5;
  }

  private void draw(String words, Spot spot) {
    PGraphics canvas = canvas();
    float air = air(canvas);
    canvas.pushStyle();
    if (spot.veil > 0) {
      canvas.noStroke();
      canvas.rectMode(PConstants.CORNER);
      canvas.fill(spot.ground, spot.veil);
      canvas.rect(spot.x - air, spot.y - air, spot.width + 2 * air, spot.height + 2 * air);
    }
    canvas.textAlign(PConstants.LEFT, PConstants.TOP);
    canvas.fill(spot.ink);
    canvas.text(words, spot.x, spot.y);
    canvas.popStyle();
  }
}
