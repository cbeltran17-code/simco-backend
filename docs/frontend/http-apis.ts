// Copiar a simco-frontend/src/app/core/http/http-apis.ts. Ver docs/conectar-frontend.md.
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiError } from '../api/api-error';
import { AuthApi, LoginRespuesta } from '../api/auth.api';
import { CatalogoApi } from '../api/catalogo.api';
import { CorreosApi, FiltroCorreos } from '../api/correos.api';
import { DashboardApi } from '../api/dashboard.api';
import { GpsApi } from '../api/gps.api';
import {
  ActualizarInscripcionDto, FiltroInscripciones, InscripcionesApi, RegistrarInscripcionDto, ResultadoAprobacion,
} from '../api/inscripciones.api';
import { DatosParticipanteDto, ParticipantesApi } from '../api/participantes.api';
import {
  Asignacion, CandidatoGps, Categoria, Club, ConfiguracionCupo, CorreoEnviado, CupoEstado, DashboardStats,
  DispositivoGps, Distancia, Evento, GrupoLargada, InscripcionDetalle, Modalidad, Participante, ParticipanteDetalle,
} from '../models';

const url = (ruta: string) => `${environment.apiUrl}${ruta}`;

// Convierte { codigo, mensaje, campo } en el ApiError que la UI ya sabe manejar.
function errores<T>() {
  return catchError<T, Observable<never>>((e: HttpErrorResponse) =>
    throwError(() => e.error?.codigo
      ? new ApiError(e.error.codigo, e.error.mensaje, e.error.campo)
      : new ApiError('ERROR_INTERNO' as never, 'No se pudo conectar con el servidor.')));
}

function parametros(valores: object): HttpParams {
  let p = new HttpParams();
  for (const [clave, valor] of Object.entries(valores)) {
    if (valor) p = p.set(clave, String(valor));
  }
  return p;
}

// La parte "datos" debe ir como application/json.
function formulario(datos: object, recibo?: File | null): FormData {
  const f = new FormData();
  f.append('datos', new Blob([JSON.stringify(datos)], { type: 'application/json' }));
  if (recibo) f.append('recibo', recibo);
  return f;
}

@Injectable()
export class HttpAuthApi extends AuthApi {
  private http = inject(HttpClient);
  override login(email: string, password: string): Observable<LoginRespuesta> {
    return this.http.post<LoginRespuesta>(url('/auth/login'), { email, password }).pipe(errores());
  }
}

@Injectable()
export class HttpCatalogoApi extends CatalogoApi {
  private http = inject(HttpClient);
  private leer<T>(ruta: string): Observable<T> {
    return this.http.get<T>(url(`/catalogos/${ruta}`)).pipe(errores());
  }
  override getEvento() { return this.leer<Evento>('evento'); }
  override getDistancias() { return this.leer<Distancia[]>('distancias'); }
  override getModalidades() { return this.leer<Modalidad[]>('modalidades'); }
  override getCategorias() { return this.leer<Categoria[]>('categorias'); }
  override getConfiguracionCupos() { return this.leer<ConfiguracionCupo[]>('configuracion-cupos'); }
  override getClubes() { return this.leer<Club[]>('clubes'); }
}

@Injectable()
export class HttpInscripcionesApi extends InscripcionesApi {
  private http = inject(HttpClient);

