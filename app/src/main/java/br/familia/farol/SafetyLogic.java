package br.familia.farol;

/** Todos os tempos usam milissegundos desde o boot. Não guardar trajetos. */
final class SafetyLogic {
    private final long start;
    private long light = -1, air = -1, hit = -1, still = -1, sample = -1, mute;
    long deadline;
    private long away = -1;
    long fix = -1, contact = -1;
    boolean outside, lost, disconnected;
    int falls, exits, gaps, requests, replies, calls;
    String last = "";
    private final int duration;
    private boolean low;
    int warnings;
    SafetyLogic(long now) { this(now,60); }
    SafetyLogic(long now,int minutes) {
        if (minutes<0 || minutes>1440) throw new IllegalArgumentException();
        start=now;
        duration=minutes*60000;
    }
    boolean lowBattery(int value) {
        if (value>=25) low=false;
        if (low || value<0 || value>20) return false;
        low=true;
        warnings++;
        return true;
    }
    int left(long now) { return duration==0 ? Integer.MAX_VALUE : (int)Math.max(0L, duration - (now - start)); }
    int until(long now) { return (int)Math.max(0L, deadline - now); }

    // Hipótese experimental: pouca aceleração, impacto e repouso do aparelho.
    boolean motion(long now, float squared) {
        if (now <= sample || now < mute || deadline != 0) return false;
        if (sample < 0 || now - sample > 300) { light = -1; air = -1; hit = -1; still = -1; }
        sample = now;
        if (hit >= 0) {
            if (now - hit > 6500) { hit = -1; still = -1; return false; }
            if (squared < 66 || squared > 135) still = -1;
            else if (still < 0) still = now;
            else if (now - still >= 3000) {
                deadline = now + 30000;
                { light = -1; air = -1; hit = -1; still = -1; }
                return true;
            }
            return false;
        }
        if (squared < 16) {
            if (light < 0) light = now;
            if (now - light >= 120) air = now;
        } else {
            if (air >= 0 && now - air <= 800 && squared >= 576) hit = now;
            light = -1;
        }
        return false;
    }
    boolean cancel(long now) {
        if (deadline == 0 || now >= deadline) return false;
        deadline = 0;
        mute = now + 60000;
        return true;
    }
    String tick(long now) {
        String message = "";
        if (deadline > 0 && now >= deadline) {
            deadline = 0;
            mute = now + 60000;
            falls++;
            message = "Possível queda do celular. Verifique se está tudo bem.";
        }
        if (!lost && now - (fix < 0 ? start : fix) >= 120000) {
            lost = true;
            away = -1;
            gaps++;
            message += fix < 0 ? " Sem posição inicial confiável." : " Localização desatualizada.";
        }
        return message.trim();
    }
    // Cada medição tem de ser recente e nova. Exigir margem de precisão nas duas pontas.
    boolean usable(long stamp, long now, float accuracy) {
        return stamp > fix && stamp >= start && stamp <= now && now - stamp <= 20000
            && accuracy > 0 && accuracy <= 50;
    }
    String position(long stamp, float distance, float error, int radius) {
        String message = lost ? "Localização retomada." : "";
        if (stamp <= fix) return "";
        if (fix >= 0 && stamp - fix > 45000) away = -1;
        lost = false;
        fix = stamp;
        if (radius <= 0) return message;
        if (distance > radius + error) {
            if (!outside && away < 0) away = stamp;
            if (!outside && stamp - away >= 10000) {
                outside = true;
                exits++;
                return "O celular saiu da área segura.";
            }
        } else {
            away = -1;
            if (outside && distance + error < radius) {
                outside = false;
                return "O celular voltou à área segura.";
            }
        }
        return message;
    }
    String checkLink(long now) {
        if (disconnected || now - (contact < 0 ? start : contact) < 45000) return "";
        disconnected = true;
        return contact < 0 ? "Sem vínculo. Confira a rede, o endereço e o código." :
            "Sem conexão com o outro celular. Verifique o contato.";
    }
    String heard(long now) {
        boolean back = disconnected;
        disconnected = false;
        contact = now;
        return back ? "Conexão restabelecida." : "";
    }
    String packet(long now, String coords, int battery, boolean sensor, int radius) {
        int age = fix < 0 ? -1 : (int)Math.min(120000L,now - fix);
        return "S3|" + calls + "|" + falls + "|" + exits + "|" + gaps + "|" + replies
            + "|" + requests + "|" + (lost ? "lost" : fix < 0 ? "wait" : "ok")
            + "|" + age + "|" + (lost || age < 0 || age >= 120000 ? "" : coords)
            + "|" + battery + "|" + left(now) + "|" + (sensor ? "yes" : "no")
            + "|" + (radius == 0 ? "off" : outside ? "out" : "in") + "|" + radius;
    }
    static String[] unpack(String text) {
        String[] a = text.split("\\|", -1);
        if ((a.length != 15 && a.length != 18) || !a[0].equals("S3")) return null;
        for (int i = 1; i <= 6; i++) if (!a[i].matches("[0-9]{1,8}")) return null;
        if (!a[7].matches("lost|wait|ok") || !a[8].matches("-?[0-9]{1,9}")
            || !(a[9].isEmpty() || a[9].matches("-?[0-9.]{1,24},-?[0-9.]{1,24},[0-9]{1,3}"))
            || !a[10].matches("-?[0-9]{1,3}") || !a[11].matches("[0-9]{1,8}|2147483647")
            || !a[12].matches("yes|no") || !a[13].matches("in|out|off")
            || !a[14].matches("0|150|300|500|1000")) return null;
        if (a.length==18 && (!a[15].matches("[0-9]{1,8}") || !a[16].matches("0|[io][012]") || !a[17].matches("[0-9]{1,8}"))) return null;
        return a;
    }
    static boolean changed(String[] old, String[] next, int field) {
        return !next[field].equals(old == null || field>=old.length ? "0" : old[field]);
    }
}
