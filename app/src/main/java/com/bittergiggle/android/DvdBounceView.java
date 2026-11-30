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
 * Each wall collision advances an eight-color DVD-style cycle. The vector
 * scales sharply at every screen size and its background stays transparent.
 */
public final class DvdBounceView extends View {
    private static final int[] DVD_COLORS = {
            Color.WHITE,                  // original white
            Color.rgb(255, 32, 32),       // red
            Color.rgb(255, 132, 0),       // orange
            Color.rgb(255, 230, 0),       // yellow
            Color.rgb(40, 220, 80),       // green
            Color.rgb(0, 220, 220),       // cyan
            Color.rgb(35, 95, 255),       // blue
            Color.rgb(142, 76, 255),      // violet
            Color.rgb(255, 55, 190)       // magenta
    };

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
    private int colorIndex = 0;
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

    private void advanceDvdColor() {
        colorIndex = (colorIndex + 1) % DVD_COLORS.length;
        int color = DVD_COLORS[colorIndex];

        // The vector starts pure white. This matrix tints the lettering while
        // leaving transparent letter counters and the black screen untouched.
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
