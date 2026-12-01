/*
 * Koiros: sets the Koiros live wallpaper from a root shell. GPL-3.0-or-later; see LICENSE.
 */
package org.ostadix.koilife;

import java.lang.reflect.Method;

/**
 * Run from a root shell with the installed APK as the class path, so no build
 * tools are needed on the phone:
 *
 *     su 1000 -c "cd / && CLASSPATH=$(pm path org.ostadix.koilife | cut -d: -f2) \
 *         app_process /system/bin org.ostadix.koilife.SetWallpaper"
 *
 * (as the system user, 1000: plain root owns no package, and the service
 * checks the caller's package; the shell user, 2000, also works where it
 * holds SET_WALLPAPER_COMPONENT)
 *
 * Android has no shell command for a live wallpaper, and drops a live
 * wallpaper whose app crashes, leaving the plain default. This asks the
 * wallpaper service directly, as the wallpaper picker does, for both the home
 * and lock screens. The service's method has changed across Android versions,
 * so it takes whichever this phone has. No Android types are compiled in: it
 * runs outside an app, before any Context exists.
 */
public final class SetWallpaper {
    private static final String COMPONENT = "org.ostadix.koilife/org.ostadix.koilife.PondWallpaperService";
    /** WallpaperManager.FLAG_SYSTEM | FLAG_LOCK: home and lock screens. */
    private static final int BOTH = 3;

    private SetWallpaper() { }

    public static void main(String[] args) throws Exception {
        String flat = args.length > 0 ? args[0] : COMPONENT;
        Object component = Class.forName("android.content.ComponentName")
            .getMethod("unflattenFromString", String.class).invoke(null, flat);
        Object binder = Class.forName("android.os.ServiceManager")
            .getMethod("getService", String.class).invoke(null, "wallpaper");
        Object service = Class.forName("android.app.IWallpaperManager$Stub")
            .getMethod("asInterface", Class.forName("android.os.IBinder")).invoke(null, binder);
        int user = currentUser();

        Method checked = null, plain = null;
        for (Method m : service.getClass().getMethods()) {
            if (m.getName().equals("setWallpaperComponentChecked")) checked = m;
            if (m.getName().equals("setWallpaperComponent") && m.getParameterTypes().length == 1) plain = m;
        }
        if (checked != null) {
            try {
                checked.invoke(service, arguments(checked.getParameterTypes(), component, user));
                System.out.println("Koiros is the wallpaper (home and lock): " + flat);
                return;
            } catch (ReflectiveOperationException | RuntimeException e) {
                System.err.println("Full form refused (" + cause(e) + "); trying the home-screen form");
            }
        }
        if (plain == null) throw new IllegalStateException("This Android has no wallpaper-component method");
        plain.invoke(service, component);
        System.out.println("Koiros is the wallpaper (home; the lock screen follows it unless set apart): " + flat);
    }

    /**
     * Fills the checked method's parameters: the wallpaper (a ComponentName, or
     * on Android 16+ a WallpaperDescription built from one), the calling
     * package, then the screens and the user.
     */
    private static Object[] arguments(Class<?>[] types, Object component, int user) throws Exception {
        Object[] values = new Object[types.length];
        int ints = 0;
        for (int i = 0; i < types.length; i++) {
            Class<?> t = types[i];
            if (i == 0) {
                values[i] = t.isInstance(component) ? component : description(t, component);
            } else if (t == String.class) {
                values[i] = callingPackage();
            } else if (t == int.class) {
                values[i] = ints++ == 0 ? BOTH : user;
            }
        }
        return values;
    }

    private static Object description(Class<?> type, Object component) throws Exception {
        Class<?> builder = Class.forName(type.getName() + "$Builder");
        Object b = builder.getConstructor().newInstance();
        builder.getMethod("setComponent", component.getClass()).invoke(b, component);
        return builder.getMethod("build").invoke(b);
    }

    /** The service checks that the named package belongs to the caller: system (1000) owns "android", shell (2000) its own. */
    private static String callingPackage() {
        int uid = 0;
        try {
            uid = (Integer) Class.forName("android.os.Process").getMethod("myUid").invoke(null);
        } catch (ReflectiveOperationException | RuntimeException ignored) { }
        return uid == 2000 ? "com.android.shell" : "android";
    }

    private static int currentUser() {
        try {
            return (Integer) Class.forName("android.app.ActivityManager").getMethod("getCurrentUser").invoke(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    private static String cause(Throwable e) {
        while (e.getCause() != null) e = e.getCause();
        return e.toString();
    }
}
