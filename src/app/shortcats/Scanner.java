package app.shortcats;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

final class Scanner implements TextureView.SurfaceTextureListener {
    interface Hit { void on(String text); }

    interface Fail { void on(); }

    static final class Gray extends LuminanceSource {
        final byte[] y;

        Gray(byte[] y, int w, int h) {
            super(w, h);
            this.y = y;
        }

        public byte[] getRow(int row, byte[] out) {
            int w = getWidth();
            if (out == null || out.length < w) out = new byte[w];
            System.arraycopy(y, row * w, out, 0, w);
            return out;
        }

        public byte[] getMatrix() { return y; }
    }

    final Activity act;
    final TextureView tv;
    final FrameLayout frame;
    final Hit hit;
    final Fail fail;
    final Handler main = new Handler(Looper.getMainLooper());
    CameraDevice cam;
    CameraCaptureSession sess;
    ImageReader reader;
    HandlerThread th;
    Handler bg;
    Size size;
    int sensor;
    volatile boolean done, stopped, opening;
    long last;
    final Object lock = new Object();
    CaptureRequest.Builder req;
    Rect active;
    float zoom = 1f, maxZoom = 1f;

    Scanner(Activity a, FrameLayout frame, TextureView tv, Hit hit, Fail fail) {
        this.act = a;
        this.frame = frame;
        this.tv = tv;
        this.hit = hit;
        this.fail = fail;
    }

    void start() {
        stopped = false;
        done = false;
        if (tv.isAvailable()) open();
        else tv.setSurfaceTextureListener(this);
    }

    void stop() {
        stopped = true;
        tv.setSurfaceTextureListener(null);
        try {
            if (sess != null) sess.close();
        } catch (Throwable t) {
        }
        try {
            if (cam != null) cam.close();
        } catch (Throwable t) {
        }
        synchronized (lock) {
            try {
                if (reader != null) reader.close();
            } catch (Throwable t) {
            }
        }
        if (th != null) th.quitSafely();
        req = null;
        opening = false;
        sess = null;
        cam = null;
        reader = null;
        th = null;
    }

