package com.playhm.android.core.designsystem.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.model.AppSkin;

public class SkinDecorBackgroundView extends View {
    private static final class Seed {
        final float l, t, s, d, dl, dr;
        Seed(float l, float t, float s, float d, float dl, float dr) { this.l=l; this.t=t; this.s=s; this.d=d; this.dl=dl; this.dr=dr; }
    }
    private static final Seed[] SPARK = { new Seed(.08f,.12f,14,3.2f,0,0), new Seed(.19f,.28f,11,2.6f,.4f,0), new Seed(.34f,.16f,13,3,.7f,0), new Seed(.52f,.24f,15,2.8f,.2f,0), new Seed(.68f,.14f,12,3.4f,.6f,0), new Seed(.84f,.30f,14,2.9f,.1f,0), new Seed(.24f,.56f,11,3.1f,.5f,0), new Seed(.76f,.62f,13,2.7f,.3f,0) };
    private static final Seed[] SNOW = { new Seed(.08f,0,6,13,.1f,18), new Seed(.18f,0,8,16,.4f,-22), new Seed(.31f,0,5,12,.7f,16), new Seed(.45f,0,9,17,.2f,-24), new Seed(.58f,0,6,14,.6f,20), new Seed(.71f,0,8,15,.3f,-18), new Seed(.83f,0,7,18,.8f,22), new Seed(.93f,0,5,13,.5f,-15) };
    private static final Seed[] BAT = { new Seed(0,.15f,24,22,.15f,0), new Seed(0,.28f,18,28,.55f,0), new Seed(0,.40f,21,20,.35f,0) };
    private static final Seed[] LANTERN = { new Seed(.12f,0,36,24,.1f,20), new Seed(.35f,0,30,30,.5f,-16), new Seed(.60f,0,40,26,.3f,18), new Seed(.84f,0,32,32,.75f,-20) };
    private static final Seed[] LEAF = { new Seed(.10f,0,22,12,.15f,32), new Seed(.28f,0,18,15,.6f,-26), new Seed(.46f,0,24,13,.35f,28), new Seed(.66f,0,20,16,.8f,-30), new Seed(.86f,0,22,14,.25f,24) };

    @NonNull private AppSkin skin = AppSkin.NONE;
    private final Paint bgP = new Paint(Paint.ANTI_ALIAS_FLAG), shP = new Paint(Paint.ANTI_ALIAS_FLAG), stP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private int cw = -1, ch = -1;
    @Nullable private LinearGradient bgShader;
    private float tSec = 0f;
    private final ValueAnimator ticker;

