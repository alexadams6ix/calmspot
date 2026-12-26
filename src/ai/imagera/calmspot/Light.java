package ai.imagera.calmspot;

import java.util.List;

/**
 * A picture as a grid of squares: how light each square is and how much goes on in it. Pixels in, numbers out; nothing
 * here knows of Processing. Contrast is counted as WCAG 2.2 counts it (success criterion 1.4.3).
 */
final class Light {
  private static final float[] LINEAR = new float[256];
  /** Linear light, 0 to 4095, back to the coded value of the grey that is just as light. */
  private static final float[] GREY = new float[4096];

  static {
    for (int i = 0; i < 256; i++) LINEAR[i] = (float) linear(i / 255.0);
    for (int i = 0; i < 4096; i++) GREY[i] = (float) coded(i / 4095.0);
  }

  /** One place on the grid, in squares, and what words in the best colour would look like there. */
  record Place(int col, int row, int ink, float contrast, float busy, float darkest, float lightest, float score) { }

  /** What a search has to respect. All sizes in squares. */
  record Wish(int width, int height, int left, int top, int right, int bottom, float[] inks, float needed,
              List<int[]> shut, float aimCol, float aimRow, float pull) { }

  private final int[] pixels;
  private final int width;
  private final int height;
  final int side;
  final int cols;
  final int rows;
  /**
   * The light of a square, from its dark parts to its light ones: the average less and plus the spread of its pixels. The
   * average alone would take an edge between black and white for a harmless grey.
   */
  private final float[] low;
  private final float[] high;
  private final double[][] colour;
  private final double[][] colourSquared;
  private final double[] stir;

  /**
   * @param pixels ARGB, the way Processing holds them; see-through pixels count as lying on white
   * @param side of one square, in pixels
   */
  Light(int[] pixels, int width, int height, int side) {
    this.pixels = pixels;
    this.width = width;
    this.height = height;
    this.side = Math.max(1, side);
    cols = Math.max(1, (width + this.side - 1) / this.side);
    rows = Math.max(1, (height + this.side - 1) / this.side);
    low = new float[cols * rows];
    high = new float[cols * rows];
    float[] reds = new float[cols * rows];
    float[] greens = new float[cols * rows];
    float[] blues = new float[cols * rows];
    float[] greys = new float[cols * rows];
    float[] greysSquared = new float[cols * rows];
    float[] stirs = new float[cols * rows];
    int[] count = new int[cols * rows];
    int[] above = new int[width];
    for (int y = 0; y < height; y++) {
      int line = y / this.side * cols;
      int before = 0;
      for (int x = 0; x < width; x++) {
        int pixel = onWhite(pixels[y * width + x]);
        int red = pixel >> 16 & 255;
        int green = pixel >> 8 & 255;
        int blue = pixel & 255;
        int at = line + x / this.side;
        float grey = GREY[(int) ((0.2126f * LINEAR[red] + 0.7152f * LINEAR[green] + 0.0722f * LINEAR[blue]) * 4095 + 0.5f)];
        greys[at] += grey;
        greysSquared[at] += grey * grey;
        reds[at] += red;
        greens[at] += green;
        blues[at] += blue;
        if (x > 0) stirs[at] += change(pixel, before);
        if (y > 0) stirs[at] += change(pixel, above[x]);
        count[at]++;
        before = pixel;
        above[x] = pixel;
      }
    }
    for (int at = 0; at < count.length; at++) {
      float grey = greys[at] / count[at];
      float spread = spread(grey, greysSquared[at] / count[at]);
      low[at] = (float) linear(Math.max(0, grey - spread));
      high[at] = (float) linear(Math.min(1, grey + spread));
      reds[at] /= 255f * count[at];
      greens[at] /= 255f * count[at];
      blues[at] /= 255f * count[at];
      stirs[at] /= count[at];
    }
    colour = new double[][] {sums(reds, false), sums(greens, false), sums(blues, false)};
    colourSquared = new double[][] {sums(reds, true), sums(greens, true), sums(blues, true)};
    stir = sums(stirs, false);
  }

  /** The best place for a block, or null when every place is shut. */
  Place best(Wish wish) {
    int width = Math.min(wish.width, cols);
    int height = Math.min(wish.height, rows);
    float[] darkest = extremes(low, width, height, false);
    float[] lightest = extremes(high, width, height, true);
    Place best = null;
    int lastCol = Math.min(wish.right, cols - width);
    int lastRow = Math.min(wish.bottom, rows - height);
    for (int row = Math.min(wish.top, lastRow); row <= lastRow; row++) {
      for (int col = Math.min(wish.left, lastCol); col <= lastCol; col++) {
        if (isShut(wish.shut, col, row, width, height)) continue;
        int at = row * cols + col;
        Place place = judge(wish, col, row, width, height, darkest[at], lightest[at], -1);
        if (best == null || place.score > best.score) best = place;
      }
    }
    return best;
  }

