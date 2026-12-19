package tv.sportdeck;

/** Absolute SVG commands in a 24-unit square. Parsed once per platform path, never per frame. */
final class VectorPath {
  interface Sink {
    void move(float x, float y);

    void line(float x, float y);

    void quad(float x1, float y1, float x, float y);

    void cubic(float x1, float y1, float x2, float y2, float x, float y);

    void close();
  }

  private final String data;

  VectorPath(String data) {
    this.data = data;
  }

  void plot(Sink target) {
    Reader r = new Reader(data);
    char command = 0;
    while (r.more()) {
      if (Character.isLetter(data.charAt(r.i))) command = data.charAt(r.i++);
      switch (command) {
        case 'M':
          target.move(r.next(), r.next());
          command = 'L';
          break;
        case 'L':
          target.line(r.next(), r.next());
          break;
        case 'Q':
          target.quad(r.next(), r.next(), r.next(), r.next());
          break;
        case 'C':
          target.cubic(r.next(), r.next(), r.next(), r.next(), r.next(), r.next());
          break;
        case 'Z':
          target.close();
          command = 0;
          break;
        default:
          throw new IllegalArgumentException(data + " at " + r.i);
      }
    }
  }

  private static final class Reader {
    private final String path;
    int i;

    Reader(String path) {
      this.path = path;
    }

    boolean more() {
      while (i < path.length() && (path.charAt(i) == ' ' || path.charAt(i) == ',')) i++;
      return i < path.length();
    }

    float next() {
      if (!more()) throw new IllegalArgumentException(path);
      int start = i;
      if (path.charAt(i) == '-') i++;
      while (i < path.length() && (path.charAt(i) == '.' || Character.isDigit(path.charAt(i)))) i++;
      if (start == i) throw new IllegalArgumentException(path + " at " + i);
      return Float.parseFloat(path.substring(start, i));
    }
  }
}
