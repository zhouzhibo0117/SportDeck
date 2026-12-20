package tv.sportdeck;

/** GitHub project lookup. QR 5-M, leftmost module in bit zero. */
final class AboutLink {
  static final String PROJECT =
      "https://github.com/search?q=SportDeck+topic%3Aandroid-tv&type=repositories";
  static final AboutLink CODE =
      new AboutLink(
          new long[] {
            0x1fd481dc7fL,
            0x104a300c41L,
            0x175da55b5dL,
            0x174f03d75dL,
            0x1752d7f55dL,
            0x104823b141L,
            0x1fd555557fL,
            0x0015f6c700L,
            0x07d641727dL,
            0x0a96d4a312L,
            0x1dee498779L,
            0x11b4f8c23cL,
            0x1b6fdadccbL,
            0x0880fd6816L,
            0x138964eb62L,
            0x19e1a8801dL,
            0x1d6f44fdc1L,
            0x0a82a1a116L,
            0x190d36775eL,
            0x1075691aa0L,
            0x076a137773L,
            0x0230df199fL,
            0x13fc53e67eL,
            0x09dd7f2d27L,
            0x15da595aedL,
            0x0296de8d2fL,
            0x186e77d3f1L,
            0x00dc70e1a1L,
            0x07ff66ff51L,
            0x0316fd3300L,
            0x1d5404947fL,
            0x1b1421a941L,
            0x05ff44d55dL,
            0x156cbbbb5dL,
            0x1e1b16795dL,
            0x1135e11441L,
            0x1f675b577fL
          });
  private final VectorPath path;
  private final int side;

  private AboutLink(long[] rows) {
    side = rows.length;
    StringBuilder commands = new StringBuilder();
    for (int y = 0; y < side; y++) {
      for (int x = 0; x < side; ) {
        if ((rows[y] & (1L << x)) == 0) {
          x++;
          continue;
        }
        int start = x++;
        while (x < side && (rows[y] & (1L << x)) != 0) x++;
        commands
            .append("M")
            .append(start)
            .append(' ')
            .append(y)
            .append(" L")
            .append(x)
            .append(' ')
            .append(y)
            .append(' ')
            .append(x)
            .append(' ')
            .append(y + 1)
            .append(' ')
            .append(start)
            .append(' ')
            .append(y + 1)
            .append('Z');
      }
    }
    path = new VectorPath(commands.toString());
  }

  void draw(Surface s, int x, int y) {
    int module = 8;
    int size = (side + 8) * module;
    s.box(x, y, size, size, 0, 0xffffffff);
    s.vector(path, x + 16 * module, y + 16 * module, 24 * module, 0, 0xff000000, 0);
  }
}
