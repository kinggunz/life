package com.lifewar.game;
import android.Manifest; import android.app.Activity; import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture; import android.hardware.*; import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap; import android.os.*; import android.util.Size;
import android.view.*; import android.widget.FrameLayout; import java.util.Arrays;
public class GameActivity extends Activity implements SensorEventListener, TextureView.SurfaceTextureListener {
  TextureView tv; GameView gv; SensorManager sm; CameraDevice cam; CameraCaptureSession sess;
  HandlerThread ht; Handler bg; boolean hasStep; long lastStep; float sx, sy;
  float[] R = new float[9], R2 = new float[9], o = new float[3];
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    FrameLayout root = new FrameLayout(this);
    tv = new TextureView(this); tv.setSurfaceTextureListener(this); root.addView(tv);
    gv = new GameView(this); root.addView(gv); setContentView(root);
    sm = (SensorManager) getSystemService(SENSOR_SERVICE);
    if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.CAMERA}, 2);
  }
  @Override protected void onResume() {
    super.onResume();
    ht = new HandlerThread("cam"); ht.start(); bg = new Handler(ht.getLooper());
    int rot = getWindowManager().getDefaultDisplay().getRotation();
    tv.setRotation(rot == Surface.ROTATION_270 ? 180 : 0);
    sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR), SensorManager.SENSOR_DELAY_GAME);
    Sensor st = sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR); hasStep = st != null;
    if (hasStep) sm.registerListener(this, st, SensorManager.SENSOR_DELAY_FASTEST);
    else sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION), SensorManager.SENSOR_DELAY_GAME);
    if (tv.isAvailable()) openCam();
  }
  @Override protected void onPause() {
    super.onPause(); sm.unregisterListener(this);
    if (sess != null) { sess.close(); sess = null; } if (cam != null) { cam.close(); cam = null; }
    if (ht != null) { ht.quitSafely(); ht = null; }
  }
  @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { if (tv.isAvailable()) openCam(); }
  @Override public void onSensorChanged(SensorEvent e) {
    int t = e.sensor.getType();
    if (t == Sensor.TYPE_ROTATION_VECTOR) {
      SensorManager.getRotationMatrixFromVector(R, e.values);
      int rot = getWindowManager().getDefaultDisplay().getRotation();
      if (rot == Surface.ROTATION_270) SensorManager.remapCoordinateSystem(R, SensorManager.AXIS_MINUS_Z, SensorManager.AXIS_X, R2);
      else SensorManager.remapCoordinateSystem(R, SensorManager.AXIS_Z, SensorManager.AXIS_MINUS_X, R2);
      SensorManager.getOrientation(R2, o);
      sx = 0.8f * sx + 0.2f * (float) Math.sin(o[0]); sy = 0.8f * sy + 0.2f * (float) Math.cos(o[0]);
      gv.az = (float) Math.atan2(sx, sy); gv.pitch = o[1];
    } else if (t == Sensor.TYPE_STEP_DETECTOR) gv.step();
    else if (t == Sensor.TYPE_LINEAR_ACCELERATION) {
      float m = (float) Math.sqrt(e.values[0]*e.values[0] + e.values[1]*e.values[1] + e.values[2]*e.values[2]);
      long n = System.currentTimeMillis();
      if (m > 2.2f && n - lastStep > 420) { lastStep = n; gv.step(); }
    }
  }
  @Override public void onAccuracyChanged(Sensor s, int a) {}
  @Override public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { openCam(); }
  @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {}
  @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return true; }
  @Override public void onSurfaceTextureUpdated(SurfaceTexture s) {}
  void openCam() {
    try {
      if (cam != null || bg == null || checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;
      CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE); String id = null;
      for (String s : cm.getCameraIdList()) {
        Integer f = cm.getCameraCharacteristics(s).get(CameraCharacteristics.LENS_FACING);
        if (f != null && f == CameraCharacteristics.LENS_FACING_BACK) { id = s; break; }
      }
      if (id == null) return;
      StreamConfigurationMap map = cm.getCameraCharacteristics(id).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
      Size[] sizes = map.getOutputSizes(SurfaceTexture.class); Size best = sizes[0];
      for (Size s : sizes) if (s.getWidth() <= 1920 && s.getWidth() * 9 == s.getHeight() * 16 && (best.getWidth() * 9 != best.getHeight() * 16 || s.getWidth() > best.getWidth())) best = s;
      tv.getSurfaceTexture().setDefaultBufferSize(best.getWidth(), best.getHeight());
      cm.openCamera(id, new CameraDevice.StateCallback() {
        public void onOpened(CameraDevice c) { cam = c; preview(); }
        public void onDisconnected(CameraDevice c) { c.close(); cam = null; }
        public void onError(CameraDevice c, int e) { c.close(); cam = null; }
      }, bg);
    } catch (Exception e) { e.printStackTrace(); }
  }
  void preview() {
    try {
      final Surface s = new Surface(tv.getSurfaceTexture());
      final CaptureRequest.Builder rb = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
      rb.addTarget(s); rb.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
      cam.createCaptureSession(Arrays.asList(s), new CameraCaptureSession.StateCallback() {
        public void onConfigured(CameraCaptureSession c) { sess = c; try { c.setRepeatingRequest(rb.build(), null, bg); } catch (Exception e) {} }
        public void onConfigureFailed(CameraCaptureSession c) {}
      }, bg);
    } catch (Exception e) { e.printStackTrace(); }
  }
}
