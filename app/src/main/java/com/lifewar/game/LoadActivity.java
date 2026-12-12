package com.lifewar.game;
import android.app.Activity; import android.content.Intent; import android.content.res.ColorStateList;
import android.graphics.Typeface; import android.os.*; import android.view.Gravity; import android.widget.*;
public class LoadActivity extends Activity {
  int prog = 0;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    float d = getResources().getDisplayMetrics().density;
    final boolean toGame = "game".equals(getIntent().getStringExtra("next"));
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER); l.setBackgroundColor(0xFF05080C);
    TextView t = new TextView(this); t.setText("LIFE - WAR"); t.setTextColor(0xFFE53935);
    t.setTextSize(28); t.setTypeface(Typeface.DEFAULT_BOLD); l.addView(t);
    final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    pb.setMax(100); pb.setProgressTintList(ColorStateList.valueOf(0xFFE53935));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int)(320*d), (int)(12*d)); lp.topMargin=(int)(24*d);
    l.addView(pb, lp);
    final TextView tip = new TextView(this); tip.setTextColor(0xFFBBBBBB); tip.setTextSize(14); tip.setPadding(0,(int)(12*d),0,0);
    l.addView(tip); setContentView(l);
    final String[] tips = toGame ? new String[]{"Menyalakan kamera...","Memuat monster...","Mengisi peluru...","Siap bertempur!"}
                                 : new String[]{"Memuat aset...","Menyiapkan menu...","Hampir selesai..."};
    final Handler h = new Handler(Looper.getMainLooper());
    h.post(new Runnable() { public void run() {
      prog += 2; pb.setProgress(prog); tip.setText(tips[Math.min(tips.length-1, prog*tips.length/101)] + "  " + prog + "%");
      if (prog >= 100) { startActivity(new Intent(LoadActivity.this, toGame ? GameActivity.class : MainActivity.class)); finish(); }
      else h.postDelayed(this, 40);
    }});
  }
}
