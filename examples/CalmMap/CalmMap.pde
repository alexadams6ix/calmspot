/**
 * Calm map
 *
 * How the library sees a picture. Hold the mouse button: the lighter a place, the easier words are to read there.
 * Move the mouse left and right to change the size of the words. Small words find room in many places, large ones in few.
 *
 * The picture was made with AI at imagera.ai.
 */
import ai.imagera.calmspot.*;

CalmSpot calm;
PImage picture;

void setup() {
  size(960, 540);
  calm = new CalmSpot(this);
  picture = loadImage("owl.jpg");
  noStroke();
}

void draw() {
  image(picture, 0, 0, width, height);
  textSize(map(constrain(mouseX, 0, width), 0, width, 24, 150));
  Spot spot = calm.find("Shh");

  if (mousePressed) {
    PImage calmness = calm.map(textWidth("Shh"), textAscent() + textDescent());
    fill(20, 0, 60, 210);
    rect(0, 0, width, height);
    tint(180, 255, 210);
    image(calmness, 0, 0);
    noTint();
  }

  // find() draws nothing, so the words are yours: here they stand where write() would have put them.
  fill(spot.ink);
  textAlign(LEFT, TOP);
  text("Shh", spot.x, spot.y);
}
