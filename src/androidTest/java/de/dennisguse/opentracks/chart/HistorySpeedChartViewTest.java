package de.dennisguse.opentracks.chart;

import android.graphics.*;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.settings.UnitSystem;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class HistorySpeedChartViewTest {
    private ChartValueSeries series(ChartView view,String name){try{var f=ChartView.class.getDeclaredField(name);f.setAccessible(true);return (ChartValueSeries)f.get(view);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private void draw(ChartView view){view.layout(0,0,700,400);var bitmap=Bitmap.createBitmap(700,400,Bitmap.Config.ARGB_8888);try{view.draw(new Canvas(bitmap));}finally{bitmap.recycle();}}
    @Test public void speedPanelShowsOnlySpeedAndSplitsEveryMissingInterval(){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            var view=new ChartView(new android.view.ContextThemeWrapper(ApplicationProvider.getApplicationContext(),de.dennisguse.opentracks.R.style.DayNightColorTheme),null);view.setSpeedOnly();view.setUnitSystem(UnitSystem.IMPERIAL_FEET);
            view.addChartPoints(List.of(new ChartPoint(1000,null,5d,null,100d,null,null),new ChartPoint(2000,null,7d,null,110d,null,null),new ChartPoint(3000,null,null,null,null,null,null),new ChartPoint(4000,null,4d,null,120d,null,null),new ChartPoint(5000,null,6d,null,130d,null,null)));
            draw(view);assertEquals(de.dennisguse.opentracks.ui.util.ThemeUtils.colorOr(view.getContext(),de.dennisguse.opentracks.R.attr.gardeniaChart,de.dennisguse.opentracks.ui.util.ThemeUtils.getTextColorPrimary(view.getContext())),series(view,"speedSeries").getMarkerPaint().getColor());assertTrue(series(view,"speedSeries").isEnabled());assertFalse(series(view,"heartRateSeries").isEnabled());assertFalse(series(view,"elevationSeries").isEnabled());assertFalse(series(view,"paceSeries").isEnabled());
            var measure=new PathMeasure(series(view,"speedSeries").getPath(),false);int contours=0;do{if(measure.getLength()>0)contours++;}while(measure.nextContour());assertEquals(2,contours);assertEquals(UnitSystem.IMPERIAL_FEET,view.getUnitSystem());
        });
    }
    @Test public void separateOriginalHeartPanelKeepsItsOwnSeriesAndRawPoints(){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            var heart=new ChartView(new android.view.ContextThemeWrapper(ApplicationProvider.getApplicationContext(),de.dennisguse.opentracks.R.style.DayNightColorTheme),null);heart.setHeartRateOnly();heart.setRawHeartRatePoints(List.of(new HeartRatePlot.Point(1000,80,true),new HeartRatePlot.Point(2000,120,false)));draw(heart);
            var speed=new ChartView(new android.view.ContextThemeWrapper(ApplicationProvider.getApplicationContext(),de.dennisguse.opentracks.R.style.DayNightColorTheme),null);speed.setSpeedOnly();draw(speed);
            assertTrue(series(heart,"heartRateSeries").isEnabled());assertFalse(series(heart,"speedSeries").isEnabled());assertFalse(heart.heartRatePath().isEmpty());assertTrue(heart.heartRateAxisMax()>=120);
        });
    }
}
