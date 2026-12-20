package till.edu.quanlyphongtro;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.Locale;

final class RevenueChartView extends View {
    private final String[] labels;
    private final long[] values;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    RevenueChartView(Context context, String[] labels, long[] values) {
        super(context);
        this.labels = labels;
        this.values = values;
        setBackgroundColor(0xFFFFFFFF);
        setContentDescription("Biểu đồ doanh thu đã thu trong sáu tháng gần nhất");
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float left = 68 * density;
        float right = getWidth() - 12 * density;
        float top = 18 * density;
        float bottom = getHeight() - 34 * density;
        float chartHeight = Math.max(1, bottom - top);
        long max = 0;
        for (long value : values) max = Math.max(max, value);
        if (max == 0) max = 1;

        paint.setTextSize(10 * density);
        paint.setStrokeWidth(1 * density);
        paint.setColor(0xFFE5E7EB);
        for (int tick = 0; tick <= 4; tick++) {
            float y = bottom - chartHeight * tick / 4f;
            canvas.drawLine(left, y, right, y, paint);
            paint.setColor(0xFF64748B);
            paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(shortMoney(max * tick / 4), left - 6 * density, y + 3 * density, paint);
            paint.setColor(0xFFE5E7EB);
        }

        float slotWidth = (right - left) / Math.max(1, values.length);
        for (int i = 0; i < values.length; i++) {
            float barHeight = chartHeight * values[i] / max;
            float center = left + slotWidth * (i + 0.5f);
            paint.setColor(0xFF00796B);
            canvas.drawRoundRect(new RectF(center - slotWidth * .28f, bottom - barHeight,
                    center + slotWidth * .28f, bottom), 4 * density, 4 * density, paint);
            paint.setColor(0xFF616161);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(labels[i], center, getHeight() - 10 * density, paint);
        }
    }

    private String shortMoney(long value) {
        if (value >= 1_000_000) return String.format(Locale.getDefault(), "%.1ftr", value / 1_000_000f);
        if (value >= 1_000) return String.format(Locale.getDefault(), "%.0fk", value / 1_000f);
        return String.valueOf(value);
    }
}
