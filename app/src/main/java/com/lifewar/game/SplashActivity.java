package com.lifewar.game;
import android.app.Activity; import android.content.Intent; import android.graphics.Typeface;
import android.os.Bundle; import android.view.Gravity; import android.widget.*;
public class SplashActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    float d = getResources().getDisplayMetrics().density;
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER); l.setBackgroundColor(0xFF05080C);
    ImageView iv = new ImageView(this); iv.setImageResource(R.drawable.ic_logo);
    l.addView(iv, new LinearLayout.LayoutParams((int)(140*d),(int)(140*d)));
    TextView t = new TextView(this); t.setText("LIFE - WAR"); t.setTextColor(0xFFE53935);
    t.setTextSize(30); t.setTypeface(Typeface.DEFAULT_BOLD); t.setLetterSpacing(0.2f);
    l.addView(t); setContentView(l);
    l.setAlpha(0); l.animate().alpha(1).setDuration(1000).start();
    l.postDelayed(() -> { startActivity(new Intent(this, LoadActivity.class).putExtra("next","main")); finish(); }, 2400);
  }
}
