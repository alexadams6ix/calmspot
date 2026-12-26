/**
 * Make way
 *
 * The words want to stand in the middle. A swarm of paper lanterns drifts through the picture, and they step aside. The day
 * goes by behind them, so they change from white to black and back when they have to.
 *
 * Move the mouse: the swarm follows it. Try to catch the words.
 */
import ai.imagera.calmspot.*;

CalmSpot calm;
Lantern[] swarm = new Lantern[90];

void setup() {
  size(960, 540);
  calm = new CalmSpot(this).near(width / 2, height / 2);
  for (int i = 0; i < swarm.length; i++) swarm[i] = new Lantern(i);
  textSize(64);
}

void draw() {
  // One day takes 40 seconds.
  float day = 0.5 - 0.5 * cos(TWO_PI * frameCount / 2400.0);
  sky(lerpColor(color(12, 14, 40), color(150, 200, 235), day), lerpColor(color(52, 24, 74), color(255, 226, 190), day));

  float aimX = mouseX + mouseY > 0 ? mouseX : width * (0.5 + 0.4 * sin(frameCount / 170.0));
  float aimY = mouseX + mouseY > 0 ? mouseY : height * (0.5 + 0.35 * sin(frameCount / 110.0));
  for (Lantern lantern : swarm) lantern.drift(aimX, aimY);

  calm.follow("make way");
}

void sky(color top, color bottom) {
  noStroke();
  for (int y = 0; y < height; y += 4) {
    fill(lerpColor(top, bottom, y / float(height)));
    rect(0, y, width, 4);
  }
}

class Lantern {
  float x, y, seed, size;
  color glow;

  Lantern(int number) {
    randomSeed(number);
    x = random(width);
    y = random(height);
    seed = random(1000);
    size = random(14, 46);
    glow = lerpColor(color(255, 122, 60), color(255, 214, 120), random(1));
  }

  void drift(float aimX, float aimY) {
    float turn = TWO_PI * 2 * noise(seed, frameCount / 90.0);
    x += cos(turn) * 2.4 + (aimX - x) * 0.012;
    y += sin(turn) * 2.4 + (aimY - y) * 0.012;
    fill(glow, 60);
    ellipse(x, y, size * 1.8, size * 1.8);
    fill(glow);
    ellipse(x, y, size, size * 1.2);
  }
}
