Add-Type -AssemblyName System.Drawing
Add-Type @"
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;

public static class LogoGen {
    // Build a 32bpp matte: keep RGB, derive alpha from the brightest channel so the
    // pure-black logo background becomes transparent while the (often dark-blue) mark stays solid.
    public static Bitmap BuildMatte(Bitmap src, int lo, int hi) {
        int w = src.Width, h = src.Height;
        Bitmap dst = new Bitmap(w, h, PixelFormat.Format32bppArgb);
        Rectangle r = new Rectangle(0,0,w,h);
        BitmapData sd = src.LockBits(r, ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
        BitmapData dd = dst.LockBits(r, ImageLockMode.WriteOnly, PixelFormat.Format32bppArgb);
        int n = sd.Stride * h;
        byte[] sb = new byte[n]; byte[] db = new byte[n];
        System.Runtime.InteropServices.Marshal.Copy(sd.Scan0, sb, 0, n);
        for (int i = 0; i < n; i += 4) {
            int b = sb[i], g = sb[i+1], rr = sb[i+2];
            int maxc = Math.Max(rr, Math.Max(g, b));
            int a;
            if (maxc <= lo) a = 0;
            else if (maxc >= hi) a = 255;
            else a = (maxc - lo) * 255 / (hi - lo);
            db[i] = (byte)b; db[i+1] = (byte)g; db[i+2] = (byte)rr; db[i+3] = (byte)a;
        }
        System.Runtime.InteropServices.Marshal.Copy(db, 0, dd.Scan0, n);
        src.UnlockBits(sd); dst.UnlockBits(dd);
        return dst;
    }

    public static Rectangle ContentBox(Bitmap matte, int alphaThr) {
        int w = matte.Width, h = matte.Height;
        Rectangle r = new Rectangle(0,0,w,h);
        BitmapData md = matte.LockBits(r, ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
        int n = md.Stride * h; byte[] mb = new byte[n];
        System.Runtime.InteropServices.Marshal.Copy(md.Scan0, mb, 0, n);
        matte.UnlockBits(md);
        int minX=w, minY=h, maxX=0, maxY=0;
        for (int y=0; y<h; y++) for (int x=0; x<w; x++) {
            if (mb[y*md.Stride + x*4 + 3] > alphaThr) {
                if (x<minX) minX=x; if (x>maxX) maxX=x;
                if (y<minY) minY=y; if (y>maxY) maxY=y;
            }
        }
        return Rectangle.FromLTRB(minX, minY, maxX+1, maxY+1);
    }

    // Same as ContentBox but restricted to a vertical band [yMin, yMax) — used to isolate the wordmark.
    public static Rectangle ContentBoxBand(Bitmap matte, int alphaThr, int yMin, int yMax) {
        int w = matte.Width, h = matte.Height;
        if (yMax > h) yMax = h;
        Rectangle r = new Rectangle(0,0,w,h);
        BitmapData md = matte.LockBits(r, ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
        int n = md.Stride * h; byte[] mb = new byte[n];
        System.Runtime.InteropServices.Marshal.Copy(md.Scan0, mb, 0, n);
        matte.UnlockBits(md);
        int minX=w, minY=h, maxX=0, maxY=0;
        for (int y=yMin; y<yMax; y++) for (int x=0; x<w; x++) {
            if (mb[y*md.Stride + x*4 + 3] > alphaThr) {
                if (x<minX) minX=x; if (x>maxX) maxX=x;
                if (y<minY) minY=y; if (y>maxY) maxY=y;
            }
        }
        return Rectangle.FromLTRB(minX, minY, maxX+1, maxY+1);
    }

    // Draw source rect into a transparent canvas of given size, content scaled to `inner` px, centered.
    public static void Render(Bitmap matte, Rectangle srcRect, int canvas, int inner, string outPath) {
        Bitmap dst = new Bitmap(canvas, canvas, PixelFormat.Format32bppArgb);
        using (Graphics gfx = Graphics.FromImage(dst)) {
            gfx.Clear(Color.Transparent);
            gfx.InterpolationMode = InterpolationMode.HighQualityBicubic;
            gfx.PixelOffsetMode = PixelOffsetMode.HighQuality;
            gfx.CompositingQuality = CompositingQuality.HighQuality;
            gfx.SmoothingMode = SmoothingMode.HighQuality;
            int off = (canvas - inner) / 2;
            Rectangle destRect = new Rectangle(off, off, inner, inner);
            using (ImageAttributes ia = new ImageAttributes()) {
                ia.SetWrapMode(WrapMode.TileFlipXY);
                gfx.DrawImage(matte, destRect, srcRect.X, srcRect.Y, srcRect.Width, srcRect.Height, GraphicsUnit.Pixel, ia);
            }
        }
        dst.Save(outPath, ImageFormat.Png);
        dst.Dispose();
    }

    // Draw source rect into a canvas of exact width, height preserving aspect (for the full wordmark logo).
    public static void RenderFit(Bitmap matte, Rectangle srcRect, int targetW, string outPath) {
        int targetH = (int)Math.Round(targetW * (double)srcRect.Height / srcRect.Width);
        Bitmap dst = new Bitmap(targetW, targetH, PixelFormat.Format32bppArgb);
        using (Graphics gfx = Graphics.FromImage(dst)) {
            gfx.Clear(Color.Transparent);
            gfx.InterpolationMode = InterpolationMode.HighQualityBicubic;
            gfx.PixelOffsetMode = PixelOffsetMode.HighQuality;
            gfx.CompositingQuality = CompositingQuality.HighQuality;
            gfx.SmoothingMode = SmoothingMode.HighQuality;
            using (ImageAttributes ia = new ImageAttributes()) {
                ia.SetWrapMode(WrapMode.TileFlipXY);
                gfx.DrawImage(matte, new Rectangle(0,0,targetW,targetH), srcRect.X, srcRect.Y, srcRect.Width, srcRect.Height, GraphicsUnit.Pixel, ia);
            }
        }
        dst.Save(outPath, ImageFormat.Png);
        dst.Dispose();
    }
}
"@ -ReferencedAssemblies System.Drawing

$src = "C:\Users\Christophe\Downloads\ChatGPT Image Jun 25, 2026, 09_33_35 AM.png"
$res = "C:\AI\Android\choisto-player\app\src\main\res"
$bmp = New-Object System.Drawing.Bitmap($src)
$matte = [LogoGen]::BuildMatte($bmp, 10, 40)
$bmp.Dispose()

# Monogram bbox (measured): x[397..818] y[283..704], padded a touch.
$pad = 8
$markRect = [System.Drawing.Rectangle]::FromLTRB(397-$pad, 283-$pad, 818+1+$pad, 704+1+$pad)
"Mark srcRect: $($markRect.X),$($markRect.Y) $($markRect.Width)x$($markRect.Height)"

# --- Launcher adaptive foreground PNGs: full-bleed 108dp canvas, mark sits inside the
#     ~66dp adaptive-icon safe zone so Pixel's circular mask has breathing room. ---
$dens = @{ "drawable-mdpi"=108; "drawable-hdpi"=162; "drawable-xhdpi"=216; "drawable-xxhdpi"=324; "drawable-xxxhdpi"=432 }
foreach ($k in $dens.Keys) {
    $c = $dens[$k]
    $inner = [int][Math]::Round($c * 0.63)
    $out = Join-Path $res "$k\ic_launcher_foreground.png"
    [LogoGen]::Render($matte, $markRect, $c, $inner, $out)
    "  $k -> ${c}px (mark ${inner}px)"
}

# --- Splash icon: 512 transparent canvas. Le système dessine l'icône à ~240dp ; à 0.46 le
#     monogramme fait ~110dp apparent, calé sur le splash Compose (Image 162dp * 0.68 ≈ 110dp). ---
$splashOut = Join-Path $res "drawable-nodpi\ic_splash_icon.png"
[LogoGen]::Render($matte, $markRect, 512, [int][Math]::Round(512*0.46), $splashOut)
"Splash icon -> $splashOut"

# --- Full wordmark logo for the login screen: trim to content, transparent, width 720. ---
$box = [LogoGen]::ContentBox($matte, 24)
# small symmetric padding
$bp = 12
$logoRect = [System.Drawing.Rectangle]::FromLTRB([Math]::Max(0,$box.Left-$bp), [Math]::Max(0,$box.Top-$bp), $box.Right+$bp, $box.Bottom+$bp)
"Logo content box: $($box.X),$($box.Y) $($box.Width)x$($box.Height)"
$logoOut = Join-Path $res "drawable-nodpi\logo_full.png"
[LogoGen]::RenderFit($matte, $logoRect, 720, $logoOut)
"Full logo -> $logoOut"

# --- Wordmark seul ("choisto PLAYER") pour le splash : bande sous le monogramme (y > 710). ---
$wbox = [LogoGen]::ContentBoxBand($matte, 24, 712, 1010)
$wp = 10
$wmRect = [System.Drawing.Rectangle]::FromLTRB([Math]::Max(0,$wbox.Left-$wp), [Math]::Max(0,$wbox.Top-$wp), $wbox.Right+$wp, $wbox.Bottom+$wp)
"Wordmark box: $($wbox.X),$($wbox.Y) $($wbox.Width)x$($wbox.Height)"
$wmOut = Join-Path $res "drawable-nodpi\logo_wordmark.png"
[LogoGen]::RenderFit($matte, $wmRect, 560, $wmOut)
"Wordmark -> $wmOut"

$matte.Dispose()
"DONE"
