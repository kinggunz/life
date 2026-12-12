package com.lifewar.game;
import android.content.Context; import android.graphics.*; import android.view.*; import java.util.*;
public class GameView extends View {
  static final float PITCH_SIGN = 1f; // ubah ke -1f jika naik/turun terbalik
  static class Mon { float x, z, hp = 60, t, cd = 1.5f, flash; }
  static class Box { float x, z, s; Box(float x, float z, float s) { this.x = x; this.z = z; this.s = s; } }
  static class Tr { float x1, y1, x2, y2, t = 0.12f; int c; }
  static class Item { int type, idx; float depth; Item(int a, int b, float d) { type = a; idx = b; depth = d; } }
  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); final Path path = new Path(); final Random rnd = new Random();
  final List<Mon> mons = new ArrayList<>(); final List<Box> boxes = new ArrayList<>();
  final List<Tr> trs = new ArrayList<>(); final List<float[]> casings = new ArrayList<>();
  volatile float az, pitch; float px, pz, hp, dmgFlash, recoil, flash, shake, fireCd, reloadT, respawnT, compCd, cpx, cpz, dist, mx, my;
  int ammo, reserve, score, kills; boolean dead, fireHeld; int firePtr = -1;
  long last = System.nanoTime(); float W, H, f, d, time; float[] o = new float[4];
  public GameView(Context c) { super(c); d = c.getResources().getDisplayMetrics().density; reset(); }
  void reset() {
    px = pz = 0; hp = 100; ammo = 12; reserve = 60; score = kills = 0; dead = false; dist = 0; reloadT = 0;
    mons.clear(); boxes.clear(); trs.clear();
    for (int i = 0; i < 6; i++) { double a = rnd.nextDouble() * 6.28, r = 3 + rnd.nextDouble() * 7; boxes.add(new Box((float) (Math.sin(a) * r), (float) (Math.cos(a) * r), 0.8f + rnd.nextFloat() * 0.6f)); }
    for (int i = 0; i < 3; i++) spawn();
  }
  void spawn() { Mon m = new Mon(); double a = rnd.nextDouble() * 6.28, r = 8 + rnd.nextDouble() * 5; m.x = px + (float) (Math.sin(a) * r); m.z = pz + (float) (Math.cos(a) * r); mons.add(m); }
  void step() { px += 0.7f * Math.sin(az); pz += 0.7f * Math.cos(az); dist += 0.7f; }
  void hurt(float a) { hp -= a; dmgFlash = 1; shake = 0.3f; if (hp <= 0) { hp = 0; dead = true; } }
  float norm(float a) { while (a > Math.PI) a -= 6.2832f; while (a < -Math.PI) a += 6.2832f; return a; }
  boolean proj(float x, float z, float[] r) {
    float dx = x - px, dz = z - pz, rel = norm((float) Math.atan2(dx, dz) - az);
    if (Math.abs(rel) > 1.2f) return false;
    float dd = (float) Math.hypot(dx, dz), depth = Math.max(0.4f, dd * (float) Math.cos(rel));
    float hy = H / 2 + f * (float) Math.tan(pitch * PITCH_SIGN);
    r[0] = W / 2 + f * (float) Math.tan(rel); r[2] = f / depth; r[1] = hy + r[2] * 1.5f; r[3] = depth; return true;
  }
  boolean covered() {
    Mon n = null; float bd = 1e9f;
    for (Mon m : mons) { float q = (float) Math.hypot(m.x - px, m.z - pz); if (q < bd) { bd = q; n = m; } }
    if (n == null) return false;
    for (Box b : boxes) {
      float bx = b.x - px, bz = b.z - pz, bl = (float) Math.hypot(bx, bz);
      if (bl > 2.4f || bl > bd) continue;
      float mx2 = n.x - px, mz2 = n.z - pz;
      if ((bx * mx2 + bz * mz2) / (bl * bd + 0.001f) > 0.5f) return true;
    }
    return false;
  }
  void reload() { if (reloadT <= 0 && ammo < 12 && reserve > 0) reloadT = 1.3f; }
  void shoot() {
    if (fireCd > 0 || reloadT > 0 || dead) return;
    if (ammo <= 0) { reload(); return; }
    ammo--; fireCd = 0.18f; recoil = 1; flash = 1; shake = Math.max(shake, 0.1f);
    casings.add(new float[]{mx + 12 * d, my + 20 * d, 250 + rnd.nextInt(200), -400 - rnd.nextInt(150), 1});
    Mon best = null; float bd = 1e9f, tx = W / 2, ty = H / 2; float[] r = new float[4];
    for (Mon m : mons) {
      if (!proj(m.x, m.z, r)) continue;
      if (Math.abs(r[0] - W / 2) < 0.45f * r[2] && H / 2 < r[1] && H / 2 > r[1] - 1.0f * r[2] && r[3] < bd) { bd = r[3]; best = m; ty = r[1] - 0.5f * r[2]; tx = r[0]; }
    }
    Tr t = new Tr(); t.x1 = mx; t.y1 = my; t.x2 = tx; t.y2 = ty; t.c = 0xFFFFE082; trs.add(t);
    if (best != null) { best.hp -= 25; best.flash = 1; }
    cleanup();
  }
  void cleanup() {
    for (Iterator<Mon> it = mons.iterator(); it.hasNext(); ) { Mon m = it.next(); if (m.hp <= 0) { it.remove(); score += 10; kills++; reserve += 4; } }
  }
  void update(float dt) {
    time += dt; fireCd -= dt; recoil = Math.max(0, recoil - dt * 6); flash = Math.max(0, flash - dt * 12);
    dmgFlash = Math.max(0, dmgFlash - dt * 2); shake = Math.max(0, shake - dt);
    if (reloadT > 0) { reloadT -= dt; if (reloadT <= 0) { int n = Math.min(12 - ammo, reserve); ammo += n; reserve -= n; } }
    for (Iterator<Tr> it = trs.iterator(); it.hasNext(); ) { Tr t = it.next(); t.t -= dt; if (t.t <= 0) it.remove(); }
    for (Iterator<float[]> it = casings.iterator(); it.hasNext(); ) { float[] c = it.next(); c[0] += c[2] * dt; c[1] += c[3] * dt; c[3] += 1500 * dt; c[4] -= dt * 1.5f; if (c[4] <= 0) it.remove(); }
    if (dead) return;
    if (fireHeld) shoot();
    boolean cov = covered();
    for (Mon m : mons) {
      float dx = px - m.x, dz = pz - m.z, dd = (float) Math.hypot(dx, dz) + 0.001f; m.t += dt;
      if (dd > 2.5f) { float sp = 0.9f * dt, w = (float) Math.cos(m.t * 2) * 0.3f * dt; m.x += dx / dd * sp + dz / dd * w; m.z += dz / dd * sp - dx / dd * w; }
      m.cd -= dt; if (dd < 7 && m.cd <= 0) { m.cd = 1.6f; hurt(cov ? 1 : 6); }
      m.flash = Math.max(0, m.flash - dt * 5);
    }
    if (mons.size() < Math.min(8, 3 + kills / 4)) { respawnT -= dt; if (respawnT <= 0) { spawn(); respawnT = 2.5f; } }
    // monster kecil milik kita (companion)
    float fx = (float) Math.sin(az), fz = (float) Math.cos(az);
    cpx = px - fx * 1.0f + fz * 1.3f; cpz = pz - fz * 1.0f - fx * 1.3f; compCd -= dt;
    if (compCd <= 0) {
      Mon n = null; float bd = 12;
      for (Mon m : mons) { float q = (float) Math.hypot(m.x - cpx, m.z - cpz); if (q < bd) { bd = q; n = m; } }
      if (n != null) {
        compCd = 1.4f; n.hp -= 20; n.flash = 1; float[] a = new float[4], b = new float[4];
        if (proj(cpx, cpz, a) && proj(n.x, n.z, b)) { Tr t = new Tr(); t.x1 = a[0]; t.y1 = a[1] - 0.3f * a[2]; t.x2 = b[0]; t.y2 = b[1] - 0.5f * b[2]; t.c = 0xFF69F0AE; t.t = 0.25f; trs.add(t); }
        cleanup();
      }
    }
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
    int a = e.getActionMasked(), i = e.getActionIndex();
    if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
      if (dead) { reset(); return true; }
      float x = e.getX(i), y = e.getY(i);
      if (Math.hypot(x - (W - 250 * d), y - (H - 80 * d)) < 50 * d) reload();
      else { fireHeld = true; firePtr = e.getPointerId(i); }
    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL || (a == MotionEvent.ACTION_POINTER_UP && e.getPointerId(i) == firePtr)) { fireHeld = false; firePtr = -1; }
    return true;
  }
  @Override protected void onDraw(Canvas c) {
    W = getWidth(); H = getHeight(); f = W * 0.78f;
    long n = System.nanoTime(); float dt = Math.min(0.05f, (n - last) / 1e9f); last = n; update(dt);
    c.save(); if (shake > 0) c.translate((rnd.nextFloat() - .5f) * shake * 40, (rnd.nextFloat() - .5f) * shake * 40);
    List<Item> items = new ArrayList<>(); float[] r = new float[4];
    for (int i = 0; i < boxes.size(); i++) if (proj(boxes.get(i).x, boxes.get(i).z, r)) items.add(new Item(0, i, r[3]));
    for (int i = 0; i < mons.size(); i++) if (proj(mons.get(i).x, mons.get(i).z, r)) items.add(new Item(1, i, r[3]));
    if (proj(cpx, cpz, r)) items.add(new Item(2, 0, r[3]));
    Collections.sort(items, (a, b) -> Float.compare(b.depth, a.depth));
    for (Item it : items) {
      if (it.type == 0) { Box b = boxes.get(it.idx); proj(b.x, b.z, r); drawBox(c, r[0], r[1], r[2] * b.s); }
      else if (it.type == 1) { Mon m = mons.get(it.idx); proj(m.x, m.z, r); drawMon(c, m, r[0], r[1], r[2]); }
      else { proj(cpx, cpz, r); drawPet(c, r[0], r[1] - (float) Math.sin(time * 4) * 0.1f * r[2], r[2]); }
    }
    p.setStyle(Paint.Style.STROKE);
    for (Tr t : trs) { p.setColor(t.c); p.setStrokeWidth(4 * d); c.drawLine(t.x1, t.y1, t.x2, t.y2, p); }
    p.setStyle(Paint.Style.FILL); p.setColor(0xFFB8860B);
    for (float[] k : casings) c.drawRect(k[0], k[1], k[0] + 7 * d, k[1] + 3 * d, p);
    drawGun(c); c.restore();
    drawHud(c);
    postInvalidateOnAnimation();
  }
  void drawBox(Canvas c, float x, float gy, float s) {
    float w = s, o2 = s * 0.25f;
    p.setStyle(Paint.Style.FILL); p.setColor(0xFF8D6E63); c.drawRect(x - w / 2, gy - s, x + w / 2, gy, p);
    p.setColor(0xFFBCAAA4); path.reset(); path.moveTo(x - w / 2, gy - s); path.lineTo(x - w / 2 + o2, gy - s - o2); path.lineTo(x + w / 2 + o2, gy - s - o2); path.lineTo(x + w / 2, gy - s); path.close(); c.drawPath(path, p);
    p.setColor(0xFF5D4037); path.reset(); path.moveTo(x + w / 2, gy - s); path.lineTo(x + w / 2 + o2, gy - s - o2); path.lineTo(x + w / 2 + o2, gy - o2); path.lineTo(x + w / 2, gy); path.close(); c.drawPath(path, p);
    p.setStyle(Paint.Style.STROKE); p.setColor(0xFF3E2723); p.setStrokeWidth(Math.max(1, s * 0.04f));
    c.drawRect(x - w / 2, gy - s, x + w / 2, gy, p); c.drawLine(x - w / 2, gy - s, x + w / 2, gy, p); c.drawLine(x + w / 2, gy - s, x - w / 2, gy, p);
  }
  void drawMon(Canvas c, Mon m, float x, float gy, float s) {
    float h = s, w = s * 0.8f; int body = m.flash > 0 ? 0xFFFFFFFF : 0xFF7B1FA2, horn = m.flash > 0 ? 0xFFFFFFFF : 0xFF4A148C;
    p.setStyle(Paint.Style.FILL); p.setColor(body); c.drawOval(x - w / 2, gy - h, x + w / 2, gy - h * 0.05f, p);
    c.drawOval(x - w * 0.35f, gy - h * 0.12f, x - w * 0.05f, gy, p); c.drawOval(x + w * 0.05f, gy - h * 0.12f, x + w * 0.35f, gy, p);
    p.setColor(horn);
    for (int sg = -1; sg <= 1; sg += 2) { path.reset(); path.moveTo(x + sg * w * 0.4f, gy - h * 0.85f); path.lineTo(x + sg * w * 0.55f, gy - h * 1.15f); path.lineTo(x + sg * w * 0.15f, gy - h * 0.95f); path.close(); c.drawPath(path, p); }
    p.setColor(0xFFFFEB3B); c.drawCircle(x - w * 0.18f, gy - h * 0.65f, w * 0.1f, p); c.drawCircle(x + w * 0.18f, gy - h * 0.65f, w * 0.1f, p);
    p.setColor(0xFF000000); c.drawCircle(x - w * 0.18f, gy - h * 0.65f, w * 0.04f, p); c.drawCircle(x + w * 0.18f, gy - h * 0.65f, w * 0.04f, p);
    p.setColor(0xFF1A0000); c.drawRect(x - w * 0.22f, gy - h * 0.42f, x + w * 0.22f, gy - h * 0.3f, p);
    p.setColor(0xFFFFFFFF); for (int i = -1; i <= 1; i++) c.drawRect(x + i * w * 0.12f - w * 0.03f, gy - h * 0.42f, x + i * w * 0.12f + w * 0.03f, gy - h * 0.36f, p);
    p.setColor(0x88000000); c.drawRect(x - w / 2, gy - h * 1.25f, x + w / 2, gy - h * 1.18f, p);
    p.setColor(0xFFE53935); c.drawRect(x - w / 2, gy - h * 1.25f, x - w / 2 + w * Math.max(0, m.hp) / 60f, gy - h * 1.18f, p);
  }
  void drawPet(Canvas c, float x, float gy, float s) {
    float h = s * 0.5f, w = s * 0.4f; p.setStyle(Paint.Style.FILL); p.setColor(0xFF43A047);
    c.drawOval(x - w / 2, gy - h - s * 0.3f, x + w / 2, gy - s * 0.3f, p);
    p.setColor(0xFF2E7D32); c.drawRect(x - w * 0.03f, gy - h - s * 0.45f, x + w * 0.03f, gy - h - s * 0.3f, p);
    p.setColor(0xFFFFFF00); c.drawCircle(x, gy - h - s * 0.47f, w * 0.07f, p);
    p.setColor(0xFFFFFFFF); c.drawCircle(x - w * 0.15f, gy - h * 1.3f - s * 0.3f, w * 0.1f, p); c.drawCircle(x + w * 0.15f, gy - h * 1.3f - s * 0.3f, w * 0.1f, p);
    p.setColor(0xFF000000); c.drawCircle(x - w * 0.15f, gy - h * 1.3f - s * 0.3f, w * 0.04f, p); c.drawCircle(x + w * 0.15f, gy - h * 1.3f - s * 0.3f, w * 0.04f, p);
  }
  void poly(Canvas c, int col, float... v) { path.reset(); path.moveTo(v[0], v[1]); for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]); path.close(); p.setColor(col); c.drawPath(path, p); }
  void drawGun(Canvas c) {
    float u = H / 150f, ax = W * 0.64f, off = recoil * 4 * u;
    if (reloadT > 0) off += 40 * u * (float) Math.sin(Math.PI * (1 - reloadT / 1.3f));
    mx = ax - 7.7f * u; my = H + off - 73.6f * u;
    c.save(); c.translate(ax, H + off); c.rotate(-6); c.scale(u, u); p.setStyle(Paint.Style.FILL);
    p.setShader(new LinearGradient(-17, 0, 17, 0, 0xFFD7A57A, 0xFFB98558, Shader.TileMode.CLAMP));
    poly(c, 0xFFD7A57A, -17, 30, -13, -24, 13, -24, 17, 30); p.setShader(null);
    poly(c, 0xFF2E3B2E, -19, 30, -16, 6, 16, 6, 19, 30);
    poly(c, 0xFF222222, -9, -27, 9, -27, 11, -8, -11, -8);
    p.setColor(0xFFE0A980); c.drawRoundRect(-14, -36, 14, -6, 6, 6, p);
    p.setColor(0xFFB98558); for (int i = 0; i < 4; i++) c.drawRect(-10 + i * 6, -14, -8 + i * 6, -8, p);
    poly(c, 0xFF2B2F33, 8, -38, 3.5f, -72, 3.5f, -66, 9, -31);
    poly(c, 0xFF3A3F45, -8, -38, -3.5f, -72, -3.5f, -66, -9, -31);
    p.setShader(new LinearGradient(0, -72, 0, -38, 0xFF7A8088, 0xFF4A5057, Shader.TileMode.CLAMP));
    poly(c, 0xFF5B6168, -8, -38, 8, -38, 3.5f, -72, -3.5f, -72); p.setShader(null);
    poly(c, 0xFF1E2124, -9, -38, 9, -38, 9, -31, -9, -31);
    p.setColor(0xFF000000); c.drawRect(-1.2f, -52, 1.2f, -44, p); c.drawRect(-1, -75, 1, -71, p); c.drawOval(-2.5f, -74, 2.5f, -71, p);
    p.setColor(0xFF3A3F45); c.drawRect(-6, -40, -4, -38, p); c.drawRect(4, -40, 6, -38, p);
    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.6f); p.setColor(0xFF2A2E33);
    for (int i = 0; i < 5; i++) c.drawLine(-6 + i * 0.3f, -40 - i * 1.6f, 6 - i * 0.3f, -40 - i * 1.6f, p);
    p.setStyle(Paint.Style.FILL); p.setColor(0xFFE0A980);
    c.drawOval(-18, -44, -8, -26, p); c.drawOval(8, -44, 18, -26, p);
    if (flash > 0) {
      path.reset(); for (int i = 0; i < 16; i++) { float a = i * 0.3927f, rr = (i % 2 == 0 ? 16 : 6) * flash; float x = (float) Math.sin(a) * rr, y = -76 - (float) Math.cos(a) * rr; if (i == 0) path.moveTo(x, y); else path.lineTo(x, y); }
      path.close(); p.setColor(0xFFFFB300); c.drawPath(path, p); p.setColor(0xFFFFF59D); c.drawCircle(0, -76, 5 * flash, p);
    }
    c.restore();
  }
  void drawHud(Canvas c) {
    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * d); p.setColor(0xCCFFFFFF);
    c.drawCircle(W / 2, H / 2, 14 * d, p); c.drawLine(W / 2 - 24 * d, H / 2, W / 2 - 6 * d, H / 2, p); c.drawLine(W / 2 + 6 * d, H / 2, W / 2 + 24 * d, H / 2, p);
    c.drawLine(W / 2, H / 2 - 24 * d, W / 2, H / 2 - 6 * d, p); c.drawLine(W / 2, H / 2 + 6 * d, W / 2, H / 2 + 24 * d, p);
    p.setStyle(Paint.Style.FILL); p.setColor(0x88000000); c.drawRoundRect(16 * d, 16 * d, 236 * d, 40 * d, 8 * d, 8 * d, p);
    p.setColor(hp > 35 ? 0xFF43A047 : 0xFFE53935); c.drawRoundRect(18 * d, 18 * d, (18 + 216 * hp / 100f) * d, 38 * d, 6 * d, 6 * d, p);
    p.setColor(0xFFFFFFFF); p.setTextSize(14 * d); p.setTextAlign(Paint.Align.LEFT);
    c.drawText("NYAWA " + (int) hp, 24 * d, 34 * d, p);
    c.drawText("SKOR " + score + "   JARAK " + (int) dist + " m", 16 * d, 62 * d, p);
    for (int i = 0; i < 12; i++) { p.setColor(i < ammo ? 0xFFFFC107 : 0x55FFFFFF); c.drawRoundRect((16 + i * 12) * d, H - 60 * d, (16 + i * 12 + 9) * d, H - 28 * d, 3 * d, 3 * d, p); }
    p.setColor(0xFFFFFFFF); p.setTextSize(18 * d); c.drawText("/ " + reserve, 168 * d, H - 34 * d, p);
    p.setColor(0x88E53935); c.drawCircle(W - 100 * d, H - 100 * d, 55 * d, p); p.setColor(0xFFFFFFFF); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(15 * d); c.drawText("TEMBAK", W - 100 * d, H - 95 * d, p);
    p.setColor(0x88607D8B); c.drawCircle(W - 250 * d, H - 80 * d, 40 * d, p); p.setColor(0xFFFFFFFF); c.drawText("RELOAD", W - 250 * d, H - 75 * d, p);
    float R = 55 * d, rcx = W - 75 * d, rcy = 75 * d, sc = R / 12;
    p.setColor(0x77000000); c.drawCircle(rcx, rcy, R, p); p.setColor(0xFF00E5FF); c.drawCircle(rcx, rcy, 3 * d, p);
    double ca = Math.cos(az), sa = Math.sin(az);
    for (Mon m : mons) { float dx = m.x - px, dz = m.z - pz, rx = (float) (dx * ca - dz * sa), ry = (float) (dx * sa + dz * ca); if (Math.hypot(rx, ry) < 12) { p.setColor(0xFFE53935); c.drawCircle(rcx + rx * sc, rcy - ry * sc, 3 * d, p); } }
    for (Box b : boxes) { float dx = b.x - px, dz = b.z - pz, rx = (float) (dx * ca - dz * sa), ry = (float) (dx * sa + dz * ca); if (Math.hypot(rx, ry) < 12) { p.setColor(0xFF8D6E63); c.drawRect(rcx + rx * sc - 3 * d, rcy - ry * sc - 3 * d, rcx + rx * sc + 3 * d, rcy - ry * sc + 3 * d, p); } }
    p.setTextSize(20 * d); p.setColor(0xFFFFEB3B);
    if (reloadT > 0) c.drawText("MENGISI PELURU...", W / 2, H / 2 + 70 * d, p);
    else if (ammo == 0) c.drawText("PELURU HABIS - RELOAD", W / 2, H / 2 + 70 * d, p);
    if (covered()) { p.setColor(0xFF69F0AE); c.drawText("BERLINDUNG", W / 2, 40 * d, p); }
    if (dmgFlash > 0) { p.setColor(((int) (dmgFlash * 110) << 24) | 0xE53935); c.drawRect(0, 0, W, H, p); }
    if (dead) { p.setColor(0xCC000000); c.drawRect(0, 0, W, H, p); p.setColor(0xFFE53935); p.setTextSize(40 * d); c.drawText("KAMU KALAH", W / 2, H / 2 - 10 * d, p); p.setColor(0xFFFFFFFF); p.setTextSize(18 * d); c.drawText("Skor " + score + " - Sentuh layar untuk main lagi", W / 2, H / 2 + 30 * d, p); }
  }
}
