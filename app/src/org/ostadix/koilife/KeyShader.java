/*
 * Koiros: the keyboard's colours, worked out on the GPU. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;

/**
 * On Android 13 and newer the keyboard draws its letters once, in white, and
 * this shader colours them on the GPU: the lattice's colours flowing across
 * the keys, and the waves of presses over them. Each frame only hands the GPU
 * a few numbers (where the flow is, and each key's wave), so the letters are
 * not drawn again; before, every frame re-recorded every letter on the CPU.
 * Near-white pixels (the letters, hints and icons) take the flowing colour; the
 * dark keys and background carry a faint smoke of the lattice's other colours,
 * drifting and curling slowly, so the keyboard is never one flat grey. The letter colours come from the same
 * {@link KeyColours#letter} as the CPU path, as a 360-entry table, so both look
 * alike.
 */
@TargetApi(33)
public final class KeyShader {
    /** Keys the shader knows; a layout has about 35. */
    static final int KEYS = 64;

    private static final String AGSL = ""
        + "uniform shader content;\n"
        + "uniform shader palette;\n"
        + "uniform float width;\n"
        + "uniform float3 hues;\n"
        + "uniform float phase;\n"
        + "uniform float span;\n"
        + "uniform float count;\n"
        + "uniform float time;\n"
        + "uniform float4 rects[64];\n"
        + "uniform float4 cells[64];\n"
        + "float arc(float d) { return mod(d + 540.0, 360.0) - 180.0; }\n"
        + "float loopHue(float p) {\n"
        + "  float s = fract(p) * 3.0;\n"
        + "  float from = min(floor(s), 2.0);\n"
        + "  float t = s - from;\n"
        + "  float a = from < 0.5 ? hues.x : (from < 1.5 ? hues.y : hues.z);\n"
        + "  float b = from < 0.5 ? hues.y : (from < 1.5 ? hues.z : hues.x);\n"
        + "  return mod(a + arc(b - a) * t, 360.0);\n"
        + "}\n"
        + "float hash(float2 q) { return fract(sin(dot(q, float2(127.1, 311.7))) * 43758.5453); }\n"
        + "float noise(float2 q) {\n"
        + "  float2 i = floor(q); float2 f = fract(q); float2 u = f * f * (3.0 - 2.0 * f);\n"
        + "  return mix(mix(hash(i), hash(i + float2(1, 0)), u.x), mix(hash(i + float2(0, 1)), hash(i + float2(1, 1)), u.x), u.y);\n"
        + "}\n"
        + "float smoke(float2 q) {\n"
        + "  float2 drift = float2(time * 0.045, -time * 0.07);\n"
        + "  float2 warp = float2(noise(q * 0.6 + drift), noise(q * 0.6 - drift.yx + 5.2));\n"
        + "  q += drift + 1.6 * warp;\n"
        + "  float v = 0.0; float a = 0.5;\n"
        + "  for (int o = 0; o < 3; o++) { v += a * noise(q); q = q * 2.03 + 1.7; a *= 0.5; }\n"
        + "  return v / 0.875;\n"
        + "}\n"
        + "half4 main(float2 p) {\n"
        + "  half4 c = content.eval(p);\n"
        + "  float s = smoke(p / (width * 0.22));\n"
        + "  float sh = loopHue(phase + 0.5 + s * 0.7);\n"
        + "  half3 tint = palette.eval(float2(floor(sh) + 0.5, 0.5)).rgb;\n"
        + "  half amt = half(0.17 * smoothstep(0.30, 0.85, s));\n"
        + "  c.rgb = c.rgb + (c.a - c.rgb) * tint * amt;\n"
        + "  float w = min(float(c.r), min(float(c.g), float(c.b)));\n"
        + "  float k = smoothstep(0.30, 0.90, w);\n"
        + "  if (k <= 0.0) return c;\n"
        + "  float h = loopHue(phase + p.x / width * span);\n"
        + "  float lit = 0.0;\n"
        + "  for (int i = 0; i < 64; i++) {\n"
        + "    if (float(i) >= count) break;\n"
        + "    float4 r = rects[i];\n"
        + "    if (p.x >= r.x && p.x < r.z && p.y >= r.y && p.y < r.w) {\n"
        + "      float4 cell = cells[i];\n"
        + "      h = mod(h + arc(cell.x - h) * cell.y, 360.0);\n"
        + "      lit = cell.z;\n"
        + "      break;\n"
        + "    }\n"
        + "  }\n"
        + "  half4 col = palette.eval(float2(floor(h) + 0.5, 0.5));\n"
        + "  half3 rgb = mix(col.rgb, half3(1.0), half(lit * 0.4));\n"
        + "  return half4(mix(c.rgb, rgb * c.a, half(k)), c.a);\n"
        + "}\n";

    private final RuntimeShader shader;
    private final float[] rects = new float[KEYS * 4];
    private final float[] cells = new float[KEYS * 4];
    private int count;

    public KeyShader() {
        shader = new RuntimeShader(AGSL);
        Bitmap table = Bitmap.createBitmap(360, 1, Bitmap.Config.ARGB_8888);
        for (int h = 0; h < 360; h++) table.setPixel(h, 0, KeyColours.letter(h));
        shader.setInputShader("palette", new BitmapShader(table, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        shader.setFloatUniform("span", (float) KeyColours.SPAN);
    }

    /** The keys' rectangles, in the view's pixels, in the same order as the life world's cells. */
    public void keys(float[] left, float[] top, float[] right, float[] bottom) {
        count = Math.min(KEYS, left.length);
        java.util.Arrays.fill(rects, 0);
        for (int i = 0; i < count; i++) {
            rects[4 * i] = left[i];
            rects[4 * i + 1] = top[i];
            rects[4 * i + 2] = right[i];
            rects[4 * i + 3] = bottom[i];
        }
        shader.setFloatUniform("rects", rects);
        shader.setFloatUniform("count", count);
    }

    /** This frame's colours as an effect for the keyboard view; null before the wallpaper has shown any. */
    public RenderEffect frame(Context context, Object life, float width) {
        double[] h = KoirosKeys.huesNow(context);
        if (h == null || width <= 0) return null;
        shader.setFloatUniform("width", width);
        shader.setFloatUniform("hues", (float) h[0], (float) h[1], (float) h[2]);
        shader.setFloatUniform("phase", (float) KoirosKeys.phaseNow());
        // Seconds for the smoke's drift, kept small so the GPU's floats stay exact.
        shader.setFloatUniform("time", (float) ((android.os.SystemClock.uptimeMillis() % 3_600_000L) / 1000.0));
        java.util.Arrays.fill(cells, 0);
        if (life instanceof KeyLife) {
            KeyLife world = (KeyLife) life;
            for (int i = 0; i < Math.min(count, world.size()); i++) {
                cells[4 * i] = (float) world.hue(i);
                cells[4 * i + 1] = (float) Math.max(0, Math.min(1, world.stain(i)));
                cells[4 * i + 2] = world.lit(i) ? 1 : 0;
            }
        }
        shader.setFloatUniform("cells", cells);
        return RenderEffect.createRuntimeShaderEffect(shader, "content");
    }
}
