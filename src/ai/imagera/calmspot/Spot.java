package ai.imagera.calmspot;

/**
 * A place for words, and how well they can be read there. Positions and sizes are in the units of your sketch.
 */
public final class Spot {
  /** Left edge of the block. */
  public final float x;
  /** Top edge of the block. With <code>textAlign(LEFT, TOP)</code> the words start right here. */
  public final float y;
  /** Width of the block. */
  public final float width;
  /** Height of the block. */
  public final float height;
  /** The colour that reads best here, out of the ones you allowed. Give it to <code>fill()</code>. */
  public final int ink;
  /** Contrast between that colour and the worst square under and right around the words: 1 (invisible) to 21 (black on white). */
  public final float contrast;
  /** How much goes on under the words: 0 for a flat wall, 1 for leaves in the wind. */
  public final float busy;
  /**
   * How strong a flat sheet behind the words has to be so that they can be read: 0 (none needed) to 255 (solid).
   * Use it with {@link #ground}: <code>fill(spot.ground, spot.veil)</code>.
   */
  public final int veil;
  /** The colour of that sheet: black under light words, white under dark ones. */
  public final int ground;

  Spot(float x, float y, float width, float height, int ink, float contrast, float busy, int veil, int ground) {
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
    this.ink = ink;
    this.contrast = contrast;
    this.busy = busy;
    this.veil = veil;
    this.ground = ground;
  }

  /**
   * Can words be read here without a sheet behind them? Counts 4.5 to 1, what WCAG asks for normal text.
   *
   * @return true from a contrast of 4.5
   */
  public boolean readable() {
    return contrast >= 4.5f;
  }

  @Override
  public String toString() {
    return String.format(java.util.Locale.ROOT, "Spot at %.0f, %.0f (%.0f x %.0f), contrast %.1f, busy %.2f", x, y, width, height, contrast, busy);
  }
}
