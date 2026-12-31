package tv.sportdeck;

/** Original ribbon and nine drawn letters. The surface caches these outlines across frames. */
final class Brand {
  private static final VectorPath RIBBON =
      new VectorPath(
          "M13 4 L56 4 45 15 19 15 13 21 1 21 Z M16 18 L56 18 Q70 19 63 31 L49 46 5 46 16 35 43 35"
              + " 48 30 15 30 Q4 30 10 23 Z");
  private static final VectorPath SLASH = new VectorPath("M54 15 L65 4 60 4 49 15 Z");
  private static final String S =
      "M31.8 0 L25.9 7 14.4 7 Q11.5 7 11.1 9.5 Q10.8 12 13.6 12 L19.4 12 Q29 12 27.5 21.5 Q25.9 32"
          + " 15.4 32 L0 32 5.9 25 16.4 25 Q19.3 25 19.8 22 Q20.2 19 17.4 19 L11.6 19 Q2 19 3.4 10"
          + " Q4.9 0 15.5 0 Z";
  private static final String P =
      "M32.5 8 L39.2 8 38.9 10 Q42.2 7.5 46 7.5 Q56.6 7.5 54.6 20 Q52.7 32.5 42.2 32.5 Q38.3 32.5"
          + " 36.3 30 L34.8 40 27.6 40 Z M37.8 20 Q36.9 26 41.7 26 Q46.5 26 47.4 20 Q48.4 14 43.6"
          + " 14 Q38.8 14 37.8 20 Z";
  private static final String O =
      "M71 7.5 Q83.4 7.5 81.5 20 Q79.6 32.5 67.1 32.5 Q54.6 32.5 56.6 20 Q58.5 7.5 71 7.5 Z M63.8"
          + " 20 Q62.8 26.5 68 26.5 Q73.3 26.5 74.3 20 Q75.3 13.5 70 13.5 Q64.8 13.5 63.8 20 Z";
  private static final String R =
      "M86.2 8 L93 8 92.4 12 Q95 7.5 101.7 7.5 L100.5 15 98.6 15 Q92.4 15 91.3 22 L89.8 32 82.6 32"
          + " Z";
  private static final String T =
      "M104.3 3 L112 0 110.7 8 117.9 8 117 14 109.8 14 108.4 23 Q108 26 111.3 26 L115.2 26 114.2 32"
          + " 108 32 Q99.8 32 101.1 24 Z";
  private static final String D =
      "M123 0 L134.5 0 Q151.8 0 149.3 16 Q146.9 32 129.6 32 L118.1 32 Z M129.6 7 L126.8 25 130.7 25"
          + " Q140.3 25 141.7 16 Q143 7 133.4 7 Z";
  private static final String E =
      "M173.9 22 L157.5 22 Q157.2 27 162.5 27 Q165.9 27 167.2 25 L173.4 25 Q170.3 32.5 161.2 32.5"
          + " Q148.7 32.5 150.6 20 Q152.6 7.5 164.6 7.5 Q176.6 7.5 174.6 20 Z M158.2 17.5 L167.8"
          + " 17.5 Q168 13 163.7 13 Q159.4 13 158.2 17.5 Z";
  private static final String C =
      "M200.5 17.5 L193.3 17.5 Q192.9 13.5 189.6 13.5 Q184.8 13.5 183.8 20 Q182.8 26.5 187.6 26.5"
          + " Q190.9 26.5 192.5 22.5 L199.7 22.5 Q196.7 32.5 186.6 32.5 Q174.6 32.5 176.6 20 Q178.5"
          + " 7.5 190.5 7.5 Q200.6 7.5 200.5 17.5 Z";
  private static final String K =
      "M206.5 0 L213.7 0 211.1 17 220.2 8 228.8 8 218.1 18.5 225.6 32 217 32 212.5 23.5 209.7 26"
          + " 208.8 32 201.6 32 Z";
  private static final VectorPath LETTERS =
      new VectorPath(
          S + " " + P + " " + O + " " + R + " " + T + " " + D + " " + E + " " + C + " " + K);

  private static final class Wide {
    static final VectorPath[] GLYPHS = {
      new VectorPath(S),
      new VectorPath(P),
      new VectorPath(O),
      new VectorPath(R),
      new VectorPath(T),
      new VectorPath(D),
      new VectorPath(E),
      new VectorPath(C),
      new VectorPath(K)
    };
  }

  static final int ACCENT = 0xffff375e;

  private Brand() {}

  // Keep the diagonal from the S in a narrow strip. No video or text is covered.
  static void cut(Surface s, float x, float y, float width, float h, int tint) {
    float lean = h * .58f;
    s.polygon(new float[] {x + lean, y, x + width + lean, y, x + width, y + h, x, y + h}, tint);
  }

  static void tab(Painter p, String rail, int center, int y) {
    MotionTimeline.Step step = p.d.motion.change(rail, center, 180);
    float x =
        step.prior == null ? center : MotionTimeline.mix((int) step.prior, center, step.ease());
    cut(p.s, x - 29, y, 42, 5, p.blue);
    cut(p.s, x + 17, y, 9, 5, ACCENT);
  }

  static void wordmark(Surface s, int ink, float x, float y, float scale) {
    s.vector(RIBBON, x + 12 * scale, y + 12 * scale, 24 * scale, 0, ink, 0);
    s.vector(SLASH, x + 12 * scale, y + 12 * scale, 24 * scale, 0, ACCENT, 0);
    s.vector(LETTERS, x + 87 * scale, y + 20 * scale, 24 * scale, 0, ink, 0);
  }

  static void draw(Surface s, int ink, boolean full) {
    s.vector(RIBBON, 100, 76, 24, 0, ink, 0);
    s.vector(SLASH, 100, 76, 24, 0, ACCENT, 0);
    if (!full) return;
    letters(s, ink);
  }

  static void letters(Surface s, int ink) {
    if (!s.compactDisplay()) s.vector(LETTERS, 175, 84, 24, 0, ink, 0);
    else
      for (int i = 0; i < Wide.GLYPHS.length; i++)
        s.vector(Wide.GLYPHS[i], 175 + i * 1.7f, 84, 24, 0, ink, 0);
  }
}
