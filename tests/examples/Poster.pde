// Added to a copy of the example by the tests: shows every picture once, saves it, leaves.
public void handleDraw() {
  super.handleDraw();
  if (frameCount == 0) return;
  save(System.getenv("CALMSPOT_SHOTS") + "/poster-" + now + ".png");
  if (frameCount == pictures.length) {
    println("DONE");
    exit();
  } else mousePressed();
}
