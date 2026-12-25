package org.ostadix.koilife;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/**
 * Drawing shared by the models that draw quads: batches of coloured,
 * optionally textured quads through {@link Canvas#drawVertices}, the white
 * sprites the vertex colours tint, and the hue palette of the lattice's kinds.
 */
final class QuadPainter {
    static final int QUADS_PER_DRAW = 8000;
    /** Two triangles per quad: corners 0-1-2 and 0-2-3. */
    static final short[] QUAD_INDICES = quadIndices(QUADS_PER_DRAW);

    private QuadPainter() { }

    /**
     * Draws quads (four vertices each, in their own colours) in batches small
     * enough for 16-bit indices; offsets into the arrays start each batch.
     * {@code texs} may be null for untextured quads.
     */
    static void drawQuads(Canvas canvas, int quads, float[] verts, float[] texs, int[] colors, Paint paint) {
        for (int start = 0; start < quads; start += QUADS_PER_DRAW) {
            int n = Math.min(QUADS_PER_DRAW, quads - start);
            canvas.drawVertices(Canvas.VertexMode.TRIANGLES, n * 8, verts, start * 8, texs, start * 8,
                colors, start * 4, QUAD_INDICES, 0, n * 6, paint);
        }
    }

    static short[] quadIndices(int quads) {
        short[] indices = new short[quads * 6];
        for (int q = 0; q < quads; q++) {
            int v = q * 4, k = q * 6;
            indices[k] = (short) v; indices[k + 1] = (short) (v + 1); indices[k + 2] = (short) (v + 2);
            indices[k + 3] = (short) v; indices[k + 4] = (short) (v + 2); indices[k + 5] = (short) (v + 3);
        }
        return indices;
    }

    /** Texture corners for quads that each show a whole size-by-size sprite. */
    static float[] quadTexs(int quads, int size) {
        float[] texs = new float[quads * 8];
        for (int q = 0; q < quads; q++) {
            int v = q * 8;
            texs[v + 2] = size; texs[v + 4] = size; texs[v + 5] = size; texs[v + 7] = size;
        }
        return texs;
    }

    /** A white disc with a smooth edge filling {@code discFill} of its radius, or a soft round halo. */
    static Bitmap sprite(int size, boolean halo, double discFill) {
        int[] pixels = new int[size * size];
        double centre = size / 2.0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double r = Math.hypot(x + .5 - centre, y + .5 - centre) / centre;
                double a = halo ? Math.exp(-4.5 * r * r) * bounded((1 - r) / .2, 0, 1)
                    : bounded((discFill - r) * centre + .5, 0, 1);
                pixels[y * size + x] = Color.argb((int) Math.round(255 * a), 255, 255, 255);
            }
        }
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size);
        bitmap.setHasMipMap(true);
        return bitmap;
    }

    /** Full saturation, so colours pop, except near pure red, which is kept for heat. */
    static double kindSaturation(double hue) {
        double nearRed = Math.max(0, Math.cos(Math.toRadians(hue)));
        return 1 - .3 * Math.pow(nearRed, 8);
    }

    /** The kinds' colours at {@code steps} evenly spaced hues, full value. */
    static int[] kindPalette(int steps) {
        int[] palette = new int[steps];
        float[] hsv = new float[3];
        for (int k = 0; k < steps; k++) {
            double hue = k * 360.0 / steps;
            hsv[0] = (float) hue; hsv[1] = (float) kindSaturation(hue); hsv[2] = 1;
            palette[k] = Color.HSVToColor(hsv);
        }
        return palette;
    }

    static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }

    private static double bounded(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
