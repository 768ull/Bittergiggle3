package com.bittergiggle.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/**
 * Full-screen DVD-style logo screensaver.
 *
 * The logo begins as a clean white vector wordmark with transparent counters.
 * Each wall collision asks Android's native HSV converter for a newly generated
 * color. No fixed palette or external color file is required; generation is
 * deterministic, lightweight and fully offline.
 */
public final class DvdBounceView extends View {
    // Golden-angle hue spacing avoids a short, obvious repeating color wheel.
    // Saturation and brightness also vary on independent irrational sequences.
    private static final double GOLDEN_ANGLE_DEGREES = 137.50776405003785d;
    private static final double SATURATION_STEP = 0.6180339887498949d;
    private static final double BRIGHTNESS_STEP = 0.7548776662466927d;

    private final Bitmap logo;
    private final Paint logoPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG
    );

    private float logoWidth;
    private float logoHeight;
    private float x;
    private float y;
    private float velocityX;
    private float velocityY;
    private long lastFrameTime;
    private long colorStep = 0L;
    private final float[] generatedHsv = new float[3];
    private boolean animationActive = true;

    public DvdBounceView(Context context, int logoResource) {
        super(context);
        Bitmap decoded = rasterizeLogo(context, logoResource);
        if (decoded == null) {
            throw new IllegalStateException("Não foi possível carregar o vetor Bittergiggle DVD.");
        }
        logo = decoded;
        float density = getResources().getDisplayMetrics().density;
        velocityX = 164f * density;
        velocityY = 126f * density;
        setBackgroundColor(Color.BLACK);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setContentDescription("Logotipo Bittergiggle quicando como o protetor de tela de DVD.");
    }

    private static Bitmap rasterizeLogo(Context context, int resourceId) {
        Drawable drawable = context.getDrawable(resourceId);
        if (drawable == null) return null;
        drawable = drawable.mutate();

        int intrinsicWidth = Math.max(1, drawable.getIntrinsicWidth());
        int intrinsicHeight = Math.max(1, drawable.getIntrinsicHeight());
        float scale = Math.min(1f, Math.min(
                1440f / intrinsicWidth,
                900f / intrinsicHeight
        ));
        int bitmapWidth = Math.max(1, Math.round(intrinsicWidth * scale));
        int bitmapHeight = Math.max(1, Math.round(intrinsicHeight * scale));
        Bitmap bitmap = Bitmap.createBitmap(
                bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888
        );
        Canvas logoCanvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, bitmapWidth, bitmapHeight);
        drawable.draw(logoCanvas);
        return bitmap;
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (width <= 0 || height <= 0) return;

        float aspect = (float) logo.getWidth() / (float) logo.getHeight();
        float maxWidth = width * 0.46f;
        float maxHeight = height * 0.46f;
        logoWidth = Math.min(maxWidth, maxHeight * aspect);
        logoHeight = logoWidth / aspect;

        x = Math.max(0f, (width - logoWidth) * 0.17f);
        y = Math.max(0f, (height - logoHeight) * 0.23f);
        lastFrameTime = 0L;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.BLACK);
        if (!animationActive || logoWidth <= 0f || logoHeight <= 0f) return;

        long now = SystemClock.uptimeMillis();
        if (lastFrameTime != 0L) {
            float deltaSeconds = Math.min(0.05f, Math.max(0f,
                    (now - lastFrameTime) / 1000f));
            x += velocityX * deltaSeconds;
            y += velocityY * deltaSeconds;

            boolean collided = false;
            float maxX = Math.max(0f, getWidth() - logoWidth);
            float maxY = Math.max(0f, getHeight() - logoHeight);

            if (x <= 0f) {
                x = 0f;
                velocityX = Math.abs(velocityX);
                collided = true;
            } else if (x >= maxX) {
                x = maxX;
                velocityX = -Math.abs(velocityX);
                collided = true;
            }

            if (y <= 0f) {
                y = 0f;
                velocityY = Math.abs(velocityY);
                collided = true;
            } else if (y >= maxY) {
                y = maxY;
                velocityY = -Math.abs(velocityY);
                collided = true;
            }

            if (collided) advanceDvdColor();
        }
        lastFrameTime = now;

        canvas.drawBitmap(
                logo,
                null,
                new android.graphics.RectF(x, y, x + logoWidth, y + logoHeight),
                logoPaint
        );
        postInvalidateOnAnimation();
    }

    private int generateNextOfflineColor() {
        colorStep++;
        double step = (double) colorStep;
        generatedHsv[0] = (float) ((step * GOLDEN_ANGLE_DEGREES) % 360d);
        generatedHsv[1] = 0.68f
                + (float) ((step * SATURATION_STEP) % 1d) * 0.32f;
        generatedHsv[2] = 0.82f
                + (float) ((step * BRIGHTNESS_STEP) % 1d) * 0.18f;

        // Native Android API: no palette file, internet or extra library.
        return Color.HSVToColor(generatedHsv);
    }

    private void advanceDvdColor() {
        int color = generateNextOfflineColor();

        // The vector is white until the first collision. This matrix tints the
        // lettering while leaving transparent counters and the black screen untouched.
        float red = Color.red(color) / 255f;
        float green = Color.green(color) / 255f;
        float blue = Color.blue(color) / 255f;
        float[] matrix = {
                red * 0.2126f, red * 0.7152f, red * 0.0722f, 0f, 0f,
                green * 0.2126f, green * 0.7152f, green * 0.0722f, 0f, 0f,
                blue * 0.2126f, blue * 0.7152f, blue * 0.0722f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
        };
        logoPaint.setColorFilter(new ColorMatrixColorFilter(matrix));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animationActive = true;
        lastFrameTime = 0L;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        animationActive = visibility == View.VISIBLE;
        lastFrameTime = 0L;
        if (animationActive) postInvalidateOnAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        animationActive = false;
        lastFrameTime = 0L;
        super.onDetachedFromWindow();
    }
}
