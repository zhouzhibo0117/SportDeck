package tv.sportdeck;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.SpannableString;
import android.text.Spanned;
import android.view.*;

final class SearchDialog {
  static void open(Activity owner, Deck deck, View stage, Runnable focus, Runnable search) {
    deck.studio.wantsKeyboard = false;
    android.content.Context theme =
        deck.dark()
            ? owner
            : new ContextThemeWrapper(owner, android.R.style.Theme_Material_Light_NoActionBar);
    AlertDialog.Builder builder = new AlertDialog.Builder(theme);
    android.widget.EditText field = new android.widget.EditText(builder.getContext());
    BoardFonts fonts = BoardFonts.get(owner.getAssets());
    fonts.apply(field, TypeStyle.BODY);
    field.setSingleLine(true);
    if (deck.studio.screen != null && deck.studio.screen.view == Studio.View.SEARCH) {
      field.setText(deck.studio.screen.text);
      field.setSelection(field.length());
    }
    field.setHint(
        deck.tr("球队、球员、NBA 2016 或日期 YYYYMMDD", "Team, player, NBA 2016, YYYYMM or YYYYMMDD"));
    field.setFilters(
        new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(64)});
    field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
    SpannableString title = new SpannableString(deck.tr("搜索", "Search"));
    title.setSpan(fonts.span(TypeStyle.TITLE), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    // Leave the action row above the TV keyboard on short displays.
    if (owner.getResources().getConfiguration().screenHeightDp >= 480) builder.setTitle(title);
    AlertDialog dialog =
        builder
            .setView(field)
            .setPositiveButton(
                deck.tr("搜索", "Search"),
                (a, b) -> {
                  if (owner.isFinishing()) return;
                  deck.search(field.getText().toString());
                  search.run();
                })
            .setNegativeButton(deck.tr("取消", "Cancel"), null)
            .create();
    field.setOnEditorActionListener(
        (v, action, event) -> {
          if (action != android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
              && action != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
          dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
          return true;
        });
    dialog.setOnDismissListener(
        i -> {
          stage.requestFocus();
          focus.run();
        });
    dialog.getWindow().setTitle(title);
    dialog
        .getWindow()
        .setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    dialog.show();
    fonts.apply(dialog.getButton(DialogInterface.BUTTON_POSITIVE), TypeStyle.LABEL);
    fonts.apply(dialog.getButton(DialogInterface.BUTTON_NEGATIVE), TypeStyle.LABEL);
    field.requestFocus();
  }
}
