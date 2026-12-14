package de.dennisguse.opentracks;

public class TestApplication extends Startup {
    /** Explicit policy simulation only; never evidence of an OS permission dialog or physical GNSS. */
    public static volatile int plannerPermissionMode; // 0=system, 1=denied, 2=coarse-only
    @Override public int checkSelfPermission(String permission){
        boolean location=android.Manifest.permission.ACCESS_FINE_LOCATION.equals(permission)||android.Manifest.permission.ACCESS_COARSE_LOCATION.equals(permission);
        if(location&&plannerPermissionMode==1)return android.content.pm.PackageManager.PERMISSION_DENIED;
        if(plannerPermissionMode==2&&android.Manifest.permission.ACCESS_FINE_LOCATION.equals(permission))return android.content.pm.PackageManager.PERMISSION_DENIED;
        return super.checkSelfPermission(permission);
    }
    @Override
    public String getDatabaseName() {
        // null will make SQLiteOpenHelper create an in-memory database
        return null;
    }
}