    public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
        if (!stopped && cam == null && !opening) open();
    }

    public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {}

    public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { return true; }

    public void onSurfaceTextureUpdated(SurfaceTexture st) {}

    void failed() {
        opening = false;
        if (stopped) return;
        main.post(new Runnable() {
            public void run() {
                if (!stopped) fail.on();
            }
        });
    }

    @SuppressLint("MissingPermission")
    void open() {
        if (opening || cam != null || stopped) return;
        opening = true;
        try {
            CameraManager m = (CameraManager) act.getSystemService(Context.CAMERA_SERVICE);
            String id = null;
            String[] ids = m.getCameraIdList();
            for (String s : ids) {
                Integer f = m.getCameraCharacteristics(s).get(CameraCharacteristics.LENS_FACING);
                if (f != null && f == CameraCharacteristics.LENS_FACING_BACK) {
                    id = s;
                    break;
                }
            }
            if (id == null && ids.length > 0) id = ids[0];
            if (id == null) {
                failed();
                return;
            }
            CameraCharacteristics cc = m.getCameraCharacteristics(id);
            Integer so = cc.get(CameraCharacteristics.SENSOR_ORIENTATION);
            sensor = so == null ? 90 : so;
            StreamConfigurationMap map = cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size[] ps = map.getOutputSizes(SurfaceTexture.class);
            int[] c = ScanMath.pick(arr(map.getOutputSizes(ImageFormat.YUV_420_888)), arr(ps), 1280, 960);
            size = c != null ? new Size(c[0], c[1]) : ps[0];
            Float mz = cc.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
            maxZoom = ScanMath.clampZoom(ScanMath.MAX_ZOOM, mz == null ? 1f : mz);
            active = cc.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
            fit();
            th = new HandlerThread("scan");
            th.start();
            bg = new Handler(th.getLooper());
            reader = ImageReader.newInstance(size.getWidth(), size.getHeight(), ImageFormat.YUV_420_888, 2);
            reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                public void onImageAvailable(ImageReader r) { frame(r); }
            }, bg);
            m.openCamera(id, new CameraDevice.StateCallback() {
                public void onOpened(CameraDevice c) {
                    cam = c;
                    opening = false;
                    if (stopped) {
                        c.close();
                        return;
                    }
                    session();
                }

                public void onDisconnected(CameraDevice c) {
                    c.close();
                    failed();
                }

                public void onError(CameraDevice c, int e) {
                    c.close();
                    failed();
                }
            }, bg);
        } catch (Throwable t) {
            failed();
        }
    }

    static int[][] arr(Size[] l) {
        if (l == null) return new int[0][];
        int[][] r = new int[l.length][];
        for (int i = 0; i < l.length; i++) r[i] = new int[]{l[i].getWidth(), l[i].getHeight()};
        return r;
    }

    float maxZoom() { return maxZoom; }

    void setZoom(float z) {
        zoom = ScanMath.clampZoom(z, maxZoom);
        try {
            CaptureRequest.Builder b = req;
            CameraCaptureSession s = sess;
            if (b == null || s == null || stopped) return;
            crop(b);
            s.setRepeatingRequest(b.build(), null, bg);
        } catch (Throwable t) {
        }
    }

    void crop(CaptureRequest.Builder b) {
        if (active == null) return;
        int[] r = ScanMath.crop(active.width(), active.height(), zoom);
        b.set(CaptureRequest.SCALER_CROP_REGION, new Rect(active.left + r[0], active.top + r[1], active.left + r[2], active.top + r[3]));
    }

    void fit() {
        main.post(new Runnable() {
            public void run() {
                int fw = frame.getWidth(), fh = frame.getHeight();
                if (fw == 0 || fh == 0 || size == null) return;
                int rot = act.getWindowManager().getDefaultDisplay().getRotation();
                float pw = size.getWidth(), ph = size.getHeight();
                if (rot == Surface.ROTATION_0 || rot == Surface.ROTATION_180) {
                    float up = sensor % 180 == 90 ? ph : pw, upH = sensor % 180 == 90 ? pw : ph;
                    float k = Math.max(fw / up, fh / upH);
                    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(up * k), Math.round(upH * k), android.view.Gravity.CENTER);
                    tv.setLayoutParams(lp);
                    Matrix mx = new Matrix();
                    if (rot == Surface.ROTATION_180) mx.postRotate(180, lp.width / 2f, lp.height / 2f);
                    tv.setTransform(mx);
                } else {
                    tv.setLayoutParams(new FrameLayout.LayoutParams(fw, fh));
                    Matrix mx = new Matrix();
                    RectF view = new RectF(0, 0, fw, fh), buf = new RectF(0, 0, ph, pw);
                    float cx = view.centerX(), cy = view.centerY();
                    buf.offset(cx - buf.centerX(), cy - buf.centerY());
                    mx.setRectToRect(view, buf, Matrix.ScaleToFit.FILL);
                    float k = Math.max(fh / ph, fw / pw);
                    mx.postScale(k, k, cx, cy);
                    mx.postRotate(90 * (rot - 2), cx, cy);
                    tv.setTransform(mx);
                }
            }
        });
    }

    void session() {
        try {
            SurfaceTexture st = tv.getSurfaceTexture();
            st.setDefaultBufferSize(size.getWidth(), size.getHeight());
            final Surface ps = new Surface(st);
            final CaptureRequest.Builder b = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            b.addTarget(ps);
            b.addTarget(reader.getSurface());
            b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            crop(b);
            req = b;
            cam.createCaptureSession(Arrays.asList(ps, reader.getSurface()), new CameraCaptureSession.StateCallback() {
                public void onConfigured(CameraCaptureSession s) {
                    if (stopped || cam == null) {
                        s.close();
                        return;
                    }
                    sess = s;
                    try {
                        s.setRepeatingRequest(b.build(), null, bg);
                    } catch (Throwable e) {
                        failed();
                    }
                }

                public void onConfigureFailed(CameraCaptureSession s) { failed(); }
            }, bg);
        } catch (Throwable t) {
            failed();
        }
    }

    void frame(ImageReader r) {
        byte[] y = null;
        int w = 0, h = 0;
        synchronized (lock) {
            Image im = null;
            try {
                im = r.acquireLatestImage();
                if (im == null || stopped || done) return;
                long now = System.currentTimeMillis();
                if (now - last < 150) return;
                last = now;
                Image.Plane pl = im.getPlanes()[0];
                ByteBuffer bb = pl.getBuffer();
                w = im.getWidth();
                h = im.getHeight();
                int rs = pl.getRowStride();
                y = new byte[w * h];
                for (int row = 0; row < h; row++) {
                    bb.position(row * rs);
                    bb.get(y, row * w, w);
                }
            } catch (Throwable e) {
                y = null;
            } finally {
                try {
                    if (im != null) im.close();
                } catch (Throwable e) {
                }
            }
        }
        if (y == null) return;
        try {
            final String text = decode(new Gray(y, w, h));
            if (text != null && !done && !stopped) {
                done = true;
                main.post(new Runnable() {
                    public void run() {
                        if (!stopped) hit.on(text);
                    }
                });
            }
        } catch (Throwable e) {
        }
    }

    String decode(LuminanceSource src) {
        Map<DecodeHintType, Object> hints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        for (int k = 0; k < 2; k++) {
            try {
                String s = new QRCodeReader().decode(new BinaryBitmap(k == 0 ? new HybridBinarizer(src) : new GlobalHistogramBinarizer(src)), hints).getText();
                return s;
            } catch (ReaderException e) {
            }
        }
        return null;
    }
}
