package br.edu.ufersa.pw.bairro.localizacao;

public final class Distancia {

    private static final double RAIO_TERRA_METROS = 6_371_000;

    private Distancia() {
    }

    // Formula de Haversine: distancia em linha reta sobre a esfera, em metros.
    public static double metros(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * RAIO_TERRA_METROS * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
