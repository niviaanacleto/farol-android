package br.familia.farol;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

public final class FarolService extends AccessibilityService implements Runnable {
    private final android.os.Handler timer = new android.os.Handler();
    private Link link;
    private void suspend() {
        connected = false;
        timer.removeCallbacks(this);
        if (link != null) link.stop();
        getSharedPreferences("rules",0).edit().putBoolean("consent",false)
            .putString("rx","").putBoolean("vpn",false).commit();
        Notice.clear(this);
        disableSelf();
    }
    private int prevGroup = -1, prevAge = -1;
    private boolean resting(SharedPreferences pref) {
        String h = pref.getString("hours", "-");
        if ("-".equals(h)) return false;
        java.util.Calendar now = java.util.Calendar.getInstance();
        return Policy.paused(h, now.get(java.util.Calendar.HOUR_OF_DAY)*60 + now.get(java.util.Calendar.MINUTE));
    }
    @Override public void run() {
        if (!connected) return;
        if (!getSharedPreferences("rules",0).getBoolean("consent",false) || !Notice.show(this)) {
            suspend();
            return;
        }
        timer.postDelayed(this, 15000L);
        SharedPreferences pref = getSharedPreferences("rules", 0);
        if (!pref.getBoolean("consent",false) || !resting(pref)) return;
        AccessibilityNodeInfo n = getRootInActiveWindow();
        if (n == null) return;
        CharSequence pkg = n.getPackageName();
        n.recycle();
        if (pkg == null) return;
        int group = Policy.group(pkg.toString());
        if (group >= 4 && pref.getString("m",Policy.DEFAULTS).charAt(group) != '0')
            leave(SystemClock.elapsedRealtime());
    }
    static volatile boolean connected;
    private String previousModes, previousWords;
    private Policy policy;
    private long lastExit, lastCheck;
    private int remaining;

    @Override protected void onServiceConnected() {
        if (!getSharedPreferences("rules",0).getBoolean("consent",false) || !Notice.show(this)) {
            suspend();
            return;
        }
        connected = true;
        timer.removeCallbacks(this);
        timer.postDelayed(this, 15000L);
        if (link != null) link.stop();
        link = new Link(this, getSharedPreferences("rules",0));
        new Thread(link).start();
    }
    @Override public void onDestroy() { Notice.clear(this); connected = false; timer.removeCallbacks(this); if (link != null) link.stop(); super.onDestroy(); }
    @Override public void onInterrupt() {}

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (!connected) return;
        CharSequence name = e.getPackageName();
        if (name == null) return;
        String pkg = name.toString();
        int group = Policy.group(pkg);
        if (group < 0) return;
        SharedPreferences pref = getSharedPreferences("rules", 0);
        if (!pref.getBoolean("consent", false)) return;
        String modes = pref.getString("m", Policy.DEFAULTS);
        String words = pref.getString("w", "");
        int age = pref.getInt("age",Policy.DEFAULT_AGE);
        if (prevAge != age || prevGroup != group || !modes.equals(previousModes) || !words.equals(previousWords)) {
            prevGroup = group;
            prevAge = age;
            policy = new Policy(modes, Policy.forApp(words, group), age);
            previousModes = modes;
            previousWords = words;
        }
        int mode = policy.mode(pkg);
        if (mode == 0) return;
        long now = SystemClock.elapsedRealtime();
        if (lastExit != 0 && now - lastExit < 350L) return;
        if (mode == 1 || resting(pref)) {
            // Para conversas, somente o pacote e o evento de abertura. Não percorre a tela.
            if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) leave(now);
            else if (group >= 4) {
                AccessibilityNodeInfo focus = getRootInActiveWindow();
                if (focus != null) {
                    CharSequence current = focus.getPackageName();
                    focus.recycle();
                    if (current != null && pkg.contentEquals(current)) leave(now);
                }
            }
            return;
        }
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && now - lastCheck < 160L) return;
        lastCheck = now;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        remaining = 160;
        boolean stop = contains(root, pkg, 0);
        root.recycle();
        if (stop) leave(now);
    }
    private boolean contains(AccessibilityNodeInfo n, String pkg, int depth) {
        if (depth > 16 || remaining <= 0 || !pkg.contentEquals(n.getPackageName() == null
                ? "" : n.getPackageName()) || n.isPassword() || n.isEditable()) return false;
        remaining--;
        String id = n.getViewIdResourceName();
        if (Policy.privateArea(id)) return false;
        if (n.isVisibleToUser() && (policy.restricted(n.getText(), id)
                || policy.restricted(n.getContentDescription(), id))) return true;
        int count = Math.min(n.getChildCount(), 80);
        for (int i = 0; i < count && remaining > 0; i++) {
            AccessibilityNodeInfo child = n.getChild(i);
            if (child == null) continue;
            boolean found = contains(child, pkg, depth + 1);
            child.recycle();
            if (found) return true;
        }
        return false;
    }
    private void leave(long now) {
        if (performGlobalAction(GLOBAL_ACTION_HOME)) {
            lastExit = now;
            Toast.makeText(this, "Farol • Acesso limitado pela família", Toast.LENGTH_SHORT).show();
        }
    }
}
