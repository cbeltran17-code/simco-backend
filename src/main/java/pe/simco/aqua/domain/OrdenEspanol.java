package pe.simco.aqua.domain;

import com.ibm.icu.text.Collator;
import com.ibm.icu.util.ULocale;
import java.util.Comparator;

/** Equivale a localeCompare(b, 'es', { sensitivity: 'base' }). */
public final class OrdenEspanol {
    private static final Collator COLLATOR = crear();

    public static final Comparator<String> INSTANCIA = COLLATOR::compare;

    private OrdenEspanol() { }

    private static Collator crear() {
        Collator c = Collator.getInstance(new ULocale("es"));
        c.setStrength(Collator.PRIMARY);
        return c.freeze();
    }
}
