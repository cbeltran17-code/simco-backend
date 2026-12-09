package pe.simco.aqua.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.filter.OncePerRequestFilter;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.exception.ErrorRespuesta;

/** Ventana fija de un minuto por IP en login y endpoints públicos sensibles. En memoria: una sola instancia. */
class LimitePeticionesFilter extends OncePerRequestFilter {
    private final int maximo;
    private final ObjectMapper json;
    private final Map<String, Integer> cuentas = new ConcurrentHashMap<>();
    private volatile long minutoActual;

    LimitePeticionesFilter(int maximo, ObjectMapper json) {
        this.maximo = maximo;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String ruta = req.getRequestURI().substring(req.getContextPath().length());
        return "OPTIONS".equals(req.getMethod())
                || !(ruta.equals("/auth/login") || ruta.startsWith("/public/inscripciones"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {
        long minuto = System.currentTimeMillis() / 60_000;
        if (minuto != minutoActual) {
            minutoActual = minuto;
            cuentas.clear();
        }
        if (cuentas.merge(req.getRemoteAddr(), 1, Integer::sum) > maximo) {
            var codigo = CodigoError.DEMASIADAS_SOLICITUDES;
            res.setStatus(codigo.status());
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            json.writeValue(res.getWriter(), ErrorRespuesta.de(codigo,
                    "Demasiadas solicitudes. Espera un minuto e inténtalo de nuevo.", null));
            return;
        }
        cadena.doFilter(req, res);
    }
}
