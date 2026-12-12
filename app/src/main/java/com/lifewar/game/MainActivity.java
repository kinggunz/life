package com.lifewar.game;
import android.Manifest; import android.app.Activity; import android.content.Intent; import android.content.pm.PackageManager;
import android.graphics.Typeface; import android.graphics.drawable.GradientDrawable; import android.os.*;
import android.view.Gravity; import android.widget.*; import java.util.*;
public class MainActivity extends Activity {
  String[] need() {
    List<String> l = new ArrayList<>(); l.add(Manifest.permission.CAMERA);
    if (Build.VERSION.SDK_INT >= 29) l.add("android.permission.ACTIVITY_RECOGNITION");
    if (Build.VERSION.SDK_INT >= 33) l.add("android.permission.POST_NOTIFICATIONS");
    return l.toArray(new String[0]);
  }
  boolean camOk() { return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED; }
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    float d = getResources().getDisplayMetrics().density;
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER); l.setBackgroundColor(0xFF0B0F14);
    ImageView iv = new ImageView(this); iv.setImageResource(R.drawable.ic_logo);
    l.addView(iv, new LinearLayout.LayoutParams((int)(100*d),(int)(100*d)));
    TextView t = new TextView(this); t.setText("LIFE - WAR"); t.setTextColor(0xFFE53935);
    t.setTextSize(34); t.setTypeface(Typeface.DEFAULT_BOLD); t.setLetterSpacing(0.2f); l.addView(t);
    Button bt = new Button(this); bt.setText("MULAI"); bt.setTextColor(0xFFFFFFFF); bt.setTextSize(22);
    bt.setTypeface(Typeface.DEFAULT_BOLD);
    GradientDrawable g = new GradientDrawable(); g.setColor(0xFFE53935); g.setCornerRadius(40*d); bt.setBackground(g);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int)(220*d),(int)(60*d)); lp.topMargin=(int)(24*d);
    l.addView(bt, lp); setContentView(l);
    requestPermissions(need(), 1);
    bt.setOnClickListener(v -> {
      if (!camOk()) { Toast.makeText(this, "Izin kamera wajib diaktifkan", Toast.LENGTH_SHORT).show(); requestPermissions(need(), 1); return; }
      startActivity(new Intent(this, LoadActivity.class).putExtra("next", "game"));
    });
  }
}
