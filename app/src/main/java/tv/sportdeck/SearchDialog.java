package tv.sportdeck;

import android.app.Activity;
import android.view.*;

final class SearchDialog {
  static void open(Activity owner, Deck deck, View stage, Runnable focus, Runnable search) {
    deck.studio.wantsKeyboard = false;
    android.widget.EditText field = new android.widget.EditText(owner);
    field.setSingleLine(true);
    if (deck.studio.screen.view == Studio.View.SEARCH) {
      field.setText(deck.studio.screen.text);
      field.setSelection(field.length());
    }
    field.setHint(deck.tr("英文姓名、球队或日期 20261218", "Player name, team or date (20261218)"));
    field.setFilters(
        new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(64)});
    field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
    android.app.AlertDialog dialog =
        new android.app.AlertDialog.Builder(owner)
            .setTitle(deck.tr("搜索", "Search"))
            .setView(field)
            .setPositiveButton(
                deck.tr("搜索", "Search"),
                (a, b) -> {
                  if (owner.isFinishing() || deck.studio.screen == null) return;
                  deck.search(field.getText().toString());
                  search.run();
                })
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    field.setOnEditorActionListener(
        (v, action, event) -> {
          if (action != android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
              && action != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
          dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
          return true;
        });
    dialog.setOnDismissListener(
        i -> {
          stage.requestFocus();
          focus.run();
        });
    dialog.show();
    field.requestFocus();
    dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  }
}
