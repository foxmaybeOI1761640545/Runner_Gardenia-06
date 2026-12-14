package de.dennisguse.opentracks.p0.routes.planner;
import java.text.Normalizer;
import java.util.Locale;
public final class PlaceNames {
    public static String normalize(String text){return Normalizer.normalize(text,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[\\p{Z}\\s]+","").strip();}
    private PlaceNames(){}
}
