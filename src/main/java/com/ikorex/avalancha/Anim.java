package com.ikorex.avalancha;

/** Coreografía del pingüino. t = tiempo total, d = ticks desde el último cambio de pose. */
public final class Anim {
    public float salto, giro, balanceo, alto = 1, ancho = 1;
    public float alaIzq, alaDer, cabeza, cabeceo, pataIzq, pataDer;

    private static float sin(float x) { return (float) Math.sin(x); }

    public static Anim de(boolean despierto, float t, float d) {
        Anim a = new Anim();
        float rebote = d < 20 ? (float) (Math.cos(d * 0.8) * Math.exp(-d * 0.18)) : 0;
        a.alto = 1 - 0.35f * rebote;
        a.ancho = 1 + 0.2f * rebote;
        if (!despierto) {
            float aire = sin(t * 0.08f);
            a.alto *= 1 + 0.06f * aire;
            a.ancho *= 1 - 0.02f * aire;
            a.balanceo = sin(t * 0.04f) * 2.5f;
            float tic = t % 160;                       // cada 8 s se sacude soñando
            if (tic < 12) a.balanceo += sin(tic * 1.6f) * 4 * (1 - tic / 12);
            return a;
        }
        if (d < 30) {                                  // susto: salto con vuelta completa
            float f = Math.max(0, (d - 8) / 22);
            a.salto = sin(f * 3.1416f) * 0.6f;
            a.giro = 360 * f * f * (3 - 2 * f);
            a.alaIzq = a.alaDer = 8 + (22 + 35 * sin(d * 1.3f)) * Math.min(1, (30 - d) / 8);
        } else if (d < 60) {                           // bostezo y estirón
            float f = sin((d - 30) / 30 * 3.1416f);
            a.alaIzq = a.alaDer = 8 + 110 * f;
            a.alto *= 1 + 0.12f * f;
            a.ancho *= 1 - 0.05f * f;
            a.cabeceo = 22 * f;
        } else if (d < 100) {                          // baile
            float p = (d - 60) * 0.47f;
            float e = Math.min(1, Math.min((d - 60) / 6, (100 - d) / 6)); // entra y sale sin tirones
            a.balanceo = e * sin(p) * 14;
            a.pataIzq = e * Math.max(0, sin(p)) * 0.12f;
            a.pataDer = e * Math.max(0, -sin(p)) * 0.12f;
            a.salto = e * Math.abs(sin(p)) * 0.08f;
            a.cabeza = -e * sin(p) * 12;
            a.alaIzq = 8 + e * (27 + 30 * sin(p));
            a.alaDer = 8 + e * (27 - 30 * sin(p));
        } else {                                       // saluda
            float entra = Math.min(1, (d - 100) / 8);
            a.alaDer = 8 + entra * (117 + 25 * sin(d * 0.8f));
            a.alaIzq = 8;
            a.cabeza = entra * 10;
            a.balanceo = entra * -4;
        }
        return a;
    }
}