  /** What the words would look like in one given place. Keeps to the ink asked for as long as it can be read there. */
  Place look(Wish wish, int col, int row, int keepInk) {
    int width = Math.min(wish.width, cols);
    int height = Math.min(wish.height, rows);
    int left = Math.max(0, Math.min(col, cols - width));
    int top = Math.max(0, Math.min(row, rows - height));
    float darkest = 1;
    float lightest = 0;
    for (int y = top; y < top + height; y++) {
      for (int x = left; x < left + width; x++) {
        darkest = Math.min(darkest, low[y * cols + x]);
        lightest = Math.max(lightest, high[y * cols + x]);
      }
    }
    return judge(wish, left, top, width, height, darkest, lightest, keepInk);
  }

  private Place judge(Wish wish, int col, int row, int width, int height, float darkest, float lightest, int keepInk) {
    int ink = strongest(wish.inks, darkest, lightest);
    if (keepInk >= 0 && worst(wish.inks[keepInk], darkest, lightest) >= wish.needed) ink = keepInk;
    if (worst(wish.inks[ink], darkest, lightest) < wish.needed) {
      // There will be a sheet. The ink that suits most of the ground needs the quietest one: white in a dark picture, even
      // when a lamp shines in.
      float ground = average(col, row, width, height);
      ink = keepInk >= 0 && worst(wish.inks[keepInk], ground, ground) >= 3 ? keepInk : strongest(wish.inks, ground, ground);
    }
    float contrast = worst(wish.inks[ink], darkest, lightest);
    float busy = busy(col, row, width, height);
    // Readable comes first. Then a calm ground counts for more than contrast nobody needs.
    float score = (contrast >= wish.needed ? 1 : 0) + 0.3f * Math.min(contrast, 7) / 7 + 0.7f * (1 - busy);
    if (wish.pull > 0) {
      double away = Math.hypot(col + width / 2f - wish.aimCol, row + height / 2f - wish.aimRow) / Math.hypot(cols, rows);
      score -= wish.pull * (float) away;
    }
    return new Place(col, row, ink, contrast, busy, darkest, lightest, score);
  }

  private static int strongest(float[] inks, float darkest, float lightest) {
    int best = 0;
    for (int i = 1; i < inks.length; i++) if (worst(inks[i], darkest, lightest) > worst(inks[best], darkest, lightest)) best = i;
    return best;
  }

  private float average(int col, int row, int width, int height) {
    double squares = (double) width * height;
    return (float) (0.2126 * linear(sum(colour[0], col, row, width, height) / squares) + 0.7152 * linear(sum(colour[1], col, row, width, height) / squares)
        + 0.0722 * linear(sum(colour[2], col, row, width, height) / squares));
  }

  /** 0 for a flat wall, 1 for leaves in the wind: small changes from pixel to pixel and large ones across the block. */
  float busy(int col, int row, int width, int height) {
    double squares = (double) width * height;
    double spread = 0;
    for (int channel = 0; channel < 3; channel++) {
      double mean = sum(colour[channel], col, row, width, height) / squares;
      spread += Math.max(0, sum(colourSquared[channel], col, row, width, height) / squares - mean * mean);
    }
    return (float) Math.min(1, 5 * sum(stir, col, row, width, height) / squares + 2.5 * Math.sqrt(spread / 3));
  }

  /** The contrast in the worst square under the words. 1 when the ground is lighter here and darker there than the ink. */
  static float worst(float ink, float darkest, float lightest) {
    if (ink >= lightest) return (ink + 0.05f) / (lightest + 0.05f);
    if (ink <= darkest) return (darkest + 0.05f) / (ink + 0.05f);
    return 1;
  }

  /**
   * How strong a flat sheet of black (under light ink) or white (under dark ink) has to be: 0 not at all, 255 solid. Tries it
   * on the pixels of the place itself, eight times at most.
   */
  int veil(Place place, Wish wish) {
    if (place.contrast >= wish.needed) return 0;
    float ink = wish.inks[place.ink];
    // Rounding to whole colour values also moves the spread of a square a little. One percent covers it.
    float aim = wish.needed * 1.01f;
    int weak = 0;
    int strong = 255;
    while (strong - weak > 1) {
      int middle = (weak + strong) / 2;
      if (underSheet(place, wish, ink, middle) >= aim) strong = middle;
      else weak = middle;
    }
    return strong;
  }

