package eg.pixelnile.fazlaka;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {

    private static final int REQ_MIC = 101;
    private static final String GREEN = "#0F6B52";
    private static final String DARK = "#0B1220";
    private static final String FIELD = "#134D3E";
    private static final String TINY_PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR4nGNgAAIAAAUAAXpeqz8AAAAASUVORK5CYII=";

    private WebView web;
    private EditText urlBar;
    private TextView status;
    private Button saverBtn;
    private SharedPreferences prefs;

    private boolean dataSaver = true;
    private boolean imagesAllowedForPage = false;
    private final AtomicInteger blocked = new AtomicInteger(0);

    private String pageText = "";
    private String pageTitle = "";

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private SpeechRecognizer sr;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("fazlaka", MODE_PRIVATE);
        dataSaver = prefs.getBoolean("data_saver", true);
        setContentView(buildUi());
        setupWeb();
        setupTts();
        loadHome();
        updateSaverBtn();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor(DARK));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(8), dp(8), dp(6));
        header.setBackgroundColor(Color.parseColor(GREEN));

        TextView logo = new TextView(this);
        logo.setText("فذلكة");
        logo.setTextColor(Color.WHITE);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        logo.setTextSize(17);
        header.addView(logo, wrap());

        urlBar = new EditText(this);
        urlBar.setSingleLine(true);
        urlBar.setHint("عنوان موقع أو كلمة بحث");
        urlBar.setHintTextColor(Color.parseColor("#8FB8AB"));
        urlBar.setTextColor(Color.WHITE);
        urlBar.setTextSize(14);
        urlBar.setBackgroundColor(Color.parseColor(FIELD));
        urlBar.setPadding(dp(10), dp(6), dp(10), dp(6));
        urlBar.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBar.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent e) {
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    goTo(urlBar.getText().toString());
                    return true;
                }
                return false;
            }
        });
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ulp.setMargins(dp(6), 0, dp(6), 0);
        header.addView(urlBar, ulp);

        Button mic = chip("🎙");
        mic.setTextSize(16);
        mic.setContentDescription("أمر صوتى");
        mic.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startListening(); }
        });
        mic.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { askTypedCommand(); return true; }
        });
        header.addView(mic, wrap());
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(8), dp(4), dp(8), dp(4));
        bar.setBackgroundColor(Color.parseColor("#111C2B"));

        saverBtn = chip("توفير النت");
        saverBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleSaver(); }
        });
        bar.addView(saverBtn, wrap());

        Button imgs = chip("صور");
        imgs.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { loadImages(); }
        });
        bar.addView(imgs, wrap());

        Button sum = chip("ملخص");
        sum.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { summarize(); }
        });
        bar.addView(sum, wrap());

        Button save = chip("احفظ");
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { savePage(); }
        });
        bar.addView(save, wrap());

        Button saved = chip("المحفوظة");
        saved.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showSaved(); }
        });
        bar.addView(saved, wrap());

        Button home = chip("الرئيسية");
        home.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { loadHome(); }
        });
        bar.addView(home, wrap());

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(bar);
        root.addView(hs, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        status = new TextView(this);
        status.setTextColor(Color.parseColor("#9FB3AE"));
        status.setTextSize(11);
        status.setPadding(dp(10), dp(3), dp(10), dp(3));
        status.setBackgroundColor(Color.parseColor("#0E1726"));
        root.addView(status, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        root.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        web = new WebView(this);
        holder.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return root;
    }

    private Button chip(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor(FIELD));
        b.setPadding(dp(10), 0, dp(10), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        lp.setMargins(0, 0, dp(6), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private void setupWeb() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadsImagesAutomatically(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        try {
            s.setUserAgentString(s.getUserAgentString() + " FazlakaBrowser/0.1");
        } catch (Exception ignored) {
        }

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                if (!dataSaver || imagesAllowedForPage) return null;
                String url = req.getUrl() == null ? "" : req.getUrl().toString();
                if (url.startsWith("data:") || url.startsWith("blob:")) return null;
                String accept = "";
                try {
                    Map<String, String> h = req.getRequestHeaders();
                    if (h != null && h.get("Accept") != null) accept = h.get("Accept");
                } catch (Exception ignored) {
                }
                if (accept.contains("image/") || looksLikeImage(url)) {
                    blocked.incrementAndGet();
                    return new WebResourceResponse("image/png", "utf-8",
                            new ByteArrayInputStream(Base64.decode(TINY_PNG, Base64.DEFAULT)));
                }
                return null;
            }

            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap fav) {
                imagesAllowedForPage = false;
                blocked.set(0);
                if (url != null && url.startsWith("http") && !url.startsWith("https://fazlaka.home")) urlBar.setText(url);
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                updateStatus();
            }
        });
        web.setWebChromeClient(new android.webkit.WebChromeClient());
    }

    private boolean looksLikeImage(String url) {
        String u = url.toLowerCase(Locale.US);
        int q = u.indexOf('?');
        if (q > 0) u = u.substring(0, q);
        return u.endsWith(".jpg") || u.endsWith(".jpeg") || u.endsWith(".png") || u.endsWith(".gif")
                || u.endsWith(".webp") || u.endsWith(".avif") || u.endsWith(".bmp") || u.endsWith(".svg")
                || u.endsWith(".ico");
    }

    private void updateStatus() {
        int n = blocked.get();
        if (dataSaver && n > 0) {
            status.setText("توفير النت: منعنا " + n + " صورة. اضغط \"صور\" لو عايز تشوفها.");
        } else if (dataSaver) {
            status.setText("توفير النت شغال: النص بيوصل الأول والصور موقوفة.");
        } else {
            status.setText("توفير النت مقفول: الصفحة بتحمّل بالصور.");
        }
    }

    private void toggleSaver() {
        dataSaver = !dataSaver;
        prefs.edit().putBoolean("data_saver", dataSaver).apply();
        updateSaverBtn();
        web.reload();
        toast(dataSaver ? "وفّرنا الصور. النص بس." : "الصور هتتحمّل عادى.");
    }

    private void updateSaverBtn() {
        saverBtn.setText(dataSaver ? "توفير النت: شغال" : "توفير النت: مقفول");
        saverBtn.setBackgroundColor(Color.parseColor(dataSaver ? "#1F7A5C" : "#33404F"));
        updateStatus();
    }

    private void loadImages() {
        imagesAllowedForPage = true;
        web.reload();
        toast("بنحمّل صور الصفحة...");
    }

    private void goTo(String input) {
        if (input == null) return;
        String q = input.trim();
        if (q.length() == 0) return;
        String url;
        if (q.contains("://")) {
            url = q;
        } else if (q.contains(".") && !q.contains(" ")) {
            url = "https://" + q;
        } else {
            url = "https://www.google.com/search?q=" + android.net.Uri.encode(q);
        }
        imagesAllowedForPage = false;
        web.loadUrl(url);
    }

    private void loadHome() {
        urlBar.setText("");
        web.loadDataWithBaseURL("https://fazlaka.home/", homeHtml(), "text/html", "utf-8", null);
    }

    private String homeHtml() {
        return "<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>body{margin:0;background:#0B1220;color:#E8F0EE;font-family:system-ui,sans-serif;padding:22px}"
                + "h1{color:#FFC857;font-size:26px;margin:0 0 6px}p{color:#9FB3AE;line-height:1.7;font-size:14px}"
                + ".g{display:flex;flex-wrap:wrap;gap:10px;margin:18px 0}"
                + "a{display:block;background:#134D3E;color:#fff;text-decoration:none;padding:12px 16px;border-radius:14px;font-size:15px}"
                + "ul{padding-right:18px;color:#C9D8D4;font-size:13px;line-height:2}"
                + "b{color:#FFC857}</style></head><body>"
                + "<h1>فذلكة</h1>"
                + "<p>متصفح مصرى خفيف على النت: النص بيوصل الأول، والصور بس لما تطلبها، والصفحات اللى بتحبها تتقرا من غير نت.</p>"
                + "<div class='g'>"
                + "<a href='https://www.google.com'>جوجل</a>"
                + "<a href='https://ar.wikipedia.org'>ويكيبيديا</a>"
                + "<a href='https://www.youtube.com'>يوتيوب</a>"
                + "<a href='https://www.facebook.com'>فيسبوك</a>"
                + "<a href='https://news.google.com/?hl=ar'>الأخبار</a>"
                + "</div>"
                + "<p><b>جرّب:</b></p><ul>"
                + "<li>اضغط <b>ملخص</b> عشان تاخد أهم الكلام فى الصفحه بالعربى وتسمعه.</li>"
                + "<li>اضغط <b>🎙</b> وقول: \"افتح جوجل\" أو \"ابحث عن أسعار اللحمة\".</li>"
                + "<li>اضغط <b>احفظ</b> والصفحه تتخزن، وتلاقيها فى <b>المحفوظة</b> من غير نت.</li>"
                + "<li><b>توفير النت</b> بيمنع الصور لحد ما تضغط <b>صور</b>.</li>"
                + "</ul></body></html>";
    }

    private static final String EXTRACT_JS =
            "(function(){var cands=['article','main','[role=main]','.post-content','.article-body','#content'];"
                    + "var el=null;for(var i=0;i<cands.length;i++){var c=document.querySelector(cands[i]);"
                    + "if(c&&c.innerText&&c.innerText.length>400){el=c;break;}}"
                    + "if(!el)el=document.body;var t=el?el.innerText:'';"
                    + "return JSON.stringify({title:document.title||'',url:location.href,text:(t||'').slice(0,24000)});})()";

    private void summarize() {
        toast("بجهّز الملخص...");
        web.evaluateJavascript(EXTRACT_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    pageText = o.optString("text", "");
                    pageTitle = o.optString("title", "");
                } catch (Exception e) {
                    pageText = "";
                }
                if (pageText == null || pageText.trim().length() < 80) {
                    toast("الصفحة فيها نص قليل، مفيش حاجة ألخصها");
                    return;
                }
                final String sum = Summarizer.summarize(pageText, pageTitle, 4);
                AlertDialog.Builder b = new AlertDialog.Builder(MainActivity.this);
                b.setTitle("ملخص الصفحه");
                b.setMessage(sum);
                b.setPositiveButton("اسمع", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { speak(sum); }
                });
                b.setNeutralButton("اسأل عن الصفحه", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { askAboutPage(); }
                });
                b.setNegativeButton("إغلاق", null);
                b.show();
            }
        });
    }

    private void askAboutPage() {
        final EditText input = new EditText(this);
        input.setHint("اكتب سؤالك عن الصفحه");
        input.setTextSize(15);
        new AlertDialog.Builder(this)
                .setTitle("اسأل عن الصفحه")
                .setView(input)
                .setPositiveButton("دوّر", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        final String a = Summarizer.answer(pageText, input.getText().toString());
                        AlertDialog.Builder b = new AlertDialog.Builder(MainActivity.this);
                        b.setTitle("من نص الصفحه");
                        b.setMessage(a);
                        b.setPositiveButton("اسمع", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d2, int w2) { speak(a); }
                        });
                        b.setNegativeButton("إغلاق", null);
                        b.show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static final String SAVE_JS =
            "(function(){try{"
                    + "var css='';try{for(var i=0;i<document.styleSheets.length;i++){var ss=document.styleSheets[i];"
                    + "try{var r=ss.cssRules;if(!r)continue;for(var j=0;j<r.length;j++){css+=r[j].cssText+'\\n';}}catch(e){}}}catch(e){}"
                    + "var c=document.documentElement.cloneNode(true);"
                    + "var drop=c.querySelectorAll('script,noscript,iframe,video,audio,source,svg');"
                    + "for(var k=0;k<drop.length;k++){if(drop[k].parentNode)drop[k].parentNode.removeChild(drop[k]);}"
                    + "var imgs=c.querySelectorAll('img');"
                    + "for(var m=0;m<imgs.length;m++){imgs[m].removeAttribute('src');imgs[m].removeAttribute('srcset');}"
                    + "var html='<!DOCTYPE html><html dir=\"rtl\"><head><meta charset=\"utf-8\">"
                    + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                    + "<base href=\"'+location.href+'\"><style>'+css+'</style>"
                    + "<style>body{font-size:18px;line-height:1.9;padding:14px;background:#fff;color:#111}"
                    + "img{display:none}</style></head><body>'+c.innerHTML+'</body></html>';"
                    + "return JSON.stringify({title:document.title||'',url:location.href,html:html});"
                    + "}catch(e){return JSON.stringify({title:'',url:'',html:'',err:''+e});}})()";

    private void savePage() {
        web.evaluateJavascript(SAVE_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    String html = o.optString("html", "");
                    if (html.length() < 200) {
                        toast("مقدرتش أحفظ الصفحه دى");
                        return;
                    }
                    File dir = new File(getFilesDir(), "offline");
                    if (!dir.exists()) dir.mkdirs();
                    File f = new File(dir, "p" + System.currentTimeMillis() + ".html");
                    FileOutputStream fos = new FileOutputStream(f);
                    OutputStreamWriter w = new OutputStreamWriter(fos, "UTF-8");
                    w.write(html);
                    w.close();
                    toast("اتحفظت. هتلاقيها فى \"المحفوظة\" من غير نت");
                } catch (Exception e) {
                    toast("مقدرتش أحفظ الصفحه دى");
                }
            }
        });
    }

    private void showSaved() {
        File dir = new File(getFilesDir(), "offline");
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            toast("لسه مفيش صفحات محفوظة. اضغط \"احفظ\" فى أى صفحه");
            return;
        }
        List<File> list = new ArrayList<File>(Arrays.asList(files));
        Collections.sort(list, new Comparator<File>() {
            public int compare(File a, File b) { return Long.compare(b.lastModified(), a.lastModified()); }
        });
        final List<File> shown = list.size() > 30 ? list.subList(0, 30) : list;
        final String[] labels = new String[shown.size()];
        for (int i = 0; i < shown.size(); i++) {
            labels[i] = savedTitle(shown.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("صفحات محفوظة")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        openSaved(shown.get(which));
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private String savedTitle(File f) {
        String title = f.getName();
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[4096];
            int n = in.read(buf);
            in.close();
            if (n > 0) {
                String head = new String(buf, 0, n, "UTF-8");
                int a = head.indexOf("<title>");
                int b = head.indexOf("</title>");
                if (a >= 0 && b > a) {
                    title = head.substring(a + 7, b).trim();
                }
            }
        } catch (Exception ignored) {
        }
        if (title.length() > 60) title = title.substring(0, 60) + "...";
        return title;
    }

    private void openSaved(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[(int) f.length()];
            int off = 0;
            while (off < buf.length) {
                int r = in.read(buf, off, buf.length - off);
                if (r <= 0) break;
                off += r;
            }
            in.close();
            String html = new String(buf, 0, off, "UTF-8");
            web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
            urlBar.setText("");
            status.setText("بتقرا صفحه محفوظة (من غير نت)");
        } catch (Exception e) {
            toast("مقدرتش أفتح الصفحه");
        }
    }

    private void setupTts() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) return;
                int r = tts.setLanguage(new Locale("ar", "EG"));
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(new Locale("ar"));
                }
                ttsReady = true;
            }
        });
    }

    private void speak(String text) {
        if (!ttsReady) {
            toast("الصوت لسه بيجهز، جرّب تانى بعد لحظه");
            return;
        }
        tts.setSpeechRate(0.95f);
        if (arabicRatio(text) < 0.2) {
            tts.setLanguage(Locale.US);
        } else {
            tts.setLanguage(new Locale("ar", "EG"));
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "fazlaka");
    }

    private double arabicRatio(String s) {
        if (s == null || s.length() == 0) return 0;
        int ar = 0;
        int letters = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetter(c)) {
                letters++;
                if (c >= 0x0600 && c <= 0x06FF) ar++;
            }
        }
        return letters == 0 ? 0 : (double) ar / letters;
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("التعرف على الصوت مش متاح على الموبايل. اضغط مطوّل على 🎙 واكتب الأمر");
            return;
        }
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) { }
                public void onBeginningOfSpeech() { }
                public void onRmsChanged(float rms) { }
                public void onBufferReceived(byte[] b) { }
                public void onEndOfSpeech() { }
                public void onError(int err) {
                    toast("مسمعتش كويس. جرّب تانى أو اضغط مطوّل على 🎙");
                }
                public void onResults(Bundle res) {
                    ArrayList<String> out = res.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (out != null && out.size() > 0) handleCommand(out.get(0));
                }
                public void onPartialResults(Bundle p) { }
                public void onEvent(int t, Bundle p) { }
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        try {
            sr.startListening(i);
            toast("اتكلم...");
        } catch (Exception e) {
            toast("مش قادر أشغّل المايك");
        }
    }

    private void askTypedCommand() {
        final EditText input = new EditText(this);
        input.setHint("مثال: افتح جوجل / ابحث عن أسعار اللحمة");
        input.setTextSize(15);
        new AlertDialog.Builder(this)
                .setTitle("أمر بالكتابة")
                .setView(input)
                .setPositiveButton("نفّذ", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        handleCommand(input.getText().toString());
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void handleCommand(String cmd) {
        if (cmd == null) return;
        String n = Summarizer.norm(cmd).trim();
        if (n.length() == 0) return;

        if (n.contains("ملخص") || n.contains("لخص") || n.startsWith("اقرا")) {
            summarize();
            return;
        }
        if (n.contains("صور")) {
            loadImages();
            return;
        }
        if (n.contains("احفظ")) {
            savePage();
            return;
        }
        if (n.contains("رجوع")) {
            if (web.canGoBack()) web.goBack();
            return;
        }
        if (n.contains("الرئيسيه") || n.contains("هوم")) {
            loadHome();
            return;
        }
        if (n.contains("ابحث") || n.contains("دور")) {
            int idx = n.indexOf("ابحث");
            if (idx < 0) idx = n.indexOf("دور");
            String q = n.substring(idx).replaceFirst("^(ابحث|دور)(\\s+عن)?(\\s+لى|\\s+لي)?", "").trim();
            if (q.length() == 0) q = n;
            goTo("https://www.google.com/search?q=" + android.net.Uri.encode(q));
            return;
        }
        if (n.startsWith("افتح") || n.startsWith("روح") || n.startsWith("خش") || n.startsWith("ادخل")) {
            String target = n.replaceFirst("^(افتح|روح|خش|ادخل)(\\s+على|\\s+الى)?", "").trim();
            goTo(siteUrl(target));
            return;
        }
        goTo("https://www.google.com/search?q=" + android.net.Uri.encode(cmd));
    }

    private String siteUrl(String name) {
        if (name.length() == 0) return "https://www.google.com";
        if (name.contains(".")) return name;
        if (name.contains("جوجل") || name.contains("google")) return "https://www.google.com";
        if (name.contains("يوتيوب") || name.contains("youtube")) return "https://www.youtube.com";
        if (name.contains("فيس") || name.contains("facebook")) return "https://www.facebook.com";
        if (name.contains("واتس") || name.contains("whatsapp")) return "https://web.whatsapp.com";
        if (name.contains("ويكيبيديا") || name.contains("wikipedia")) return "https://ar.wikipedia.org";
        if (name.contains("انستا") || name.contains("instagram")) return "https://www.instagram.com";
        if (name.contains("تويتر") || name.contains("twitter")) return "https://x.com";
        if (name.contains("امازون") || name.contains("amazon")) return "https://www.amazon.eg";
        if (name.contains("جيميل") || name.contains("gmail")) return "https://mail.google.com";
        if (name.contains("اخبار")) return "https://news.google.com/?hl=ar";
        String latin = name.replaceAll("[^a-zA-Z0-9]", "");
        if (latin.length() >= 3) return "https://" + latin + ".com";
        return "https://www.google.com/search?q=" + android.net.Uri.encode(name);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == REQ_MIC) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                toast("من غير إذن المايك مش هقدر أسمعك");
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        try {
            if (tts != null) { tts.stop(); tts.shutdown(); }
        } catch (Exception ignored) {
        }
        try {
            if (sr != null) { sr.destroy(); }
        } catch (Exception ignored) {
        }
        if (web != null) web.destroy();
        super.onDestroy();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}

class Summarizer {

    private static final Set<String> STOP = new HashSet<String>(Arrays.asList(
            "من", "في", "على", "عن", "الى", "ان", "انه", "كان", "كانت", "يكون",
            "هذا", "هذه", "ذلك", "تلك", "التي", "الذي", "مع", "او", "ثم", "قد",
            "لا", "ما", "هو", "هي", "هم", "لكن", "حتى", "بين", "كل", "بعض", "بعد", "قبل", "عند",
            "كما", "ولا", "وما", "وهو", "وهي", "فيه", "فيها", "به", "بها", "له", "لها", "اي",
            "اذا", "لم", "لن", "هل", "يا", "و", "ف", "ب", "ل", "وقد", "حيث",
            "ايضا", "كذلك", "منذ", "خلال", "دون", "غير", "سوف", "تم", "تمت", "هناك", "هنا",
            "وكان", "وكانت", "عليها", "عليه", "منها", "منه", "حول", "ضد", "بينما",
            "the", "and", "for", "that", "with", "this", "from", "have", "has", "had", "was", "were",
            "are", "but", "not", "you", "they", "their", "which", "will", "would", "can", "could",
            "there", "been", "than", "then", "them", "these", "those", "into", "over", "also", "such",
            "more", "most", "other", "about", "after", "before", "when", "what", "who", "how", "its",
            "it", "is", "of", "in", "on", "to", "at", "as", "by", "or", "an", "a", "be"));

    static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x064B && c <= 0x0652) continue;
            if (c == 0x0670 || c == 0x0640) continue;
            if (c == 0x0623 || c == 0x0625 || c == 0x0622) c = 0x0627;
            if (c == 0x0649) c = 0x064A;
            if (c == 0x0629) c = 0x0647;
            if (c == 0x0621) continue;
            b.append(Character.toLowerCase(c));
        }
        return b.toString();
    }

    private static List<String> tokens(String s) {
        List<String> out = new ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                cur.append(c);
            } else if (cur.length() > 0) {
                out.add(cur.toString());
                cur.setLength(0);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    private static List<String> sentences(String text) {
        List<String> out = new ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            cur.append(c);
            boolean end = c == '.' || c == '!' || c == '?' || c == '؟' || c == '؛' || c == '\n';
            if (end) {
                String s = cur.toString().trim();
                if (s.length() > 0) out.add(s);
                cur.setLength(0);
            }
        }
        String s = cur.toString().trim();
        if (s.length() > 0) out.add(s);
        return out;
    }

    private static boolean usable(String s) {
        if (s.length() < 40 || s.length() > 600) return false;
        return tokens(norm(s)).size() >= 5;
    }

    static String summarize(String text, String title, int maxSentences) {
        List<String> all = sentences(text);
        List<String> sents = new ArrayList<String>();
        for (String s : all) if (usable(s)) sents.add(s);
        if (sents.isEmpty()) {
            String flat = text.replaceAll("\\s+", " ").trim();
            if (flat.length() > 700) flat = flat.substring(0, 700) + "...";
            return flat;
        }
        Map<String, Integer> freq = new HashMap<String, Integer>();
        for (String s : sents) {
            for (String w : tokens(norm(s))) {
                if (w.length() < 3 || STOP.contains(w)) continue;
                Integer v = freq.get(w);
                freq.put(w, v == null ? 1 : v + 1);
            }
        }
        Set<String> titleWords = new HashSet<String>();
        if (title != null) {
            for (String w : tokens(norm(title))) {
                if (w.length() >= 3 && !STOP.contains(w)) titleWords.add(w);
            }
        }
        double[] score = new double[sents.size()];
        for (int i = 0; i < sents.size(); i++) {
            List<String> ws = tokens(norm(sents.get(i)));
            double sum = 0;
            int count = 0;
            for (String w : ws) {
                if (w.length() < 3 || STOP.contains(w)) continue;
                Integer v = freq.get(w);
                if (v != null) sum += Math.log(1 + v);
                count++;
                if (titleWords.contains(w)) sum += 0.6;
            }
            if (count == 0) continue;
            score[i] = sum / Math.sqrt(count + 3);
        }
        List<Integer> idx = new ArrayList<Integer>();
        for (int i = 0; i < score.length; i++) idx.add(i);
        Collections.sort(idx, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return Double.compare(score[b], score[a]); }
        });
        List<Integer> picked = new ArrayList<Integer>();
        int want = Math.min(maxSentences, idx.size());
        for (int i = 0; i < want; i++) picked.add(idx.get(i));
        Collections.sort(picked);
        StringBuilder out = new StringBuilder();
        for (int i : picked) {
            String s = sents.get(i).replaceAll("\\s+", " ").trim();
            if (out.length() + s.length() > 900) break;
            out.append(s).append(" ");
        }
        String res = out.toString().trim();
        if (res.length() == 0) res = sents.get(0);
        return res;
    }

    static String answer(String text, String question) {
        if (question == null || question.trim().length() == 0) return "اكتب سؤالك الأول.";
        Set<String> q = new HashSet<String>();
        for (String w : tokens(norm(question))) {
            if (w.length() >= 3 && !STOP.contains(w)) q.add(w);
        }
        if (q.isEmpty()) return "مش فاهم السؤال، جرّب كلمات أوضح.";
        List<String> all = sentences(text);
        List<String> sents = new ArrayList<String>();
        for (String s : all) if (usable(s)) sents.add(s);
        if (sents.isEmpty()) return "الصفحة مفيهاش نص كفاية للإجابة.";
        double[] score = new double[sents.size()];
        for (int i = 0; i < sents.size(); i++) {
            for (String w : tokens(norm(sents.get(i)))) {
                if (q.contains(w)) score[i] += 1;
            }
        }
        List<Integer> idx = new ArrayList<Integer>();
        for (int i = 0; i < score.length; i++) if (score[i] > 0) idx.add(i);
        if (idx.isEmpty()) return "مالقيتش حاجة فى الصفحه عن كده.";
        Collections.sort(idx, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return Double.compare(score[b], score[a]); }
        });
        List<Integer> picked = new ArrayList<Integer>(idx.subList(0, Math.min(2, idx.size())));
        Collections.sort(picked);
        StringBuilder out = new StringBuilder("من الصفحه: ");
        for (int i : picked) {
            out.append(sents.get(i).replaceAll("\\s+", " ").trim()).append(" ");
        }
        return out.toString().trim();
    }
}
