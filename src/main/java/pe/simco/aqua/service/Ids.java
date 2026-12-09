package pe.simco.aqua.service;

import java.util.UUID;

final class Ids {
    private Ids() { }

    static String nuevo(String prefijo) {
        return prefijo + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
    }
}
