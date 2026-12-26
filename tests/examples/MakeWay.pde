// Added to a copy of the example by the tests: two thirds of a day, a picture every sixth frame, then leaves.
public void handleDraw() {
  super.handleDraw();
  if (frameCount > 0 && frameCount <= 1500 && frameCount % 6 == 0) save(System.getenv("CALMSPOT_SHOTS") + "/way-" + nf(frameCount, 4) + ".png");
  if (frameCount == 1500) {
    println("DONE");
    exit();
  }
}
