package br.familia.farol;

import android.content.SharedPreferences;
import android.location.Location;

/** Só há três pontos definidos manualmente. A posição do telefone não é gravada. */
final class Places {
    private final SharedPreferences pref;
    private final Location[] centers = new Location[3];
    private final String[] names = {"Casa","Escola","Outro local"};
    private final Zone[] zones = {new Zone(),new Zone(),new Zone()};
    private int changes;
    private String latest = "0";

    Places(SharedPreferences data) {
        pref = data;
        for (int i=0;i<3;i++) {
            String[] v = data.getString("p"+i,"").split(",");
            if (v.length!=3) continue;
            try {
                Location l = new Location("farol");
                l.setLatitude(Double.parseDouble(v[0]));
                l.setLongitude(Double.parseDouble(v[1]));
                l.setAccuracy(Float.parseFloat(v[2]));
                centers[i]=l;
            } catch (IllegalArgumentException invalid) { centers[i]=null; }
        }
    }
    String list() {
        String flags="";
        for (int i=0;i<3;i++) flags+=centers[i]==null?"0":"1";
        return flags;
    }
    String set(int i, Location point) {
        if (i<0 || i>=3) return "";
        String value = point==null ? "" : point.getLatitude()+","+point.getLongitude()+","+point.getAccuracy();
        if (!pref.edit().putString("p"+i,value).commit()) return "Não foi possível salvar.";
        centers[i]=point==null ? null : new Location(point);
        zones[i]=new Zone();
        return names[i] + (point==null ? " removido." : " salvo neste aparelho.");
    }
    String update(long stamp,Location point,int radius) {
        String result="";
        if (radius==0) return result;
        for (int i=0;i<3;i++) {
            Location center=centers[i];
            if (center==null) continue;
            int change=zones[i].observe(stamp,point.distanceTo(center),point.getAccuracy()+center.getAccuracy(),radius);
            if (change!=0) {
                changes++;
                latest=(change>0 ? "i" : "o")+i;
                result+=describe(latest)+" ";
            }
        }
        return result.trim();
    }
    static String describe(String code) {
        if (!code.matches("[io][012]")) return "";
        String name = code.endsWith("0") ? "Casa" : code.endsWith("1") ? "Escola" : "Outro local";
        return (code.startsWith("i") ? "Entrada em " : "Saída de ") + name + ".";
    }
    String packet() { return "|"+changes+"|"+latest; }
}
