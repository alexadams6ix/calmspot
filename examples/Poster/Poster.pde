/**
 * Poster
 *
 * Four pictures, one headline each. Nobody told the words where to stand or what colour to have.
 * Click for the next picture. Press + or - to change the size of the headline.
 *
 * The pictures were made with AI at imagera.ai.
 */
import ai.imagera.calmspot.*;

CalmSpot calm;
PImage[] pictures = new PImage[4];
String[] headlines = {"The last ferry", "Stone and moss", "Half a planet", "Night watch"};
String[] lines = {"Leaves at eleven, rain or not", "He has not blinked since spring", "The other half is asleep", "Someone has to stay up"};
int now = 0;
float size = 84;

void setup() {
  size(960, 540);
  calm = new CalmSpot(this);
  for (int i = 0; i < pictures.length; i++) pictures[i] = loadImage((i + 1) + ".jpg");
  noLoop();
}

void draw() {
  image(pictures[now], 0, 0, width, height);
  calm.anywhere();

  textSize(size);
  Spot headline = calm.write(headlines[now]);

  // The second line may stand anywhere but on the headline, and likes to be close below it.
  textSize(22);
  calm.keepOff(headline);
  calm.near(headline.x + textWidth(lines[now]) / 2, headline.y + headline.height + 16);
  calm.write(lines[now]);

  println(headlines[now] + ": " + headline);
}

void mousePressed() {
  now = (now + 1) % pictures.length;
  redraw();
}

void keyPressed() {
  if (key == '+') size = min(size + 6, 160);
  if (key == '-') size = max(size - 6, 24);
  redraw();
}
