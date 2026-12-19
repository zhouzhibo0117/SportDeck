package tv.sportdeck;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.webkit.*;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.*;
import org.json.*;

/**
 * Short-lived, non-playing reader for the public schedule and channel menu. There is no native JS
 * bridge. Only the selected, anonymous HTTPS playlist can leave this reader, in memory.
 */
final class ListingPage extends WebViewClient {
  interface Result {
    void complete(JSONArray rows, List<String> labels, String address);
  }

  interface ScheduleResult {
    void complete(JSONArray rows, boolean denied);
  }

  private static final String ROWS =
      "(function(){return Array.from(document.querySelectorAll('#loc-data-list"
          + " ul.item')).slice(0,400).map(function(r){var value=function(css){var"
          + " n=r.querySelector(css);return n?n.textContent.trim().slice(0,64):''};var"
          + " a=Array.from(r.querySelectorAll('.lab_channel a[href]')).find(function(a){return"
          + " a.hostname==='"
          + LiveSources.MATCH_HOST
          + "'});"
          + "return [value('.lab_events'),value('.lab_time'),value('.lab_team_home .name'),"
          + "value('.lab_team_away .name'),value('.lab_vs'),a?a.href.slice(0,160):'']})})()";
  private static final String LINKS =
      "Array.from(document.querySelectorAll('.sub_channel a')).filter(function(a){return"
          + " a.getClientRects().length&&a.target==='myplayer'&&a.href===location.href})";
  private static final String MENU =
      "[document.title," + LINKS + ".map(function(a){return a.textContent.trim().slice(0,40)})]";
  private static final String ACTIVE =
      LINKS
          + ".filter(function(a){return a.classList.contains('play')}).map(function(a){return"
          + " a.textContent.trim()})";
  private static final Set<String> STATIC =
      new HashSet<>(
          Arrays.asList(
              "pss.bdstatic.com",
              "ss0.bdstatic.com",
              "im-imgs-bucket.oss-accelerate.aliyuncs.com",
              "im-imgs-bucket.oss-accelerate-overseas.aliyuncs.com",
              "cloud.yumixiu768.com",
              "unpkg.byted-static.com"));
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final LiveSources.Game game;
  private final Result callback;
  private final String requested, page;
  private final ScheduleResult scheduleResult;
  private boolean denied;
  private volatile String chosen;
  private volatile boolean closed;
  private boolean checking, loaded;
  private WebView view;
  private List<String> labels = Collections.emptyList();

  ListingPage(LiveSources.Game game, String requested, Result callback) {
    this(game, requested, callback, game.page, null);
  }

  static ListingPage schedule(String address, ScheduleResult result) {
    if (!JrsDirectory.allowed(address)) throw new IllegalArgumentException("Invalid schedule");
    return new ListingPage(null, null, null, address, result);
  }

  private ListingPage(
      LiveSources.Game game,
      String requested,
      Result callback,
      String page,
      ScheduleResult scheduleResult) {
    this.page = page;
    this.scheduleResult = scheduleResult;
    this.game = game;
    this.requested = requested;
    this.callback = callback;
  }

  @SuppressLint("SetJavaScriptEnabled")
  void start(Activity activity) {
    try {
      view = new WebView(activity);
      WebSettings settings = view.getSettings();
      settings.setAllowContentAccess(false);
      settings.setAllowFileAccess(false);
      settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
      settings.setMediaPlaybackRequiresUserGesture(true);
      settings.setBlockNetworkImage(true);
      // Let the system reuse cacheable scripts. Always revalidate the listing itself.
      settings.setCacheMode(WebSettings.LOAD_DEFAULT);
      settings.setGeolocationEnabled(false);
      settings.setSupportMultipleWindows(true);
      settings.setJavaScriptCanOpenWindowsAutomatically(false);
      settings.setJavaScriptEnabled(true);
      // Identify the TV on the schedule instead of being redirected to the phone-only mirrors.
      if (game == null) settings.setUserAgentString(JrsDirectory.USER_AGENT);
      CookieManager.getInstance().setAcceptCookie(false);
      CookieManager.getInstance().setAcceptThirdPartyCookies(view, false);
      view.setWebChromeClient(
          new WebChromeClient() {
            @Override
            public boolean onJsAlert(WebView v, String url, String msg, JsResult r) {
              r.cancel();
              return true;
            }

            @Override
            public boolean onJsConfirm(WebView v, String url, String msg, JsResult r) {
              r.cancel();
              return true;
            }

            @Override
            public boolean onJsPrompt(
                WebView v, String url, String msg, String def, JsPromptResult r) {
              r.cancel();
              return true;
            }
          });
      view.setDownloadListener((u, agent, disposition, type, size) -> {});
      view.setWebViewClient(this);
      view.layout(0, 0, 1280, 720);
      ui.postDelayed(timeout, game == null ? 8000 : 15000);
      view.loadUrl(page, Collections.singletonMap("Cache-Control", "no-cache"));
    } catch (RuntimeException unavailable) {
      ui.post(this::fail);
    }
  }

