package br.familia.farol;

/** Só há alerta após duas medições consistentes por pelo menos dez segundos. */
final class Zone {
    private int stable, pending;
    private long last = -1, since;
    int observe(long stamp, float distance, float uncertainty, int radius) {
        if (stamp <= last || radius<=0) return 0;
        if (last>=0 && stamp-last>45000) pending=0;
        last=stamp;
        int side=distance+uncertainty<radius ? 1 : distance>radius+uncertainty ? -1 : 0;
        if (side==0 || side==stable) { pending=0; return 0; }
        if (side!=pending) { pending=side; since=stamp; return 0; }
        if (stamp-since<10000) return 0;
        boolean first=stable==0;
        stable=side;
        pending=0;
        return first ? 0 : side;
    }
}