  private float underSheet(Place place, Wish wish, float ink, int strength) {
    boolean black = isLight(ink);
    float[] mixed = new float[256];
    for (int i = 0; i < 256; i++) {
      // Renderers round in different ways. This takes the way that is worse for the words.
      int value = black ? (i * (255 - strength) + 254) / 255 : (i * (255 - strength) + 255 * strength) / 255;
      mixed[i] = LINEAR[value];
    }
    float worst = 21;
    for (int row = place.row; row < Math.min(rows, place.row + wish.height); row++) {
      for (int col = place.col; col < Math.min(cols, place.col + wish.width); col++) {
        float greys = 0;
        float squared = 0;
        int count = 0;
        for (int y = row * side; y < Math.min(height, (row + 1) * side); y++) {
          for (int x = col * side; x < Math.min(width, (col + 1) * side); x++) {
            int pixel = onWhite(pixels[y * width + x]);
            float grey = GREY[(int) ((0.2126f * mixed[pixel >> 16 & 255] + 0.7152f * mixed[pixel >> 8 & 255] + 0.0722f * mixed[pixel & 255]) * 4095 + 0.5f)];
            greys += grey;
            squared += grey * grey;
            count++;
          }
        }
        float grey = greys / count;
        float spread = spread(grey, squared / count);
        worst = Math.min(worst, worst(ink, (float) linear(Math.max(0, grey - spread)), (float) linear(Math.min(1, grey + spread))));
      }
    }
    return worst;
  }

  static boolean isLight(float ink) {
    return ink > 0.18f;
  }

  /** The light of one colour, 0 for black to 1 for white. */
  static float of(int colour) {
    return 0.2126f * LINEAR[colour >> 16 & 255] + 0.7152f * LINEAR[colour >> 8 & 255] + 0.0722f * LINEAR[colour & 255];
  }

  private static double linear(double coded) {
    return coded <= 0.04045 ? coded / 12.92 : Math.pow((coded + 0.055) / 1.055, 2.4);
  }

  private static double coded(double linear) {
    return linear <= 0.0031308 ? linear * 12.92 : 1.055 * Math.pow(linear, 1 / 2.4) - 0.055;
  }

  private static int onWhite(int pixel) {
    int alpha = pixel >>> 24;
    if (alpha == 255) return pixel;
    int red = ((pixel >> 16 & 255) * alpha + 255 * (255 - alpha)) / 255;
    int green = ((pixel >> 8 & 255) * alpha + 255 * (255 - alpha)) / 255;
    int blue = ((pixel & 255) * alpha + 255 * (255 - alpha)) / 255;
    return 0xFF000000 | red << 16 | green << 8 | blue;
  }

  /** From one pixel to the next, 0 to 1. Counts colour too: orange lanterns on a blue sky can be just as light as the sky. */
  private static float change(int one, int other) {
    return (Math.abs((one >> 16 & 255) - (other >> 16 & 255)) + Math.abs((one >> 8 & 255) - (other >> 8 & 255)) + Math.abs((one & 255) - (other & 255))) / 765f;
  }

  private static float spread(float mean, float meanOfSquares) {
    return (float) Math.sqrt(Math.max(0, meanOfSquares - mean * mean));
  }

  private static double clamp(double share) {
    return Math.max(0, Math.min(1, share));
  }

  private static boolean isShut(List<int[]> shut, int col, int row, int width, int height) {
    for (int[] area : shut) {
      if (col < area[2] && col + width > area[0] && row < area[3] && row + height > area[1]) return true;
    }
    return false;
  }

  private double[] sums(float[] values, boolean squared) {
    double[] sums = new double[(cols + 1) * (rows + 1)];
    for (int row = 0; row < rows; row++) {
      double line = 0;
      for (int col = 0; col < cols; col++) {
        double value = values[row * cols + col];
        line += squared ? value * value : value;
        sums[(row + 1) * (cols + 1) + col + 1] = sums[row * (cols + 1) + col + 1] + line;
      }
    }
    return sums;
  }

  private double sum(double[] sums, int col, int row, int width, int height) {
    int wide = cols + 1;
    return sums[(row + height) * wide + col + width] - sums[row * wide + col + width]
        - sums[(row + height) * wide + col] + sums[row * wide + col];
  }

  /** The lightest or darkest square under a block, for every place of its top left corner at once. */
  private float[] extremes(float[] light, int width, int height, boolean lightest) {
    float[] along = new float[light.length];
    float[] result = new float[light.length];
    int[] queue = new int[Math.max(cols, rows)];
    for (int row = 0; row < rows; row++) slide(light, along, row * cols, 1, cols, width, lightest, queue);
    for (int col = 0; col < cols; col++) slide(along, result, col, cols, rows, height, lightest, queue);
    return result;
  }

  private static void slide(float[] from, float[] to, int start, int step, int length, int window, boolean lightest, int[] queue) {
    int head = 0;
    int tail = 0;
    for (int i = 0; i < length; i++) {
      float value = from[start + i * step];
      while (tail > head && (lightest ? from[start + queue[tail - 1] * step] <= value : from[start + queue[tail - 1] * step] >= value)) tail--;
      queue[tail++] = i;
      if (queue[head] <= i - window) head++;
      if (i >= window - 1) to[start + (i - window + 1) * step] = from[start + queue[head] * step];
    }
  }
}
