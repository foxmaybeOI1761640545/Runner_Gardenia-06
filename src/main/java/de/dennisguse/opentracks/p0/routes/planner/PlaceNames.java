package de.dennisguse.opentracks.p0.routes.planner;
import java.text.Normalizer;
import java.util.Locale;
public final class PlaceNames {
    private static final java.util.regex.Pattern SPACE=java.util.regex.Pattern.compile("[\\p{Z}\\s]+");
    public static String normalize(String text){return SPACE.matcher(Normalizer.normalize(text,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)).replaceAll("").strip();}
    private PlaceNames(){}
}
