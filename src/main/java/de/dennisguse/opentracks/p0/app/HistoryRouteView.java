package de.dennisguse.opentracks.p0.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import java.util.List;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.ui.util.ThemeUtils;

/** Honest standalone historical geometry. No tiles, GPS, network, or imaginary geography. */
public final class HistoryRouteView extends View {
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), marker = new Paint(Paint.ANTI_ALIAS_FLAG);
    private List<RouteGeometry.Point> points = List.of();
    private List<RouteGeometry.ScreenPoint> projected = List.of();
    public HistoryRouteView(Context context, AttributeSet attrs) {
        super(context, attrs);
        line.setColor(ThemeUtils.colorOr(context, R.attr.gardeniaAccent, ThemeUtils.getTextColorPrimary(context)));
        line.setStrokeWidth(3 * getResources().getDisplayMetrics().density);
        line.setStrokeCap(Paint.Cap.ROUND);
        // Precision Light uses a pale lime accent. Its theme-provided contrast
        // companion keeps the real route visible while retaining the accent core.
        outline.setColor(ThemeUtils.colorOr(context, R.attr.gardeniaAccentText, line.getColor()));
        outline.setStrokeWidth(5 * getResources().getDisplayMetrics().density);
        outline.setStrokeCap(Paint.Cap.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    public void bind(List<RouteGeometry.Point> values) { points = values; project(); invalidate(); }
    private void project() { projected = RouteGeometry.project(points, getWidth(), getHeight(), 20 * getResources().getDisplayMetrics().density); }
    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) { project(); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        RouteGeometry.ScreenPoint previous = null;
        float radius = 6 * getResources().getDisplayMetrics().density;
        for (var point : projected) {
            if (previous != null && !point.breakBefore()) {
                canvas.drawLine(previous.x(), previous.y(), point.x(), point.y(), outline);
                canvas.drawLine(previous.x(), previous.y(), point.x(), point.y(), line);
            }
            canvas.drawCircle(point.x(), point.y(), outline.getStrokeWidth() / 2, outline);
            canvas.drawCircle(point.x(), point.y(), line.getStrokeWidth() / 2, line);
            previous = point;
        }
        if (!projected.isEmpty()) {
            var start = projected.get(0); var end = projected.get(projected.size() - 1);
            marker.setColor(0xff16834b); canvas.drawCircle(start.x(), start.y(), radius, marker);
            if (projected.size() > 1) {
                marker.setColor(0xffd35432);
                // Square end also distinguishes overlapping endpoints and color blindness.
                canvas.drawRect(end.x()-radius*.7f, end.y()-radius*.7f, end.x()+radius*.7f, end.y()+radius*.7f, marker);
            }
        }
    }
}
