package eg.pixelnile.fazlaka;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.os.Handler;
import android.os.Looper;
import android.content.ComponentCallbacks2;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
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
    private static final int REQ_CAM = 102;
    private static final int REQ_QR = 201;
    private static final String GREEN = "#0A1B3D";
    private static final String DARK = "#061228";
    private static final String FIELD = "#0E2A5C";
    private static final String RED = "#C8102E";
    private static final String MUTED = "#9DB2D6";
    private static final String TINY_PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR4nGNgAAIAAAUAAXpeqz8AAAAASUVORK5CYII=";
    private static final String PROXY = "https://wsrv.nl/";

    private static final String[] AD_HOSTS = {
            "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
            "googletagservices.com", "adnxs.com", "adsrvr.org", "criteo.com", "criteo.net", "taboola.com",
            "outbrain.com", "rubiconproject.com", "pubmatic.com", "openx.net", "smartadserver.com",
            "33across.com", "moatads.com", "scorecardresearch.com", "quantserve.com", "amazon-adsystem.com",
            "adcolony.com", "applovin.com", "inmobi.com", "chartboost.com", "mopub.com", "adform.net",
            "ads.yahoo.com", "advertising.com", "serving-sys.com", "zedo.com", "revcontent.com",
            "mgid.com", "propellerads.com", "popads.net", "adsterra.com", "clickadu.com", "exoclick.com",
            "juicyads.com", "trafficjunky.com", "onclickads.net", "adcash.com", "hilltopads.net",
            "connect.facebook.net", "analytics.tiktok.com", "ads.tiktok.com", "bat.bing.com"
    };

    private static final String[][] BRANDS = {
            {"vodafone", "vodafone.com.eg"},
            {"etisalat", "etisalat.eg"},
            {"orange", "orange.eg"},
            {"instapay", "instapay.com.eg"},
            {"insta pay", "instapay.com.eg"},
            {"nbe", "nbe.com.eg"},
            {"banquemisr", "banquemisr.com"},
            {"cib", "cibeg.com"},
            {"qnb", "qnbalahli.com"},
            {"fawry", "fawry.com"},
            {"paypal", "paypal.com"},
            {"visa", "visa.com"},
            {"mastercard", "mastercard.com"},
            {"facebook", "facebook.com"},
            {"whatsapp", "whatsapp.com"},
            {"telegram", "telegram.org"},
            {"google", "google.com"},
            {"microsoft", "microsoft.com"},
            {"apple", "apple.com"},
            {"netflix", "netflix.com"}
    };

    private WebView web;
    private LinearLayout holder;
    private final ArrayList<Object[]> tabs = new ArrayList<Object[]>();
    private int currentTab = -1;
    private String theme = "auto";
    private LinearLayout headerBar;
    private LinearLayout chipBar;
    private EditText urlBar;
    private TextView status;
    private Button saverBtn;
    private Button tabBtn;
    private LinearLayout root;
    private LinearLayout riskBanner;
    private TextView riskText;
    private SharedPreferences prefs;

    private View errorOverlay;
    private boolean dataSaver = true;
    private boolean fullImagesForPage = false;
    private final AtomicInteger compressed = new AtomicInteger(0);
    private final AtomicInteger adsBlocked = new AtomicInteger(0);
    private final AtomicInteger bytesIn = new AtomicInteger(0);
    private final AtomicInteger proxyFails = new AtomicInteger(0);
    private volatile long proxyOffUntil = 0;
    private boolean mobileData = false;

    private String pageText = "";
    private String pageTitle = "";
    private String pageHost = "";
    private String readerUrl = "";
    private String searchEngine = "fazlaka";
    private static final String AI_URL = "https://fazlaka-browser-ai.kasemshehata90.workers.dev/";
    private static final String AI_TOKEN = "fnwIwI9VFAARTMar8euh3I_rw_UFM3KN";
    private AlertDialog aiThinking;

    private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private long appStartMs = 0;
    private double firstPaintSec = -1;
    private int autoSaveTick = 0;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private SpeechRecognizer sr;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        appStartMs = SystemClock.uptimeMillis();
        prefs = getSharedPreferences("fazlaka", MODE_PRIVATE);
        dataSaver = prefs.getBoolean("data_saver", true);
        searchEngine = prefs.getString("search_engine", "fazlaka");
        theme = prefs.getString("theme", "auto");
        initDataCounter();
        setContentView(buildUi());
        setupTts();
        addTab(null);
        updateSaverBtn();
        applyTheme();
    }

    @Override
    protected void onResume() {
        super.onResume();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                checkTabAlive();
            }
        }, 400);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private View buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor(DARK));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        riskBanner = new LinearLayout(this);
        riskBanner.setOrientation(LinearLayout.VERTICAL);
        riskBanner.setBackgroundColor(Color.parseColor("#7A1B1B"));
        riskBanner.setPadding(dp(12), dp(8), dp(12), dp(8));
        riskText = new TextView(this);
        riskText.setTextColor(Color.WHITE);
        riskText.setTextSize(13);
        riskText.setLineSpacing(dp(2), 1f);
        riskBanner.addView(riskText, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout riskRow = new LinearLayout(this);
        riskRow.setOrientation(LinearLayout.HORIZONTAL);
        Button back = chip("رجوع");
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                riskBanner.setVisibility(View.GONE);
                if (web.canGoBack()) web.goBack();
            }
        });
        Button cont = chip("كمل على مسؤوليتى");
        cont.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { riskBanner.setVisibility(View.GONE); }
        });
        riskRow.addView(back, wrap());
        riskRow.addView(cont, wrap());
        riskBanner.addView(riskRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        riskBanner.setVisibility(View.GONE);
        root.addView(riskBanner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(6), dp(8), dp(4));
        header.setBackgroundColor(Color.parseColor(GREEN));

        urlBar = new EditText(this);
        urlBar.setSingleLine(true);
        urlBar.setHint("عنوان موقع أو كلمة بحث");
        urlBar.setHintTextColor(Color.parseColor(MUTED));
        urlBar.setTextColor(Color.WHITE);
        urlBar.setTextSize(14);
        urlBar.setBackgroundColor(Color.parseColor(FIELD));
        urlBar.setPadding(dp(10), dp(8), dp(10), dp(8));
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
        ulp.setMargins(0, 0, dp(6), 0);
        header.addView(urlBar, ulp);

        Button assistant = chip("\u2728 فذلكة");
        assistant.setTextSize(13);
        assistant.setBackgroundColor(Color.parseColor(RED));
        assistant.setContentDescription("مساعد فذلكة");
        assistant.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openAssistant(); }
        });
        assistant.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { startListening(); return true; }
        });
        header.addView(assistant, wrap());
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(4), dp(6), dp(4));
        bar.setBackgroundColor(Color.parseColor("#08152F"));

        saverBtn = chip("توفير النت");
        saverBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleSaver(); }
        });
        bar.addView(saverBtn, wrap());

        Button readerChip = chip("قارئ");
        readerChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { readerMode(); }
        });
        bar.addView(readerChip, wrap());

        Button savedChip = chip("المحفوظة");
        savedChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showSaved(); }
        });
        bar.addView(savedChip, wrap());

        tabBtn = chip("1");
        tabBtn.setTextSize(13);
        tabBtn.setContentDescription("التبويبات");
        tabBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showTabs(); }
        });
        tabBtn.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { addTab(null); return true; }
        });
        bar.addView(tabBtn, wrap());

        Button moreChip = chip("\u22ee");
        moreChip.setTextSize(18);
        moreChip.setContentDescription("المزيد");
        moreChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showMoreMenu(); }
        });
        bar.addView(moreChip, wrap());
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        status = new TextView(this);
        status.setTextColor(Color.parseColor(MUTED));
        status.setTextSize(11);
        status.setPadding(dp(10), dp(3), dp(10), dp(3));
        status.setBackgroundColor(Color.parseColor("#0A1633"));
        root.addView(status, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        root.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        headerBar = header;
        chipBar = bar;

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top;
                int bottom;
                int left;
                int right;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                    top = bars.top;
                    left = bars.left;
                    right = bars.right;
                    bottom = Math.max(bars.bottom, ime.bottom);
                } else {
                    top = insets.getSystemWindowInsetTop();
                    left = insets.getSystemWindowInsetLeft();
                    right = insets.getSystemWindowInsetRight();
                    bottom = insets.getSystemWindowInsetBottom();
                }
                v.setPadding(left, top, right, bottom);
                return insets;
            }
        });
        root.requestApplyInsets();
        return root;
    }

    private Button chip(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor(FIELD));
        b.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        lp.setMargins(0, 0, dp(6), 0);
        b.setLayoutParams(lp);
        return b;
    }

    // ---------- bookmarks, history, find, share, theme ----------

    private void rememberVisit(String url, String title) {
        try {
            if (url == null || !url.startsWith("http")) return;
            if (url.startsWith("https://fazlaka.home") || url.startsWith("https://fazlaka.search")) return;
            int idx = indexOfTab(web);
            if (idx >= 0) tabs.get(idx)[2] = url;
            String line = System.currentTimeMillis() + "||" + (title == null ? "" : title.replace("|", " ")) + "||" + url;
            String old = prefs.getString("history", "");
            StringBuilder sb = new StringBuilder(line);
            int count = 1;
            if (old.length() > 0) {
                String[] rows = old.split("\\n");
                for (String r : rows) {
                    if (count >= 200) break;
                    if (r.contains("||" + url) || r.equals(line)) continue;
                    sb.append("\n").append(r);
                    count++;
                }
            }
            prefs.edit().putString("history", sb.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    private void addBookmark() {
        String url = web == null ? null : web.getUrl();
        if (url == null || !url.startsWith("http")) {
            toast("الصفحه دى مش هينفع تتحفظ فى الإشارات");
            return;
        }
        String title = web.getTitle();
        if (title == null || title.length() == 0) title = url;
        String line = title.replace("|", " ") + "||" + url;
        String old = prefs.getString("bookmarks", "");
        if (old.contains("||" + url)) {
            toast("الصفحه دى متسجلة عندك بالفعل");
            return;
        }
        prefs.edit().putString("bookmarks", old.length() == 0 ? line : old + "\n" + line).apply();
        toast("اتضافت للإشارات");
    }

    private void showBookmarks() {
        String raw = prefs.getString("bookmarks", "");
        if (raw.trim().length() == 0) {
            toast("مفيش إشارات لسه. من ⋮ ← أضف إشارة للصفحه");
            return;
        }
        final String[] rows = raw.split("\\n");
        final String[] labels = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            String[] parts = rows[i].split("\\|\\|");
            labels[i] = parts.length > 0 ? parts[0] : rows[i];
            if (labels[i].length() > 46) labels[i] = labels[i].substring(0, 46) + "...";
        }
        new AlertDialog.Builder(this)
                .setTitle("الإشارات")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        String[] parts = rows[which].split("\\|\\|");
                        String u = parts.length > 1 ? parts[1] : "";
                        if (u.startsWith("http")) addTab(u);
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showHistory() {
        String raw = prefs.getString("history", "");
        if (raw.trim().length() == 0) {
            toast("السجل فاضى");
            return;
        }
        final String[] rows = raw.split("\\n");
        final String[] labels = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            String[] parts = rows[i].split("\\|\\|");
            String t = parts.length > 1 && parts[1].length() > 0 ? parts[1] : (parts.length > 2 ? parts[2] : "");
            if (t.length() > 46) t = t.substring(0, 46) + "...";
            labels[i] = t;
        }
        new AlertDialog.Builder(this)
                .setTitle("السجل")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        String[] parts = rows[which].split("\\|\\|");
                        String u = parts.length > 2 ? parts[2] : "";
                        if (u.startsWith("http")) addTab(u);
                    }
                })
                .setNeutralButton("مسح السجل", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        prefs.edit().putString("history", "").apply();
                        toast("اتمسح السجل");
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void startQrScan() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAM);
            return;
        }
        try {
            startActivityForResult(new Intent(this, QrActivity.class), REQ_QR);
        } catch (Throwable t) {
            toast("مقدرتش أفتح الكاميرا");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_QR || res != RESULT_OK || data == null) return;
        String text = data.getStringExtra("text");
        if (text == null || text.trim().length() == 0) return;
        final String t = text.trim();
        String lower = t.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            addTab(t);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("الكود فيه")
                .setMessage(t)
                .setPositiveButton("بحث عنه", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        searchFazlaka(t);
                    }
                })
                .setNeutralButton("نسخ", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("فذلكة", t));
                            toast("اتنسخ");
                        } catch (Throwable ignored) {
                        }
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void capturePage() {
        try {
            int w = web.getWidth();
            int h = web.getHeight();
            if (w <= 0 || h <= 0) {
                toast("الصفحه لسه بتحمّل");
                return;
            }
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
            web.draw(canvas);
            String name = "fazlaka-" + System.currentTimeMillis();
            String saved = android.provider.MediaStore.Images.Media.insertImage(getContentResolver(), bmp, name, "فذلكة");
            if (saved == null) {
                toast("مقدرتش أحفظ الصورة");
                return;
            }
            android.net.Uri uri = android.net.Uri.parse(saved);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "مشاركة الصورة"));
            toast("اتحفظت فى الصور واتجهزت للمشاركة");
        } catch (Throwable t) {
            toast("مقدرتش أخد صورة من الصفحه");
        }
    }

    private void saveAsPdf() {
        if (web == null || web.getUrl() == null || !web.getUrl().startsWith("http")) {
            toast("مفيش صفحه تتحفظ");
            return;
        }
        try {
            android.print.PrintManager pm = (android.print.PrintManager) getSystemService(PRINT_SERVICE);
            if (pm == null) {
                toast("الطباعة مش متاحة على الموبايل ده");
                return;
            }
            String name = web.getTitle();
            if (name == null || name.length() == 0) name = "فذلكة";
            if (name.length() > 40) name = name.substring(0, 40);
            android.print.PrintDocumentAdapter adapter = web.createPrintDocumentAdapter(name);
            pm.print(name, adapter, new android.print.PrintAttributes.Builder().build());
            toast("اختار \"حفظ كـ PDF\" من نافذة الطباعة");
        } catch (Throwable t) {
            toast("مقدرتش أجهز ملف PDF");
        }
    }

    private void findInPage() {
        final EditText input = new EditText(this);
        input.setHint("اكتب كلمة تدوّر عليها");
        input.setTextSize(15);
        new AlertDialog.Builder(this)
                .setTitle("بحث فى الصفحه")
                .setView(input)
                .setPositiveButton("دوّر", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        web.findAllAsync(input.getText().toString());
                    }
                })
                .setNeutralButton("التالى", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        web.findNext(true);
                    }
                })
                .setNegativeButton("إغلاق", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        web.clearMatches();
                    }
                })
                .show();
    }

    private void sharePage() {
        String url = web == null ? null : web.getUrl();
        if (url == null || !url.startsWith("http")) {
            toast("مفيش صفحه تشاركها");
            return;
        }
        String title = web.getTitle() == null ? url : web.getTitle();
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, title);
        i.putExtra(Intent.EXTRA_TEXT, title + "\n" + url);
        try {
            startActivity(Intent.createChooser(i, "مشاركة الصفحه"));
        } catch (Throwable t) {
            toast("مفيش تطبيق للمشاركة");
        }
    }

    private void shareWhatsApp() {
        String url = web == null ? null : web.getUrl();
        if (url == null || !url.startsWith("http")) {
            toast("مفيش صفحه تشاركها");
            return;
        }
        String title = web.getTitle() == null ? url : web.getTitle();
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, title + "\n" + url);
        i.setPackage("com.whatsapp");
        if (!startExternal(i, "واتساب مش متثبت، هنجيب قائمة المشاركة")) {
            sharePage();
        }
    }

    private void chooseTheme() {
        final String[] names = new String[]{"تلقائى (زى النظام)", "غامق", "فاتح"};
        int current = "dark".equals(theme) ? 1 : ("light".equals(theme) ? 2 : 0);
        new AlertDialog.Builder(this)
                .setTitle("وضع العرض")
                .setSingleChoiceItems(names, current, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        theme = which == 1 ? "dark" : (which == 2 ? "light" : "auto");
                        prefs.edit().putString("theme", theme).apply();
                        d.dismiss();
                        applyTheme();
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private boolean isSystemDark() {
        int mode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private boolean darkNow() {
        return "dark".equals(theme) || ("auto".equals(theme) && isSystemDark());
    }

    private void applyPageTheme(WebView w) {
        try {
            boolean dark = darkNow();
            WebSettings st = w.getSettings();
            if (Build.VERSION.SDK_INT >= 33) {
                st.setAlgorithmicDarkeningAllowed(dark);
            } else if (Build.VERSION.SDK_INT >= 29) {
                st.setForceDark(dark ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
            }
            w.setBackgroundColor(dark ? Color.parseColor("#061228") : Color.WHITE);
        } catch (Throwable ignored) {
        }
    }

    private void applyTheme() {
        for (int i = 0; i < tabs.size(); i++) {
            try {
                applyPageTheme((WebView) tabs.get(i)[0]);
            } catch (Throwable ignored) {
            }
        }
        if (web != null) {
            web.reload();
        }
        toast(darkNow() ? "الوضع الغامق" : "الوضع الفاتح");
    }

    // ---------- external apps ----------

    private boolean handleExternal(String url) {
        if (url == null || url.length() == 0) return false;
        String lower = url.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            String host = "";
            try {
                host = String.valueOf(android.net.Uri.parse(url).getHost());
            } catch (Exception ignored) {
            }
            if (host == null) host = "";
            host = host.toLowerCase(Locale.US);
            if (host.equals("wa.me") || host.endsWith(".wa.me") || host.equals("api.whatsapp.com")) {
                return openInApp(url, "com.whatsapp", "واتساب مش متثبت، بنفتح الصفحه");
            }
            return false;
        }
        if (lower.startsWith("whatsapp:")) {
            if (openInApp(url, "com.whatsapp", "واتساب مش متثبت على الموبايل")) return true;
            return true;
        }
        if (lower.startsWith("tel:")) {
            if (startExternal(new Intent(Intent.ACTION_DIAL, android.net.Uri.parse(url)), "مفيش تطبيق تليفون")) return true;
            return true;
        }
        if (lower.startsWith("sms:") || lower.startsWith("smsto:")) {
            if (startExternal(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)), "مفيش تطبيق رسايل")) return true;
            return true;
        }
        if (lower.startsWith("mailto:")) {
            if (startExternal(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)), "مفيش تطبيق إيميل")) return true;
            return true;
        }
        if (lower.startsWith("intent:")) {
            try {
                Intent i = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                i.setComponent(null);
                i.setSelector(null);
                if (startExternal(i, null)) return true;
                String fallback = null;
                try {
                    fallback = i.getStringExtra("browser_fallback_url");
                } catch (Throwable ignored) {
                }
                if (fallback != null && fallback.startsWith("http")) {
                    web.loadUrl(fallback);
                    return true;
                }
                toast("الرابط ده مش بيفتح على الموبايل");
            } catch (Throwable t) {
                toast("الرابط ده مش بيفتح على الموبايل");
            }
            return true;
        }
        if (lower.contains("://")) {
            try {
                if (startExternal(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)), "الرابط ده مش بيفتح على الموبايل")) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
            toast("الرابط ده مش بيفتح على الموبايل");
            return true;
        }
        return false;
    }

    private boolean openInApp(String url, String pkg, String missingNote) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
            i.setPackage(pkg);
            if (startExternal(i, missingNote)) return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    private boolean startExternal(Intent i, String missingNote) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Throwable t) {
            if (missingNote != null) toast(missingNote);
            return false;
        }
    }

    // ---------- networking ----------

    private boolean isMobileData() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            android.net.Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean isAdHost(String host) {
        if (host == null || host.length() == 0) return false;
        String h = host.toLowerCase(Locale.US);
        for (int i = 0; i < AD_HOSTS.length; i++) {
            if (h.equals(AD_HOSTS[i]) || h.endsWith("." + AD_HOSTS[i])) return true;
        }
        return false;
    }

    private byte[] httpGetBytes(String urlStr, int maxBytes, int timeoutMs) {
        HttpURLConnection c = null;
        try {
            URL u = new URL(urlStr);
            c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(timeoutMs);
            c.setReadTimeout(timeoutMs);
            c.setRequestProperty("User-Agent", "FazlakaBrowser/0.2 (Android)");
            c.setRequestProperty("Accept", "image/webp,image/*,*/*;q=0.8");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            int total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > maxBytes) {
                    in.close();
                    return null;
                }
                out.write(buf, 0, n);
            }
            in.close();
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private byte[] fetchCompressed(String url) {
        String proxied = PROXY + "?url=" + android.net.Uri.encode(url) + "&w=820&q=70&output=webp&we&il";
        byte[] b = httpGetBytes(proxied, 4 * 1024 * 1024, 4500);
        if (b == null || b.length < 120) return null;
        return b;
    }

    private boolean isImageRequest(WebResourceRequest req) {
        String url = req.getUrl() == null ? "" : req.getUrl().toString();
        String accept = "";
        try {
            Map<String, String> h = req.getRequestHeaders();
            if (h != null && h.get("Accept") != null) accept = h.get("Accept");
        } catch (Exception ignored) {
        }
        return accept.contains("image/") || looksLikeImage(url);
    }

    private boolean looksLikeImage(String url) {
        String u = url.toLowerCase(Locale.US);
        int q = u.indexOf('?');
        if (q > 0) u = u.substring(0, q);
        return u.endsWith(".jpg") || u.endsWith(".jpeg") || u.endsWith(".png") || u.endsWith(".gif")
                || u.endsWith(".webp") || u.endsWith(".avif") || u.endsWith(".bmp") || u.endsWith(".svg")
                || u.endsWith(".ico");
    }

    // ---------- web ----------

    private WebView createWebView() {
        WebView w = new WebView(this);
        WebSettings s = w.getSettings();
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
            s.setUserAgentString(s.getUserAgentString() + " FazlakaBrowser/0.3");
        } catch (Exception ignored) {
        }
        applyPageTheme(w);

        w.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                String url = req.getUrl() == null ? "" : req.getUrl().toString();
                String host = req.getUrl() == null || req.getUrl().getHost() == null ? "" : req.getUrl().getHost();
                if (url.startsWith("data:") || url.startsWith("blob:")) return null;
                if (isAdHost(host)) {
                    adsBlocked.incrementAndGet();
                    return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                }
                if (dataSaver && !fullImagesForPage && isImageRequest(req)
                        && System.currentTimeMillis() > proxyOffUntil) {
                    String lower = url.toLowerCase(Locale.US);
                    if (lower.contains("wsrv.nl")) return null;
                    if (lower.endsWith(".svg") || lower.endsWith(".ico")) return null;
                    byte[] img = fetchCompressed(url);
                    if (img != null) {
                        proxyFails.set(0);
                        compressed.incrementAndGet();
                        bytesIn.addAndGet(img.length);
                        return new WebResourceResponse("image/webp", null, new ByteArrayInputStream(img));
                    }
                    if (proxyFails.incrementAndGet() >= 3) {
                        proxyOffUntil = System.currentTimeMillis() + 120000L;
                    }
                }
                return null;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                if (req == null || req.getUrl() == null) return false;
                if (!req.isForMainFrame()) return false;
                return handleExternal(req.getUrl().toString());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handleExternal(url);
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req == null || !req.isForMainFrame()) return;
                String u = req.getUrl() == null ? "" : req.getUrl().toString();
                if (u.startsWith("https://fazlaka.home") || u.startsWith("https://fazlaka.search")) return;
                int code = -1;
                try {
                    code = err == null ? -1 : err.getErrorCode();
                } catch (Throwable ignored) {
                }
                if (code == ERROR_UNKNOWN) return;
                showLoadError(v, u, code);
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                recoverDeadTab(v);
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap fav) {
                int idx = indexOfTab(v);
                if (idx >= 0) tabs.get(idx)[3] = System.currentTimeMillis();
                if (v == web) hideLoadError();
                if (v != web) return;
                fullImagesForPage = false;
                compressed.set(0);
                adsBlocked.set(0);
                bytesIn.set(0);
                if (riskBanner != null) riskBanner.setVisibility(View.GONE);
                if (url != null && url.startsWith("http") && !url.startsWith("https://fazlaka.home")
                        && !url.startsWith("https://fazlaka.search")) {
                    urlBar.setText(url);
                    try {
                        pageHost = android.net.Uri.parse(url).getHost();
                    } catch (Exception e) {
                        pageHost = "";
                    }
                }
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                if (firstPaintSec < 0 && appStartMs > 0) {
                    firstPaintSec = (SystemClock.uptimeMillis() - appStartMs) / 1000.0;
                }
                if (v == web) {
                    updateStatus();
                    injectGuards();
                    autoSaveLater();
                    rememberVisit(url, v.getTitle());
                }
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onReceivedTitle(WebView v, String title) {
                int idx = indexOfTab(v);
                if (idx >= 0 && title != null && title.length() > 0) {
                    tabs.get(idx)[1] = title;
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                try {
                    String msg = m == null ? null : m.message();
                    if (msg != null && msg.startsWith("FAZLAKA_RISK:")) {
                        handleRisk(msg.substring(13));
                    } else if (msg != null && msg.startsWith("FAZLAKA_CMD:")) {
                        String c = msg.substring(12);
                        if (c.equals("voice")) startListening();
                        else if (c.equals("assistant")) openAssistant();
                        else if (c.equals("more")) showMoreMenu();
                        else if (c.startsWith("search:")) {
                            String q = c.substring(7);
                            try {
                                q = android.net.Uri.decode(q);
                            } catch (Exception ignored) {
                            }
                            if (q.trim().length() > 0) searchFazlaka(q.trim());
                        }
                        return true;
                    }
                } catch (Exception ignored) {
                }
                return false;
            }
        });
        return w;
    }

    // ---------- recovery ----------

    private String loadErrorText(int code) {
        if (code == -2 || code == -6) return "النت فصل أو العنوان مش موجود. اتأكد من الشبكة وحاول تانى.";
        if (code == -8) return "الموقع خد وقت طويل ومردش. جرّب تانى أو افتحه فى متصفح تانى.";
        if (code == -1) return "الصفحه وقفت لوحدها، غالباً الذاكرة كانت قليلة. حاول تانى.";
        if (code == -13 || code == -14) return "الموقع رفض يفتح الصفحه دى.";
        return "الصفحه مش راضية تفتح. جرّب تانى أو افتحها فى متصفح تانى.";
    }

    private void showLoadError(final WebView v, final String url, int code) {
        try {
            if (v != null && v != web) return;
            if (url != null && (url.startsWith("https://fazlaka.home") || url.startsWith("https://fazlaka.search"))) return;
            hideLoadError();
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setBackgroundColor(0xFF061228);
            box.setPadding(dp(26), dp(26), dp(26), dp(26));

            TextView t = new TextView(this);
            t.setText("الصفحه مش راضية تفتح");
            t.setTextSize(19);
            t.setTextColor(0xFFFFFFFF);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            box.addView(t);

            TextView sub = new TextView(this);
            sub.setText(loadErrorText(code));
            sub.setTextSize(13.5f);
            sub.setTextColor(0xFF9DB2D6);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(0, dp(8), 0, dp(18));
            box.addView(sub);

            Button retry = new Button(this);
            retry.setText("حاول تانى");
            retry.setTextSize(14);
            retry.setTextColor(0xFFFFFFFF);
            retry.setBackgroundColor(0xFFC8102E);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
            rp.bottomMargin = dp(8);
            box.addView(retry, rp);
            retry.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    hideLoadError();
                    try {
                        if (v != null) v.reload();
                        else if (web != null) web.reload();
                    } catch (Throwable ignored) {
                    }
                }
            });

            Button other = new Button(this);
            other.setText("افتح فى متصفح تانى");
            other.setTextSize(14);
            other.setTextColor(0xFFDCE6F8);
            other.setBackgroundColor(0xFF0E2A5C);
            box.addView(other, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
            other.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
                    } catch (Throwable e) {
                        toast("مفيش متصفح تانى على الموبايل");
                    }
                }
            });

            holder.setVisibility(View.GONE);
            root.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            errorOverlay = box;
        } catch (Throwable ignored) {
        }
    }

    private void hideLoadError() {
        try {
            if (errorOverlay != null) {
                root.removeView(errorOverlay);
                errorOverlay = null;
            }
            if (holder != null) holder.setVisibility(View.VISIBLE);
        } catch (Throwable ignored) {
        }
    }

    private void recoverDeadTab(WebView v) {
        try {
            int idx = indexOfTab(v);
            String last = "";
            if (idx >= 0) last = String.valueOf(tabs.get(idx)[2]);
            if (idx >= 0) {
                try {
                    v.destroy();
                } catch (Throwable ignored) {
                }
                tabs.remove(idx);
                if (idx < currentTab) currentTab--;
            }
            if (tabs.isEmpty()) {
                currentTab = -1;
                addTab(last.length() > 0 ? last : null);
            } else {
                if (currentTab >= tabs.size()) currentTab = tabs.size() - 1;
                if (currentTab < 0) currentTab = 0;
                holder.removeAllViews();
                WebView w = (WebView) tabs.get(currentTab)[0];
                holder.addView(w, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web = w;
                updateTabButton();
                if (idx >= 0 && last.startsWith("http") && w.getUrl() == null) w.loadUrl(last);
            }
            hideLoadError();
            toast("الصفحه وقعت، فتحناها لك تانى");
        } catch (Throwable ignored) {
        }
    }

    private void checkTabAlive() {
        final WebView w = web;
        if (w == null) return;
        String u = w.getUrl();
        if (u == null || !u.startsWith("http")) return;
        if (u.startsWith("https://fazlaka.home") || u.startsWith("https://fazlaka.search")) return;
        final String url = u;
        final boolean[] answered = new boolean[]{false};
        try {
            w.evaluateJavascript("(function(){try{var b=document.body;if(!b)return 'e';return (b.innerText||'').length>0?'1':'0'}catch(e){return 'e'}})()",
                    new ValueCallback<String>() {
                        public void onReceiveValue(String v) {
                            answered[0] = true;
                            if (v == null || v.contains("\"0\"") || v.contains("\"e\"")) showLoadError(w, url, -1);
                        }
                    });
        } catch (Throwable t) {
            showLoadError(w, url, -1);
            return;
        }
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                if (!answered[0] && web == w) showLoadError(w, url, -1);
            }
        }, 1800);
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) closeIdleTabs();
    }

    private void closeIdleTabs() {
        if (tabs.size() <= 1) return;
        long now = System.currentTimeMillis();
        int closed = 0;
        for (int i = tabs.size() - 1; i >= 0; i--) {
            if (i == currentTab) continue;
            if (tabs.size() - closed <= 2) break;
            long used = now;
            try {
                used = (Long) tabs.get(i)[3];
            } catch (Throwable ignored) {
            }
            if (now - used < 300000L) continue;
            try {
                WebView w = (WebView) tabs.get(i)[0];
                holder.removeView(w);
                try {
                    w.destroy();
                } catch (Throwable ignored) {
                }
                tabs.remove(i);
                if (i < currentTab) currentTab--;
                closed++;
            } catch (Throwable ignored) {
            }
        }
        if (closed > 0) {
            if (currentTab >= tabs.size()) currentTab = tabs.size() - 1;
            holder.removeAllViews();
            web = (WebView) tabs.get(currentTab)[0];
            holder.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            updateTabButton();
            toast("قفلنا " + closed + " تبويب قديم عشان الذاكرة كانت قليلة");
        }
    }

    private int indexOfTab(WebView v) {
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i)[0] == v) return i;
        }
        return -1;
    }

    private void addTab(String url) {
        if (tabs.size() >= 8) {
            toast("الحد الأقصى ٨ تبويبات، اقفل واحد الأول");
            return;
        }
        WebView w = createWebView();
        tabs.add(new Object[]{w, "تبويب جديد", url == null ? "" : url, System.currentTimeMillis()});
        currentTab = tabs.size() - 1;
        holder.removeAllViews();
        holder.addView(w, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web = w;
        if (url == null || url.length() == 0) {
            loadHome();
        } else {
            w.loadUrl(url);
        }
        updateTabButton();
    }

    private void switchTab(int i) {
        if (i < 0 || i >= tabs.size() || i == currentTab) return;
        currentTab = i;
        tabs.get(i)[3] = System.currentTimeMillis();
        hideLoadError();
        holder.removeAllViews();
        WebView w = (WebView) tabs.get(i)[0];
        holder.addView(w, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web = w;
        String url = w.getUrl();
        urlBar.setText(url == null ? "" : url);
        updateStatus();
        updateTabButton();
    }

    private void closeTab(int i) {
        if (i < 0 || i >= tabs.size()) return;
        WebView w = (WebView) tabs.get(i)[0];
        holder.removeView(w);
        try {
            w.destroy();
        } catch (Exception ignored) {
        }
        tabs.remove(i);
        if (tabs.isEmpty()) {
            addTab(null);
            return;
        }
        currentTab = Math.min(i, tabs.size() - 1);
        holder.removeAllViews();
        WebView nw = (WebView) tabs.get(currentTab)[0];
        holder.addView(nw, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web = nw;
        updateTabButton();
    }

    private void updateTabButton() {
        if (tabBtn != null) tabBtn.setText(String.valueOf(tabs.size()));
    }

    private void showTabs() {
        final String[] items = new String[tabs.size()];
        for (int i = 0; i < tabs.size(); i++) {
            String t = String.valueOf(tabs.get(i)[1]);
            String u = String.valueOf(tabs.get(i)[2]);
            if (t.length() == 0) t = u;
            if (t.length() > 42) t = t.substring(0, 42) + "...";
            items[i] = (i == currentTab ? "\u25cf " : "") + t;
        }
        new AlertDialog.Builder(this)
                .setTitle("التبويبات (" + tabs.size() + ")")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        switchTab(which);
                    }
                })
                .setPositiveButton("تبويب جديد", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        addTab(null);
                    }
                })
                .setNeutralButton("إغلاق الحالى", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        if (tabs.size() > 1) closeTab(currentTab);
                        else toast("مش هينفع تقفل آخر تبويب");
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void updateStatus() {
        StringBuilder sb = new StringBuilder();
        if (dataSaver) {
            sb.append("ضغطنا ").append(compressed.get()).append(" صورة");
        } else {
            sb.append("الصور كاملة");
        }
        if (adsBlocked.get() > 0) sb.append(" · منعنا ").append(adsBlocked.get()).append(" إعلان");
        if (firstPaintSec >= 0) sb.append(" · بدء ").append(String.format(Locale.US, "%.1f", firstPaintSec)).append("ث");
        int mem = memPssMb();
        if (mem > 0) sb.append(" · ذاكرة ").append(mem).append("م");
        long used = dataTodayBytes();
        if (used >= 0) sb.append(" · النهاردة ").append(fmtBytes(used));
        status.setText(sb.toString());
    }

    private void initDataCounter() {
        try {
            long now = TrafficStats.getUidRxBytes(Process.myUid());
            if (now < 0) return;
            String today = todayKey();
            String saved = prefs.getString("data_day", "");
            long base = prefs.getLong("data_base", -1);
            if (!today.equals(saved) || base < 0 || now < base) {
                prefs.edit().putString("data_day", today).putLong("data_base", now).apply();
            }
        } catch (Throwable ignored) {
        }
    }

    private String todayKey() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return c.get(java.util.Calendar.YEAR) + "-" + (c.get(java.util.Calendar.MONTH) + 1) + "-" + c.get(java.util.Calendar.DAY_OF_MONTH);
    }

    private long dataTodayBytes() {
        try {
            long now = TrafficStats.getUidRxBytes(Process.myUid());
            if (now < 0) return -1;
            long base = prefs.getLong("data_base", -1);
            if (base < 0 || now < base) {
                initDataCounter();
                base = prefs.getLong("data_base", now);
            }
            return Math.max(0, now - base);
        } catch (Throwable t) {
            return -1;
        }
    }

    private int memPssMb() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            android.os.Debug.MemoryInfo[] mi = am.getProcessMemoryInfo(new int[]{Process.myPid()});
            if (mi == null || mi.length == 0) return -1;
            return mi[0].getTotalPss() / 1024;
        } catch (Throwable t) {
            return -1;
        }
    }

    private String fmtBytes(long b) {
        if (b < 1024) return b + " بايت";
        if (b < 1024 * 1024) return (b / 1024) + " كيلو";
        return String.format(Locale.US, "%.1f", b / (1024.0 * 1024.0)) + " ميجا";
    }

    private void showMoreMenu() {
        String[] items = new String[]{
                "تبويب جديد",
                "الإشارات",
                "أضف إشارة للصفحه",
                "السجل",
                "بحث فى الصفحه",
                "مشاركة الصفحه",
                "مشاركة على واتساب",
                "وضع العرض (غامق/فاتح)",
                "صور كاملة للصفحه",
                "احفظ الصفحه",
                "حفظ الصفحه PDF",
                "صورة من الصفحه",
                "الرئيسية",
                "أرقام التطبيق",
                "محرك البحث",
                "أمر بالصوت",
                "أمر بالكتابة",
                "امسح كود QR"
        };
        new AlertDialog.Builder(this)
                .setTitle("المزيد")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) addTab(null);
                        else if (which == 1) showBookmarks();
                        else if (which == 2) addBookmark();
                        else if (which == 3) showHistory();
                        else if (which == 4) findInPage();
                        else if (which == 5) sharePage();
                        else if (which == 6) shareWhatsApp();
                        else if (which == 7) chooseTheme();
                        else if (which == 8) loadFullImages();
                        else if (which == 9) savePage();
                        else if (which == 10) saveAsPdf();
                        else if (which == 11) capturePage();
                        else if (which == 12) loadHome();
                        else if (which == 13) showNumbers();
                        else if (which == 14) chooseSearchEngine();
                        else if (which == 15) startListening();
                        else if (which == 16) startQrScan();
                        else askTypedCommand();
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showNumbers() {
        long used = dataTodayBytes();
        int mem = memPssMb();
        StringBuilder sb = new StringBuilder();
        sb.append("بدء التطبيق: ").append(firstPaintSec >= 0 ? String.format(Locale.US, "%.2f", firstPaintSec) + " ث" : "—").append("\n");
        sb.append("الذاكرة المستخدمة: ").append(mem > 0 ? mem + " ميجا" : "—").append("\n");
        sb.append("نت النهاردة: ").append(used >= 0 ? fmtBytes(used) : "—").append("\n");
        sb.append("صور مضغوطة فى الصفحه دى: ").append(compressed.get()).append("\n");
        sb.append("حجمها بعد الضغط: ").append(fmtBytes(bytesIn.get())).append("\n");
        sb.append("إعلانات متوقفة فى الصفحه دى: ").append(adsBlocked.get());
        showTextDialog("أرقام فذلكة", sb.toString(), false);
    }

    private void toggleSaver() {
        dataSaver = !dataSaver;
        prefs.edit().putBoolean("data_saver", dataSaver).apply();
        updateSaverBtn();
        web.reload();
        toast(dataSaver ? "الصور هتتحمّل مضغوطة" : "الصور هتتحمّل بحجمها الكامل");
    }

    private void updateSaverBtn() {
        saverBtn.setText(dataSaver ? "توفير النت: شغال" : "توفير النت: مقفول");
        saverBtn.setBackgroundColor(Color.parseColor(dataSaver ? RED : "#1B335C"));
        updateStatus();
    }

    private void loadFullImages() {
        fullImagesForPage = true;
        web.reload();
        toast("بنحمّل الصور بحجمها الكامل للصفحه دى");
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
            searchFazlaka(q);
            return;
        }
        fullImagesForPage = false;
        web.loadUrl(url);
    }

    private void loadHome() {
        urlBar.setText("");
        web.loadDataWithBaseURL("https://fazlaka.home/", homeHtml(), "text/html", "utf-8", null);
    }

    private String homeHtml() {
        return "<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>*{box-sizing:border-box}"
                + "body{margin:0;background:#061228;color:#F2F5FB;font-family:system-ui,-apple-system,'Segoe UI',Tahoma,sans-serif;"
                + "display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:100vh;padding:24px 18px 40px}"
                + ".logo{font-size:46px;font-weight:700;letter-spacing:-1px;margin-bottom:2px}"
                + ".logo span{color:#C8102E}"
                + ".sub{color:#9DB2D6;font-size:13px;margin-bottom:26px;text-align:center}"
                + ".search{display:flex;align-items:center;gap:6px;width:100%;max-width:520px;background:#0E2A5C;"
                + "border:1px solid #1B3A6B;border-radius:26px;padding:5px 12px}"
                + ".search input{flex:1;background:transparent;border:0;outline:0;color:#fff;font-size:16px;padding:11px 4px;min-width:0}"
                + ".search input::placeholder{color:#8FA6CF}"
                + ".ico{background:transparent;border:0;color:#C8D6F0;font-size:19px;padding:6px;line-height:1}"
                + ".grid{display:grid;grid-template-columns:repeat(4,1fr);gap:20px 8px;width:100%;max-width:430px;margin-top:34px}"
                + ".t{display:flex;flex-direction:column;align-items:center;gap:8px;text-decoration:none;color:#C8D6F0;font-size:12px}"
                + ".dot{width:56px;height:56px;border-radius:50%;background:#0E2A5C;border:1px solid #1B3A6B;"
                + "display:flex;align-items:center;justify-content:center;font-size:22px;color:#fff;font-weight:600}"
                + ".hint{margin-top:32px;color:#6E82A8;font-size:12px;text-align:center;line-height:1.9}"
                + "</style></head><body>"
                + "<div class='logo'>فذلكة<span>.</span></div>"
                + "<div class='sub'>أول متصفح مصرى بالذكاء الاصطناعى</div>"
                + "<form class='search' onsubmit='go(event)'>"
                + "<button class='ico' type='submit' aria-label='بحث'>&#128269;</button>"
                + "<input id='q' placeholder='ابحث أو اكتب عنوان' autocomplete='off'>"
                + "<button class='ico' type='button' onclick='mic()' aria-label='بحث بالصوت'>&#127908;</button>"
                + "</form>"
                + "<div class='grid'>"
                + "<a class='t' href='#' onclick='assistant();return false'><span class='dot'>&#10024;</span>فذلكة</a>"
                + "<a class='t' href='https://www.youtube.com'><span class='dot'>ي</span>يوتيوب</a>"
                + "<a class='t' href='https://www.facebook.com'><span class='dot'>ف</span>فيسبوك</a>"
                + "<a class='t' href='https://ar.wikipedia.org'><span class='dot'>و</span>ويكيبيديا</a>"
                + "<a class='t' href='https://www.youm7.com'><span class='dot'>خ</span>الأخبار</a>"
                + "<a class='t' href='https://web.whatsapp.com'><span class='dot'>و</span>واتساب</a>"
                + "<a class='t' href='https://www.amazon.eg'><span class='dot'>أ</span>أمازون</a>"
                + "<a class='t' href='#' onclick='more();return false'><span class='dot'>+</span>المزيد</a>"
                + "</div>"
                + "<div class='hint'>&#10024; اضغط فذلكة فوق لتلخيص الصفحه أو سماعها</div>"
                + "<script>"
                + "function go(e){e.preventDefault();var q=document.getElementById('q').value.trim();if(!q)return;"
                + "if(/^https?:\\/\\//.test(q)){location.href=q;}"
                + "else if(/^[\\w-]+(\\.[\\w-]+)+(\\/.*)?$/.test(q)){location.href='https://'+q;}"
                + "else{console.log('FAZLAKA_CMD:search:'+encodeURIComponent(q));}}"
                + "function mic(){console.log('FAZLAKA_CMD:voice');}"
                + "function assistant(){console.log('FAZLAKA_CMD:assistant');}"
                + "function more(){console.log('FAZLAKA_CMD:more');}"
                + "</script></body></html>";
    }

    // ---------- guards: scam warning + autoplay ----------

    private static final String GUARD_JS =
            "(function(){try{"
                    + "var mobile=__MOBILE__;"
                    + "function fix(){var vs=document.querySelectorAll('video');for(var i=0;i<vs.length;i++){var v=vs[i];"
                    + "if(v.__fz)continue;v.__fz=1;try{v.setAttribute('preload','metadata');"
                    + "if(mobile){v.autoplay=false;v.removeAttribute('autoplay');if(!v.paused)v.pause();}}catch(e){}}}"
                    + "fix();try{new MutationObserver(fix).observe(document.documentElement,{childList:true,subtree:true});}catch(e){}"
                    + "var score=0;var why=[];var card=0,otp=0,pw=0;"
                    + "var ins=document.querySelectorAll('input');"
                    + "for(var i=0;i<ins.length;i++){var el=ins[i];"
                    + "var s=((el.getAttribute('name')||'')+' '+(el.getAttribute('id')||'')+' '+(el.getAttribute('placeholder')||'')+' '"
                    + "+(el.getAttribute('autocomplete')||'')+' '+(el.getAttribute('inputmode')||'')+' '+(el.getAttribute('aria-label')||'')).toLowerCase();"
                    + "if(/card|ccnum|cc-number|cvv|cvc|expiry|securitycode|pan$/.test(s))card++;"
                    + "else if(/otp|one-time|verification|verify|token/.test(s))otp++;"
                    + "if((el.getAttribute('type')||'')==='password')pw++;}"
                    + "var txt=(document.body?document.body.innerText:'').toLowerCase();"
                    + "var lures=['اربح','جائزة','جوايز','مبروك','هدية','استلام الجايزة','بيانات البطاقة','رقم البطاقة','كود التحقق','رمز التحقق','فودافون كاش','اتصالات كاش','انستاباي','تحويل بنكى','تحويل بنكي'];"
                    + "var hits=0;for(var i=0;i<lures.length;i++){if(txt.indexOf(lures[i])>=0)hits++;}"
                    + "var https=location.protocol==='https:';"
                    + "if(card>0&&!https){score+=3;why.push('بتطلب بيانات بطاقة على صفحه مش مؤمنه');}"
                    + "else if(card>0){score+=1;}"
                    + "if(otp>0&&(card>0||pw>0)){score+=1;why.push('بتطلب كود تحقق');}"
                    + "if(hits>=3){score+=2;why.push('فيها كلام إغراء زى الجوايز والفلوس');}"
                    + "else if(hits>=1&&card>0){score+=1;}"
                    + "if(!https&&(pw>0||otp>0)){score+=1;}"
                    + "console.log('FAZLAKA_RISK:'+JSON.stringify({s:score,w:why.join('، ')}));"
                    + "}catch(e){}})()";

    private void injectGuards() {
        mobileData = isMobileData();
        try {
            String js = GUARD_JS.replace("__MOBILE__", mobileData ? "true" : "false");
            web.evaluateJavascript(js, null);
        } catch (Exception ignored) {
        }
    }

    private void handleRisk(String json) {
        try {
            JSONObject o = new JSONObject(json);
            int s = o.optInt("s", 0);
            String w = o.optString("w", "");
            int urlScore = urlRisk(pageHost);
            if (urlScore >= 2) {
                w = w.length() == 0 ? "الموقع ده بيشبه موقع معروف بس العنوان مختلف" : w + " · والعنوان بيشبه موقع معروف";
            }
            int total = s + urlScore;
            if (total >= 3) {
                riskText.setText("⚠ الصفحه دى مشبوهة: " + (w.length() == 0 ? "فيها علامات نصب" : w)
                        + ". متكتبش بيانات بطاقة ولا كود تحقق.");
                riskBanner.setVisibility(View.VISIBLE);
            }
        } catch (Exception ignored) {
        }
    }

    private int urlRisk(String host) {
        if (host == null || host.length() == 0) return 0;
        String h = host.toLowerCase(Locale.US);
        for (int i = 0; i < BRANDS.length; i++) {
            String brand = BRANDS[i][0];
            String legit = BRANDS[i][1];
            if (h.contains(brand) && !h.equals(legit) && !h.endsWith("." + legit)) {
                return 2;
            }
        }
        return 0;
    }

    // ---------- Fazlaka search ----------

    private static final String DDG_URL = "https://html.duckduckgo.com/html/?q=";
    private static final String BING_URL = "https://www.bing.com/search?setlang=ar&q=";

    private String searchDirectUrl(String q) {
        String enc = android.net.Uri.encode(q);
        if ("bing".equals(searchEngine)) return "https://www.bing.com/search?setlang=ar&q=" + enc;
        return "https://duckduckgo.com/?q=" + enc;
    }

    private void chooseSearchEngine() {
        final String[] names = new String[]{"فذلكة (افتراضى)", "DuckDuckGo مباشر", "Bing مباشر"};
        int current = "ddg".equals(searchEngine) ? 1 : ("bing".equals(searchEngine) ? 2 : 0);
        new AlertDialog.Builder(this)
                .setTitle("محرك البحث")
                .setSingleChoiceItems(names, current, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        searchEngine = which == 1 ? "ddg" : (which == 2 ? "bing" : "fazlaka");
                        prefs.edit().putString("search_engine", searchEngine).apply();
                        d.dismiss();
                        toast("اتغيّر محرك البحث");
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void searchFazlaka(final String query) {
        if (query == null || query.trim().length() == 0) return;
        final String q = query.trim();
        if (!"fazlaka".equals(searchEngine)) {
            web.loadUrl(searchDirectUrl(q));
            return;
        }
        toast("بندوّر على: " + q);
        new Thread(new Runnable() {
            public void run() {
                final ArrayList<String[]> results = new ArrayList<String[]>();
                final String source = fetchResults(q, results);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (results.isEmpty()) {
                            web.loadUrl(searchDirectUrl(q));
                            toast("بحث فذلكة مش متاح دلوقتى، فتحنا محرك البحث");
                            return;
                        }
                        web.loadDataWithBaseURL("https://fazlaka.search/", resultsHtml(q, results, source), "text/html", "utf-8", null);
                        urlBar.setText("");
                        status.setText("نتائج فذلكة · " + results.size() + " نتيجة");
                    }
                });
            }
        }).start();
    }

    private String fetchResults(String q, ArrayList<String[]> out) {
        String enc = android.net.Uri.encode(q);
        String html = httpGetText(DDG_URL + enc, 900000, 8000);
        if (html != null && parseDdg(html, out)) return "DuckDuckGo";
        out.clear();
        html = httpGetText(BING_URL + enc, 1200000, 8000);
        if (html != null && parseBing(html, out)) return "Bing";
        out.clear();
        return "";
    }

    private String httpGetText(String urlStr, int maxBytes, int timeoutMs) {
        HttpURLConnection c = null;
        try {
            URL u = new URL(urlStr);
            c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(timeoutMs);
            c.setReadTimeout(timeoutMs);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36");
            c.setRequestProperty("Accept-Language", "ar,en;q=0.8");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            int total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > maxBytes) {
                    in.close();
                    return null;
                }
                out.write(buf, 0, n);
            }
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private boolean parseDdg(String html, ArrayList<String[]> out) {
        if (html.indexOf("anomaly") >= 0 && html.indexOf("result__a") < 0) return false;
        try {
            java.util.regex.Pattern pt = java.util.regex.Pattern.compile(
                    "<a[^>]*class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Pattern ps = java.util.regex.Pattern.compile(
                    "<a[^>]*class=\"result__snippet\"[^>]*>(.*?)</a>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Matcher mt = pt.matcher(html);
            java.util.regex.Matcher ms = ps.matcher(html);
            ArrayList<String> snippets = new ArrayList<String>();
            while (ms.find() && snippets.size() < 30) snippets.add(clean(ms.group(1)));
            int i = 0;
            while (mt.find() && out.size() < 12) {
                String href = mt.group(1);
                int k = href.indexOf("uddg=");
                if (k >= 0) {
                    String enc = href.substring(k + 5);
                    int amp = enc.indexOf('&');
                    if (amp > 0) enc = enc.substring(0, amp);
                    try {
                        href = android.net.Uri.decode(enc);
                    } catch (Exception ignored) {
                    }
                }
                if (href.startsWith("//")) href = "https:" + href;
                if (!href.startsWith("http")) {
                    i++;
                    continue;
                }
                String title = clean(mt.group(2));
                String snip = i < snippets.size() ? snippets.get(i) : "";
                if (title.length() > 0) out.add(new String[]{title, href, snip});
                i++;
            }
            return !out.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean parseBing(String html, ArrayList<String[]> out) {
        try {
            java.util.regex.Pattern pb = java.util.regex.Pattern.compile("<li class=\"b_algo\".*?</li>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Pattern pt = java.util.regex.Pattern.compile(
                    "<a[^>]*href=\"([^\"]+)\"[^>]*>\\s*<h2[^>]*>(.*?)</h2>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Pattern ps = java.util.regex.Pattern.compile("<p[^>]*>(.*?)</p>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Matcher mb = pb.matcher(html);
            while (mb.find() && out.size() < 12) {
                String block = mb.group();
                java.util.regex.Matcher mt = pt.matcher(block);
                if (!mt.find()) continue;
                String href = mt.group(1);
                if (href.startsWith("/")) href = "https://www.bing.com" + href;
                if (!href.startsWith("http")) continue;
                String title = clean(mt.group(2));
                String snip = "";
                java.util.regex.Matcher ms = ps.matcher(block);
                if (ms.find()) snip = clean(ms.group(1));
                if (title.length() > 0) out.add(new String[]{title, href, snip});
            }
            return !out.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    private String clean(String s) {
        if (s == null) return "";
        String t = s.replaceAll("<[^>]*>", " ");
        t = t.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " ")
                .replace("&#x27;", "'").replace("&hellip;", "...");
        return t.replaceAll("\\s+", " ").trim();
    }

    private String hostOf(String url) {
        try {
            String h = android.net.Uri.parse(url).getHost();
            if (h == null) return "";
            if (h.startsWith("www.")) h = h.substring(4);
            return h;
        } catch (Exception e) {
            return "";
        }
    }

    private String resultsHtml(String q, ArrayList<String[]> results, String source) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'>")
                .append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
                .append("<style>body{margin:0;background:#061228;color:#F2F5FB;font-family:system-ui,-apple-system,'Segoe UI',Tahoma,sans-serif;padding:14px 14px 40px}")
                .append(".q{display:flex;align-items:center;gap:8px;background:#0E2A5C;border:1px solid #1B3A6B;border-radius:24px;padding:6px 14px;margin-bottom:6px}")
                .append(".q input{flex:1;background:transparent;border:0;outline:0;color:#fff;font-size:15px;padding:8px 2px;min-width:0}")
                .append(".brand{color:#C8102E;font-weight:700;font-size:14px}")
                .append(".meta{color:#6E82A8;font-size:12px;margin:10px 4px 14px}")
                .append(".r{display:block;text-decoration:none;background:#0A1633;border:1px solid #12224A;border-radius:14px;padding:12px 14px;margin-bottom:10px}")
                .append(".t{color:#EAF1FF;font-size:15px;font-weight:600;line-height:1.6;margin-bottom:4px}")
                .append(".u{color:#7FB2FF;font-size:12px;margin-bottom:6px}")
                .append(".s{color:#9DB2D6;font-size:13px;line-height:1.8}")
                .append(".foot{color:#5C6E90;font-size:11px;text-align:center;margin-top:18px;line-height:1.8}")
                .append("</style></head><body>")
                .append("<form class='q' onsubmit='s(event)'><span class='brand'>فذلكة</span>")
                .append("<input id='q' value='").append(escapeHtml(q)).append("' autocomplete='off'>")
                .append("</form>")
                .append("<div class='meta'>").append(results.size()).append(" نتيجة · من ").append(source).append("</div>");
        for (int i = 0; i < results.size(); i++) {
            String[] r = results.get(i);
            sb.append("<a class='r' href='").append(escapeHtml(r[1])).append("'>")
                    .append("<div class='t'>").append(escapeHtml(r[0])).append("</div>")
                    .append("<div class='u'>").append(escapeHtml(hostOf(r[1]))).append("</div>");
            if (r[2] != null && r[2].length() > 0) {
                sb.append("<div class='s'>").append(escapeHtml(r[2])).append("</div>");
            }
            sb.append("</a>");
        }
        sb.append("<div class='foot'>بحث فذلكة · النتائج من ").append(source).append("</div>")
                .append("<script>function s(e){e.preventDefault();var v=document.getElementById('q').value.trim();")
                .append("if(v)console.log('FAZLAKA_CMD:search:'+encodeURIComponent(v));}</script>")
                .append("</body></html>");
        return sb.toString();
    }

    // ---------- summary ----------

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
                showTextDialog("ملخص الصفحه", sum, true);
            }
        });
    }

    private void showTextDialog(String title, String text, final boolean allowAsk) {
        ScrollView sc = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        tv.setLineSpacing(dp(4), 1f);
        tv.setPadding(dp(16), dp(8), dp(16), dp(8));
        sc.addView(tv);
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(title);
        b.setView(sc);
        b.setPositiveButton("اسمع", new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface d, int w) { speak(tv.getText().toString()); }
        });
        if (allowAsk) {
            b.setNeutralButton("اسأل عن الصفحه", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int w) { askAboutPage(); }
            });
        }
        b.setNegativeButton("إغلاق", null);
        b.show();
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
                        String a = Summarizer.answer(pageText, input.getText().toString());
                        showTextDialog("من نص الصفحه", a, false);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void openAssistant() {
        String[] items = new String[]{
                "اشرحلى بالعامية",
                "اسمع ملخص صوتى",
                "اسأل عن الصفحه",
                "ملخص سريع من غير نت",
                "اسمع الصفحه",
                "أمر بالصوت",
                "أمر بالكتابة"
        };
        new AlertDialog.Builder(this)
                .setTitle("مساعد فذلكة")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) aiExplain(false);
                        else if (which == 1) aiExplain(true);
                        else if (which == 2) aiAskFlow();
                        else if (which == 3) summarize();
                        else if (which == 4) readPageAloud();
                        else if (which == 5) startListening();
                        else askTypedCommand();
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void askFlow() {
        toast("بجهّز الصفحه...");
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
                    toast("الصفحة فيها نص قليل");
                    return;
                }
                askAboutPage();
            }
        });
    }

    // ---------- assistant (remote model) ----------

    private void aiExplain(final boolean speakIt) {
        aiWithText("summarize", "", speakIt);
    }

    private void aiAskFlow() {
        final EditText input = new EditText(this);
        input.setHint("اسأل أى حاجة عن الصفحه");
        input.setTextSize(15);
        new AlertDialog.Builder(this)
                .setTitle("اسأل عن الصفحه")
                .setView(input)
                .setPositiveButton("اسأل", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String q = input.getText().toString().trim();
                        if (q.length() > 0) aiWithText("ask", q, false);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void aiWithText(final String mode, final String question, final boolean speakIt) {
        if (!prefs.getBoolean("ai_notice", false)) {
            new AlertDialog.Builder(this)
                    .setTitle("مساعد فذلكة")
                    .setMessage("عشان المساعد يجاوبك، بيبعت نص الصفحه اللى انت فيها لخدمة الذكاء الاصطناعى على النت. "
                            + "متبعتش صفحات فيها حاجة عايزها تفضل على الموبايل.")
                    .setPositiveButton("موافق", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            prefs.edit().putBoolean("ai_notice", true).apply();
                            aiWithText(mode, question, speakIt);
                        }
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
            return;
        }
        toast("بجهّز الصفحه...");
        web.evaluateJavascript(EXTRACT_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                String text = "";
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    text = o.optString("text", "");
                    pageTitle = o.optString("title", "");
                } catch (Exception e) {
                    text = "";
                }
                pageText = text;
                String page = text == null ? "" : text.trim();
                if (page.length() > 12000) page = page.substring(0, 12000);
                if (page.length() < 40) {
                    toast("الصفحة فيها نص قليل");
                    return;
                }
                aiCallAndShow(mode, question, page, speakIt);
            }
        });
    }

    private void showAiThinking() {
        try {
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setMessage("بيفكر...");
            b.setCancelable(false);
            aiThinking = b.create();
            aiThinking.show();
        } catch (Throwable ignored) {
        }
    }

    private void hideAiThinking() {
        try {
            if (aiThinking != null && aiThinking.isShowing()) aiThinking.dismiss();
        } catch (Throwable ignored) {
        }
        aiThinking = null;
    }

    private void aiCallAndShow(final String mode, final String question, final String page, final boolean speakIt) {
        showAiThinking();
        new Thread(new Runnable() {
            public void run() {
                final String[] res = aiCall(mode, question, page);
                runOnUiThread(new Runnable() {
                    public void run() {
                        hideAiThinking();
                        if (res[0] == null) {
                            toast(res[1]);
                            if ("summarize".equals(mode)) {
                                String local = Summarizer.summarize(page, pageTitle, 4);
                                showTextDialog("ملخص سريع (من غير نت)", local, true);
                            }
                            return;
                        }
                        if (speakIt) speak(res[0]);
                        showAiAnswer(res[0]);
                    }
                });
            }
        }).start();
    }

    private void showAiAnswer(String answer) {
        String clean = answer.replace("**", "");
        showTextDialog("مساعد فذلكة", clean, false);
    }

    private boolean hasArabic(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) return true;
        }
        return false;
    }

    private String readAllText(InputStream in) {
        if (in == null) return "";
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    private String[] aiCall(String mode, String question, String page) {
        String lastErr = "مساعد فذلكة مش متاح دلوقتى";
        for (int attempt = 0; attempt < 2; attempt++) {
            HttpURLConnection c = null;
            try {
                JSONObject body = new JSONObject();
                body.put("mode", mode == null ? "ask" : mode);
                String q = question == null ? "" : question;
                if (q.length() > 2000) q = q.substring(0, 2000);
                body.put("q", q);
                if (page != null && page.length() > 0) body.put("page_text", page);
                URL u = new URL(AI_URL);
                c = (HttpURLConnection) u.openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(15000);
                c.setReadTimeout(70000);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                c.setRequestProperty("x-app-token", AI_TOKEN);
                java.io.OutputStream os = c.getOutputStream();
                os.write(body.toString().getBytes("UTF-8"));
                os.close();
                int code = c.getResponseCode();
                InputStream in = (code >= 200 && code < 300) ? c.getInputStream() : c.getErrorStream();
                String resp = readAllText(in);
                if (code >= 200 && code < 300) {
                    JSONObject o = new JSONObject(resp);
                    String ans = o.optString("answer", "");
                    if (ans.trim().length() > 0) return new String[]{ans.trim(), null};
                    lastErr = "مساعد فذلكة رجع رد فاضى، جرّب تانى";
                } else {
                    String ar = null;
                    try {
                        JSONObject o = new JSONObject(resp);
                        String[] keys = new String[]{"message", "msg", "ar", "arabic", "error_message"};
                        for (int k = 0; k < keys.length; k++) {
                            String v = o.optString(keys[k], "");
                            if (v.length() > 0 && hasArabic(v)) {
                                ar = v;
                                break;
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    if (ar != null) return new String[]{null, ar};
                    if (code == 401) return new String[]{null, "مفتاح المساعد مش مضبوط"};
                    if (code == 429) return new String[]{null, "المساعد وصل حده النهاردة، جرّب تانى بكره"};
                    if (code == 400) return new String[]{null, "الطلب مش مفهوم، جرّب تانى"};
                    if (attempt == 0 && code >= 500) {
                        lastErr = "مساعد فذلكة مش متاح دلوقتى";
                        continue;
                    }
                    return new String[]{null, "مساعد فذلكة مش متاح دلوقتى"};
                }
            } catch (Throwable t) {
                lastErr = "مساعد فذلكة مش متاح دلوقتى، اتأكد من النت";
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return new String[]{null, lastErr};
    }

    // ---------- reader mode ----------

    private static final String READER_JS =
            "(function(){try{"
                    + "function weight(el){var ps=el.querySelectorAll('p');var t=0;for(var i=0;i<ps.length;i++){t+=ps[i].innerText.length;}"
                    + "return t-el.querySelectorAll('a').length*12-el.querySelectorAll('nav,aside,form').length*40;}"
                    + "var cands=[].slice.call(document.querySelectorAll('article,main,[role=main],div,section'));"
                    + "var best=document.body,bs=0;"
                    + "for(var i=0;i<cands.length;i++){var el=cands[i];if(el.querySelectorAll('p').length<3)continue;"
                    + "var s=weight(el);if(s>bs){bs=s;best=el;}}"
                    + "var c=best.cloneNode(true);"
                    + "var junk=c.querySelectorAll('script,style,nav,aside,form,iframe,footer,header,button,input,select,textarea,video,audio,noscript,svg');"
                    + "for(var k=0;k<junk.length;k++){if(junk[k].parentNode)junk[k].parentNode.removeChild(junk[k]);}"
                    + "var imgs=c.querySelectorAll('img');"
                    + "for(var m=0;m<imgs.length;m++){var src=imgs[m].getAttribute('src');"
                    + "if(src){try{imgs[m].setAttribute('src',new URL(src,location.href).href);}catch(e){}}"
                    + "imgs[m].removeAttribute('srcset');imgs[m].removeAttribute('loading');}"
                    + "var h1=document.querySelector('h1');"
                    + "var title=((h1&&h1.innerText)||document.title||'').trim().slice(0,200);"
                    + "return JSON.stringify({title:title,url:location.href,html:c.innerHTML.slice(0,400000)});"
                    + "}catch(e){return JSON.stringify({title:'',url:'',html:'',err:''+e});}})()";

    private void readerMode() {
        toast("بجهّز وضع القراءة...");
        web.evaluateJavascript(READER_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    String html = o.optString("html", "");
                    String title = o.optString("title", "");
                    if (html.length() < 200) {
                        toast("مفيش مقال فى الصفحه دى");
                        return;
                    }
                    readerUrl = o.optString("url", "");
                    web.loadDataWithBaseURL(readerUrl, readerHtml(title, html), "text/html", "utf-8", null);
                    status.setText("وضع القراءة — اضغط رجوع فى الموبايل للصفحه الأصلية");
                } catch (Exception e) {
                    toast("مفيش مقال فى الصفحه دى");
                }
            }
        });
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String readerHtml(String title, String body) {
        return "<!DOCTYPE html><html lang='ar' dir='auto'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>body{margin:0;padding:18px 16px 60px;background:#FBF8F3;color:#16181A;"
                + "font-family:system-ui,-apple-system,'Segoe UI',Tahoma,sans-serif;font-size:19px;line-height:1.95}"
                + "h1{font-size:25px;line-height:1.5;margin:0 0 14px}h2,h3{line-height:1.5}"
                + "img{max-width:100%;height:auto;border-radius:10px;margin:12px 0}"
                + "p{margin:0 0 16px}a{color:#A3122B}"
                + "blockquote{border-inline-start:4px solid #C8102E;margin:16px 0;padding:4px 14px;color:#3A3F42}"
                + "figure{margin:16px 0}figcaption{font-size:14px;color:#5A6266}"
                + ".src{font-size:13px;color:#6A7276;margin-top:26px;border-top:1px solid #E3DCD2;padding-top:10px}"
                + "</style></head><body><h1>" + escapeHtml(title) + "</h1>" + body
                + "<div class='src'>وضع القراءة — فذلكة</div></body></html>";
    }

    // ---------- offline save ----------

    private static final String SAVE_JS =
            "(function(){try{"
                    + "var css='';try{for(var i=0;i<document.styleSheets.length;i++){var ss=document.styleSheets[i];"
                    + "try{var r=ss.cssRules;if(!r)continue;for(var j=0;j<r.length;j++){css+=r[j].cssText+'\\n';}}catch(e){}}}catch(e){}"
                    + "var c=document.documentElement.cloneNode(true);"
                    + "var drop=c.querySelectorAll('script,noscript,iframe,video,audio,source,svg');"
                    + "for(var k=0;k<drop.length;k++){if(drop[k].parentNode)drop[k].parentNode.removeChild(drop[k]);}"
                    + "var imgs=c.querySelectorAll('img');"
                    + "for(var m=0;m<imgs.length;m++){imgs[m].removeAttribute('src');imgs[m].removeAttribute('srcset');}"
                    + "var t=(document.title||'').replace(/</g,'');"
                    + "var html='<!DOCTYPE html><html dir=\"rtl\"><head><meta charset=\"utf-8\">"
                    + "<title>'+t+'</title>"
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
            byte[] buf = new byte[8192];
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
        if (title.length() == 0) title = f.getName();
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

    // ---------- automatic offline copy ----------

    private void autoSaveLater() {
        final int tick = ++autoSaveTick;
        ui.postDelayed(new Runnable() {
            public void run() {
                if (tick != autoSaveTick) return;
                try {
                    web.evaluateJavascript(EXTRACT_JS, new android.webkit.ValueCallback<String>() {
                        public void onReceiveValue(String val) {
                            String url = "";
                            try {
                                String raw = new JSONArray("[" + val + "]").getString(0);
                                JSONObject o = new JSONObject(raw);
                                String text = o.optString("text", "");
                                url = o.optString("url", "");
                                if (text.length() < 900 || text.length() > 150000) return;
                                if (!url.startsWith("http") || url.startsWith("https://fazlaka.home")) return;
                            } catch (Exception e) {
                                return;
                            }
                            final String keepUrl = url;
                            try {
                                web.evaluateJavascript(SAVE_JS, new android.webkit.ValueCallback<String>() {
                                    public void onReceiveValue(String v2) {
                                        try {
                                            String raw2 = new JSONArray("[" + v2 + "]").getString(0);
                                            JSONObject o2 = new JSONObject(raw2);
                                            String html = o2.optString("html", "");
                                            if (html.length() < 500) return;
                                            File dir = new File(getFilesDir(), "offline");
                                            if (!dir.exists()) dir.mkdirs();
                                            File f = new File(dir, "a" + System.currentTimeMillis() + ".html");
                                            FileOutputStream fos = new FileOutputStream(f);
                                            OutputStreamWriter w = new OutputStreamWriter(fos, "UTF-8");
                                            w.write(html);
                                            w.close();
                                            pruneSaved(dir, 40);
                                        } catch (Exception ignored) {
                                        }
                                    }
                                });
                            } catch (Exception ignored) {
                            }
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }, 2500);
    }

    private void pruneSaved(File dir, int keep) {
        File[] files = dir.listFiles();
        if (files == null || files.length <= keep) return;
        List<File> list = new ArrayList<File>(Arrays.asList(files));
        Collections.sort(list, new Comparator<File>() {
            public int compare(File a, File b) { return Long.compare(b.lastModified(), a.lastModified()); }
        });
        for (int i = keep; i < list.size(); i++) {
            try {
                list.get(i).delete();
            } catch (Exception ignored) {
            }
        }
    }

    private void readPageAloud() {
        toast("بقرا الصفحه...");
        web.evaluateJavascript(EXTRACT_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    String text = o.optString("text", "");
                    pageText = text;
                    pageTitle = o.optString("title", "");
                    if (text == null || text.trim().length() < 60) {
                        toast("مفيش نص فى الصفحه دى");
                        return;
                    }
                    String flat = text.replaceAll("\\s+", " ").trim();
                    if (flat.length() > 2600) flat = flat.substring(0, 2600);
                    speak(flat);
                } catch (Exception e) {
                    toast("مقدرتش اقرا الصفحه");
                }
            }
        });
    }

    // ---------- voice ----------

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

        if (n.contains("ملخص") || n.contains("لخص")) {
            summarize();
            return;
        }
        if (n.contains("اسم") || n.contains("اقرا الصفحه") || n.contains("اقرا الصفحه") || n.contains("قولى الصفحه")) {
            readPageAloud();
            return;
        }
        if (n.contains("قارئ") || n.contains("قراءه")) {
            readerMode();
            return;
        }
        if (n.contains("صور")) {
            loadFullImages();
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
            searchFazlaka(q);
            return;
        }
        if (n.startsWith("افتح") || n.startsWith("روح") || n.startsWith("خش") || n.startsWith("ادخل")) {
            String target = n.replaceFirst("^(افتح|روح|خش|ادخل)(\\s+على|\\s+الى)?", "").trim();
            goTo(siteUrl(target));
            return;
        }
        searchFazlaka(cmd);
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
        if (name.contains("اخبار")) return "https://www.youm7.com";
        String latin = name.replaceAll("[^a-zA-Z0-9]", "");
        if (latin.length() >= 3) return "https://" + latin + ".com";
        return "https://duckduckgo.com/?q=" + android.net.Uri.encode(name);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == REQ_CAM) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) {
                startQrScan();
            } else {
                toast("من غير إذن الكاميرا مش هقدر أمسح الكود");
            }
            return;
        }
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
        } else if (tabs.size() > 1) {
            closeTab(currentTab);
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

class QrActivity extends Activity implements android.view.SurfaceHolder.Callback {

    private android.hardware.Camera camera;
    private android.view.SurfaceView surface;
    private final java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile boolean busy = false;
    private volatile boolean done = false;
    private final com.google.zxing.MultiFormatReader reader = new com.google.zxing.MultiFormatReader();

    private int dpx(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#061228"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        surface = new android.view.SurfaceView(this);
        root.addView(surface, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView hint = new TextView(this);
        hint.setText("وجّه الكاميرا ناحية الكود، وهيتفتح لوحده");
        hint.setTextColor(Color.WHITE);
        hint.setTextSize(15);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dpx(16), dpx(18), dpx(16), dpx(22));
        root.addView(hint, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        surface.getHolder().addCallback(this);

        java.util.Map<com.google.zxing.DecodeHintType, Object> hints = new java.util.HashMap<com.google.zxing.DecodeHintType, Object>();
        hints.put(com.google.zxing.DecodeHintType.POSSIBLE_FORMATS,
                java.util.Collections.singletonList(com.google.zxing.BarcodeFormat.QR_CODE));
        hints.put(com.google.zxing.DecodeHintType.TRY_HARDER, Boolean.TRUE);
        reader.setHints(hints);
    }

    public void surfaceCreated(android.view.SurfaceHolder holder) {
        openCamera(holder);
    }

    public void surfaceChanged(android.view.SurfaceHolder holder, int format, int w, int h) {
    }

    public void surfaceDestroyed(android.view.SurfaceHolder holder) {
        closeCamera();
    }

    private void openCamera(android.view.SurfaceHolder holder) {
        try {
            camera = android.hardware.Camera.open();
            android.hardware.Camera.Parameters p = camera.getParameters();
            p.setPreviewFormat(android.graphics.ImageFormat.NV21);
            java.util.List<android.hardware.Camera.Size> sizes = p.getSupportedPreviewSizes();
            android.hardware.Camera.Size best = null;
            for (int i = 0; i < sizes.size(); i++) {
                android.hardware.Camera.Size sz = sizes.get(i);
                if (sz.width <= 1280 && sz.height <= 1280) {
                    if (best == null || sz.width * sz.height > best.width * best.height) best = sz;
                }
            }
            if (best != null) p.setPreviewSize(best.width, best.height);
            p.setFocusMode(android.hardware.Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            camera.setParameters(p);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(new android.hardware.Camera.PreviewCallback() {
                public void onPreviewFrame(final byte[] data, final android.hardware.Camera cam) {
                    if (busy || done || data == null) return;
                    busy = true;
                    final android.hardware.Camera.Size sz = cam.getParameters().getPreviewSize();
                    pool.execute(new Runnable() {
                        public void run() {
                            try {
                                com.google.zxing.PlanarYUVLuminanceSource src = new com.google.zxing.PlanarYUVLuminanceSource(
                                        data, sz.width, sz.height, 0, 0, sz.width, sz.height, false);
                                com.google.zxing.BinaryBitmap bmp = new com.google.zxing.BinaryBitmap(
                                        new com.google.zxing.common.HybridBinarizer(src));
                                com.google.zxing.Result r = reader.decodeWithState(bmp);
                                if (r != null && r.getText() != null && r.getText().length() > 0) {
                                    done = true;
                                    finishWith(r.getText());
                                }
                            } catch (Throwable ignored) {
                            } finally {
                                busy = false;
                            }
                        }
                    });
                }

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.os.Handler;
import android.os.Looper;
import android.content.ComponentCallbacks2;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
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
    private static final int REQ_CAM = 102;
    private static final int REQ_QR = 201;
    private static final String GREEN = "#0A1B3D";
    private static final String DARK = "#061228";
    private static final String FIELD = "#0E2A5C";
    private static final String RED = "#C8102E";
    private static final String MUTED = "#9DB2D6";
    private static final String TINY_PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR4nGNgAAIAAAUAAXpeqz8AAAAASUVORK5CYII=";
    private static final String PROXY = "https://wsrv.nl/";

    private static final String[] AD_HOSTS = {
            "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
            "googletagservices.com", "adnxs.com", "adsrvr.org", "criteo.com", "criteo.net", "taboola.com",
            "outbrain.com", "rubiconproject.com", "pubmatic.com", "openx.net", "smartadserver.com",
            "33across.com", "moatads.com", "scorecardresearch.com", "quantserve.com", "amazon-adsystem.com",
            "adcolony.com", "applovin.com", "inmobi.com", "chartboost.com", "mopub.com", "adform.net",
            "ads.yahoo.com", "advertising.com", "serving-sys.com", "zedo.com", "revcontent.com",
            "mgid.com", "propellerads.com", "popads.net", "adsterra.com", "clickadu.com", "exoclick.com",
            "juicyads.com", "trafficjunky.com", "onclickads.net", "adcash.com", "hilltopads.net",
            "connect.facebook.net", "analytics.tiktok.com", "ads.tiktok.com", "bat.bing.com"
    };

    private static final String[][] BRANDS = {
            {"vodafone", "vodafone.com.eg"},
            {"etisalat", "etisalat.eg"},
            {"orange", "orange.eg"},
            {"instapay", "instapay.com.eg"},
            {"insta pay", "instapay.com.eg"},
            {"nbe", "nbe.com.eg"},
            {"banquemisr", "banquemisr.com"},
            {"cib", "cibeg.com"},
            {"qnb", "qnbalahli.com"},
            {"fawry", "fawry.com"},
            {"paypal", "paypal.com"},
            {"visa", "visa.com"},
            {"mastercard", "mastercard.com"},
            {"facebook", "facebook.com"},
            {"whatsapp", "whatsapp.com"},
            {"telegram", "telegram.org"},
            {"google", "google.com"},
            {"microsoft", "microsoft.com"},
            {"apple", "apple.com"},
            {"netflix", "netflix.com"}
    };

    private WebView web;
    private LinearLayout holder;
    private final ArrayList<Object[]> tabs = new ArrayList<Object[]>();
    private int currentTab = -1;
    private String theme = "auto";
    private LinearLayout headerBar;
    private LinearLayout chipBar;
    private EditText urlBar;
    private TextView status;
    private Button saverBtn;
    private Button tabBtn;
    private LinearLayout root;
    private LinearLayout riskBanner;
    private TextView riskText;
    private SharedPreferences prefs;

    private View errorOverlay;
    private boolean dataSaver = true;
    private boolean fullImagesForPage = false;
    private final AtomicInteger compressed = new AtomicInteger(0);
    private final AtomicInteger adsBlocked = new AtomicInteger(0);
    private final AtomicInteger bytesIn = new AtomicInteger(0);
    private final AtomicInteger proxyFails = new AtomicInteger(0);
    private volatile long proxyOffUntil = 0;
    private boolean mobileData = false;

    private String pageText = "";
    private String pageTitle = "";
    private String pageHost = "";
    private String readerUrl = "";
    private String searchEngine = "fazlaka";
    private static final String AI_URL = "https://fazlaka-browser-ai.kasemshehata90.workers.dev/";
    private static final String AI_TOKEN = "fnwIwI9VFAARTMar8euh3I_rw_UFM3KN";
    private AlertDialog aiThinking;

    private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private long appStartMs = 0;
    private double firstPaintSec = -1;
    private int autoSaveTick = 0;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private SpeechRecognizer sr;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        appStartMs = SystemClock.uptimeMillis();
        prefs = getSharedPreferences("fazlaka", MODE_PRIVATE);
        dataSaver = prefs.getBoolean("data_saver", true);
        searchEngine = prefs.getString("search_engine", "fazlaka");
        theme = prefs.getString("theme", "auto");
        initDataCounter();
        setContentView(buildUi());
        setupTts();
        addTab(null);
        updateSaverBtn();
        applyTheme();
    }

    @Override
    protected void onResume() {
        super.onResume();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                checkTabAlive();
            }
        }, 400);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private View buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor(DARK));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        riskBanner = new LinearLayout(this);
        riskBanner.setOrientation(LinearLayout.VERTICAL);
        riskBanner.setBackgroundColor(Color.parseColor("#7A1B1B"));
        riskBanner.setPadding(dp(12), dp(8), dp(12), dp(8));
        riskText = new TextView(this);
        riskText.setTextColor(Color.WHITE);
        riskText.setTextSize(13);
        riskText.setLineSpacing(dp(2), 1f);
        riskBanner.addView(riskText, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout riskRow = new LinearLayout(this);
        riskRow.setOrientation(LinearLayout.HORIZONTAL);
        Button back = chip("رجوع");
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                riskBanner.setVisibility(View.GONE);
                if (web.canGoBack()) web.goBack();
            }
        });
        Button cont = chip("كمل على مسؤوليتى");
        cont.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { riskBanner.setVisibility(View.GONE); }
        });
        riskRow.addView(back, wrap());
        riskRow.addView(cont, wrap());
        riskBanner.addView(riskRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        riskBanner.setVisibility(View.GONE);
        root.addView(riskBanner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(6), dp(8), dp(4));
        header.setBackgroundColor(Color.parseColor(GREEN));

        urlBar = new EditText(this);
        urlBar.setSingleLine(true);
        urlBar.setHint("عنوان موقع أو كلمة بحث");
        urlBar.setHintTextColor(Color.parseColor(MUTED));
        urlBar.setTextColor(Color.WHITE);
        urlBar.setTextSize(14);
        urlBar.setBackgroundColor(Color.parseColor(FIELD));
        urlBar.setPadding(dp(10), dp(8), dp(10), dp(8));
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
        ulp.setMargins(0, 0, dp(6), 0);
        header.addView(urlBar, ulp);

        Button assistant = chip("\u2728 فذلكة");
        assistant.setTextSize(13);
        assistant.setBackgroundColor(Color.parseColor(RED));
        assistant.setContentDescription("مساعد فذلكة");
        assistant.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openAssistant(); }
        });
        assistant.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { startListening(); return true; }
        });
        header.addView(assistant, wrap());
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(4), dp(6), dp(4));
        bar.setBackgroundColor(Color.parseColor("#08152F"));

        saverBtn = chip("توفير النت");
        saverBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleSaver(); }
        });
        bar.addView(saverBtn, wrap());

        Button readerChip = chip("قارئ");
        readerChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { readerMode(); }
        });
        bar.addView(readerChip, wrap());

        Button savedChip = chip("المحفوظة");
        savedChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showSaved(); }
        });
        bar.addView(savedChip, wrap());

        tabBtn = chip("1");
        tabBtn.setTextSize(13);
        tabBtn.setContentDescription("التبويبات");
        tabBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showTabs(); }
        });
        tabBtn.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { addTab(null); return true; }
        });
        bar.addView(tabBtn, wrap());

        Button moreChip = chip("\u22ee");
        moreChip.setTextSize(18);
        moreChip.setContentDescription("المزيد");
        moreChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showMoreMenu(); }
        });
        bar.addView(moreChip, wrap());
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        status = new TextView(this);
        status.setTextColor(Color.parseColor(MUTED));
        status.setTextSize(11);
        status.setPadding(dp(10), dp(3), dp(10), dp(3));
        status.setBackgroundColor(Color.parseColor("#0A1633"));
        root.addView(status, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        root.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        headerBar = header;
        chipBar = bar;

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top;
                int bottom;
                int left;
                int right;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                    top = bars.top;
                    left = bars.left;
                    right = bars.right;
                    bottom = Math.max(bars.bottom, ime.bottom);
                } else {
                    top = insets.getSystemWindowInsetTop();
                    left = insets.getSystemWindowInsetLeft();
                    right = insets.getSystemWindowInsetRight();
                    bottom = insets.getSystemWindowInsetBottom();
                }
                v.setPadding(left, top, right, bottom);
                return insets;
            }
        });
        root.requestApplyInsets();
        return root;
    }

    private Button chip(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor(FIELD));
        b.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        lp.setMargins(0, 0, dp(6), 0);
        b.setLayoutParams(lp);
        return b;
    }

    // ---------- bookmarks, history, find, share, theme ----------

    private void rememberVisit(String url, String title) {
        try {
            if (url == null || !url.startsWith("http")) return;
            if (url.startsWith("https://fazlaka.home") || url.startsWith("https://fazlaka.search")) return;
            int idx = indexOfTab(web);
            if (idx >= 0) tabs.get(idx)[2] = url;
            String line = System.currentTimeMillis() + "||" + (title == null ? "" : title.replace("|", " ")) + "||" + url;
            String old = prefs.getString("history", "");
            StringBuilder sb = new StringBuilder(line);
            int count = 1;
            if (old.length() > 0) {
                String[] rows = old.split("\\n");
                for (String r : rows) {
                    if (count >= 200) break;
                    if (r.contains("||" + url) || r.equals(line)) continue;
                    sb.append("\n").append(r);
                    count++;
                }
            }
            prefs.edit().putString("history", sb.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    private void addBookmark() {
        String url = web == null ? null : web.getUrl();
        if (url == null || !url.startsWith("http")) {
            toast("الصفحه دى مش هينفع تتحفظ فى الإشارات");
            return;
        }
        String title = web.getTitle();
        if (title == null || title.length() == 0) title = url;
        String line = title.replace("|", " ") + "||" + url;
        String old = prefs.getString("bookmarks", "");
        if (old.contains("||" + url)) {
            toast("الصفحه دى متسجلة عندك بالفعل");
            return;
        }
        prefs.edit().putString("bookmarks", old.length() == 0 ? line : old + "\n" + line).apply();
        toast("اتضافت للإشارات");
    }

    private void showBookmarks() {
        String raw = prefs.getString("bookmarks", "");
        if (raw.trim().length() == 0) {
            toast("مفيش إشارات لسه. من ⋮ ← أضف إشارة للصفحه");
            return;
        }
        final String[] rows = raw.split("\\n");
        final String[] labels = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            String[] parts = rows[i].split("\\|\\|");
            labels[i] = parts.length > 0 ? parts[0] : rows[i];
            if (labels[i].length() > 46) labels[i] = labels[i].substring(0, 46) + "...";
        }
        new AlertDialog.Builder(this)
                .setTitle("الإشارات")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        String[] parts = rows[which].split("\\|\\|");
                        String u = parts.length > 1 ? parts[1] : "";
                        if (u.startsWith("http")) addTab(u);
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showHistory() {
        String raw = prefs.getString("history", "");
        if (raw.trim().length() == 0) {
            toast("السجل فاضى");
            return;
        }
        final String[] rows = raw.split("\\n");
        final String[] labels = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            String[] parts = rows[i].split("\\|\\|");
            String t = parts.length > 1 && parts[1].length() > 0 ? parts[1] : (parts.length > 2 ? parts[2] : "");
            if (t.length() > 46) t = t.substring(0, 46) + "...";
            labels[i] = t;
        }
        new AlertDialog.Builder(this)
                .setTitle("السجل")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        String[] parts = rows[which].split("\\|\\|");
                        String u = parts.length > 2 ? parts[2] : "";
                        if (u.startsWith("http")) addTab(u);
                    }
                })
                .setNeutralButton("مسح السجل", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        prefs.edit().putString("history", "").apply();
                        toast("اتمسح السجل");
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void startQrScan() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAM);
            return;
        }
        try {
            startActivityForResult(new Intent(this, QrActivity.class), REQ_QR);
        } catch (Throwable t) {
            toast("مقدرتش أفتح الكاميرا");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_QR || res != RESULT_OK || data == null) return;
        String text = data.getStringExtra("text");
        if (text == null || text.trim().length() == 0) return;
        final String t = text.trim();
        String lower = t.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            addTab(t);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("الكود فيه")
                .setMessage(t)
                .setPositiveButton("بحث عنه", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        searchFazlaka(t);
                    }
                })
                .setNeutralButton("نسخ", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("فذلكة", t));
                            toast("اتنسخ");
                        } catch (Throwable ignored) {
                        }
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void capturePage() {
        try {
            int w = web.getWidth();
            int h = web.getHeight();
            if (w <= 0 || h <= 0) {
                toast("الصفحه لسه بتحمّل");
                return;
            }
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
            web.draw(canvas);
            String name = "fazlaka-" + System.currentTimeMillis();
            String saved = android.provider.MediaStore.Images.Media.insertImage(getContentResolver(), bmp, name, "فذلكة");
            if (saved == null) {
                toast("مقدرتش أحفظ الصورة");
                return;
            }
            android.net.Uri uri = android.net.Uri.parse(saved);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "مشاركة الصورة"));
            toast("اتحفظت فى الصور واتجهزت للمشاركة");
        } catch (Throwable t) {
            toast("مقدرتش أخد صورة من الصفحه");
        }
    }

    private void saveAsPdf() {
        if (web == null || web.getUrl() == null || !web.getUrl().startsWith("http")) {
            toast("مفيش صفحه تتحفظ");
            return;
        }
        try {
            android.print.PrintManager pm = (android.print.PrintManager) getSystemService(PRINT_SERVICE);
            if (pm == null) {
                toast("الطباعة مش متاحة على الموبايل ده");
                return;
            }
            String name = web.getTitle();
            if (name == null || name.length() == 0) name = "فذلكة";
            if (name.length() > 40) name = name.substring(0, 40);
            android.print.PrintDocumentAdapter adapter = web.createPrintDocumentAdapter(name);
            pm.print(name, adapter, new android.print.PrintAttributes.Builder().build());
            toast("اختار \"حفظ كـ PDF\" من نافذة الطباعة");
        } catch (Throwable t) {
            toast("مقدرتش أجهز ملف PDF");
        }
    }

    private void findInPage() {
        final EditText input = new EditText(this);
        input.setHint("اكتب كلمة تدوّر عليها");
        input.setTextSize(15);
        new AlertDialog.Builder(this)
                .setTitle("بحث فى الصفحه")
                .setView(input)
                .setPositiveButton("دوّر", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        web.findAllAsync(input.getText().toString());
                    }
                })
                .setNeutralButton("التالى", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        web.findNext(true);
                    }
                })
                .setNegativeButton("إغلاق", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        web.clearMatches();
                    }
                })
                .show();
    }

    private void sharePage() {
        String url = web == null ? null : web.getUrl();
        if (url == null || !url.startsWith("http")) {
            toast("مفيش صفحه تشاركها");
            return;
        }
        String title = web.getTitle() == null ? url : web.getTitle();
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, title);
        i.putExtra(Intent.EXTRA_TEXT, title + "\n" + url);
        try {
            startActivity(Intent.createChooser(i, "مشاركة الصفحه"));
        } catch (Throwable t) {
            toast("مفيش تطبيق للمشاركة");
        }
    }

    private void shareWhatsApp() {
        String url = web == null ? null : web.getUrl();
        if (url == null || !url.startsWith("http")) {
            toast("مفيش صفحه تشاركها");
            return;
        }
        String title = web.getTitle() == null ? url : web.getTitle();
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, title + "\n" + url);
        i.setPackage("com.whatsapp");
        if (!startExternal(i, "واتساب مش متثبت، هنجيب قائمة المشاركة")) {
            sharePage();
        }
    }

    private void chooseTheme() {
        final String[] names = new String[]{"تلقائى (زى النظام)", "غامق", "فاتح"};
        int current = "dark".equals(theme) ? 1 : ("light".equals(theme) ? 2 : 0);
        new AlertDialog.Builder(this)
                .setTitle("وضع العرض")
                .setSingleChoiceItems(names, current, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        theme = which == 1 ? "dark" : (which == 2 ? "light" : "auto");
                        prefs.edit().putString("theme", theme).apply();
                        d.dismiss();
                        applyTheme();
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private boolean isSystemDark() {
        int mode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private boolean darkNow() {
        return "dark".equals(theme) || ("auto".equals(theme) && isSystemDark());
    }

    private void applyPageTheme(WebView w) {
        try {
            boolean dark = darkNow();
            WebSettings st = w.getSettings();
            if (Build.VERSION.SDK_INT >= 33) {
                st.setAlgorithmicDarkeningAllowed(dark);
            } else if (Build.VERSION.SDK_INT >= 29) {
                st.setForceDark(dark ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
            }
            w.setBackgroundColor(dark ? Color.parseColor("#061228") : Color.WHITE);
        } catch (Throwable ignored) {
        }
    }

    private void applyTheme() {
        for (int i = 0; i < tabs.size(); i++) {
            try {
                applyPageTheme((WebView) tabs.get(i)[0]);
            } catch (Throwable ignored) {
            }
        }
        if (web != null) {
            web.reload();
        }
        toast(darkNow() ? "الوضع الغامق" : "الوضع الفاتح");
    }

    // ---------- external apps ----------

    private boolean handleExternal(String url) {
        if (url == null || url.length() == 0) return false;
        String lower = url.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            String host = "";
            try {
                host = String.valueOf(android.net.Uri.parse(url).getHost());
            } catch (Exception ignored) {
            }
            if (host == null) host = "";
            host = host.toLowerCase(Locale.US);
            if (host.equals("wa.me") || host.endsWith(".wa.me") || host.equals("api.whatsapp.com")) {
                return openInApp(url, "com.whatsapp", "واتساب مش متثبت، بنفتح الصفحه");
            }
            return false;
        }
        if (lower.startsWith("whatsapp:")) {
            if (openInApp(url, "com.whatsapp", "واتساب مش متثبت على الموبايل")) return true;
            return true;
        }
        if (lower.startsWith("tel:")) {
            if (startExternal(new Intent(Intent.ACTION_DIAL, android.net.Uri.parse(url)), "مفيش تطبيق تليفون")) return true;
            return true;
        }
        if (lower.startsWith("sms:") || lower.startsWith("smsto:")) {
            if (startExternal(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)), "مفيش تطبيق رسايل")) return true;
            return true;
        }
        if (lower.startsWith("mailto:")) {
            if (startExternal(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)), "مفيش تطبيق إيميل")) return true;
            return true;
        }
        if (lower.startsWith("intent:")) {
            try {
                Intent i = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                i.setComponent(null);
                i.setSelector(null);
                if (startExternal(i, null)) return true;
                String fallback = null;
                try {
                    fallback = i.getStringExtra("browser_fallback_url");
                } catch (Throwable ignored) {
                }
                if (fallback != null && fallback.startsWith("http")) {
                    web.loadUrl(fallback);
                    return true;
                }
                toast("الرابط ده مش بيفتح على الموبايل");
            } catch (Throwable t) {
                toast("الرابط ده مش بيفتح على الموبايل");
            }
            return true;
        }
        if (lower.contains("://")) {
            try {
                if (startExternal(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)), "الرابط ده مش بيفتح على الموبايل")) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
            toast("الرابط ده مش بيفتح على الموبايل");
            return true;
        }
        return false;
    }

    private boolean openInApp(String url, String pkg, String missingNote) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
            i.setPackage(pkg);
            if (startExternal(i, missingNote)) return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    private boolean startExternal(Intent i, String missingNote) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Throwable t) {
            if (missingNote != null) toast(missingNote);
            return false;
        }
    }

    // ---------- networking ----------

    private boolean isMobileData() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            android.net.Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean isAdHost(String host) {
        if (host == null || host.length() == 0) return false;
        String h = host.toLowerCase(Locale.US);
        for (int i = 0; i < AD_HOSTS.length; i++) {
            if (h.equals(AD_HOSTS[i]) || h.endsWith("." + AD_HOSTS[i])) return true;
        }
        return false;
    }

    private byte[] httpGetBytes(String urlStr, int maxBytes, int timeoutMs) {
        HttpURLConnection c = null;
        try {
            URL u = new URL(urlStr);
            c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(timeoutMs);
            c.setReadTimeout(timeoutMs);
            c.setRequestProperty("User-Agent", "FazlakaBrowser/0.2 (Android)");
            c.setRequestProperty("Accept", "image/webp,image/*,*/*;q=0.8");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            int total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > maxBytes) {
                    in.close();
                    return null;
                }
                out.write(buf, 0, n);
            }
            in.close();
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private byte[] fetchCompressed(String url) {
        String proxied = PROXY + "?url=" + android.net.Uri.encode(url) + "&w=820&q=70&output=webp&we&il";
        byte[] b = httpGetBytes(proxied, 4 * 1024 * 1024, 4500);
        if (b == null || b.length < 120) return null;
        return b;
    }

    private boolean isImageRequest(WebResourceRequest req) {
        String url = req.getUrl() == null ? "" : req.getUrl().toString();
        String accept = "";
        try {
            Map<String, String> h = req.getRequestHeaders();
            if (h != null && h.get("Accept") != null) accept = h.get("Accept");
        } catch (Exception ignored) {
        }
        return accept.contains("image/") || looksLikeImage(url);
    }

    private boolean looksLikeImage(String url) {
        String u = url.toLowerCase(Locale.US);
        int q = u.indexOf('?');
        if (q > 0) u = u.substring(0, q);
        return u.endsWith(".jpg") || u.endsWith(".jpeg") || u.endsWith(".png") || u.endsWith(".gif")
                || u.endsWith(".webp") || u.endsWith(".avif") || u.endsWith(".bmp") || u.endsWith(".svg")
                || u.endsWith(".ico");
    }

    // ---------- web ----------

    private WebView createWebView() {
        WebView w = new WebView(this);
        WebSettings s = w.getSettings();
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
            s.setUserAgentString(s.getUserAgentString() + " FazlakaBrowser/0.3");
        } catch (Exception ignored) {
        }
        applyPageTheme(w);

        w.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                String url = req.getUrl() == null ? "" : req.getUrl().toString();
                String host = req.getUrl() == null || req.getUrl().getHost() == null ? "" : req.getUrl().getHost();
                if (url.startsWith("data:") || url.startsWith("blob:")) return null;
                if (isAdHost(host)) {
                    adsBlocked.incrementAndGet();
                    return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                }
                if (dataSaver && !fullImagesForPage && isImageRequest(req)
                        && System.currentTimeMillis() > proxyOffUntil) {
                    String lower = url.toLowerCase(Locale.US);
                    if (lower.contains("wsrv.nl")) return null;
                    if (lower.endsWith(".svg") || lower.endsWith(".ico")) return null;
                    byte[] img = fetchCompressed(url);
                    if (img != null) {
                        proxyFails.set(0);
                        compressed.incrementAndGet();
                        bytesIn.addAndGet(img.length);
                        return new WebResourceResponse("image/webp", null, new ByteArrayInputStream(img));
                    }
                    if (proxyFails.incrementAndGet() >= 3) {
                        proxyOffUntil = System.currentTimeMillis() + 120000L;
                    }
                }
                return null;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                if (req == null || req.getUrl() == null) return false;
                if (!req.isForMainFrame()) return false;
                return handleExternal(req.getUrl().toString());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handleExternal(url);
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req == null || !req.isForMainFrame()) return;
                String u = req.getUrl() == null ? "" : req.getUrl().toString();
                if (u.startsWith("https://fazlaka.home") || u.startsWith("https://fazlaka.search")) return;
                int code = -1;
                try {
                    code = err == null ? -1 : err.getErrorCode();
                } catch (Throwable ignored) {
                }
                if (code == ERROR_UNKNOWN) return;
                showLoadError(v, u, code);
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                recoverDeadTab(v);
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap fav) {
                int idx = indexOfTab(v);
                if (idx >= 0) tabs.get(idx)[3] = System.currentTimeMillis();
                if (v == web) hideLoadError();
                if (v != web) return;
                fullImagesForPage = false;
                compressed.set(0);
                adsBlocked.set(0);
                bytesIn.set(0);
                if (riskBanner != null) riskBanner.setVisibility(View.GONE);
                if (url != null && url.startsWith("http") && !url.startsWith("https://fazlaka.home")
                        && !url.startsWith("https://fazlaka.search")) {
                    urlBar.setText(url);
                    try {
                        pageHost = android.net.Uri.parse(url).getHost();
                    } catch (Exception e) {
                        pageHost = "";
                    }
                }
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                if (firstPaintSec < 0 && appStartMs > 0) {
                    firstPaintSec = (SystemClock.uptimeMillis() - appStartMs) / 1000.0;
                }
                if (v == web) {
                    updateStatus();
                    injectGuards();
                    autoSaveLater();
                    rememberVisit(url, v.getTitle());
                }
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onReceivedTitle(WebView v, String title) {
                int idx = indexOfTab(v);
                if (idx >= 0 && title != null && title.length() > 0) {
                    tabs.get(idx)[1] = title;
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                try {
                    String msg = m == null ? null : m.message();
                    if (msg != null && msg.startsWith("FAZLAKA_RISK:")) {
                        handleRisk(msg.substring(13));
                    } else if (msg != null && msg.startsWith("FAZLAKA_CMD:")) {
                        String c = msg.substring(12);
                        if (c.equals("voice")) startListening();
                        else if (c.equals("assistant")) openAssistant();
                        else if (c.equals("more")) showMoreMenu();
                        else if (c.startsWith("search:")) {
                            String q = c.substring(7);
                            try {
                                q = android.net.Uri.decode(q);
                            } catch (Exception ignored) {
                            }
                            if (q.trim().length() > 0) searchFazlaka(q.trim());
                        }
                        return true;
                    }
                } catch (Exception ignored) {
                }
                return false;
            }
        });
        return w;
    }

    // ---------- recovery ----------

    private String loadErrorText(int code) {
        if (code == -2 || code == -6) return "النت فصل أو العنوان مش موجود. اتأكد من الشبكة وحاول تانى.";
        if (code == -8) return "الموقع خد وقت طويل ومردش. جرّب تانى أو افتحه فى متصفح تانى.";
        if (code == -1) return "الصفحه وقفت لوحدها، غالباً الذاكرة كانت قليلة. حاول تانى.";
        if (code == -13 || code == -14) return "الموقع رفض يفتح الصفحه دى.";
        return "الصفحه مش راضية تفتح. جرّب تانى أو افتحها فى متصفح تانى.";
    }

    private void showLoadError(final WebView v, final String url, int code) {
        try {
            if (v != null && v != web) return;
            if (url != null && (url.startsWith("https://fazlaka.home") || url.startsWith("https://fazlaka.search"))) return;
            hideLoadError();
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setBackgroundColor(0xFF061228);
            box.setPadding(dp(26), dp(26), dp(26), dp(26));

            TextView t = new TextView(this);
            t.setText("الصفحه مش راضية تفتح");
            t.setTextSize(19);
            t.setTextColor(0xFFFFFFFF);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            box.addView(t);

            TextView sub = new TextView(this);
            sub.setText(loadErrorText(code));
            sub.setTextSize(13.5f);
            sub.setTextColor(0xFF9DB2D6);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(0, dp(8), 0, dp(18));
            box.addView(sub);

            Button retry = new Button(this);
            retry.setText("حاول تانى");
            retry.setTextSize(14);
            retry.setTextColor(0xFFFFFFFF);
            retry.setBackgroundColor(0xFFC8102E);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
            rp.bottomMargin = dp(8);
            box.addView(retry, rp);
            retry.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    hideLoadError();
                    try {
                        if (v != null) v.reload();
                        else if (web != null) web.reload();
                    } catch (Throwable ignored) {
                    }
                }
            });

            Button other = new Button(this);
            other.setText("افتح فى متصفح تانى");
            other.setTextSize(14);
            other.setTextColor(0xFFDCE6F8);
            other.setBackgroundColor(0xFF0E2A5C);
            box.addView(other, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
            other.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
                    } catch (Throwable e) {
                        toast("مفيش متصفح تانى على الموبايل");
                    }
                }
            });

            holder.setVisibility(View.GONE);
            root.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            errorOverlay = box;
        } catch (Throwable ignored) {
        }
    }

    private void hideLoadError() {
        try {
            if (errorOverlay != null) {
                root.removeView(errorOverlay);
                errorOverlay = null;
            }
            if (holder != null) holder.setVisibility(View.VISIBLE);
        } catch (Throwable ignored) {
        }
    }

    private void recoverDeadTab(WebView v) {
        try {
            int idx = indexOfTab(v);
            String last = "";
            if (idx >= 0) last = String.valueOf(tabs.get(idx)[2]);
            if (idx >= 0) {
                try {
                    v.destroy();
                } catch (Throwable ignored) {
                }
                tabs.remove(idx);
                if (idx < currentTab) currentTab--;
            }
            if (tabs.isEmpty()) {
                currentTab = -1;
                addTab(last.length() > 0 ? last : null);
            } else {
                if (currentTab >= tabs.size()) currentTab = tabs.size() - 1;
                if (currentTab < 0) currentTab = 0;
                holder.removeAllViews();
                WebView w = (WebView) tabs.get(currentTab)[0];
                holder.addView(w, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web = w;
                updateTabButton();
                if (idx >= 0 && last.startsWith("http") && w.getUrl() == null) w.loadUrl(last);
            }
            hideLoadError();
            toast("الصفحه وقعت، فتحناها لك تانى");
        } catch (Throwable ignored) {
        }
    }

    private void checkTabAlive() {
        final WebView w = web;
        if (w == null) return;
        String u = w.getUrl();
        if (u == null || !u.startsWith("http")) return;
        if (u.startsWith("https://fazlaka.home") || u.startsWith("https://fazlaka.search")) return;
        final String url = u;
        final boolean[] answered = new boolean[]{false};
        try {
            w.evaluateJavascript("(function(){try{var b=document.body;if(!b)return 'e';return (b.innerText||'').length>0?'1':'0'}catch(e){return 'e'}})()",
                    new ValueCallback<String>() {
                        public void onReceiveValue(String v) {
                            answered[0] = true;
                            if (v == null || v.contains("\"0\"") || v.contains("\"e\"")) showLoadError(w, url, -1);
                        }
                    });
        } catch (Throwable t) {
            showLoadError(w, url, -1);
            return;
        }
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                if (!answered[0] && web == w) showLoadError(w, url, -1);
            }
        }, 1800);
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) closeIdleTabs();
    }

    private void closeIdleTabs() {
        if (tabs.size() <= 1) return;
        long now = System.currentTimeMillis();
        int closed = 0;
        for (int i = tabs.size() - 1; i >= 0; i--) {
            if (i == currentTab) continue;
            if (tabs.size() - closed <= 2) break;
            long used = now;
            try {
                used = (Long) tabs.get(i)[3];
            } catch (Throwable ignored) {
            }
            if (now - used < 300000L) continue;
            try {
                WebView w = (WebView) tabs.get(i)[0];
                holder.removeView(w);
                try {
                    w.destroy();
                } catch (Throwable ignored) {
                }
                tabs.remove(i);
                if (i < currentTab) currentTab--;
                closed++;
            } catch (Throwable ignored) {
            }
        }
        if (closed > 0) {
            if (currentTab >= tabs.size()) currentTab = tabs.size() - 1;
            holder.removeAllViews();
            web = (WebView) tabs.get(currentTab)[0];
            holder.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            updateTabButton();
            toast("قفلنا " + closed + " تبويب قديم عشان الذاكرة كانت قليلة");
        }
    }

    private int indexOfTab(WebView v) {
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i)[0] == v) return i;
        }
        return -1;
    }

    private void addTab(String url) {
        if (tabs.size() >= 8) {
            toast("الحد الأقصى ٨ تبويبات، اقفل واحد الأول");
            return;
        }
        WebView w = createWebView();
        tabs.add(new Object[]{w, "تبويب جديد", url == null ? "" : url, System.currentTimeMillis()});
        currentTab = tabs.size() - 1;
        holder.removeAllViews();
        holder.addView(w, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web = w;
        if (url == null || url.length() == 0) {
            loadHome();
        } else {
            w.loadUrl(url);
        }
        updateTabButton();
    }

    private void switchTab(int i) {
        if (i < 0 || i >= tabs.size() || i == currentTab) return;
        currentTab = i;
        tabs.get(i)[3] = System.currentTimeMillis();
        hideLoadError();
        holder.removeAllViews();
        WebView w = (WebView) tabs.get(i)[0];
        holder.addView(w, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web = w;
        String url = w.getUrl();
        urlBar.setText(url == null ? "" : url);
        updateStatus();
        updateTabButton();
    }

    private void closeTab(int i) {
        if (i < 0 || i >= tabs.size()) return;
        WebView w = (WebView) tabs.get(i)[0];
        holder.removeView(w);
        try {
            w.destroy();
        } catch (Exception ignored) {
        }
        tabs.remove(i);
        if (tabs.isEmpty()) {
            addTab(null);
            return;
        }
        currentTab = Math.min(i, tabs.size() - 1);
        holder.removeAllViews();
        WebView nw = (WebView) tabs.get(currentTab)[0];
        holder.addView(nw, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web = nw;
        updateTabButton();
    }

    private void updateTabButton() {
        if (tabBtn != null) tabBtn.setText(String.valueOf(tabs.size()));
    }

    private void showTabs() {
        final String[] items = new String[tabs.size()];
        for (int i = 0; i < tabs.size(); i++) {
            String t = String.valueOf(tabs.get(i)[1]);
            String u = String.valueOf(tabs.get(i)[2]);
            if (t.length() == 0) t = u;
            if (t.length() > 42) t = t.substring(0, 42) + "...";
            items[i] = (i == currentTab ? "\u25cf " : "") + t;
        }
        new AlertDialog.Builder(this)
                .setTitle("التبويبات (" + tabs.size() + ")")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        switchTab(which);
                    }
                })
                .setPositiveButton("تبويب جديد", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        addTab(null);
                    }
                })
                .setNeutralButton("إغلاق الحالى", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        if (tabs.size() > 1) closeTab(currentTab);
                        else toast("مش هينفع تقفل آخر تبويب");
                    }
                })
                .setNegativeButton("رجوع", null)
                .show();
    }

    private void updateStatus() {
        StringBuilder sb = new StringBuilder();
        if (dataSaver) {
            sb.append("ضغطنا ").append(compressed.get()).append(" صورة");
        } else {
            sb.append("الصور كاملة");
        }
        if (adsBlocked.get() > 0) sb.append(" · منعنا ").append(adsBlocked.get()).append(" إعلان");
        if (firstPaintSec >= 0) sb.append(" · بدء ").append(String.format(Locale.US, "%.1f", firstPaintSec)).append("ث");
        int mem = memPssMb();
        if (mem > 0) sb.append(" · ذاكرة ").append(mem).append("م");
        long used = dataTodayBytes();
        if (used >= 0) sb.append(" · النهاردة ").append(fmtBytes(used));
        status.setText(sb.toString());
    }

    private void initDataCounter() {
        try {
            long now = TrafficStats.getUidRxBytes(Process.myUid());
            if (now < 0) return;
            String today = todayKey();
            String saved = prefs.getString("data_day", "");
            long base = prefs.getLong("data_base", -1);
            if (!today.equals(saved) || base < 0 || now < base) {
                prefs.edit().putString("data_day", today).putLong("data_base", now).apply();
            }
        } catch (Throwable ignored) {
        }
    }

    private String todayKey() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return c.get(java.util.Calendar.YEAR) + "-" + (c.get(java.util.Calendar.MONTH) + 1) + "-" + c.get(java.util.Calendar.DAY_OF_MONTH);
    }

    private long dataTodayBytes() {
        try {
            long now = TrafficStats.getUidRxBytes(Process.myUid());
            if (now < 0) return -1;
            long base = prefs.getLong("data_base", -1);
            if (base < 0 || now < base) {
                initDataCounter();
                base = prefs.getLong("data_base", now);
            }
            return Math.max(0, now - base);
        } catch (Throwable t) {
            return -1;
        }
    }

    private int memPssMb() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            android.os.Debug.MemoryInfo[] mi = am.getProcessMemoryInfo(new int[]{Process.myPid()});
            if (mi == null || mi.length == 0) return -1;
            return mi[0].getTotalPss() / 1024;
        } catch (Throwable t) {
            return -1;
        }
    }

    private String fmtBytes(long b) {
        if (b < 1024) return b + " بايت";
        if (b < 1024 * 1024) return (b / 1024) + " كيلو";
        return String.format(Locale.US, "%.1f", b / (1024.0 * 1024.0)) + " ميجا";
    }

    private void showMoreMenu() {
        String[] items = new String[]{
                "تبويب جديد",
                "الإشارات",
                "أضف إشارة للصفحه",
                "السجل",
                "بحث فى الصفحه",
                "مشاركة الصفحه",
                "مشاركة على واتساب",
                "وضع العرض (غامق/فاتح)",
                "صور كاملة للصفحه",
                "احفظ الصفحه",
                "حفظ الصفحه PDF",
                "صورة من الصفحه",
                "الرئيسية",
                "أرقام التطبيق",
                "محرك البحث",
                "أمر بالصوت",
                "أمر بالكتابة",
                "امسح كود QR"
        };
        new AlertDialog.Builder(this)
                .setTitle("المزيد")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) addTab(null);
                        else if (which == 1) showBookmarks();
                        else if (which == 2) addBookmark();
                        else if (which == 3) showHistory();
                        else if (which == 4) findInPage();
                        else if (which == 5) sharePage();
                        else if (which == 6) shareWhatsApp();
                        else if (which == 7) chooseTheme();
                        else if (which == 8) loadFullImages();
                        else if (which == 9) savePage();
                        else if (which == 10) saveAsPdf();
                        else if (which == 11) capturePage();
                        else if (which == 12) loadHome();
                        else if (which == 13) showNumbers();
                        else if (which == 14) chooseSearchEngine();
                        else if (which == 15) startListening();
                        else if (which == 16) startQrScan();
                        else askTypedCommand();
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showNumbers() {
        long used = dataTodayBytes();
        int mem = memPssMb();
        StringBuilder sb = new StringBuilder();
        sb.append("بدء التطبيق: ").append(firstPaintSec >= 0 ? String.format(Locale.US, "%.2f", firstPaintSec) + " ث" : "—").append("\n");
        sb.append("الذاكرة المستخدمة: ").append(mem > 0 ? mem + " ميجا" : "—").append("\n");
        sb.append("نت النهاردة: ").append(used >= 0 ? fmtBytes(used) : "—").append("\n");
        sb.append("صور مضغوطة فى الصفحه دى: ").append(compressed.get()).append("\n");
        sb.append("حجمها بعد الضغط: ").append(fmtBytes(bytesIn.get())).append("\n");
        sb.append("إعلانات متوقفة فى الصفحه دى: ").append(adsBlocked.get());
        showTextDialog("أرقام فذلكة", sb.toString(), false);
    }

    private void toggleSaver() {
        dataSaver = !dataSaver;
        prefs.edit().putBoolean("data_saver", dataSaver).apply();
        updateSaverBtn();
        web.reload();
        toast(dataSaver ? "الصور هتتحمّل مضغوطة" : "الصور هتتحمّل بحجمها الكامل");
    }

    private void updateSaverBtn() {
        saverBtn.setText(dataSaver ? "توفير النت: شغال" : "توفير النت: مقفول");
        saverBtn.setBackgroundColor(Color.parseColor(dataSaver ? RED : "#1B335C"));
        updateStatus();
    }

    private void loadFullImages() {
        fullImagesForPage = true;
        web.reload();
        toast("بنحمّل الصور بحجمها الكامل للصفحه دى");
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
            searchFazlaka(q);
            return;
        }
        fullImagesForPage = false;
        web.loadUrl(url);
    }

    private void loadHome() {
        urlBar.setText("");
        web.loadDataWithBaseURL("https://fazlaka.home/", homeHtml(), "text/html", "utf-8", null);
    }

    private String homeHtml() {
        return "<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>*{box-sizing:border-box}"
                + "body{margin:0;background:#061228;color:#F2F5FB;font-family:system-ui,-apple-system,'Segoe UI',Tahoma,sans-serif;"
                + "display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:100vh;padding:24px 18px 40px}"
                + ".logo{font-size:46px;font-weight:700;letter-spacing:-1px;margin-bottom:2px}"
                + ".logo span{color:#C8102E}"
                + ".sub{color:#9DB2D6;font-size:13px;margin-bottom:26px;text-align:center}"
                + ".search{display:flex;align-items:center;gap:6px;width:100%;max-width:520px;background:#0E2A5C;"
                + "border:1px solid #1B3A6B;border-radius:26px;padding:5px 12px}"
                + ".search input{flex:1;background:transparent;border:0;outline:0;color:#fff;font-size:16px;padding:11px 4px;min-width:0}"
                + ".search input::placeholder{color:#8FA6CF}"
                + ".ico{background:transparent;border:0;color:#C8D6F0;font-size:19px;padding:6px;line-height:1}"
                + ".grid{display:grid;grid-template-columns:repeat(4,1fr);gap:20px 8px;width:100%;max-width:430px;margin-top:34px}"
                + ".t{display:flex;flex-direction:column;align-items:center;gap:8px;text-decoration:none;color:#C8D6F0;font-size:12px}"
                + ".dot{width:56px;height:56px;border-radius:50%;background:#0E2A5C;border:1px solid #1B3A6B;"
                + "display:flex;align-items:center;justify-content:center;font-size:22px;color:#fff;font-weight:600}"
                + ".hint{margin-top:32px;color:#6E82A8;font-size:12px;text-align:center;line-height:1.9}"
                + "</style></head><body>"
                + "<div class='logo'>فذلكة<span>.</span></div>"
                + "<div class='sub'>أول متصفح مصرى بالذكاء الاصطناعى</div>"
                + "<form class='search' onsubmit='go(event)'>"
                + "<button class='ico' type='submit' aria-label='بحث'>&#128269;</button>"
                + "<input id='q' placeholder='ابحث أو اكتب عنوان' autocomplete='off'>"
                + "<button class='ico' type='button' onclick='mic()' aria-label='بحث بالصوت'>&#127908;</button>"
                + "</form>"
                + "<div class='grid'>"
                + "<a class='t' href='#' onclick='assistant();return false'><span class='dot'>&#10024;</span>فذلكة</a>"
                + "<a class='t' href='https://www.youtube.com'><span class='dot'>ي</span>يوتيوب</a>"
                + "<a class='t' href='https://www.facebook.com'><span class='dot'>ف</span>فيسبوك</a>"
                + "<a class='t' href='https://ar.wikipedia.org'><span class='dot'>و</span>ويكيبيديا</a>"
                + "<a class='t' href='https://www.youm7.com'><span class='dot'>خ</span>الأخبار</a>"
                + "<a class='t' href='https://web.whatsapp.com'><span class='dot'>و</span>واتساب</a>"
                + "<a class='t' href='https://www.amazon.eg'><span class='dot'>أ</span>أمازون</a>"
                + "<a class='t' href='#' onclick='more();return false'><span class='dot'>+</span>المزيد</a>"
                + "</div>"
                + "<div class='hint'>&#10024; اضغط فذلكة فوق لتلخيص الصفحه أو سماعها</div>"
                + "<script>"
                + "function go(e){e.preventDefault();var q=document.getElementById('q').value.trim();if(!q)return;"
                + "if(/^https?:\\/\\//.test(q)){location.href=q;}"
                + "else if(/^[\\w-]+(\\.[\\w-]+)+(\\/.*)?$/.test(q)){location.href='https://'+q;}"
                + "else{console.log('FAZLAKA_CMD:search:'+encodeURIComponent(q));}}"
                + "function mic(){console.log('FAZLAKA_CMD:voice');}"
                + "function assistant(){console.log('FAZLAKA_CMD:assistant');}"
                + "function more(){console.log('FAZLAKA_CMD:more');}"
                + "</script></body></html>";
    }

    // ---------- guards: scam warning + autoplay ----------

    private static final String GUARD_JS =
            "(function(){try{"
                    + "var mobile=__MOBILE__;"
                    + "function fix(){var vs=document.querySelectorAll('video');for(var i=0;i<vs.length;i++){var v=vs[i];"
                    + "if(v.__fz)continue;v.__fz=1;try{v.setAttribute('preload','metadata');"
                    + "if(mobile){v.autoplay=false;v.removeAttribute('autoplay');if(!v.paused)v.pause();}}catch(e){}}}"
                    + "fix();try{new MutationObserver(fix).observe(document.documentElement,{childList:true,subtree:true});}catch(e){}"
                    + "var score=0;var why=[];var card=0,otp=0,pw=0;"
                    + "var ins=document.querySelectorAll('input');"
                    + "for(var i=0;i<ins.length;i++){var el=ins[i];"
                    + "var s=((el.getAttribute('name')||'')+' '+(el.getAttribute('id')||'')+' '+(el.getAttribute('placeholder')||'')+' '"
                    + "+(el.getAttribute('autocomplete')||'')+' '+(el.getAttribute('inputmode')||'')+' '+(el.getAttribute('aria-label')||'')).toLowerCase();"
                    + "if(/card|ccnum|cc-number|cvv|cvc|expiry|securitycode|pan$/.test(s))card++;"
                    + "else if(/otp|one-time|verification|verify|token/.test(s))otp++;"
                    + "if((el.getAttribute('type')||'')==='password')pw++;}"
                    + "var txt=(document.body?document.body.innerText:'').toLowerCase();"
                    + "var lures=['اربح','جائزة','جوايز','مبروك','هدية','استلام الجايزة','بيانات البطاقة','رقم البطاقة','كود التحقق','رمز التحقق','فودافون كاش','اتصالات كاش','انستاباي','تحويل بنكى','تحويل بنكي'];"
                    + "var hits=0;for(var i=0;i<lures.length;i++){if(txt.indexOf(lures[i])>=0)hits++;}"
                    + "var https=location.protocol==='https:';"
                    + "if(card>0&&!https){score+=3;why.push('بتطلب بيانات بطاقة على صفحه مش مؤمنه');}"
                    + "else if(card>0){score+=1;}"
                    + "if(otp>0&&(card>0||pw>0)){score+=1;why.push('بتطلب كود تحقق');}"
                    + "if(hits>=3){score+=2;why.push('فيها كلام إغراء زى الجوايز والفلوس');}"
                    + "else if(hits>=1&&card>0){score+=1;}"
                    + "if(!https&&(pw>0||otp>0)){score+=1;}"
                    + "console.log('FAZLAKA_RISK:'+JSON.stringify({s:score,w:why.join('، ')}));"
                    + "}catch(e){}})()";

    private void injectGuards() {
        mobileData = isMobileData();
        try {
            String js = GUARD_JS.replace("__MOBILE__", mobileData ? "true" : "false");
            web.evaluateJavascript(js, null);
        } catch (Exception ignored) {
        }
    }

    private void handleRisk(String json) {
        try {
            JSONObject o = new JSONObject(json);
            int s = o.optInt("s", 0);
            String w = o.optString("w", "");
            int urlScore = urlRisk(pageHost);
            if (urlScore >= 2) {
                w = w.length() == 0 ? "الموقع ده بيشبه موقع معروف بس العنوان مختلف" : w + " · والعنوان بيشبه موقع معروف";
            }
            int total = s + urlScore;
            if (total >= 3) {
                riskText.setText("⚠ الصفحه دى مشبوهة: " + (w.length() == 0 ? "فيها علامات نصب" : w)
                        + ". متكتبش بيانات بطاقة ولا كود تحقق.");
                riskBanner.setVisibility(View.VISIBLE);
            }
        } catch (Exception ignored) {
        }
    }

    private int urlRisk(String host) {
        if (host == null || host.length() == 0) return 0;
        String h = host.toLowerCase(Locale.US);
        for (int i = 0; i < BRANDS.length; i++) {
            String brand = BRANDS[i][0];
            String legit = BRANDS[i][1];
            if (h.contains(brand) && !h.equals(legit) && !h.endsWith("." + legit)) {
                return 2;
            }
        }
        return 0;
    }

    // ---------- Fazlaka search ----------

    private static final String DDG_URL = "https://html.duckduckgo.com/html/?q=";
    private static final String BING_URL = "https://www.bing.com/search?setlang=ar&q=";

    private String searchDirectUrl(String q) {
        String enc = android.net.Uri.encode(q);
        if ("bing".equals(searchEngine)) return "https://www.bing.com/search?setlang=ar&q=" + enc;
        return "https://duckduckgo.com/?q=" + enc;
    }

    private void chooseSearchEngine() {
        final String[] names = new String[]{"فذلكة (افتراضى)", "DuckDuckGo مباشر", "Bing مباشر"};
        int current = "ddg".equals(searchEngine) ? 1 : ("bing".equals(searchEngine) ? 2 : 0);
        new AlertDialog.Builder(this)
                .setTitle("محرك البحث")
                .setSingleChoiceItems(names, current, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        searchEngine = which == 1 ? "ddg" : (which == 2 ? "bing" : "fazlaka");
                        prefs.edit().putString("search_engine", searchEngine).apply();
                        d.dismiss();
                        toast("اتغيّر محرك البحث");
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void searchFazlaka(final String query) {
        if (query == null || query.trim().length() == 0) return;
        final String q = query.trim();
        if (!"fazlaka".equals(searchEngine)) {
            web.loadUrl(searchDirectUrl(q));
            return;
        }
        toast("بندوّر على: " + q);
        new Thread(new Runnable() {
            public void run() {
                final ArrayList<String[]> results = new ArrayList<String[]>();
                final String source = fetchResults(q, results);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (results.isEmpty()) {
                            web.loadUrl(searchDirectUrl(q));
                            toast("بحث فذلكة مش متاح دلوقتى، فتحنا محرك البحث");
                            return;
                        }
                        web.loadDataWithBaseURL("https://fazlaka.search/", resultsHtml(q, results, source), "text/html", "utf-8", null);
                        urlBar.setText("");
                        status.setText("نتائج فذلكة · " + results.size() + " نتيجة");
                    }
                });
            }
        }).start();
    }

    private String fetchResults(String q, ArrayList<String[]> out) {
        String enc = android.net.Uri.encode(q);
        String html = httpGetText(DDG_URL + enc, 900000, 8000);
        if (html != null && parseDdg(html, out)) return "DuckDuckGo";
        out.clear();
        html = httpGetText(BING_URL + enc, 1200000, 8000);
        if (html != null && parseBing(html, out)) return "Bing";
        out.clear();
        return "";
    }

    private String httpGetText(String urlStr, int maxBytes, int timeoutMs) {
        HttpURLConnection c = null;
        try {
            URL u = new URL(urlStr);
            c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(timeoutMs);
            c.setReadTimeout(timeoutMs);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36");
            c.setRequestProperty("Accept-Language", "ar,en;q=0.8");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            int total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > maxBytes) {
                    in.close();
                    return null;
                }
                out.write(buf, 0, n);
            }
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private boolean parseDdg(String html, ArrayList<String[]> out) {
        if (html.indexOf("anomaly") >= 0 && html.indexOf("result__a") < 0) return false;
        try {
            java.util.regex.Pattern pt = java.util.regex.Pattern.compile(
                    "<a[^>]*class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Pattern ps = java.util.regex.Pattern.compile(
                    "<a[^>]*class=\"result__snippet\"[^>]*>(.*?)</a>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Matcher mt = pt.matcher(html);
            java.util.regex.Matcher ms = ps.matcher(html);
            ArrayList<String> snippets = new ArrayList<String>();
            while (ms.find() && snippets.size() < 30) snippets.add(clean(ms.group(1)));
            int i = 0;
            while (mt.find() && out.size() < 12) {
                String href = mt.group(1);
                int k = href.indexOf("uddg=");
                if (k >= 0) {
                    String enc = href.substring(k + 5);
                    int amp = enc.indexOf('&');
                    if (amp > 0) enc = enc.substring(0, amp);
                    try {
                        href = android.net.Uri.decode(enc);
                    } catch (Exception ignored) {
                    }
                }
                if (href.startsWith("//")) href = "https:" + href;
                if (!href.startsWith("http")) {
                    i++;
                    continue;
                }
                String title = clean(mt.group(2));
                String snip = i < snippets.size() ? snippets.get(i) : "";
                if (title.length() > 0) out.add(new String[]{title, href, snip});
                i++;
            }
            return !out.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean parseBing(String html, ArrayList<String[]> out) {
        try {
            java.util.regex.Pattern pb = java.util.regex.Pattern.compile("<li class=\"b_algo\".*?</li>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Pattern pt = java.util.regex.Pattern.compile(
                    "<a[^>]*href=\"([^\"]+)\"[^>]*>\\s*<h2[^>]*>(.*?)</h2>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Pattern ps = java.util.regex.Pattern.compile("<p[^>]*>(.*?)</p>", java.util.regex.Pattern.DOTALL);
            java.util.regex.Matcher mb = pb.matcher(html);
            while (mb.find() && out.size() < 12) {
                String block = mb.group();
                java.util.regex.Matcher mt = pt.matcher(block);
                if (!mt.find()) continue;
                String href = mt.group(1);
                if (href.startsWith("/")) href = "https://www.bing.com" + href;
                if (!href.startsWith("http")) continue;
                String title = clean(mt.group(2));
                String snip = "";
                java.util.regex.Matcher ms = ps.matcher(block);
                if (ms.find()) snip = clean(ms.group(1));
                if (title.length() > 0) out.add(new String[]{title, href, snip});
            }
            return !out.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    private String clean(String s) {
        if (s == null) return "";
        String t = s.replaceAll("<[^>]*>", " ");
        t = t.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " ")
                .replace("&#x27;", "'").replace("&hellip;", "...");
        return t.replaceAll("\\s+", " ").trim();
    }

    private String hostOf(String url) {
        try {
            String h = android.net.Uri.parse(url).getHost();
            if (h == null) return "";
            if (h.startsWith("www.")) h = h.substring(4);
            return h;
        } catch (Exception e) {
            return "";
        }
    }

    private String resultsHtml(String q, ArrayList<String[]> results, String source) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'>")
                .append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
                .append("<style>body{margin:0;background:#061228;color:#F2F5FB;font-family:system-ui,-apple-system,'Segoe UI',Tahoma,sans-serif;padding:14px 14px 40px}")
                .append(".q{display:flex;align-items:center;gap:8px;background:#0E2A5C;border:1px solid #1B3A6B;border-radius:24px;padding:6px 14px;margin-bottom:6px}")
                .append(".q input{flex:1;background:transparent;border:0;outline:0;color:#fff;font-size:15px;padding:8px 2px;min-width:0}")
                .append(".brand{color:#C8102E;font-weight:700;font-size:14px}")
                .append(".meta{color:#6E82A8;font-size:12px;margin:10px 4px 14px}")
                .append(".r{display:block;text-decoration:none;background:#0A1633;border:1px solid #12224A;border-radius:14px;padding:12px 14px;margin-bottom:10px}")
                .append(".t{color:#EAF1FF;font-size:15px;font-weight:600;line-height:1.6;margin-bottom:4px}")
                .append(".u{color:#7FB2FF;font-size:12px;margin-bottom:6px}")
                .append(".s{color:#9DB2D6;font-size:13px;line-height:1.8}")
                .append(".foot{color:#5C6E90;font-size:11px;text-align:center;margin-top:18px;line-height:1.8}")
                .append("</style></head><body>")
                .append("<form class='q' onsubmit='s(event)'><span class='brand'>فذلكة</span>")
                .append("<input id='q' value='").append(escapeHtml(q)).append("' autocomplete='off'>")
                .append("</form>")
                .append("<div class='meta'>").append(results.size()).append(" نتيجة · من ").append(source).append("</div>");
        for (int i = 0; i < results.size(); i++) {
            String[] r = results.get(i);
            sb.append("<a class='r' href='").append(escapeHtml(r[1])).append("'>")
                    .append("<div class='t'>").append(escapeHtml(r[0])).append("</div>")
                    .append("<div class='u'>").append(escapeHtml(hostOf(r[1]))).append("</div>");
            if (r[2] != null && r[2].length() > 0) {
                sb.append("<div class='s'>").append(escapeHtml(r[2])).append("</div>");
            }
            sb.append("</a>");
        }
        sb.append("<div class='foot'>بحث فذلكة · النتائج من ").append(source).append("</div>")
                .append("<script>function s(e){e.preventDefault();var v=document.getElementById('q').value.trim();")
                .append("if(v)console.log('FAZLAKA_CMD:search:'+encodeURIComponent(v));}</script>")
                .append("</body></html>");
        return sb.toString();
    }

    // ---------- summary ----------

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
                showTextDialog("ملخص الصفحه", sum, true);
            }
        });
    }

    private void showTextDialog(String title, String text, final boolean allowAsk) {
        ScrollView sc = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        tv.setLineSpacing(dp(4), 1f);
        tv.setPadding(dp(16), dp(8), dp(16), dp(8));
        sc.addView(tv);
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(title);
        b.setView(sc);
        b.setPositiveButton("اسمع", new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface d, int w) { speak(tv.getText().toString()); }
        });
        if (allowAsk) {
            b.setNeutralButton("اسأل عن الصفحه", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int w) { askAboutPage(); }
            });
        }
        b.setNegativeButton("إغلاق", null);
        b.show();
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
                        String a = Summarizer.answer(pageText, input.getText().toString());
                        showTextDialog("من نص الصفحه", a, false);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void openAssistant() {
        String[] items = new String[]{
                "اشرحلى بالعامية",
                "اسمع ملخص صوتى",
                "اسأل عن الصفحه",
                "ملخص سريع من غير نت",
                "اسمع الصفحه",
                "أمر بالصوت",
                "أمر بالكتابة"
        };
        new AlertDialog.Builder(this)
                .setTitle("مساعد فذلكة")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) aiExplain(false);
                        else if (which == 1) aiExplain(true);
                        else if (which == 2) aiAskFlow();
                        else if (which == 3) summarize();
                        else if (which == 4) readPageAloud();
                        else if (which == 5) startListening();
                        else askTypedCommand();
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void askFlow() {
        toast("بجهّز الصفحه...");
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
                    toast("الصفحة فيها نص قليل");
                    return;
                }
                askAboutPage();
            }
        });
    }

    // ---------- assistant (remote model) ----------

    private void aiExplain(final boolean speakIt) {
        aiWithText("summarize", "", speakIt);
    }

    private void aiAskFlow() {
        final EditText input = new EditText(this);
        input.setHint("اسأل أى حاجة عن الصفحه");
        input.setTextSize(15);
        new AlertDialog.Builder(this)
                .setTitle("اسأل عن الصفحه")
                .setView(input)
                .setPositiveButton("اسأل", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String q = input.getText().toString().trim();
                        if (q.length() > 0) aiWithText("ask", q, false);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void aiWithText(final String mode, final String question, final boolean speakIt) {
        if (!prefs.getBoolean("ai_notice", false)) {
            new AlertDialog.Builder(this)
                    .setTitle("مساعد فذلكة")
                    .setMessage("عشان المساعد يجاوبك، بيبعت نص الصفحه اللى انت فيها لخدمة الذكاء الاصطناعى على النت. "
                            + "متبعتش صفحات فيها حاجة عايزها تفضل على الموبايل.")
                    .setPositiveButton("موافق", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            prefs.edit().putBoolean("ai_notice", true).apply();
                            aiWithText(mode, question, speakIt);
                        }
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
            return;
        }
        toast("بجهّز الصفحه...");
        web.evaluateJavascript(EXTRACT_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                String text = "";
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    text = o.optString("text", "");
                    pageTitle = o.optString("title", "");
                } catch (Exception e) {
                    text = "";
                }
                pageText = text;
                String page = text == null ? "" : text.trim();
                if (page.length() > 12000) page = page.substring(0, 12000);
                if (page.length() < 40) {
                    toast("الصفحة فيها نص قليل");
                    return;
                }
                aiCallAndShow(mode, question, page, speakIt);
            }
        });
    }

    private void showAiThinking() {
        try {
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setMessage("بيفكر...");
            b.setCancelable(false);
            aiThinking = b.create();
            aiThinking.show();
        } catch (Throwable ignored) {
        }
    }

    private void hideAiThinking() {
        try {
            if (aiThinking != null && aiThinking.isShowing()) aiThinking.dismiss();
        } catch (Throwable ignored) {
        }
        aiThinking = null;
    }

    private void aiCallAndShow(final String mode, final String question, final String page, final boolean speakIt) {
        showAiThinking();
        new Thread(new Runnable() {
            public void run() {
                final String[] res = aiCall(mode, question, page);
                runOnUiThread(new Runnable() {
                    public void run() {
                        hideAiThinking();
                        if (res[0] == null) {
                            toast(res[1]);
                            if ("summarize".equals(mode)) {
                                String local = Summarizer.summarize(page, pageTitle, 4);
                                showTextDialog("ملخص سريع (من غير نت)", local, true);
                            }
                            return;
                        }
                        if (speakIt) speak(res[0]);
                        showAiAnswer(res[0]);
                    }
                });
            }
        }).start();
    }

    private void showAiAnswer(String answer) {
        String clean = answer.replace("**", "");
        showTextDialog("مساعد فذلكة", clean, false);
    }

    private boolean hasArabic(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) return true;
        }
        return false;
    }

    private String readAllText(InputStream in) {
        if (in == null) return "";
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    private String[] aiCall(String mode, String question, String page) {
        String lastErr = "مساعد فذلكة مش متاح دلوقتى";
        for (int attempt = 0; attempt < 2; attempt++) {
            HttpURLConnection c = null;
            try {
                JSONObject body = new JSONObject();
                body.put("mode", mode == null ? "ask" : mode);
                String q = question == null ? "" : question;
                if (q.length() > 2000) q = q.substring(0, 2000);
                body.put("q", q);
                if (page != null && page.length() > 0) body.put("page_text", page);
                URL u = new URL(AI_URL);
                c = (HttpURLConnection) u.openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(15000);
                c.setReadTimeout(70000);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                c.setRequestProperty("x-app-token", AI_TOKEN);
                java.io.OutputStream os = c.getOutputStream();
                os.write(body.toString().getBytes("UTF-8"));
                os.close();
                int code = c.getResponseCode();
                InputStream in = (code >= 200 && code < 300) ? c.getInputStream() : c.getErrorStream();
                String resp = readAllText(in);
                if (code >= 200 && code < 300) {
                    JSONObject o = new JSONObject(resp);
                    String ans = o.optString("answer", "");
                    if (ans.trim().length() > 0) return new String[]{ans.trim(), null};
                    lastErr = "مساعد فذلكة رجع رد فاضى، جرّب تانى";
                } else {
                    String ar = null;
                    try {
                        JSONObject o = new JSONObject(resp);
                        String[] keys = new String[]{"message", "msg", "ar", "arabic", "error_message"};
                        for (int k = 0; k < keys.length; k++) {
                            String v = o.optString(keys[k], "");
                            if (v.length() > 0 && hasArabic(v)) {
                                ar = v;
                                break;
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    if (ar != null) return new String[]{null, ar};
                    if (code == 401) return new String[]{null, "مفتاح المساعد مش مضبوط"};
                    if (code == 429) return new String[]{null, "المساعد وصل حده النهاردة، جرّب تانى بكره"};
                    if (code == 400) return new String[]{null, "الطلب مش مفهوم، جرّب تانى"};
                    if (attempt == 0 && code >= 500) {
                        lastErr = "مساعد فذلكة مش متاح دلوقتى";
                        continue;
                    }
                    return new String[]{null, "مساعد فذلكة مش متاح دلوقتى"};
                }
            } catch (Throwable t) {
                lastErr = "مساعد فذلكة مش متاح دلوقتى، اتأكد من النت";
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return new String[]{null, lastErr};
    }

    // ---------- reader mode ----------

    private static final String READER_JS =
            "(function(){try{"
                    + "function weight(el){var ps=el.querySelectorAll('p');var t=0;for(var i=0;i<ps.length;i++){t+=ps[i].innerText.length;}"
                    + "return t-el.querySelectorAll('a').length*12-el.querySelectorAll('nav,aside,form').length*40;}"
                    + "var cands=[].slice.call(document.querySelectorAll('article,main,[role=main],div,section'));"
                    + "var best=document.body,bs=0;"
                    + "for(var i=0;i<cands.length;i++){var el=cands[i];if(el.querySelectorAll('p').length<3)continue;"
                    + "var s=weight(el);if(s>bs){bs=s;best=el;}}"
                    + "var c=best.cloneNode(true);"
                    + "var junk=c.querySelectorAll('script,style,nav,aside,form,iframe,footer,header,button,input,select,textarea,video,audio,noscript,svg');"
                    + "for(var k=0;k<junk.length;k++){if(junk[k].parentNode)junk[k].parentNode.removeChild(junk[k]);}"
                    + "var imgs=c.querySelectorAll('img');"
                    + "for(var m=0;m<imgs.length;m++){var src=imgs[m].getAttribute('src');"
                    + "if(src){try{imgs[m].setAttribute('src',new URL(src,location.href).href);}catch(e){}}"
                    + "imgs[m].removeAttribute('srcset');imgs[m].removeAttribute('loading');}"
                    + "var h1=document.querySelector('h1');"
                    + "var title=((h1&&h1.innerText)||document.title||'').trim().slice(0,200);"
                    + "return JSON.stringify({title:title,url:location.href,html:c.innerHTML.slice(0,400000)});"
                    + "}catch(e){return JSON.stringify({title:'',url:'',html:'',err:''+e});}})()";

    private void readerMode() {
        toast("بجهّز وضع القراءة...");
        web.evaluateJavascript(READER_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    String html = o.optString("html", "");
                    String title = o.optString("title", "");
                    if (html.length() < 200) {
                        toast("مفيش مقال فى الصفحه دى");
                        return;
                    }
                    readerUrl = o.optString("url", "");
                    web.loadDataWithBaseURL(readerUrl, readerHtml(title, html), "text/html", "utf-8", null);
                    status.setText("وضع القراءة — اضغط رجوع فى الموبايل للصفحه الأصلية");
                } catch (Exception e) {
                    toast("مفيش مقال فى الصفحه دى");
                }
            }
        });
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String readerHtml(String title, String body) {
        return "<!DOCTYPE html><html lang='ar' dir='auto'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>body{margin:0;padding:18px 16px 60px;background:#FBF8F3;color:#16181A;"
                + "font-family:system-ui,-apple-system,'Segoe UI',Tahoma,sans-serif;font-size:19px;line-height:1.95}"
                + "h1{font-size:25px;line-height:1.5;margin:0 0 14px}h2,h3{line-height:1.5}"
                + "img{max-width:100%;height:auto;border-radius:10px;margin:12px 0}"
                + "p{margin:0 0 16px}a{color:#A3122B}"
                + "blockquote{border-inline-start:4px solid #C8102E;margin:16px 0;padding:4px 14px;color:#3A3F42}"
                + "figure{margin:16px 0}figcaption{font-size:14px;color:#5A6266}"
                + ".src{font-size:13px;color:#6A7276;margin-top:26px;border-top:1px solid #E3DCD2;padding-top:10px}"
                + "</style></head><body><h1>" + escapeHtml(title) + "</h1>" + body
                + "<div class='src'>وضع القراءة — فذلكة</div></body></html>";
    }

    // ---------- offline save ----------

    private static final String SAVE_JS =
            "(function(){try{"
                    + "var css='';try{for(var i=0;i<document.styleSheets.length;i++){var ss=document.styleSheets[i];"
                    + "try{var r=ss.cssRules;if(!r)continue;for(var j=0;j<r.length;j++){css+=r[j].cssText+'\\n';}}catch(e){}}}catch(e){}"
                    + "var c=document.documentElement.cloneNode(true);"
                    + "var drop=c.querySelectorAll('script,noscript,iframe,video,audio,source,svg');"
                    + "for(var k=0;k<drop.length;k++){if(drop[k].parentNode)drop[k].parentNode.removeChild(drop[k]);}"
                    + "var imgs=c.querySelectorAll('img');"
                    + "for(var m=0;m<imgs.length;m++){imgs[m].removeAttribute('src');imgs[m].removeAttribute('srcset');}"
                    + "var t=(document.title||'').replace(/</g,'');"
                    + "var html='<!DOCTYPE html><html dir=\"rtl\"><head><meta charset=\"utf-8\">"
                    + "<title>'+t+'</title>"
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
            byte[] buf = new byte[8192];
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
        if (title.length() == 0) title = f.getName();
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

    // ---------- automatic offline copy ----------

    private void autoSaveLater() {
        final int tick = ++autoSaveTick;
        ui.postDelayed(new Runnable() {
            public void run() {
                if (tick != autoSaveTick) return;
                try {
                    web.evaluateJavascript(EXTRACT_JS, new android.webkit.ValueCallback<String>() {
                        public void onReceiveValue(String val) {
                            String url = "";
                            try {
                                String raw = new JSONArray("[" + val + "]").getString(0);
                                JSONObject o = new JSONObject(raw);
                                String text = o.optString("text", "");
                                url = o.optString("url", "");
                                if (text.length() < 900 || text.length() > 150000) return;
                                if (!url.startsWith("http") || url.startsWith("https://fazlaka.home")) return;
                            } catch (Exception e) {
                                return;
                            }
                            final String keepUrl = url;
                            try {
                                web.evaluateJavascript(SAVE_JS, new android.webkit.ValueCallback<String>() {
                                    public void onReceiveValue(String v2) {
                                        try {
                                            String raw2 = new JSONArray("[" + v2 + "]").getString(0);
                                            JSONObject o2 = new JSONObject(raw2);
                                            String html = o2.optString("html", "");
                                            if (html.length() < 500) return;
                                            File dir = new File(getFilesDir(), "offline");
                                            if (!dir.exists()) dir.mkdirs();
                                            File f = new File(dir, "a" + System.currentTimeMillis() + ".html");
                                            FileOutputStream fos = new FileOutputStream(f);
                                            OutputStreamWriter w = new OutputStreamWriter(fos, "UTF-8");
                                            w.write(html);
                                            w.close();
                                            pruneSaved(dir, 40);
                                        } catch (Exception ignored) {
                                        }
                                    }
                                });
                            } catch (Exception ignored) {
                            }
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }, 2500);
    }

    private void pruneSaved(File dir, int keep) {
        File[] files = dir.listFiles();
        if (files == null || files.length <= keep) return;
        List<File> list = new ArrayList<File>(Arrays.asList(files));
        Collections.sort(list, new Comparator<File>() {
            public int compare(File a, File b) { return Long.compare(b.lastModified(), a.lastModified()); }
        });
        for (int i = keep; i < list.size(); i++) {
            try {
                list.get(i).delete();
            } catch (Exception ignored) {
            }
        }
    }

    private void readPageAloud() {
        toast("بقرا الصفحه...");
        web.evaluateJavascript(EXTRACT_JS, new android.webkit.ValueCallback<String>() {
            public void onReceiveValue(String val) {
                try {
                    String raw = new JSONArray("[" + val + "]").getString(0);
                    JSONObject o = new JSONObject(raw);
                    String text = o.optString("text", "");
                    pageText = text;
                    pageTitle = o.optString("title", "");
                    if (text == null || text.trim().length() < 60) {
                        toast("مفيش نص فى الصفحه دى");
                        return;
                    }
                    String flat = text.replaceAll("\\s+", " ").trim();
                    if (flat.length() > 2600) flat = flat.substring(0, 2600);
                    speak(flat);
                } catch (Exception e) {
                    toast("مقدرتش اقرا الصفحه");
                }
            }
        });
    }

    // ---------- voice ----------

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

        if (n.contains("ملخص") || n.contains("لخص")) {
            summarize();
            return;
        }
        if (n.contains("اسم") || n.contains("اقرا الصفحه") || n.contains("اقرا الصفحه") || n.contains("قولى الصفحه")) {
            readPageAloud();
            return;
        }
        if (n.contains("قارئ") || n.contains("قراءه")) {
            readerMode();
            return;
        }
        if (n.contains("صور")) {
            loadFullImages();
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
            searchFazlaka(q);
            return;
        }
        if (n.startsWith("افتح") || n.startsWith("روح") || n.startsWith("خش") || n.startsWith("ادخل")) {
            String target = n.replaceFirst("^(افتح|روح|خش|ادخل)(\\s+على|\\s+الى)?", "").trim();
            goTo(siteUrl(target));
            return;
        }
        searchFazlaka(cmd);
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
        if (name.contains("اخبار")) return "https://www.youm7.com";
        String latin = name.replaceAll("[^a-zA-Z0-9]", "");
        if (latin.length() >= 3) return "https://" + latin + ".com";
        return "https://duckduckgo.com/?q=" + android.net.Uri.encode(name);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == REQ_CAM) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) {
                startQrScan();
            } else {
                toast("من غير إذن الكاميرا مش هقدر أمسح الكود");
            }
            return;
        }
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
        } else if (tabs.size() > 1) {
            closeTab(currentTab);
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

class QrActivity extends Activity implements android.view.SurfaceHolder.Callback {

    private android.hardware.Camera camera;
    private android.view.SurfaceView surface;
    private final java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile boolean busy = false;
    private volatile boolean done = false;
    private final com.google.zxing.MultiFormatReader reader = new com.google.zxing.MultiFormatReader();

    private int dpx(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#061228"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        surface = new android.view.SurfaceView(this);
        root.addView(surface, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView hint = new TextView(this);
        hint.setText("وجّه الكاميرا ناحية الكود، وهيتفتح لوحده");
        hint.setTextColor(Color.WHITE);
        hint.setTextSize(15);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dpx(16), dpx(18), dpx(16), dpx(22));
        root.addView(hint, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        surface.getHolder().addCallback(this);

        java.util.Map<com.google.zxing.DecodeHintType, Object> hints = new java.util.HashMap<com.google.zxing.DecodeHintType, Object>();
        hints.put(com.google.zxing.DecodeHintType.POSSIBLE_FORMATS,
                java.util.Collections.singletonList(com.google.zxing.BarcodeFormat.QR_CODE));
        hints.put(com.google.zxing.DecodeHintType.TRY_HARDER, Boolean.TRUE);
        reader.setHints(hints);
    }

    public void surfaceCreated(android.view.SurfaceHolder holder) {
        openCamera(holder);
    }

    public void surfaceChanged(android.view.SurfaceHolder holder, int format, int w, int h) {
    }

    public void surfaceDestroyed(android.view.SurfaceHolder holder) {
        closeCamera();
    }

    private void openCamera(android.view.SurfaceHolder holder) {
        try {
            camera = android.hardware.Camera.open();
            android.hardware.Camera.Parameters p = camera.getParameters();
            p.setPreviewFormat(android.graphics.ImageFormat.NV21);
            java.util.List<android.hardware.Camera.Size> sizes = p.getSupportedPreviewSizes();
            android.hardware.Camera.Size best = null;
            for (int i = 0; i < sizes.size(); i++) {
                android.hardware.Camera.Size sz = sizes.get(i);
                if (sz.width <= 1280 && sz.height <= 1280) {
                    if (best == null || sz.width * sz.height > best.width * best.height) best = sz;
                }
            }
            if (best != null) p.setPreviewSize(best.width, best.height);
            p.setFocusMode(android.hardware.Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            camera.setParameters(p);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(new android.hardware.Camera.PreviewCallback() {
                public void onPreviewFrame(final byte[] data, final android.hardware.Camera cam) {
                    if (busy || done || data == null) return;
                    busy = true;
                    final android.hardware.Camera.Size sz = cam.getParameters().getPreviewSize();
                    pool.execute(new Runnable() {
                        public void run() {
                            try {
                                com.google.zxing.PlanarYUVLuminanceSource src = new com.google.zxing.PlanarYUVLuminanceSource(
                                        data, sz.width, sz.height, 0, 0, sz.width, sz.height, false);
                                com.google.zxing.BinaryBitmap bmp = new com.google.zxing.BinaryBitmap(
                                        new com.google.zxing.common.HybridBinarizer(src));
                                com.google.zxing.Result r = reader.decodeWithState(bmp);
                                if (r != null && r.getText() != null && r.getText().length() > 0) {
                                    done = true;
                                    finishWith(r.getText());
                                }
                            } catch (Throwable ignored) {
                            } finally {
                                busy = false;
                            }
                        }
                    });
                }
            });
            camera.startPreview();
        } catch (Throwable t) {
            Toast.makeText(this, "مقدرتش أفتح الكاميرا", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void finishWith(final String text) {
        runOnUiThread(new Runnable() {
            public void run() {
                try {
                    closeCamera();
                    Intent out = new Intent();
                    out.putExtra("text", text);
                    setResult(RESULT_OK, out);
                } catch (Throwable ignored) {
                }
                finish();
            }
        });
    }

    private void closeCamera() {
        try {
            if (camera != null) {
                camera.setPreviewCallback(null);
                camera.stopPreview();
                camera.release();
                camera = null;
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        closeCamera();
    }

    @Override
    protected void onDestroy() {
        closeCamera();
        try {
            pool.shutdownNow();
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }
                                                                      }