  override dniDisponible(dni: string, excluirParticipanteId?: string): Observable<boolean> {
    return this.http
      .get<{ disponible: boolean }>(url('/public/inscripciones/dni-disponible'), {
        params: parametros({ dni, excluirParticipanteId }),
      })
      .pipe(map(r => r.disponible), errores());
  }
  override registrarPublico({ recibo, ...datos }: RegistrarInscripcionDto): Observable<InscripcionDetalle> {
    return this.http.post<InscripcionDetalle>(url('/public/inscripciones'), formulario(datos, recibo)).pipe(errores());
  }
  override getCupos(): Observable<CupoEstado[]> {
    return this.http.get<CupoEstado[]>(url('/public/cupos')).pipe(errores());
  }
  override listar(filtros: FiltroInscripciones = {}): Observable<InscripcionDetalle[]> {
    return this.http.get<InscripcionDetalle[]>(url('/inscripciones'), { params: parametros(filtros) }).pipe(errores());
  }
  override obtener(id: string): Observable<InscripcionDetalle> {
    return this.http.get<InscripcionDetalle>(url(`/inscripciones/${id}`)).pipe(errores());
  }
  override crear({ recibo, ...datos }: RegistrarInscripcionDto): Observable<InscripcionDetalle> {
    return this.http.post<InscripcionDetalle>(url('/inscripciones'), formulario(datos, recibo)).pipe(errores());
  }
  override actualizar(id: string, { recibo, ...datos }: ActualizarInscripcionDto): Observable<InscripcionDetalle> {
    return this.http.patch<InscripcionDetalle>(url(`/inscripciones/${id}`), formulario(datos, recibo)).pipe(errores());
  }
  override adjuntarRecibo(id: string, archivo: File): Observable<InscripcionDetalle> {
    const f = new FormData();
    f.append('recibo', archivo);
    return this.http.put<InscripcionDetalle>(url(`/inscripciones/${id}/recibo`), f).pipe(errores());
  }
  override aprobar(id: string): Observable<ResultadoAprobacion> {
    return this.http.post<ResultadoAprobacion>(url(`/inscripciones/${id}/aprobar`), null).pipe(errores());
  }
  override rechazar(id: string, motivo: string): Observable<InscripcionDetalle> {
    return this.http.post<InscripcionDetalle>(url(`/inscripciones/${id}/rechazar`), { motivo }).pipe(errores());
  }
  override getListaLargada(): Observable<GrupoLargada[]> {
    return this.http.get<GrupoLargada[]>(url('/lista-largada')).pipe(errores());
  }
}

@Injectable()
export class HttpParticipantesApi extends ParticipantesApi {
  private http = inject(HttpClient);
  override listar(): Observable<ParticipanteDetalle[]> {
    return this.http.get<ParticipanteDetalle[]>(url('/participantes')).pipe(errores());
  }
  override obtener(id: string): Observable<ParticipanteDetalle> {
    return this.http.get<ParticipanteDetalle>(url(`/participantes/${id}`)).pipe(errores());
  }
  override actualizar(id: string, datos: DatosParticipanteDto): Observable<Participante> {
    return this.http.put<Participante>(url(`/participantes/${id}`), datos).pipe(errores());
  }
}

@Injectable()
export class HttpCorreosApi extends CorreosApi {
  private http = inject(HttpClient);
  override listar(filtros: FiltroCorreos = {}): Observable<CorreoEnviado[]> {
    return this.http.get<CorreoEnviado[]>(url('/correos'), { params: parametros(filtros) }).pipe(errores());
  }
}

@Injectable()
export class HttpDashboardApi extends DashboardApi {
  private http = inject(HttpClient);
  override getResumen(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>(url('/dashboard/resumen')).pipe(errores());
  }
}

@Injectable()
export class HttpGpsApi extends GpsApi {
  private http = inject(HttpClient);
  override getDispositivos(): Observable<DispositivoGps[]> {
    return this.http.get<DispositivoGps[]>(url('/dispositivos')).pipe(errores());
  }
  override getCandidatos(): Observable<CandidatoGps[]> {
    return this.http.get<CandidatoGps[]>(url('/gps/candidatos')).pipe(errores());
  }
  override asignar(participanteId: string, dispositivoId: string): Observable<Asignacion> {
    return this.http.post<Asignacion>(url('/asignaciones'), { participanteId, dispositivoId }).pipe(errores());
  }
  override liberar(asignacionId: string): Observable<void> {
    return this.http.patch<void>(url(`/asignaciones/${asignacionId}/liberar`), null).pipe(errores());
  }
}