    public SkinDecorBackgroundView(@NonNull Context c) { this(c, null); }
    public SkinDecorBackgroundView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public SkinDecorBackgroundView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        stP.setStyle(Paint.Style.STROKE); stP.setStrokeCap(Paint.Cap.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); setClickable(false); setFocusable(false);
        ticker = ValueAnimator.ofFloat(0f, 3600f);
        ticker.setDuration(3_600_000L); ticker.setRepeatCount(ValueAnimator.INFINITE); ticker.setInterpolator(new LinearInterpolator());
        ticker.addUpdateListener(an -> { tSec = (float) an.getAnimatedValue(); invalidate(); });
    }

    @NonNull public AppSkin getSkin() { return skin; }
    public void setSkin(@NonNull AppSkin v) { if (skin == v) return; skin = v; syncAnim(); invalidate(); }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); syncAnim(); }
    @Override protected void onDetachedFromWindow() { ticker.cancel(); super.onDetachedFromWindow(); }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); rebuild(w, h); }

    private void rebuild(int w, int h) {
        if (w <= 0 || h <= 0) return; cw = w; ch = h;
        bgShader = new LinearGradient(0, 0, 0, h, new int[] {
            PlayHmThemeManager.resolveAttrColor(getContext(), R.attr.palBgTop),
            PlayHmThemeManager.resolveAttrColor(getContext(), R.attr.palBgMid),
            PlayHmThemeManager.resolveAttrColor(getContext(), R.attr.palBgBottom)
        }, new float[] { 0f, .4f, 1f }, Shader.TileMode.CLAMP);
    }

    public void refreshThemeColors() { rebuild(getWidth(), getHeight()); invalidate(); }
    private boolean reducedMotion() {
        try { return Settings.Global.getFloat(getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f; }
        catch (Exception e) { return false; }
    }
    private void syncAnim() {
        if (!isAttachedToWindow() || skin == AppSkin.NONE || reducedMotion()) { ticker.cancel(); tSec = 0f; }
        else if (!ticker.isStarted()) ticker.start();
    }
    private static float mod1(float x) { float r = x % 1f; return r < 0f ? r + 1f : r; }
    private static float sin(float x) { return (float) Math.sin(x); }

    @Override protected void onDraw(@NonNull Canvas c) {
        float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
        if (bgShader == null || cw != getWidth() || ch != getHeight()) rebuild(getWidth(), getHeight());
        bgP.setShader(bgShader); c.drawRect(0, 0, w, h, bgP);
        if (skin == AppSkin.NONE) return;
        boolean dark = PlayHmThemeManager.isDarkTheme(getContext());
        float dp = getResources().getDisplayMetrics().density;
        switch (skin) {
            case SPRING_FESTIVAL -> {
                shP.setShader(new RadialGradient(w*.5f, 0, w*.7f, dark ? 0x33F6D365 : 0x55F6D365, 0, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h*.45f, shP); shP.setShader(null);
                lantern(c, w*.12f, 52*dp, sin(tSec*1.4f)*4f); lantern(c, w*.88f, 44*dp, -sin(tSec*1.4f+1.5f)*4f);
                stars(c, w, h, dp, dark ? 0xFFFFE08A : 0xFFF0C14B, 0f, .5f);
            }
            case CHRISTMAS -> {
                stP.setColor(dark ? 0x66FFFFFF : 0x8816382A); stP.setStrokeWidth(1.5f*dp);
                path.reset(); float sw = w/4f; path.moveTo(0, 8*dp);
                for (int i=0;i<4;i++) path.quadTo((i+.5f)*sw, 26*dp, (i+1)*sw, 8*dp);
                c.drawPath(path, stP);
                int[] pal = { 0xFFE03131, 0xFFF59F00, 0xFF2F9E44, 0xFF1971C2 };
                for (int i=0;i<12;i++) {
                    int a = (int)((.55f+.45f*sin(tSec*2.5f+i*.8f))*230);
                    shP.setColor((pal[i%4]&0xFFFFFF)|(a<<24));
                    c.drawCircle((i/3)*sw + sw*(.25f+.25f*(i%3)), (i%3==1?19:15)*dp, 4.2f*dp, shP);
                }
                shP.setColor(dark ? 0xBBFFFFFF : 0x997FB0CC);
                for (Seed s : SNOW) { float p = mod1(tSec/s.d - s.dl); c.drawCircle(w*s.l + sin(p*6.2832f)*s.dr*dp, -20*dp + p*(h+40*dp), s.s*.5f*dp, shP); }
            }
            case HALLOWEEN -> {
                moon(c, w*.84f, h*.12f, 28*dp, 2.2f, 0x88FFC46E, 0xFFFFE9B0);
                stP.setColor(dark ? 0x4DDDD6FE : 0x59581C87); stP.setStrokeWidth(1.2f*dp);
                for (int a : new int[]{0,23,45,67,90}) { double r=Math.toRadians(a); c.drawLine(0,0,(float)Math.cos(r)*96*dp,(float)Math.sin(r)*96*dp,stP); }
                shP.setColor(dark ? 0x99C4B5FD : 0x772E1065);
                for (Seed s : BAT) { float p=mod1(tSec/s.d-s.dl), bx=-40*dp+p*(w+80*dp), by=h*s.t+sin(p*18.85f)*10*dp; rect.set(bx-12*dp,by-4*dp,bx+12*dp,by+4*dp); c.drawOval(rect,shP); }
            }
            case MID_AUTUMN -> {
                moon(c, w*.82f, h*.13f, 32*dp, 2.4f, 0x88FAD678, 0xFFFFF3C4);
                for (Seed s : LANTERN) {
                    float p=mod1(tSec/s.d-s.dl), x=w*s.l+sin(p*6.2832f)*s.dr*dp, y=(h+40*dp)-p*(h+80*dp), lw=s.s*.55f*dp, lh=s.s*.75f*dp;
                    shP.setColor(0xCCF08A24); rect.set(x-lw*.5f,y-lh*.5f,x+lw*.5f,y+lh*.5f); c.drawRoundRect(rect,lw*.35f,lw*.35f,shP);
                    shP.setColor(0xAAFFE9A8); c.drawCircle(x, y+lh*.35f, lw*.25f, shP);
                }
            }
            case QIXI -> {
                shP.setColor(dark ? 0xBBFFBEE1 : 0x88C2255C);
                for (int i=0;i<=12;i++) { float t=i/12f; c.drawCircle(w*(.06f+.88f*t), h*(.06f+.07f*(2*t-1)*(2*t-1)), (i%3==0?3:2)*dp, shP); }
                stars(c, w, h, dp, dark ? 0xFFFFD6E8 : 0xFFD6336C, .15f, .45f);
            }
            case DUANWU -> {
                c.save(); c.translate(w*.92f, 0); shP.setColor(dark ? 0x666FC24A : 0x553F8A2C);
                for (float a : new float[]{38,20,4,-14,-32}) { c.save(); c.rotate(a); rect.set(-7*dp,0,7*dp,72*dp); c.drawOval(rect,shP); c.restore(); }
                c.restore();
                shP.setColor(dark ? 0x998FD66A : 0x885AA33A);
                for (Seed s : LEAF) {
                    float p=mod1(tSec/s.d-s.dl); c.save(); c.translate(w*s.l+sin(p*6.2832f)*s.dr*dp, -20*dp+p*(h+40*dp)); c.rotate(p*180);
                    rect.set(-s.s*.5f*dp,-3*dp,s.s*.5f*dp,3*dp); c.drawOval(rect,shP); c.restore();
                }
            }
            default -> { }
        }
    }

    private void lantern(Canvas c, float ax, float wp, float deg) {
        c.save(); c.translate(ax, 0); c.rotate(deg);
        float rx=wp*.42f, ry=wp*.5f, cy=wp*.85f;
        stP.setColor(0xFFE3B341); stP.setStrokeWidth(wp*.04f); c.drawLine(0,0,0,cy-ry,stP);
        shP.setColor(0xFFD9202B); rect.set(-rx,cy-ry,rx,cy+ry); c.drawOval(rect,shP);
        stP.setColor(0x8CF6D365); stP.setStrokeWidth(wp*.025f); rect.set(-rx*.55f,cy-ry,rx*.55f,cy+ry); c.drawOval(rect,stP);
        shP.setColor(0xFFE3B341);
        c.drawRoundRect(-rx*.4f,cy-ry-wp*.06f,rx*.4f,cy-ry+wp*.04f,4,4,shP);
        c.drawRoundRect(-rx*.4f,cy+ry-wp*.04f,rx*.4f,cy+ry+wp*.06f,4,4,shP);
        stP.setColor(0xFFC8102E); stP.setStrokeWidth(wp*.06f); c.drawLine(0,cy+ry+wp*.06f,0,cy+ry+wp*.42f,stP);
        c.restore();
    }

    private void moon(Canvas c, float x, float y, float r, float mult, int glow, int fill) {
        shP.setShader(new RadialGradient(x,y,r*mult,glow,0,Shader.TileMode.CLAMP)); c.drawCircle(x,y,r*mult,shP);
        shP.setShader(null); shP.setColor(fill); c.drawCircle(x,y,r,shP);
    }

    private void stars(Canvas c, float w, float h, float dp, int col, float yOff, float scale) {
        for (Seed s : SPARK) {
            float ph = (tSec/s.d + s.dl) % 1f;
            int a = (int)((.25f+.65f*(.5f+.5f*sin(ph*6.2832f)))*255);
            float cx=w*s.l, cy=h*Math.min(.85f, s.t+yOff), r=s.s*scale*dp, in=r*.22f;
            path.reset(); path.moveTo(cx,cy-r); path.lineTo(cx+in,cy-in); path.lineTo(cx+r,cy); path.lineTo(cx+in,cy+in);
            path.lineTo(cx,cy+r); path.lineTo(cx-in,cy+in); path.lineTo(cx-r,cy); path.lineTo(cx-in,cy-in); path.close();
            shP.setColor((col&0xFFFFFF)|(a<<24)); c.drawPath(path, shP);
        }
    }
}
