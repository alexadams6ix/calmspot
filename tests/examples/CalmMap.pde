// Added to a copy of the example by the tests: small words, large words, then the map.
public void handleDraw() {
  mouseX = frameCount < 40 ? 100 : 760;
  mousePressed = frameCount >= 80;
  super.handleDraw();
  if (frameCount == 39 || frameCount == 79 || frameCount == 100) save(System.getenv("CALMSPOT_SHOTS") + "/map-" + frameCount + ".png");
  if (frameCount == 100) {
    println("DONE");
    exit();
  }
}
