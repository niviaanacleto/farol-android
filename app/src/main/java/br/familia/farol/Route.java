package br.familia.farol;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.List;

/** Endpoints are literal IPv4 addresses. Never send to a public host or silently
 * fall back from an active private VPN to another transport. */
final class Route {
    private Route() {}
    static boolean overlay(String ip) {
        if (ip == null || !ip.matches("100\\.[0-9]{2,3}\\.[0-9]{1,3}\\.[0-9]{1,3}")) return false;
        String[] octets = ip.split("\\.");
        int second = Integer.parseInt(octets[1]);
        int third = Integer.parseInt(octets[2]);
        int last = Integer.parseInt(octets[3]);
        return second >= 64 && second <= 127 && third <= 255 && last <= 255
            && !"100.100.100.100".equals(ip)
            && !(second == 115 && (third == 92 || third == 93));
    }
    static boolean accept(InetAddress ip, boolean internet) {
        if (!(ip instanceof Inet4Address)) return false;
        return internet ? overlay(ip.getHostAddress()) : ip.isSiteLocalAddress();
    }
    static InetAddress local(Context host, boolean internet) {
        try {
            ConnectivityManager cm = (ConnectivityManager) host.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network net = cm.getActiveNetwork();
            if (net == null) return null;
            NetworkCapabilities caps = cm.getNetworkCapabilities(net);
            if (caps == null || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) != internet)
                return null;
            if (!internet && !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return null;
            LinkProperties props = cm.getLinkProperties(net);
            if (props == null) return null;
            List<LinkAddress> addresses = props.getLinkAddresses();
            for (int i=0; i<addresses.size(); i++) {
                InetAddress address = addresses.get(i).getAddress();
                if (accept(address, internet)) return address;
            }
        } catch (RuntimeException ignored) {
            // During network changes the system can remove the network mid-query.
        }
        return null;
    }
    static String display(Context host, boolean internet) {
        InetAddress value = local(host, internet);
        return value == null ? "" : value.getHostAddress();
    }
    static InetAddress target(String ip) throws Exception {
        if (ip == null || !ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return null;
        String[] octets = ip.split("\\.");
        for (String s : octets) {
            if (Integer.parseInt(s)>255 || (s.length()>1 && s.startsWith("0"))) return null;
        }
        InetAddress a = InetAddress.getByName(ip);
        if (!ip.equals(a.getHostAddress()) || !accept(a, overlay(ip))) return null;
        return a;
    }
}
