package tv.sportdeck;

import android.content.res.AssetManager;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;
import android.widget.TextView;

/** Android supplies the fallback glyphs, including the device's Chinese typeface. */
final class BoardFonts {
  static final String TABULAR = "'tnum' 1";
  private static BoardFonts shared;
  private final Typeface[] faces = new Typeface[TypeStyle.values().length];

  static synchronized BoardFonts get(AssetManager assets) {
    if (shared == null) shared = new BoardFonts(assets);
    return shared;
  }

  private BoardFonts(AssetManager assets) {
    for (TypeStyle role : TypeStyle.values()) {
      faces[role.ordinal()] = Typeface.createFromAsset(assets, role.asset);
    }
  }

  Typeface face(TypeStyle role) {
    return faces[role.ordinal()];
  }

  void apply(TextView view, TypeStyle role) {
    view.setTypeface(face(role));
    view.setFontFeatureSettings(TABULAR);
  }

  MetricAffectingSpan span(TypeStyle role) {
    return new MetricAffectingSpan() {
      @Override
      public void updateMeasureState(TextPaint paint) {
        paint.setTypeface(face(role));
      }

      @Override
      public void updateDrawState(TextPaint paint) {
        updateMeasureState(paint);
      }
    };
  }
}