  @Override
  public boolean shouldOverrideUrlLoading(WebView v, String url) {
    // API 23 does not identify the frame. Never follow a different destination.
    return !page.equals(url);
  }

  @Override
  public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
    if (!r.isForMainFrame() || page.equals(r.getUrl().toString())) return false;
    ui.post(this::fail);
    return true;
  }

  @Override
  public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
    String address = r.getUrl().toString();
    if (!closed && "GET".equals(r.getMethod()) && safe(r, address)) return null;
    return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
  }

  private boolean safe(WebResourceRequest request, String address) {
    try {
      URI uri = new URI(address);
      String host = uri.getHost(), path = uri.getRawPath();
      if (host == null
          || !"https".equals(uri.getScheme())
          || uri.getPort() != -1
          || uri.getRawUserInfo() != null
          || uri.getRawFragment() != null
          || address.indexOf('\\') >= 0) return false;
      if (request.isForMainFrame()) return page.equals(address);
      for (String key : request.getRequestHeaders().keySet())
        if ("Cookie".equalsIgnoreCase(key) || "Authorization".equalsIgnoreCase(key)) return false;
      if (path.endsWith(".m3u8")) {
        if (chosen != null) {
          if (LiveSources.playlist(address)) ui.post(() -> verify(address));
          else ui.post(this::fail);
        }
        return false;
      }
      if (path.matches("(?i).*\\.(ts|mpd|flv|mp4|m4s|m4a|aac|mp3|key|webm)$")) return false;
      if (STATIC.contains(host)) return true;
      return chosen != null
          && (host.equals(LiveSources.MATCH_HOST) || host.equals("demo.songzenet.com"));
    } catch (Exception invalid) {
      return false;
    }
  }

  @Override
  public void onPageFinished(WebView v, String url) {
    if (closed || loaded || !page.equals(url)) return;
    loaded = true;
    read();
  }

  private void read() {
    if (closed) return;
    view.evaluateJavascript(
        game == null ? ROWS : MENU,
        raw -> {
          if (closed) return;
          try {
            if (!page.equals(view.getUrl()) || raw == null || raw.length() > 196608) {
              fail();
              return;
            }
            JSONArray data = new JSONArray(raw);
            if (game == null) {
              if (!LiveSources.hasListings(data)) {
                ui.postDelayed(this::read, 120);
                return;
              }
              finish(data, null);
              return;
            }
            if (!game.matches(data.getString(0))) {
              fail();
              return;
            }
            JSONArray items = data.getJSONArray(1);
            if (items.length() == 0) {
              ui.postDelayed(this::read, 120);
              return;
            }
            labels = LiveSources.labels(items);
            if (labels.isEmpty()) {
              fail();
              return;
            }
            click();
          } catch (JSONException invalid) {
            fail();
          }
        });
  }

  private final Runnable timeout = this::fail;

  private void click() {
    if (requested != null && !labels.contains(requested)) {
      fail();
      return;
    }
    chosen = requested == null ? labels.get(0) : requested;
    String script =
        "(function(){var a="
            + LINKS
            + ".filter(function(a){return a.textContent.replace(/[\\s　]+/g,'')==="
            + JSONObject.quote(chosen)
            + "});if(a.length!==1)return false;a[0].click();return"
            + " a[0].classList.contains('play')})()";
    view.evaluateJavascript(
        script,
        result -> {
          if (!closed && !"true".equals(result)) fail();
        });
  }

  private void verify(String address) {
    if (closed || checking) return;
    checking = true;
    view.evaluateJavascript(
        ACTIVE,
        raw -> {
          if (closed) return;
          try {
            JSONArray active = new JSONArray(raw);
            if (active.length() == 1
                && chosen.equals(LiveSources.normalize(active.getString(0)))
                && page.equals(view.getUrl())) {
              finish(null, address);
              return;
            }
          } catch (JSONException ignored) {
          }
          fail();
        });
  }

  @Override
  public void onReceivedError(WebView v, WebResourceRequest request, WebResourceError error) {
    if (request.isForMainFrame()) fail();
  }

  @Override
  public void onReceivedHttpError(
      WebView v, WebResourceRequest request, WebResourceResponse response) {
    int code = response.getStatusCode();
    if (code == 401 || code == 403 || code == 429 || code == 451) denied = true;
    if (request.isForMainFrame() || denied) {
      labels = Collections.emptyList();
      fail();
    }
  }

  @Override
  public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
    fail();
    return true;
  }

  private void fail() {
    finish(null, null);
  }

  private void finish(JSONArray rows, String address) {
    if (closed) return;
    close();
    if (scheduleResult != null) scheduleResult.complete(rows, denied);
    else callback.complete(rows, labels, address);
  }

  void close() {
    closed = true;
    ui.removeCallbacksAndMessages(null);
    if (view != null) {
      WebView old = view;
      view = null;
      old.setWebViewClient(new WebViewClient());
      old.setWebChromeClient(null);
      old.destroy();
    }
  }
}
