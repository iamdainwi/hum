package in.dainwi.hum;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Draws a cover for a song that has none: a string humming, seen over one full swing. Each song keeps its own colour and note. */
final class Sleeve {
    /** The paper, then the string. */
    private static final int[][] COLOURS = {
            {0xFFD97757, 0xFF141413},
            {0xFF788C5D, 0xFFFAF9F5},
            {0xFFC9A27C, 0xFF141413},
            {0xFF6A8CAF, 0xFFFAF9F5},
            {0xFFB0637D, 0xFFFAF9F5},
            {0xFF3D3D3A, 0xFFD97757}};
    /** A string can hum in halves, thirds and so on. */
    private static final int NOTES = 5;
    private static final int SWINGS = 19;
    private static final int STEPS = 120;

    static Bitmap draw(long song, int size) {
        // Songs that were added together get numbers in a row, so the colours change from one to the next.
        int[] colours = COLOURS[(int) (song % COLOURS.length)];
        long rest = song / COLOURS.length + song;
        int note = 1 + (int) (rest % NOTES);
        Bitmap sleeve = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sleeve);
        canvas.drawColor(colours[0]);
        if (rest / NOTES % 2 == 1) canvas.rotate(90, size / 2f, size / 2f);
        Paint string = new Paint(Paint.ANTI_ALIAS_FLAG);
        string.setStyle(Paint.Style.STROKE);
        string.setStrokeWidth(size * 0.004f);
        string.setColor(colours[1]);
        Path path = new Path();
        for (int swing = 0; swing < SWINGS; swing++) {
            double reach = size * 0.36 * Math.cos(Math.PI * swing / (SWINGS - 1));
            path.rewind();
            for (int step = 0; step <= STEPS; step++) {
                float x = size * step / (float) STEPS;
                float y = (float) (size / 2.0 + reach * Math.sin(Math.PI * note * step / STEPS));
                if (step == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            canvas.drawPath(path, string);
        }
        return sleeve;
    }
}
