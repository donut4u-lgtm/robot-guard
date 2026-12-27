package com.donut4u.robotguard;

import android.Manifest;
import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.PointF;
import android.media.FaceDetector;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private EditText pinBox;
    private LinearLayout box;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("guard", MODE_PRIVATE);

        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 96, 48, 48);

        TextView title = new TextView(this);
        title.setText("🤖 donut4u Robot Guard");
        title.setTextSize(24);
        title.setTextColor(Color.parseColor("#35E6FF"));
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        pinBox = new EditText(this);
        pinBox.setHint("Backup PIN (4 or more numbers)");
        pinBox.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(pinBox);

        button("Save PIN (or check PIN)", this::savePin);
        button("1. Allow camera", this::allowCamera);
        button("2. Allow display over other apps", () -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        button("3. Teach my face", this::teach);
        button("4. Start guard", this::startGuard);
        button("5. Set robot wallpaper", this::setWallpaper);
        button("Choose wallpaper style", this::chooseStyle);
        button("Stop guard", this::stopGuard);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0B1020"));
        scroll.addView(box);
        setContentView(scroll);
    }

    private void button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    // True if no PIN yet, or the typed PIN is correct
    private boolean pinOk() {
        String saved = prefs.getString("pin", "");
        if (saved.isEmpty() || saved.equals(pinBox.getText().toString())) return true;
        toast("Type your correct PIN first.");
        return false;
    }

    private void savePin() {
        if (!prefs.getString("pin", "").isEmpty()) {
            if (pinOk()) toast("PIN is correct.");
            return;
        }
        String pin = pinBox.getText().toString();
        if (pin.length() < 4) {
            toast("Use 4 or more numbers.");
            return;
        }
        prefs.edit().putString("pin", pin).apply();
        pinBox.setText("");
        toast("PIN saved. Do not forget it.");
    }

    private void allowCamera() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.CAMERA,
                    Manifest.permission.POST_NOTIFICATIONS}, 1);
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
        }
    }

    private boolean hasCamera() {
        return checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void teach() {
        if (!hasCamera()) { toast("Do step 1 first."); return; }
        if (!pinOk()) return;
        startActivity(new Intent(this, GuardActivity.class).putExtra("teach", true));
    }

    private void startGuard() {
        if (prefs.getString("pin", "").isEmpty()) { toast("Save a PIN first."); return; }
        if (!hasCamera()) { toast("Do step 1 first."); return; }
        if (!Settings.canDrawOverlays(this)) { toast("Do step 2 first."); return; }
        if (!prefs.getBoolean("taught", false)) { toast("Do step 3 first."); return; }
        prefs.edit().putBoolean("on", true).apply();
        startForegroundService(new Intent(this, GuardService.class));
        toast("Guard is ON. Lock your phone to test.");
    }

    private void stopGuard() {
        if (!pinOk()) return;
        prefs.edit().putBoolean("on", false).apply();
        stopService(new Intent(this, GuardService.class));
        toast("Guard is OFF.");
    }

    private void chooseStyle() {
        String[] names = {"Sunset City", "Deep Space", "Matrix",
                "Ocean", "Love", "Forest Night", "My Photo (robot eyes)"};
        new android.app.AlertDialog.Builder(this)
                .setTitle("Choose wallpaper style")
                .setSingleChoiceItems(names, prefs.getInt("theme", 0), (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 6) {
                        pickPhoto();
                        return;
                    }
                    prefs.edit().putInt("theme", which).apply();
                    toast(names[which] + " selected.");
                })
                .show();
    }

    private void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        startActivityForResult(i, 2);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 2 || result != RESULT_OK || data == null) return;
        try {
            savePhoto(data.getData());
        } catch (Exception e) {
            toast("Cannot open that photo. Try another one.");
        }
    }

    // Keeps a copy of the photo and remembers where the eyes are
    private void savePhoto(Uri uri) throws Exception {
        Bitmap photo = loadPhoto(uri);

        // The face finder needs this color type and an even width
        Bitmap small = photo.copy(Bitmap.Config.RGB_565, false);
        if (small.getWidth() % 2 == 1) {
            small = Bitmap.createBitmap(small, 0, 0, small.getWidth() - 1, small.getHeight());
        }
        FaceDetector.Face[] faces = new FaceDetector.Face[1];
        int found = new FaceDetector(small.getWidth(), small.getHeight(), 1)
                .findFaces(small, faces);
        if (found == 0) {
            toast("No face found. Use a clear photo looking straight ahead.");
            return;
        }

        PointF middle = new PointF();
        faces[0].getMidPoint(middle);
        try (FileOutputStream out = new FileOutputStream(new File(getFilesDir(), "photo.jpg"))) {
            photo.compress(Bitmap.CompressFormat.JPEG, 92, out);
        }
        prefs.edit()
                .putFloat("eyeX", middle.x)
                .putFloat("eyeY", middle.y)
                .putFloat("eyeD", faces[0].eyesDistance())
                .putInt("theme", 6)
                .apply();
        toast("Photo ready! Now tap Set robot wallpaper.");
    }

    // Opens the photo upright and not too big
    private Bitmap loadPhoto(Uri uri) throws Exception {
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(getContentResolver(), uri),
                    (decoder, info, source) -> {
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        int big = Math.max(info.getSize().getWidth(),
                                info.getSize().getHeight());
                        decoder.setTargetSampleSize(Math.max(1, (big + 1599) / 1600));
                    });
        }
        BitmapFactory.Options size = new BitmapFactory.Options();
        size.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, size);
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = Math.max(1,
                (Math.max(size.outWidth, size.outHeight) + 1599) / 1600);
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, options);
        }
    }

    private void setWallpaper() {
        Intent i = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, RobotWallpaper.class));
        startActivity(i);
    }
}
